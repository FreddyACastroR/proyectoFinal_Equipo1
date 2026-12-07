package mx.itson.hogarea.datos.sincronizacion

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HogaresDelServidor(val usuarioId: String, val cuantos: Int)

class Sincronizador(
    private val fuente: FuenteRemota,
    private val cache: CacheLocal,
    private val alcance: CoroutineScope,
) {
    private var trabajo: Job? = null
    private var usuarioActual: String? = null
    private val _cargado = MutableStateFlow(false)
    val cargado: StateFlow<Boolean> = _cargado
    private val _hogaresDelServidor = MutableStateFlow<HogaresDelServidor?>(null)
    val hogaresDelServidor: StateFlow<HogaresDelServidor?> = _hogaresDelServidor

    @Synchronized
    fun iniciar(uid: String) {
        if (usuarioActual == uid && trabajo?.isActive == true) return
        detener()
        usuarioActual = uid
        trabajo = alcance.launch { sincronizar(uid) }
    }

    @Synchronized
    fun detener() {
        trabajo?.cancel()
        trabajo = null
        usuarioActual = null
        _cargado.value = false
        _hogaresDelServidor.value = null
    }

    suspend fun detenerYEsperar() {
        val anterior = synchronized(this) { trabajo.also { detener() } }
        anterior?.cancelAndJoin()
    }

    suspend fun vaciar() = cache.vaciar()

    private suspend fun sincronizar(uid: String) = coroutineScope {
        val porHogar = mutableMapOf<String, Job>()
        val pendientes = MutableStateFlow(setOf(HOGARES))
        launch { pendientes.collect { publicar { _cargado.value = it.isEmpty() } } }
        launch { fuente.perfil(uid).reintentando().collect { doc -> if (doc != null) cache.guardarPerfil(uid, doc) } }
        launch { fuente.avisos(uid).reintentando().collect { cache.reemplazarAvisos(it) } }
        fuente.hogares(uid).reintentando().collect { docs ->
            val ids = docs.map { it.id }.toSet()
            (porHogar.keys - ids).forEach { id ->
                porHogar.remove(id)?.cancelAndJoin()
                pendientes.update { claves -> claves.filterNot { it.startsWith("$id/") }.toSet() }
                cache.borrarHogar(id)
            }
            cache.reemplazarHogares(docs)
            ids.filter { porHogar[it]?.isActive != true }.forEach { id -> porHogar[id] = launch { escucharHogar(id, pendientes) } }
            pendientes.update { it - HOGARES }
            publicar { _hogaresDelServidor.value = HogaresDelServidor(uid, docs.size) }
        }
    }

    private suspend fun publicar(cambio: () -> Unit) {
        currentCoroutineContext().ensureActive()
        cambio()
    }

    private suspend fun escucharHogar(id: String, pendientes: MutableStateFlow<Set<String>>) = coroutineScope {
        fun <T> seguir(coleccion: String, flujo: Flow<T>, guardar: suspend (T) -> Unit) {
            val clave = "$id/$coleccion"
            pendientes.update { it + clave }
            launch {
                flujo.reintentando().collect {
                    guardar(it)
                    pendientes.update { claves -> claves - clave }
                }
            }
        }
        seguir("miembros", fuente.miembros(id)) { cache.reemplazarMiembros(id, it) }
        seguir("habitaciones", fuente.habitaciones(id)) { cache.reemplazarHabitaciones(id, it) }
        seguir("predeterminadas", fuente.predeterminadas(id)) { cache.reemplazarPredeterminadas(id, it) }
        seguir("tareas", fuente.tareas(id)) { cache.reemplazarTareas(id, it) }
        seguir("historial", fuente.historial(id)) { cache.reemplazarHistorial(id, it) }
        seguir("recompensas", fuente.recompensas(id)) { cache.reemplazarRecompensas(id, it) }
        seguir("canjes", fuente.canjes(id)) { cache.reemplazarCanjes(id, it) }
    }

    private companion object {
        const val HOGARES = "hogares"
    }
}
