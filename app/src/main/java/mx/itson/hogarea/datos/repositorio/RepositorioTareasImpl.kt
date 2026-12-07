package mx.itson.hogarea.datos.repositorio

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import mx.itson.hogarea.datos.local.dao.PuntosDao
import mx.itson.hogarea.datos.local.dao.TareaDao
import mx.itson.hogarea.datos.local.mapeo.aCanje
import mx.itson.hogarea.datos.local.mapeo.aCompletada
import mx.itson.hogarea.datos.local.mapeo.aRecompensa
import mx.itson.hogarea.datos.local.mapeo.aTarea
import mx.itson.hogarea.datos.remoto.api.HogareaApi
import mx.itson.hogarea.datos.remoto.api.dto.PausaPeticion
import mx.itson.hogarea.datos.remoto.api.dto.RecompensaPeticion
import mx.itson.hogarea.datos.remoto.api.mapeo.Llamador
import mx.itson.hogarea.datos.remoto.api.mapeo.aPeticion
import mx.itson.hogarea.dominio.modelo.Canje
import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Recompensa
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.repositorio.RepositorioPuntos
import mx.itson.hogarea.dominio.repositorio.RepositorioTareas
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.dominio.repositorio.transformar
import kotlinx.coroutines.flow.map
import java.time.LocalDate

class RepositorioTareasImpl(
    dao: TareaDao,
    hogares: Flow<List<Hogar>>,
    private val api: HogareaApi,
    private val llamador: Llamador,
) : RepositorioTareas {
    override val tareas: Flow<List<Tarea>> = combine(dao.tareas(), hogares) { filas, lista ->
        val porId = lista.associateBy { it.id }
        filas.mapNotNull { fila -> porId[fila.hogarId]?.let { fila.aTarea(it) } }
    }
    override val historial: Flow<List<Completada>> = combine(dao.historial(), hogares) { filas, lista ->
        val porId = lista.associateBy { it.id }
        filas.mapNotNull { fila -> porId[fila.hogarId]?.let { fila.aCompletada(it) } }
    }

    override suspend fun guardar(tarea: Tarea): Resultado<Unit> = llamador.llamar {
        if (tarea.id.isEmpty()) {
            api.crearTarea(tarea.hogarId, tarea.aPeticion())
        } else {
            api.editarTarea(tarea.hogarId, tarea.id, tarea.aPeticion())
        }
    }.transformar { }

    override suspend fun eliminar(hogarId: String, tareaId: String): Resultado<Unit> =
        llamador.llamar { api.eliminarTarea(hogarId, tareaId) }

    override suspend fun pausar(hogarId: String, tareaId: String, desde: LocalDate, hasta: LocalDate): Resultado<Unit> =
        llamador.llamar { api.pausarTarea(hogarId, tareaId, PausaPeticion(desde.toString(), hasta.toString())) }

    override suspend fun reanudar(hogarId: String, tareaId: String): Resultado<Unit> =
        llamador.llamar { api.reanudarTarea(hogarId, tareaId) }

    override suspend fun completar(hogarId: String, tareaId: String, fecha: LocalDate): Resultado<Unit> =
        llamador.llamar { api.completarTurno(hogarId, tareaId, fecha.toString()) }

    override suspend fun desmarcar(hogarId: String, tareaId: String, fecha: LocalDate): Resultado<Unit> =
        llamador.llamar { api.desmarcarTurno(hogarId, tareaId, fecha.toString()) }
}

class RepositorioPuntosImpl(
    dao: PuntosDao,
    hogares: Flow<List<Hogar>>,
    private val api: HogareaApi,
    private val llamador: Llamador,
) : RepositorioPuntos {
    override val recompensas: Flow<List<Recompensa>> = dao.recompensas().map { filas -> filas.map { it.aRecompensa() } }
    override val canjes: Flow<List<Canje>> = combine(dao.canjes(), hogares) { filas, lista ->
        val porId = lista.associateBy { it.id }
        filas.mapNotNull { fila -> porId[fila.hogarId]?.let { fila.aCanje(it) } }
    }

    override suspend fun agregarRecompensa(hogarId: String, nombre: String, costo: Int): Resultado<Unit> =
        llamador.llamar { api.agregarRecompensa(hogarId, RecompensaPeticion(nombre.trim(), costo)) }.transformar { }

    override suspend fun canjear(hogarId: String, recompensaId: String): Resultado<Unit> =
        llamador.llamar { api.canjear(hogarId, recompensaId) }.transformar { }
}
