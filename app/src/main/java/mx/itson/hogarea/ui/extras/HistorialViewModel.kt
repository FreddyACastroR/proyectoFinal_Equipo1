package mx.itson.hogarea.ui.extras

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.reglas.etiquetaDia
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.lunesDe
import mx.itson.hogarea.dominio.repositorio.RepositorioTareas
import mx.itson.hogarea.ui.contenedor
import java.time.LocalDate

enum class PeriodoHistorial(val texto: String) {
    SEMANA("Esta semana"),
    MES("Este mes"),
    TODO("Todo"),
}

data class DiaDeHistorial(val etiqueta: String, val completadas: List<Completada>)

data class HistorialUiState(
    val periodo: PeriodoHistorial = PeriodoHistorial.SEMANA,
    val dias: List<DiaDeHistorial> = emptyList(),
)

fun diasDeHistorial(historial: List<Completada>, periodo: PeriodoHistorial, hoy: LocalDate): List<DiaDeHistorial> {
    val desde = when (periodo) {
        PeriodoHistorial.SEMANA -> lunesDe(hoy)
        PeriodoHistorial.MES -> hoy.withDayOfMonth(1)
        PeriodoHistorial.TODO -> null
    }
    return historial.filter { desde == null || it.fecha >= desde }
        .groupBy { it.fecha }
        .map { (fecha, lista) -> DiaDeHistorial(etiquetaDia(fecha, hoy = hoy), lista) }
}

class HistorialViewModel(tareas: RepositorioTareas) : ViewModel() {
    private val periodo = MutableStateFlow(PeriodoHistorial.SEMANA)

    val estado: StateFlow<HistorialUiState> = combine(tareas.historial, periodo) { historial, periodo ->
        HistorialUiState(periodo, diasDeHistorial(historial, periodo, fechaDeHoy()))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistorialUiState())

    fun elegirPeriodo(elegido: PeriodoHistorial) {
        periodo.value = elegido
    }

    companion object {
        val Fabrica = viewModelFactory {
            initializer { HistorialViewModel(contenedor().tareas) }
        }
    }
}
