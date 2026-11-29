package mx.itson.hogarea.datos

import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import mx.itson.hogarea.datos.local.DatosIniciales

const val CONTRASENA_MUESTRA = "hogarea123"

object Sesion {
    // Ángel mientras nadie entra, para que las vistas previas tengan a alguien
    var usuarioId by mutableIntStateOf(DatosIniciales.ANGEL)
        private set
    private var hogarId by mutableIntStateOf(DatosIniciales.CASA_NAINARI)

    val usuario: Persona get() = Repositorio.usuario(usuarioId) ?: Persona.NADIE

    var hogarActivo: Hogar
        get() = Repositorio.hogares.firstOrNull { it.id == hogarId } ?: Repositorio.hogares.firstOrNull() ?: Hogar.VACIO
        set(value) = elegirHogar(value.id)

    fun iniciar(correo: String, contrasena: String): Boolean {
        val cuenta = Repositorio.cuenta(correo) ?: return false
        if (cuenta.contrasena != cifrar(contrasena)) return false
        entrar(cuenta.id)
        return true
    }

    fun entrar(id: Int) {
        usuarioId = id
        hogarId = Repositorio.hogares.firstOrNull()?.id ?: 0
    }

    fun elegirHogar(id: Int) {
        hogarId = id
    }

    fun salir() {
        usuarioId = 0
        hogarId = 0
    }

    suspend fun cargar() {}
}

fun correoValido(texto: String): Boolean = Patterns.EMAIL_ADDRESS.matcher(texto.trim()).matches()

fun contrasenaValida(texto: String): Boolean = texto.length >= 8 && texto.any { it.isDigit() }

fun esAdmin(hogar: Hogar): Boolean = hogar.id != 0 && hogar.creador.id == Sesion.usuarioId

fun puedeEditarTareas(hogar: Hogar): Boolean = esAdmin(hogar) || (hogar.id != 0 && hogar.miembrosPuedenEditar)