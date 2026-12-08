package mx.itson.hogarea.api.firestore

import com.google.cloud.firestore.Firestore
import com.google.cloud.firestore.Transaction
import mx.itson.hogarea.api.ErrorApi
import java.util.concurrent.ExecutionException

class AlmacenFirestore(private val db: Firestore) : Almacen {
    override fun <T> transaccion(bloque: (Operaciones) -> T): T = try {
        db.runTransaction { transaccion -> bloque(EnTransaccion(db, transaccion)) }.get()
    } catch (e: ExecutionException) {
        throw causaDe(e)
    }

    private fun causaDe(error: Throwable): Throwable =
        generateSequence(error) { it.cause }.firstOrNull { it is ErrorApi } ?: error.cause ?: error
}

private class EnTransaccion(private val db: Firestore, private val transaccion: Transaction) : Operaciones {
    override fun leer(ruta: String): Mapa? = transaccion.get(db.document(ruta)).get().takeIf { it.exists() }?.data

    override fun listar(coleccion: String): List<Pair<String, Mapa>> =
        transaccion.get(db.collection(coleccion)).get().documents.map { it.id to it.data }

    override fun listarDonde(coleccion: String, campoLista: String, contiene: String): List<Pair<String, Mapa>> =
        transaccion.get(db.collection(coleccion).whereArrayContains(campoLista, contiene)).get().documents.map { it.id to it.data }

    override fun guardar(ruta: String, datos: Mapa) {
        transaccion.set(db.document(ruta), datos)
    }

    override fun cambiar(ruta: String, cambios: Mapa) {
        transaccion.update(db.document(ruta), cambios)
    }

    override fun borrar(ruta: String) {
        transaccion.delete(db.document(ruta))
    }

    override fun nuevoId(): String = db.collection("ids").document().id
}
