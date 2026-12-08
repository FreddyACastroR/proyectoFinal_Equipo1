package mx.itson.hogarea.ui.estadisticas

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
import kotlinx.coroutines.launch
import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.reglas.Faltante
import mx.itson.hogarea.dominio.reglas.completadasEn
import mx.itson.hogarea.dominio.reglas.cuentanTareasEnEquipo
import mx.itson.hogarea.dominio.reglas.cumplimiento
import mx.itson.hogarea.dominio.reglas.faltantesEn
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.periodos
import mx.itson.hogarea.dominio.reglas.porMiembro
import mx.itson.hogarea.dominio.reglas.porSemana
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.RepositorioTareas
import mx.itson.hogarea.dominio.repositorio.hogarActivoDe
import mx.itson.hogarea.ui.contenedor
import java.time.LocalDate

const val GRANULARIDAD_MES = 1

data class FiltrosEstadisticas(
    val pestana: Int = 0,
    val hogarId: String? = null,
    val granularidad: Int = GRANULARIDAD_MES,
    val periodo: Int = 0,
    val verTodas: Boolean = false,
    val hogarDeTodos: String = "",
    val mesDeTodos: Int = 0,
)

data class OpcionHogar(val id: String, val nombre: String)

data class PorHogarUi(
    val hogares: List<OpcionHogar>,
    val hogar: String,
    val periodos: List<String>,
    val periodo: String,
    val granularidad: Int,
    val completadas: Int,
    val faltantes: List<Faltante>,
    val cumplimiento: Int?,
    val porMiembro: List<Pair<Persona, Int>>,
    val cuentanEnEquipo: Boolean,
    val verTodas: Boolean,
)

data class CumplimientoDeHogar(val hogar: String, val detalle: String, val avance: Float)

data class TodosMisHogaresUi(
    val hogares: List<OpcionHogar>,
    val hogar: String?,
    val meses: List<String>,
    val mes: String,
    val participas: Int,
    val completadas: Int,
    val noCompletadas: Int?,
    val porSemana: List<Pair<String, Int>>,
    val cumplimientos: List<CumplimientoDeHogar>,
)

data class EstadisticasUiState(
    val pestana: Int = 0,
    val porHogar: PorHogarUi? = null,
    val todos: TodosMisHogaresUi? = null,
)

private fun porHogar(
    filtros: FiltrosEstadisticas,
    hogares: List<Hogar>,
    activoId: String?,
    tareas: List<Tarea>,
    historial: List<Completada>,
    hoy: LocalDate,
): PorHogarUi? {
    val hogar = hogares.firstOrNull { it.id == filtros.hogarId } ?: hogarActivoDe(hogares, activoId) ?: return null
    val opciones = periodos(filtros.granularidad, historial.filter { it.hogarId == hogar.id }, hoy)
    val periodo = opciones.getOrElse(filtros.periodo) { opciones.first() }
    val completadas = completadasEn(historial, periodo, setOf(hogar.id))
    val faltantes = faltantesEn(tareas, historial, periodo, setOf(hogar.id), hoy)
    val miembros = porMiembro(completadas, hogar.personas)
    return PorHogarUi(
        hogares = hogares.map { OpcionHogar(it.id, it.nombre) },
        hogar = hogar.nombre,
        periodos = opciones.map { it.etiqueta },
        periodo = periodo.etiqueta,
        granularidad = filtros.granularidad,
        completadas = completadas.size,
        faltantes = faltantes,
        cumplimiento = if (completadas.isEmpty() && faltantes.isEmpty()) null else cumplimiento(completadas.size, faltantes.size),
        porMiembro = miembros,
        cuentanEnEquipo = cuentanTareasEnEquipo(miembros, completadas.size),
        verTodas = filtros.verTodas,
    )
}

private fun todosMisHogares(
    filtros: FiltrosEstadisticas,
    hogares: List<Hogar>,
    tareas: List<Tarea>,
    historial: List<Completada>,
    hoy: LocalDate,
): TodosMisHogaresUi? {
    if (hogares.isEmpty()) return null
    val unico = hogares.firstOrNull { it.id == filtros.hogarDeTodos }
    val vistos = if (unico != null) listOf(unico) else hogares
    val ids = vistos.map { it.id }.toSet()
    val meses = periodos(GRANULARIDAD_MES, historial, hoy)
    val mes = meses.getOrElse(filtros.mesDeTodos) { meses.first() }
    val completadas = completadasEn(historial, mes, ids)
    val faltantes = faltantesEn(tareas, historial, mes, ids, hoy)
    return TodosMisHogaresUi(
        hogares = hogares.map { OpcionHogar(it.id, it.nombre) },
        hogar = unico?.nombre,
        meses = meses.map { it.etiqueta },
        mes = mes.etiqueta,
        participas = hogares.size,
        completadas = completadas.size,
        noCompletadas = if (completadas.isEmpty() && faltantes.isEmpty()) null else 100 - cumplimiento(completadas.size, faltantes.size),
        porSemana = porSemana(completadas, mes),
        cumplimientos = vistos.map { hogar ->
            val hechas = completadas.count { it.hogarId == hogar.id }
            val sinHacer = faltantes.count { it.tarea.hogarId == hogar.id }
            val porcentaje = cumplimiento(hechas, sinHacer)
            CumplimientoDeHogar(
                hogar = hogar.nombre,
                detalle = if (hechas + sinHacer == 0) "Sin tareas este mes" else "$hechas completadas · $porcentaje%",
                avance = porcentaje / 100f,
            )
        },
    )
}

class EstadisticasViewModel(
    sesion: RepositorioSesion,
    perfil: RepositorioPerfil,
    hogares: RepositorioHogares,
    tareas: RepositorioTareas,
) : ViewModel() {
    private val filtros = MutableStateFlow(FiltrosEstadisticas())

    val estado: StateFlow<EstadisticasUiState> =
        combine(filtros, hogares.hogares, perfil.hogarActivoId, tareas.tareas, tareas.historial) { filtros, lista, activoId, pendientes, historial ->
            val hoy = fechaDeHoy()
            EstadisticasUiState(
                pestana = filtros.pestana,
                porHogar = porHogar(filtros, lista, activoId, pendientes, historial, hoy),
                todos = todosMisHogares(filtros, lista, pendientes, historial, hoy),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadisticasUiState())

    init {
        viewModelScope.launch { sesion.usuarioId.collect { filtros.value = FiltrosEstadisticas() } }
    }

    fun elegirPestana(pestana: Int) = filtros.update { it.copy(pestana = pestana) }

    fun elegirHogar(id: String) = filtros.update { it.copy(hogarId = id) }

    fun elegirGranularidad(granularidad: Int) = filtros.update { it.copy(granularidad = granularidad, periodo = 0) }

    fun elegirPeriodo(indice: Int) = filtros.update { it.copy(periodo = indice) }

    fun alternarVerTodas() = filtros.update { it.copy(verTodas = !it.verTodas) }

    fun elegirHogarDeTodos(id: String) = filtros.update { it.copy(hogarDeTodos = id) }

    fun elegirMesDeTodos(indice: Int) = filtros.update { it.copy(mesDeTodos = indice) }

    companion object {
        val Fabrica = viewModelFactory {
            initializer { contenedor().let { EstadisticasViewModel(it.sesion, it.perfil, it.hogares, it.tareas) } }
        }
    }
}
