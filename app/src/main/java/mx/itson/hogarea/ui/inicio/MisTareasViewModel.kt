package mx.itson.hogarea.ui.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.modelo.Turno
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.lunesDe
import mx.itson.hogarea.dominio.reglas.puedeEditarTareas
import mx.itson.hogarea.dominio.reglas.turnosEn
import mx.itson.hogarea.dominio.reglas.turnosVisibles
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.RepositorioTareas
import mx.itson.hogarea.ui.contenedor
import java.time.LocalDate

data class MisTareasUiState(
    val cargando: Boolean = true,
    val yo: Persona = Persona.NADIE,
    val hogares: List<Hogar> = emptyList(),
    val hogarId: String = "",
    val todoElHogar: Boolean = false,
    val hoy: LocalDate = fechaDeHoy(),
    val diaDeSemana: Int = hoy.dayOfWeek.value - 1,
    val dia: LocalDate = hoy,
    val turnos: List<Turno> = emptyList(),
    val completadas: Int = 0,
    val total: Int = 0,
    val diasConTareas: Set<LocalDate> = emptySet(),
    val puedeCrear: Boolean = false,
    val soloLectura: Boolean = false,
)

private data class DiaElegido(val semana: Int = 0, val diaDeSemana: Int? = null)

private data class Filtro(val hogarId: String, val todoElHogar: Boolean, val elegido: DiaElegido)

private data class Agenda(val tareas: List<Tarea>, val hechas: Map<Pair<String, LocalDate>, Completada>)

class MisTareasViewModel(
    private val sesion: RepositorioSesion,
    private val perfil: RepositorioPerfil,
    hogares: RepositorioHogares,
    tareas: RepositorioTareas,
    private val vistaTareas: VistaTareas,
    private val fechaActual: () -> LocalDate = { fechaDeHoy() },
) : ViewModel() {
    private val elegido = MutableStateFlow(DiaElegido())

    private val yo = combine(sesion.usuarioId, perfil.perfil) { uid, persona ->
        when {
            uid == null -> Persona.NADIE
            persona != null -> persona
            else -> Persona(uid, "", sesion.correo)
        }
    }

    private val filtro = combine(vistaTareas.hogarId, vistaTareas.todoElHogar, elegido) { hogarId, todoElHogar, elegido ->
        Filtro(hogarId, todoElHogar, elegido)
    }

    private val agenda = combine(tareas.tareas, tareas.historial) { lista, historial ->
        Agenda(
            tareas = lista,
            hechas = historial.mapNotNull { hecha ->
                val tareaId = hecha.tareaId
                val ocurrencia = hecha.ocurrencia
                if (tareaId == null || ocurrencia == null) null else (tareaId to ocurrencia) to hecha
            }.toMap(),
        )
    }

    val estado: StateFlow<MisTareasUiState> = combine(yo, hogares.hogares, agenda, filtro) { yo, hogares, agenda, filtro ->
        val hoy = fechaActual()
        val hogar = hogares.firstOrNull { it.id == filtro.hogarId }
        val hogarId = hogar?.id.orEmpty()
        val diaDeSemana = filtro.elegido.diaDeSemana ?: (hoy.dayOfWeek.value - 1)
        val lunes = lunesDe(hoy).plusWeeks(filtro.elegido.semana.toLong())
        val dia = lunes.plusDays(diaDeSemana.toLong())
        val visibles = { fecha: LocalDate ->
            turnosVisibles(turnosEn(fecha, agenda.tareas, agenda.hechas), hogarId, filtro.todoElHogar, yo)
        }
        val turnos = visibles(dia)
        val cuentan = turnos.filter { it.estado != Estado.PAUSADA }
        MisTareasUiState(
            cargando = false,
            yo = yo,
            hogares = hogares,
            hogarId = hogarId,
            todoElHogar = filtro.todoElHogar,
            hoy = hoy,
            diaDeSemana = diaDeSemana,
            dia = dia,
            turnos = turnos,
            completadas = cuentan.count { it.estado == Estado.COMPLETADA },
            total = cuentan.size,
            diasConTareas = (-DIAS_POR_SEMANA until DIAS_POR_SEMANA * 2)
                .map { lunes.plusDays(it.toLong()) }
                .filter { fecha -> visibles(fecha).any { it.estado != Estado.PAUSADA } }
                .toSet(),
            puedeCrear = if (hogar != null) puedeEditarTareas(hogar, yo.id) else hogares.any { puedeEditarTareas(it, yo.id) },
            soloLectura = hogar != null && !puedeEditarTareas(hogar, yo.id),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MisTareasUiState(hoy = fechaActual()))

    fun elegirHogar(hogarId: String) {
        vistaTareas.elegirHogar(hogarId)
        if (hogarId.isNotEmpty()) perfil.elegirHogar(hogarId)
    }

    fun verTodoElHogar(todo: Boolean) = vistaTareas.verTodoElHogar(todo)

    fun elegirDia(diaDeSemana: Int) = elegido.update { it.copy(diaDeSemana = diaDeSemana) }

    fun cambiarSemana(semana: Int) = elegido.update { it.copy(semana = semana) }

    companion object {
        private const val DIAS_POR_SEMANA = 7

        val Fabrica = viewModelFactory {
            initializer {
                contenedor().let { MisTareasViewModel(it.sesion, it.perfil, it.hogares, it.tareas, it.vistaTareas) }
            }
        }
    }
}
