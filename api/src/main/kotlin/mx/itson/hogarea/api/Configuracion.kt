package mx.itson.hogarea.api

import com.google.auth.oauth2.GoogleCredentials
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.cloud.FirestoreClient
import mx.itson.hogarea.api.firestore.Almacen
import mx.itson.hogarea.api.firestore.AlmacenFirestore
import java.io.File
import java.time.Clock

data class Identidad(val uid: String, val correo: String)

fun interface Verificador {
    fun verificar(token: String): Identidad?
}

class Dependencias(
    val almacen: Almacen,
    val verificador: Verificador,
    val reloj: Clock = Clock.systemUTC(),
)

class VerificadorFirebase(private val auth: FirebaseAuth) : Verificador {
    override fun verificar(token: String): Identidad? = try {
        auth.verifyIdToken(token).let { Identidad(it.uid, it.email.orEmpty()) }
    } catch (e: FirebaseAuthException) {
        null
    } catch (e: IllegalArgumentException) {
        null
    }
}

object Configuracion {
    val puerto: Int get() = System.getenv("PORT")?.toIntOrNull() ?: 8080

    fun iniciarFirebase(): FirebaseApp {
        FirebaseApp.getApps().firstOrNull()?.let { return it }
        return FirebaseApp.initializeApp(FirebaseOptions.builder().setCredentials(credenciales()).build())
    }

    fun dependencias(): Dependencias {
        val app = iniciarFirebase()
        return Dependencias(AlmacenFirestore(FirestoreClient.getFirestore(app)), VerificadorFirebase(FirebaseAuth.getInstance(app)))
    }

    private fun credenciales(): GoogleCredentials {
        val enVariable = System.getenv("FIREBASE_LLAVE")?.takeIf { it.isNotBlank() }
        if (enVariable != null) return GoogleCredentials.fromStream(enVariable.byteInputStream())
        val ruta = System.getenv("HOGAREA_LLAVE")?.takeIf { it.isNotBlank() }
            ?: File(System.getProperty("user.home"), ".hogarea/llave-servicio.json").path
        val archivo = File(ruta)
        check(archivo.exists()) {
            "Falta la llave de servicio de Firebase. En tu computadora guárdala en $ruta (o define HOGAREA_LLAVE con su ruta); " +
                "en Render define la variable FIREBASE_LLAVE con el contenido del archivo."
        }
        return archivo.inputStream().use { GoogleCredentials.fromStream(it) }
    }
}
