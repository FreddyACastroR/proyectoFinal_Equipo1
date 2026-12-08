package mx.itson.hogarea.ui.configuracion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.itson.hogarea.dominio.modelo.Habitacion
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.dominio.repositorio.hogarActivoDe
import mx.itson.hogarea.dominio.repositorio.mensaje
import mx.itson.hogarea.ui.contenedor

data class HabitacionesUiState(
    val habitaciones: List<Habitacion> = emptyList(),
    val editando: Boolean = false,
    val nombre: String = "",
    val icono: Int = 14,
    val color: Int = 0,
    val tareas: List<String> = emptyList(),
    val guardando: Boolean = false,
    val mensaje: String? = null,
) {
    val puedeGuardar: Boolean get() = !guardando && nombre.isNotBlank()
}

class HabitacionesViewModel(
    private val perfil: RepositorioPerfil,
    private val hogares: RepositorioHogares,
    private val habitacionId: String? = null,
) : ViewModel() {
    private val formulario = MutableStateFlow(HabitacionesUiState(editando = habitacionId != null))
    private var original: Habitacion? = null

    val estado: StateFlow<HabitacionesUiState> = combine(
        hogares.hogares,
        perfil.hogarActivoId,
        hogares.habitaciones,
        formulario,
    ) { lista, activoId, habitaciones, formulario ->
        val hogarId = hogarActivoDe(lista, activoId)?.id
        formulario.copy(habitaciones = habitaciones.filter { it.hogarId == hogarId })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), formulario.value)

    init {
        if (habitacionId != null) {
            viewModelScope.launch {
                hogares.habitaciones.first().firstOrNull { it.id == habitacionId }?.let { habitacion ->
                    original = habitacion
                    formulario.update {
                        it.copy(
                            nombre = habitacion.nombre,
                            icono = habitacion.icono,
                            color = habitacion.color,
                            tareas = habitacion.predeterminadas,
                        )
                    }
                }
            }
        }
    }

    fun cambiarNombre(nombre: String) = formulario.update { it.copy(nombre = nombre) }

    fun cambiarIcono(icono: Int) = formulario.update { it.copy(icono = icono) }

    fun cambiarColor(color: Int) = formulario.update { it.copy(color = color) }

    fun agregarTarea(nombre: String) {
        val limpia = nombre.trim()
        if (limpia.isEmpty()) return
        formulario.update { if (limpia in it.tareas) it else it.copy(tareas = it.tareas + limpia) }
    }

    fun quitarTarea(nombre: String) = formulario.update { it.copy(tareas = it.tareas - nombre) }

    fun guardar(alGuardar: () -> Unit) {
        val datos = formulario.value
        if (!datos.puedeGuardar) return
        formulario.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val hogarId = original?.hogarId ?: hogarActivoId()
            val resultado = hogarId?.let {
                hogares.guardarHabitacion(
                    Habitacion(datos.nombre.trim(), datos.tareas, datos.icono, datos.color, id = habitacionId.orEmpty(), hogarId = it),
                )
            }
            formulario.update { it.copy(guardando = false, mensaje = resultado?.mensaje ?: it.mensaje) }
            if (resultado is Resultado.Exito) alGuardar()
        }
    }

    fun eliminar(id: String) {
        if (formulario.value.guardando) return
        formulario.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val hogarId = hogares.habitaciones.first().firstOrNull { it.id == id }?.hogarId
            val error = hogarId?.let { hogares.eliminarHabitacion(it, id).mensaje }
            formulario.update { it.copy(guardando = false, mensaje = error ?: it.mensaje) }
        }
    }

    fun mensajeVisto() = formulario.update { it.copy(mensaje = null) }

    private suspend fun hogarActivoId(): String? = hogarActivoDe(hogares.hogares.first(), perfil.hogarActivoId.first())?.id

    companion object {
        val Fabrica = viewModelFactory {
            initializer {
                val habitacionId = createSavedStateHandle().get<String>(ARGUMENTO_ID)
                contenedor().let { HabitacionesViewModel(it.perfil, it.hogares, habitacionId) }
            }
        }
    }
}
