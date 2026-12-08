package mx.itson.hogarea.ui.acceso

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.itson.hogarea.dominio.reglas.correoValido
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.mensaje
import mx.itson.hogarea.ui.contenedor

data class RecuperarUiState(
    val correo: String = "",
    val errorCorreo: Boolean = false,
    val error: String? = null,
    val enviando: Boolean = false,
    val enviado: Boolean = false,
)

class RecuperarViewModel(private val sesion: RepositorioSesion) : ViewModel() {
    private val _estado = MutableStateFlow(RecuperarUiState())
    val estado: StateFlow<RecuperarUiState> = _estado.asStateFlow()

    fun cambiarCorreo(texto: String) = _estado.update { it.copy(correo = texto, errorCorreo = false, error = null) }

    fun enviar() {
        val actual = _estado.value
        if (actual.enviando) return
        if (!correoValido(actual.correo)) {
            _estado.update { it.copy(errorCorreo = true) }
            return
        }
        _estado.update { it.copy(enviando = true, error = null) }
        viewModelScope.launch {
            val error = sesion.recuperar(actual.correo).mensaje
            _estado.update { it.copy(enviando = false, enviado = error == null, error = error) }
        }
    }

    companion object {
        val Fabrica = viewModelFactory {
            initializer { RecuperarViewModel(contenedor().sesion) }
        }
    }
}
