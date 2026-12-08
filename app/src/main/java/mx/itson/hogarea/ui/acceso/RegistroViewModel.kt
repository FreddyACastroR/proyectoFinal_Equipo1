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
import mx.itson.hogarea.dominio.reglas.EDAD_MAXIMA
import mx.itson.hogarea.dominio.reglas.contrasenaValida
import mx.itson.hogarea.dominio.reglas.correoValido
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.problemaDeNacimiento
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.CODIGO_CORREO_USADO
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.dominio.repositorio.mensaje
import mx.itson.hogarea.ui.contenedor
import java.time.LocalDate

data class RegistroUiState(
    val nombre: String = "",
    val genero: String = "Prefiero no decir",
    val nacimiento: LocalDate? = null,
    val correo: String = "",
    val contrasena: String = "",
    val confirmar: String = "",
    val terminos: Boolean = false,
    val errorCorreo: String? = null,
    val guardando: Boolean = false,
    val mensaje: String? = null,
    val hoy: LocalDate = fechaDeHoy(),
) {
    val errorNacimiento: String? get() = nacimiento?.let { problemaDeNacimiento(it, hoy) }
    val nacimientoMasAntiguo: LocalDate get() = hoy.minusYears(EDAD_MAXIMA)
    val correoBien: Boolean get() = correoValido(correo)
    val contrasenaBien: Boolean get() = contrasenaValida(contrasena)
    val coinciden: Boolean get() = contrasena == confirmar
    val puedeCrear: Boolean
        get() = !guardando && terminos && coinciden && nombre.isNotBlank() && correoBien && contrasenaBien && nacimiento != null &&
            errorNacimiento == null
}

class RegistroViewModel(
    private val sesion: RepositorioSesion,
    fechaActual: () -> LocalDate = { fechaDeHoy() },
) : ViewModel() {
    private val _estado = MutableStateFlow(RegistroUiState(hoy = fechaActual()))
    val estado: StateFlow<RegistroUiState> = _estado.asStateFlow()

    fun cambiarNombre(texto: String) = _estado.update { it.copy(nombre = texto) }

    fun cambiarGenero(genero: String) = _estado.update { it.copy(genero = genero) }

    fun cambiarNacimiento(fecha: LocalDate?) = _estado.update { it.copy(nacimiento = fecha) }

    fun cambiarCorreo(texto: String) = _estado.update { it.copy(correo = texto, errorCorreo = null) }

    fun cambiarContrasena(texto: String) = _estado.update { it.copy(contrasena = texto) }

    fun cambiarConfirmar(texto: String) = _estado.update { it.copy(confirmar = texto) }

    fun cambiarTerminos(aceptados: Boolean) = _estado.update { it.copy(terminos = aceptados) }

    fun mensajeVisto() = _estado.update { it.copy(mensaje = null) }

    fun crearCuenta(alTerminar: () -> Unit) {
        val actual = _estado.value
        if (!actual.puedeCrear) return
        _estado.update { it.copy(guardando = true, errorCorreo = null) }
        viewModelScope.launch {
            val resultado = sesion.registrar(actual.nombre, actual.genero, actual.nacimiento, actual.correo, actual.contrasena)
            when {
                resultado is Resultado.Exito -> alTerminar()
                resultado is Resultado.Error && resultado.codigo == CODIGO_CORREO_USADO ->
                    _estado.update { it.copy(errorCorreo = resultado.mensaje) }
                else -> _estado.update { it.copy(mensaje = resultado.mensaje) }
            }
            _estado.update { it.copy(guardando = false) }
        }
    }

    companion object {
        val Fabrica = viewModelFactory {
            initializer { RegistroViewModel(contenedor().sesion) }
        }
    }
}
