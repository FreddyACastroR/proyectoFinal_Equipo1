package mx.itson.hogarea.ui.hogar

import androidx.lifecycle.ViewModel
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
import kotlinx.coroutines.withTimeoutOrNull
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.reglas.habitacionesSugeridas
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.dominio.repositorio.mensaje
import mx.itson.hogarea.ui.contenedor

private const val ESPERA_DEL_HOGAR = 5_000L
private const val HABITACIONES_MARCADAS = 5

data class CrearHogarUiState(
    val nombre: String = "",
    val icono: Int = 0,
    val color: Int = 0,
    val habitaciones: List<String> = habitacionesSugeridas,
    val elegidas: List<String> = habitacionesSugeridas.take(HABITACIONES_MARCADAS),
    val puedenEditar: Boolean = true,
    val nombreRepetido: Boolean = false,
    val creando: Boolean = false,
    val hogarCreado: Hogar? = null,
    val mensaje: String? = null,
) {
    val puedeCrear: Boolean get() = !creando && nombre.isNotBlank() && !nombreRepetido
}

class CrearHogarViewModel(
    private val perfil: RepositorioPerfil,
    private val hogares: RepositorioHogares,
) : ViewModel() {
    private val formulario = MutableStateFlow(CrearHogarUiState())
    private val creadoId = MutableStateFlow<String?>(null)

    val estado: StateFlow<CrearHogarUiState> = combine(hogares.hogares, formulario, creadoId) { lista, formulario, creadoId ->
        formulario.copy(
            nombreRepetido = !formulario.creando && creadoId == null && repetido(formulario.nombre, lista),
            hogarCreado = lista.firstOrNull { it.id == creadoId },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CrearHogarUiState())

    fun cambiarNombre(nombre: String) = formulario.update { it.copy(nombre = nombre) }

    fun cambiarIcono(icono: Int) = formulario.update { it.copy(icono = icono) }

    fun cambiarColor(color: Int) = formulario.update { it.copy(color = color) }

    fun cambiarEdicion(puedenEditar: Boolean) = formulario.update { it.copy(puedenEditar = puedenEditar) }

    fun alternarHabitacion(habitacion: String) = formulario.update {
        it.copy(elegidas = if (habitacion in it.elegidas) it.elegidas - habitacion else it.elegidas + habitacion)
    }

    fun agregarHabitacion(nombre: String) {
        val nueva = nombre.trim()
        if (nueva.isEmpty()) return
        formulario.update {
            if (nueva in it.habitaciones) it else it.copy(habitaciones = it.habitaciones + nueva, elegidas = it.elegidas + nueva)
        }
    }

    fun crear(alCrear: () -> Unit) {
        val datos = formulario.value
        if (datos.creando || datos.nombre.isBlank() || creadoId.value != null) return
        formulario.update { it.copy(creando = true) }
        viewModelScope.launch {
            if (repetido(datos.nombre, hogares.hogares.first())) {
                formulario.update { it.copy(creando = false) }
                return@launch
            }
            val resultado = hogares.crear(
                datos.nombre.trim(),
                datos.puedenEditar,
                datos.icono,
                datos.color,
                datos.habitaciones.filter { it in datos.elegidas },
            )
            if (resultado is Resultado.Exito) {
                val id = resultado.valor
                withTimeoutOrNull(ESPERA_DEL_HOGAR) { hogares.hogares.first { lista -> lista.any { it.id == id } } }
                perfil.elegirHogar(id)
                creadoId.value = id
                formulario.update { it.copy(creando = false) }
                alCrear()
            } else {
                formulario.update { it.copy(creando = false, mensaje = resultado.mensaje) }
            }
        }
    }

    fun mensajeVisto() = formulario.update { it.copy(mensaje = null) }

    private fun repetido(nombre: String, lista: List<Hogar>): Boolean = lista.any { it.nombre == nombre.trim() }

    companion object {
        val Fabrica = viewModelFactory {
            initializer { contenedor().let { CrearHogarViewModel(it.perfil, it.hogares) } }
        }
    }
}
