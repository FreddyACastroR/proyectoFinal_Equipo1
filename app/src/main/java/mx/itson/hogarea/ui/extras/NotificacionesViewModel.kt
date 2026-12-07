package mx.itson.hogarea.ui.extras

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import mx.itson.hogarea.dominio.modelo.Aviso
import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.modelo.TipoAviso
import mx.itson.hogarea.dominio.reglas.esDe
import mx.itson.hogarea.dominio.reglas.etiquetaDia
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.nombresDia
import mx.itson.hogarea.dominio.reglas.textoHora
import mx.itson.hogarea.dominio.reglas.turnosEn
import mx.itson.hogarea.dominio.repositorio.RepositorioAvisos
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioTareas
import mx.itson.hogarea.ui.contenedor
import java.time.LocalDate

const val SIN_PENDIENTES_HOY = "No tienes tareas pendientes hoy"

data class AvisoUi(
    val id: String,
    val tipo: TipoAviso,
    val titulo: String,
    val detalle: String,
    val hora: String,
    val icono: String = "",
)

data class GrupoAvisos(val dia: String, val avisos: List<AvisoUi>)

data class NotificacionesUiState(
    val grupos: List<GrupoAvisos> = emptyList(),
    val recordatorios: Boolean = true,
    val tituloRecordatorio: String = SIN_PENDIENTES_HOY,
    val textoRecordatorio: String = "Hogarea",
)

class NotificacionesViewModel(
    avisos: RepositorioAvisos,
    perfil: RepositorioPerfil,
    tareas: RepositorioTareas,
    private val hoy: () -> LocalDate = { fechaDeHoy() },
) : ViewModel() {
    val estado: StateFlow<NotificacionesUiState> =
        combine(avisos.avisos, perfil.perfil, tareas.tareas, tareas.historial) { avisos, yo, tareas, historial ->
            estadoDe(avisos, yo, tareas, historial)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotificacionesUiState())

    private fun estadoDe(avisos: List<Aviso>, yo: Persona?, tareas: List<Tarea>, historial: List<Completada>): NotificacionesUiState {
        val hoy = hoy()
        val grupos = avisos.sortedByDescending { it.creadoEn }
            .groupBy { it.creadoEn.toLocalDate() }
            .map { (dia, lista) ->
                GrupoAvisos(
                    dia = etiquetaDia(dia, corta = true, hoy = hoy),
                    avisos = lista.map { AvisoUi(it.id, it.tipo, it.titulo, it.detalle, textoHora(it.creadoEn), it.icono) },
                )
            }
        val hechas = historial.mapNotNull { hecha ->
            val tareaId = hecha.tareaId
            val ocurrencia = hecha.ocurrencia
            if (tareaId == null || ocurrencia == null) null else (tareaId to ocurrencia) to hecha
        }.toMap()
        val pendiente = yo?.let { persona ->
            turnosEn(hoy, tareas, hechas).firstOrNull { it.estado == Estado.PENDIENTE && esDe(it, persona) }
        }
        return NotificacionesUiState(
            grupos = grupos,
            recordatorios = yo?.recordatorios ?: true,
            tituloRecordatorio = pendiente?.let { "Te toca: ${it.tarea.nombre}" } ?: SIN_PENDIENTES_HOY,
            textoRecordatorio = pendiente?.let { "${it.tarea.hogar} · hoy ${nombresDia[hoy.dayOfWeek.value - 1].lowercase()}" } ?: "Hogarea",
        )
    }

    companion object {
        val Fabrica = viewModelFactory {
            initializer { contenedor().let { NotificacionesViewModel(it.avisos, it.perfil, it.tareas) } }
        }
    }
}
