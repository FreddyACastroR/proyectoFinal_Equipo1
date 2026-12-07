package mx.itson.hogarea.datos.sincronizacion

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import mx.itson.hogarea.datos.local.HogareaDatabase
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
import mx.itson.hogarea.datos.remoto.firestore.mapeo.aEntidad

class CacheRoom(private val base: HogareaDatabase) : CacheLocal {
    private val perfil = base.perfilDao()
    private val hogares = base.hogarDao()
    private val tareas = base.tareaDao()
    private val puntos = base.puntosDao()

    override suspend fun guardarPerfil(uid: String, perfil: PerfilDoc) = this.perfil.guardar(perfil.aEntidad(uid))

    override suspend fun reemplazarAvisos(avisos: List<Documento<AvisoDoc>>) = perfil.reemplazarAvisos(avisos.map { it.aEntidad() })

    override suspend fun reemplazarHogares(hogares: List<Documento<HogarDoc>>) = this.hogares.reemplazarHogares(hogares.map { it.aEntidad() })

    override suspend fun reemplazarMiembros(hogarId: String, miembros: List<Documento<MiembroDoc>>) =
        hogares.reemplazarMiembros(hogarId, miembros.map { it.aEntidad(hogarId) })

    override suspend fun reemplazarHabitaciones(hogarId: String, habitaciones: List<Documento<HabitacionDoc>>) =
        hogares.reemplazarHabitaciones(hogarId, habitaciones.map { it.aEntidad(hogarId) })

    override suspend fun reemplazarPredeterminadas(hogarId: String, predeterminadas: List<Documento<PredeterminadaDoc>>) =
        hogares.reemplazarPredeterminadas(hogarId, predeterminadas.map { it.aEntidad(hogarId) })

    override suspend fun reemplazarTareas(hogarId: String, tareas: List<Documento<TareaDoc>>) =
        this.tareas.reemplazarTareas(hogarId, tareas.map { it.aEntidad(hogarId) })

    override suspend fun reemplazarHistorial(hogarId: String, historial: List<Documento<CompletadaDoc>>) =
        tareas.reemplazarHistorial(hogarId, historial.map { it.aEntidad(hogarId) })

    override suspend fun reemplazarRecompensas(hogarId: String, recompensas: List<Documento<RecompensaDoc>>) =
        puntos.reemplazarRecompensas(hogarId, recompensas.map { it.aEntidad(hogarId) })

    override suspend fun reemplazarCanjes(hogarId: String, canjes: List<Documento<CanjeDoc>>) =
        puntos.reemplazarCanjes(hogarId, canjes.map { it.aEntidad(hogarId) })

    override suspend fun borrarHogar(hogarId: String) {
        hogares.borrarMiembros(hogarId)
        hogares.borrarHabitaciones(hogarId)
        hogares.borrarPredeterminadas(hogarId)
        tareas.borrarTareas(hogarId)
        tareas.borrarHistorial(hogarId)
        puntos.borrarRecompensas(hogarId)
        puntos.borrarCanjes(hogarId)
    }

    override suspend fun vaciar() = withContext(Dispatchers.IO) { base.clearAllTables() }
}
