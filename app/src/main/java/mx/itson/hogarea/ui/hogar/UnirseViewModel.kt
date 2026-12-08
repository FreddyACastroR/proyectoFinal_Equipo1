package mx.itson.hogarea.ui.hogar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import mx.itson.hogarea.dominio.modelo.Invitacion
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.dominio.repositorio.mensaje
import mx.itson.hogarea.ui.contenedor
import mx.itson.hogarea.ui.inicio.VistaTareas

private const val LARGO_CODIGO = 9

data class UnirseUiState(
    val codigo: String = "",
    val buscando: Boolean = false,
    val invitacion: Invitacion? = null,
    val error: String? = null,
    val uniendo: Boolean = false,
    val mensaje: String? = null,
) {
    val puedeUnirse: Boolean get() = invitacion != null && !uniendo
}

class UnirseViewModel(
    private val hogares: RepositorioHogares,
    private val perfil: RepositorioPerfil,
    private val vistaTareas: VistaTareas,
) : ViewModel() {
    private val _estado = MutableStateFlow(UnirseUiState())
    val estado: StateFlow<UnirseUiState> = _estado.asStateFlow()

    private var busqueda: Job? = null

    fun cambiarCodigo(texto: String) {
        val codigo = texto.trim().uppercase().take(LARGO_CODIGO)
        if (_estado.value.uniendo || codigo == _estado.value.codigo) return
        busqueda?.cancel()
        _estado.update { it.copy(codigo = codigo, buscando = codigo.length == LARGO_CODIGO, invitacion = null, error = null) }
        if (codigo.length < LARGO_CODIGO) return
        busqueda = viewModelScope.launch {
            val resultado = hogares.buscarInvitacion(codigo)
            _estado.update {
                when {
                    it.codigo != codigo -> it
                    resultado is Resultado.Exito -> it.copy(buscando = false, invitacion = resultado.valor)
                    else -> it.copy(buscando = false, error = resultado.mensaje)
                }
            }
        }
    }

    fun unirme(alTerminar: () -> Unit) {
        val invitacion = _estado.value.invitacion ?: return
        if (_estado.value.uniendo) return
        _estado.update { it.copy(uniendo = true) }
        viewModelScope.launch {
            when (val resultado = hogares.unirse(invitacion.codigo)) {
                is Resultado.Exito -> {
                    val hogarId = resultado.valor
                    val hogar = withTimeoutOrNull(ESPERA_DEL_HOGAR) {
                        hogares.hogares.first { lista -> lista.any { it.id == hogarId } }
                    }?.first { it.id == hogarId }
                    perfil.elegirHogar(hogarId)
                    if (!(hogar?.miembrosPuedenEditar ?: invitacion.miembrosPuedenEditar)) vistaTareas.verHogar(hogarId)
                    alTerminar()
                }
                else -> _estado.update { it.copy(uniendo = false, mensaje = resultado.mensaje) }
            }
        }
    }

    fun mensajeVisto() = _estado.update { it.copy(mensaje = null) }

    companion object {
        private const val ESPERA_DEL_HOGAR = 5_000L

        val Fabrica = viewModelFactory {
            initializer { contenedor().let { UnirseViewModel(it.hogares, it.perfil, it.vistaTareas) } }
        }
    }
}
