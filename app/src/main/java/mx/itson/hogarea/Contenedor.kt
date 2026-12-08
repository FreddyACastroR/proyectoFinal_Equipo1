package mx.itson.hogarea

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import mx.itson.hogarea.datos.local.HogareaDatabase
import mx.itson.hogarea.datos.remoto.api.ClienteApi
import mx.itson.hogarea.datos.remoto.api.mapeo.Llamador
import mx.itson.hogarea.datos.remoto.auth.FuenteAuth
import mx.itson.hogarea.datos.remoto.firestore.FuenteFirestore
import mx.itson.hogarea.datos.repositorio.RepositorioHogaresImpl
import mx.itson.hogarea.datos.repositorio.RepositorioPerfilImpl
import mx.itson.hogarea.datos.repositorio.RepositorioPuntosImpl
import mx.itson.hogarea.datos.repositorio.RepositorioSesionImpl
import mx.itson.hogarea.datos.repositorio.RepositorioTareasImpl
import mx.itson.hogarea.datos.sincronizacion.CacheRoom
import mx.itson.hogarea.datos.sincronizacion.Sincronizador
import mx.itson.hogarea.dominio.repositorio.RepositorioAvisos
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioPuntos
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.RepositorioTareas
import mx.itson.hogarea.ui.inicio.VistaTareas

class Contenedor(context: Context) {
    val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val base = HogareaDatabase.obtener(context)
    private val auth = FuenteAuth(FirebaseAuth.getInstance())
    private val firestore = FuenteFirestore(
        FirebaseFirestore.getInstance().apply {
            firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
                .build()
        },
    )
    private val llamador = Llamador()
    private val api = ClienteApi.crear(BuildConfig.URL_API, auth, BuildConfig.DEBUG)
    private val sincronizador = Sincronizador(firestore, CacheRoom(base), alcance)
    private val perfilImpl = RepositorioPerfilImpl(base.perfilDao(), auth, firestore, api, llamador)

    val sesion: RepositorioSesion = RepositorioSesionImpl(auth, firestore, sincronizador, api, llamador)
    val perfil: RepositorioPerfil = perfilImpl
    val avisos: RepositorioAvisos = perfilImpl
    val hogares: RepositorioHogares = RepositorioHogaresImpl(base.hogarDao(), api, llamador)
    val tareas: RepositorioTareas = RepositorioTareasImpl(base.tareaDao(), hogares.hogares, api, llamador)
    val puntos: RepositorioPuntos = RepositorioPuntosImpl(base.puntosDao(), hogares.hogares, api, llamador)
    val vistaTareas = VistaTareas()

    init {
        alcance.launch {
            val uid = auth.usuarioId.value
            if (uid == null) sincronizador.vaciar() else sincronizador.iniciar(uid)
        }
        alcance.launch { auth.usuarioId.collect { vistaTareas.reiniciar() } }
    }
}
