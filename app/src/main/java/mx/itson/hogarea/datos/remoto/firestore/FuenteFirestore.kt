package mx.itson.hogarea.datos.remoto.firestore

import android.util.Log
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import mx.itson.hogarea.datos.remoto.firestore.dto.AvisoDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.CanjeDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.CompletadaDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.Documento
import mx.itson.hogarea.datos.remoto.firestore.dto.HabitacionDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.HogarDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.MiembroDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.PerfilDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.PredeterminadaDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.RecompensaDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.TareaDoc
import mx.itson.hogarea.datos.sincronizacion.FuenteRemota

class FuenteFirestore(private val db: FirebaseFirestore) : FuenteRemota {
    private fun usuario(uid: String): DocumentReference = db.collection("usuarios").document(uid)

    private fun hogar(hogarId: String): DocumentReference = db.collection("hogares").document(hogarId)

    override fun perfil(uid: String): Flow<PerfilDoc?> = callbackFlow {
        val registro = usuario(uid).addSnapshotListener(MetadataChanges.INCLUDE) { instantanea, error ->
            if (error != null) {
                Log.w(ETIQUETA, "perfil", error)
                close(error)
            } else if (instantanea != null && !instantanea.metadata.isFromCache) {
                trySend(instantanea.toObject(PerfilDoc::class.java))
            }
        }
        awaitClose { registro.remove() }
    }

    override fun avisos(uid: String): Flow<List<Documento<AvisoDoc>>> =
        escuchar(usuario(uid).collection("avisos").orderBy("creadoEn", Query.Direction.DESCENDING).limit(LIMITE_AVISOS))

    override fun hogares(uid: String): Flow<List<Documento<HogarDoc>>> =
        escuchar(db.collection("hogares").whereArrayContains("miembrosIds", uid))

    override fun miembros(hogarId: String): Flow<List<Documento<MiembroDoc>>> = escuchar(hogar(hogarId).collection("miembros"))

    override fun habitaciones(hogarId: String): Flow<List<Documento<HabitacionDoc>>> = escuchar(hogar(hogarId).collection("habitaciones"))

    override fun predeterminadas(hogarId: String): Flow<List<Documento<PredeterminadaDoc>>> =
        escuchar(hogar(hogarId).collection("predeterminadas"))

    override fun tareas(hogarId: String): Flow<List<Documento<TareaDoc>>> = escuchar(hogar(hogarId).collection("tareas"))

    override fun historial(hogarId: String): Flow<List<Documento<CompletadaDoc>>> = escuchar(hogar(hogarId).collection("historial"))

    override fun recompensas(hogarId: String): Flow<List<Documento<RecompensaDoc>>> = escuchar(hogar(hogarId).collection("recompensas"))

    override fun canjes(hogarId: String): Flow<List<Documento<CanjeDoc>>> = escuchar(hogar(hogarId).collection("canjes"))

    suspend fun existePerfil(uid: String): Boolean = usuario(uid).get().await().exists()

    suspend fun crearPerfil(uid: String, perfil: PerfilDoc) {
        usuario(uid).set(perfil).await()
    }

    fun actualizarPerfil(uid: String, campos: Map<String, Any?>) {
        usuario(uid).set(campos, SetOptions.merge())
    }

    private inline fun <reified T : Any> escuchar(consulta: Query): Flow<List<Documento<T>>> = callbackFlow {
        val registro = consulta.addSnapshotListener(MetadataChanges.INCLUDE) { instantanea, error ->
            if (error != null) {
                Log.w(ETIQUETA, "escuchar", error)
                close(error)
            } else if (instantanea != null && !instantanea.metadata.isFromCache) {
                trySend(instantanea.documents.mapNotNull { d -> d.toObject(T::class.java)?.let { Documento(d.id, it) } })
            }
        }
        awaitClose { registro.remove() }
    }

    private companion object {
        const val ETIQUETA = "FuenteFirestore"
        const val LIMITE_AVISOS = 100L
    }
}
