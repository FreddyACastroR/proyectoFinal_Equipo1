package mx.itson.hogarea.datos.sincronizacion

import kotlinx.coroutines.flow.Flow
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

interface FuenteRemota {
    fun perfil(uid: String): Flow<PerfilDoc?>
    fun avisos(uid: String): Flow<List<Documento<AvisoDoc>>>
    fun hogares(uid: String): Flow<List<Documento<HogarDoc>>>
    fun miembros(hogarId: String): Flow<List<Documento<MiembroDoc>>>
    fun habitaciones(hogarId: String): Flow<List<Documento<HabitacionDoc>>>
    fun predeterminadas(hogarId: String): Flow<List<Documento<PredeterminadaDoc>>>
    fun tareas(hogarId: String): Flow<List<Documento<TareaDoc>>>
    fun historial(hogarId: String): Flow<List<Documento<CompletadaDoc>>>
    fun recompensas(hogarId: String): Flow<List<Documento<RecompensaDoc>>>
    fun canjes(hogarId: String): Flow<List<Documento<CanjeDoc>>>
}

interface CacheLocal {
    suspend fun guardarPerfil(uid: String, perfil: PerfilDoc)
    suspend fun reemplazarAvisos(avisos: List<Documento<AvisoDoc>>)
    suspend fun reemplazarHogares(hogares: List<Documento<HogarDoc>>)
    suspend fun reemplazarMiembros(hogarId: String, miembros: List<Documento<MiembroDoc>>)
    suspend fun reemplazarHabitaciones(hogarId: String, habitaciones: List<Documento<HabitacionDoc>>)
    suspend fun reemplazarPredeterminadas(hogarId: String, predeterminadas: List<Documento<PredeterminadaDoc>>)
    suspend fun reemplazarTareas(hogarId: String, tareas: List<Documento<TareaDoc>>)
    suspend fun reemplazarHistorial(hogarId: String, historial: List<Documento<CompletadaDoc>>)
    suspend fun reemplazarRecompensas(hogarId: String, recompensas: List<Documento<RecompensaDoc>>)
    suspend fun reemplazarCanjes(hogarId: String, canjes: List<Documento<CanjeDoc>>)
    suspend fun borrarHogar(hogarId: String)
    suspend fun vaciar()
}
