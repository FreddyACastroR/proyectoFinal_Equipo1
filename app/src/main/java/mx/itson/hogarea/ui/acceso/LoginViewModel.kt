package mx.itson.hogarea.ui.acceso

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.itson.hogarea.datos.huella.AlmacenHuella
import mx.itson.hogarea.datos.huella.BovedaHuella
import mx.itson.hogarea.dominio.reglas.correoValido
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.CODIGO_CREDENCIALES
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.dominio.repositorio.mensaje
import mx.itson.hogarea.ui.contenedor
import javax.crypto.Cipher

enum class DestinoAcceso { BIENVENIDA, MIS_TAREAS, CARGANDO }

fun destinoCon(hogaresEnServidor: Int?, hayEnCache: Boolean): DestinoAcceso = when {
    hogaresEnServidor == 0 -> DestinoAcceso.BIENVENIDA
    hogaresEnServidor != null || hayEnCache -> DestinoAcceso.MIS_TAREAS
    else -> DestinoAcceso.CARGANDO
}

data class LoginUiState(
    val correo: String = "",
    val contrasena: String = "",
    val errorCorreo: Boolean = false,
    val error: String? = null,
    val entrando: Boolean = false,
    val huellaDe: String? = null,
    val cifrador: Cipher? = null,
    val mensaje: String? = null,
)

class LoginViewModel(
    private val sesion: RepositorioSesion,
    private val hogares: RepositorioHogares,
    private val boveda: AlmacenHuella,
) : ViewModel() {
    private val _estado = MutableStateFlow(LoginUiState(huellaDe = nombreVinculado()))
    val estado: StateFlow<LoginUiState> = _estado.asStateFlow()

    fun cambiarCorreo(texto: String) = _estado.update { it.copy(correo = texto, errorCorreo = false, error = null) }

    fun cambiarContrasena(texto: String) = _estado.update { it.copy(contrasena = texto, error = null) }

    fun mensajeVisto() = _estado.update { it.copy(mensaje = null) }

    fun entrar(alEntrar: (DestinoAcceso) -> Unit) {
        val actual = _estado.value
        if (actual.entrando) return
        if (!correoValido(actual.correo)) {
            _estado.update { it.copy(errorCorreo = true) }
            return
        }
        _estado.update { it.copy(entrando = true, error = null) }
        viewModelScope.launch {
            val resultado = sesion.iniciar(actual.correo, actual.contrasena)
            if (resultado is Resultado.Exito) {
                alEntrar(destino())
            } else {
                _estado.update { it.copy(error = resultado.mensaje) }
            }
            _estado.update { it.copy(entrando = false) }
        }
    }

    fun entrarConHuella() {
        if (_estado.value.entrando || _estado.value.cifrador != null) return
        val vinculada = boveda.vinculada
        val escrito = _estado.value.correo.trim()
        if (vinculada != null && escrito.isNotEmpty() && !escrito.equals(vinculada.correo.trim(), ignoreCase = true)) {
            _estado.update { it.copy(error = huellaDeOtraCuenta(vinculada.nombre.ifBlank { vinculada.correo })) }
            return
        }
        val cifrador = try {
            boveda.cifradorParaLeer()
        } catch (e: Exception) {
            _estado.update { it.copy(mensaje = HUELLA_FALLO) }
            return
        }
        if (cifrador == null) {
            _estado.update { it.copy(huellaDe = nombreVinculado(), mensaje = HUELLA_NUEVA) }
        } else {
            _estado.update { it.copy(cifrador = cifrador) }
        }
    }

    fun huellaCancelada(motivo: String?) = _estado.update { it.copy(cifrador = null, mensaje = motivo) }

    fun huellaLeida(cifrador: Cipher, alEntrar: (DestinoAcceso) -> Unit) {
        val credenciales = try {
            boveda.leer(cifrador)
        } catch (e: Exception) {
            _estado.update { it.copy(cifrador = null, mensaje = HUELLA_FALLO) }
            return
        }
        _estado.update { it.copy(cifrador = null, entrando = true, error = null) }
        viewModelScope.launch {
            val resultado = sesion.iniciar(credenciales.correo, credenciales.contrasena)
            when {
                resultado is Resultado.Exito -> alEntrar(destino())
                resultado is Resultado.Error && resultado.codigo == CODIGO_CREDENCIALES -> {
                    boveda.borrar()
                    _estado.update { it.copy(huellaDe = nombreVinculado(), mensaje = HUELLA_VENCIDA) }
                }
                else -> _estado.update { it.copy(mensaje = resultado.mensaje) }
            }
            _estado.update { it.copy(entrando = false) }
        }
    }

    private suspend fun destino(): DestinoAcceso =
        destinoCon(sesion.hogaresEnServidor.first(), hogares.hogares.first().isNotEmpty())

    private fun nombreVinculado(): String? = boveda.vinculada?.let { it.nombre.ifBlank { it.correo } }

    companion object {
        const val HUELLA_NUEVA =
            "Registraste una huella nueva en este teléfono. Entra con tu contraseña y vuelve a encender la huella en Perfil."
        const val HUELLA_VENCIDA =
            "La contraseña de esa cuenta cambió. Entra con tu contraseña y vuelve a encender la huella en Perfil."
        const val HUELLA_FALLO = "No se pudo leer la huella. Entra con tu contraseña."

        fun huellaDeOtraCuenta(nombre: String): String =
            "La huella de este dispositivo está ligada a la cuenta de $nombre. Para entrar con otra cuenta usa su contraseña."

        val Fabrica = viewModelFactory {
            initializer {
                val boveda = BovedaHuella(checkNotNull(this[APPLICATION_KEY]))
                contenedor().let { LoginViewModel(it.sesion, it.hogares, boveda) }
            }
        }
    }
}
