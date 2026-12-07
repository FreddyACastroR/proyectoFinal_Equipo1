package mx.itson.hogarea.api.sembrado

import com.google.cloud.firestore.Firestore
import com.google.firebase.auth.AuthErrorCode
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.UserRecord
import com.google.firebase.cloud.FirestoreClient
import mx.itson.hogarea.api.Configuracion
import mx.itson.hogarea.dominio.reglas.fechaDeHoy

object Sembrado {
    private const val TAMANO_DE_LOTE = 400

    fun ejecutar() {
        val app = Configuracion.iniciarFirebase()
        val auth = FirebaseAuth.getInstance(app)
        val db = FirestoreClient.getFirestore(app)
        println("Cuentas de demostración…")
        val uids = DatosDemo.cuentas.associate { it.clave to asegurarCuenta(auth, it) }
        println("Limpiando los hogares de demostración anteriores…")
        limpiar(db, uids.values)
        println("Escribiendo datos…")
        val documentos = DatosDemo.generar(fechaDeHoy(), uids, System.currentTimeMillis())
        documentos.chunked(TAMANO_DE_LOTE).forEach { grupo ->
            val lote = db.batch()
            grupo.forEach { lote.set(db.document(it.ruta), it.datos) }
            lote.commit().get()
        }
        println("Sembrado listo: ${documentos.size} documentos.")
        println("Hogares: Casa Nainari (${DatosDemo.CODIGO_CASA}) y Depa Obregón (${DatosDemo.CODIGO_DEPA}).")
        DatosDemo.cuentas.forEach { println("  ${it.correo} · ${DatosDemo.CONTRASENA}") }
    }

    private fun asegurarCuenta(auth: FirebaseAuth, cuenta: Cuenta): String = try {
        val existente = auth.getUserByEmail(cuenta.correo)
        auth.updateUser(UserRecord.UpdateRequest(existente.uid).setPassword(DatosDemo.CONTRASENA).setDisplayName(cuenta.nombre))
        existente.uid
    } catch (e: FirebaseAuthException) {
        if (e.authErrorCode != AuthErrorCode.USER_NOT_FOUND) throw e
        auth.createUser(
            UserRecord.CreateRequest()
                .setEmail(cuenta.correo)
                .setPassword(DatosDemo.CONTRASENA)
                .setDisplayName(cuenta.nombre)
                .setEmailVerified(true),
        ).uid
    }

    private fun limpiar(db: Firestore, uids: Collection<String>) {
        val hogares = listOf(DatosDemo.CASA, DatosDemo.DEPA)
        hogares.forEach { db.recursiveDelete(db.document("hogares/$it")).get() }
        db.collection("codigos").whereIn("hogarId", hogares).get().get().documents.forEach { it.reference.delete().get() }
        uids.forEach { db.recursiveDelete(db.collection("usuarios/$it/avisos")).get() }
    }
}
