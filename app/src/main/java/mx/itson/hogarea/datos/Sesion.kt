package mx.itson.hogarea.datos

import android.util.Patterns
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import mx.itson.hogarea.datos.local.DatosIniciales
import mx.itson.hogarea.datos.local.SesionEntidad

const val CONTRASENA_MUESTRA = "hogarea123"

// Quién usa la app, en qué hogar está y qué tema eligió. Guarda solo los id: los datos salen del Repositorio.
// Todo se guarda en la tabla sesion, así que al volver a abrir la app sigues adentro.
object Sesion {
    // Ángel mientras nadie entra, para que las vistas previas tengan a alguien
    var usuarioId by mutableIntStateOf(DatosIniciales.ANGEL)
        private set
    private var hogarId by mutableIntStateOf(DatosIniciales.CASA_NAINARI)

    // true si alguien inició sesión y no ha salido
    var conectado by mutableStateOf(false)
        private set

    // null = seguir el modo del celular; el interruptor del Perfil lo fija
    var temaOscuro by mutableStateOf<Boolean?>(null)
        private set

    val usuario: Persona get() = Repositorio.usuario(usuarioId) ?: Persona.NADIE

    // El hogar elegido; si ya no es miembro de ese, el primero que tenga
    var hogarActivo: Hogar
        get() = Repositorio.hogares.firstOrNull { it.id == hogarId } ?: Repositorio.hogares.firstOrNull() ?: Hogar.VACIO
        set(value) = elegirHogar(value.id)

    fun iniciar(correo: String, contrasena: String): Boolean {
        val cuenta = Repositorio.cuenta(correo) ?: return false
        if (cuenta.contrasena != cifrar(contrasena)) return false
        entrar(cuenta.id)
        return true
    }

    // La huella ya confirmó que eres tú: solo falta saber con qué cuenta entrar
    fun entrarConHuella(correo: String): Boolean {
        val cuenta = Repositorio.cuenta(correo) ?: return false
        entrar(cuenta.id)
        return true
    }

    fun entrar(id: Int) {
        usuarioId = id
        hogarId = Repositorio.hogares.firstOrNull()?.id ?: 0
        conectado = true
        guardar()
    }

    fun elegirHogar(id: Int) {
        hogarId = id
        guardar()
    }

    fun salir() {
        usuarioId = 0
        hogarId = 0
        conectado = false
        guardar()
    }

    fun cambiarTema(oscuro: Boolean) {
        temaOscuro = oscuro
        guardar()
    }

    // Se llama una vez al abrir la app, antes de mostrar la primera pantalla
    suspend fun cargar() {
        val guardada = Repositorio.base.sesionDao().leer() ?: return
        guardada.usuarioId?.let {
            usuarioId = it
            conectado = true
        }
        guardada.hogarActivoId?.let { hogarId = it }
        temaOscuro = guardada.temaOscuro
    }

    private fun guardar() {
        val fila = SesionEntidad(
            usuarioId = usuarioId.takeIf { conectado },
            hogarActivoId = hogarId.takeIf { it != 0 },
            temaOscuro = temaOscuro,
        )
        Repositorio.escribir { sesionDao().guardar(fila) }
    }
}

fun correoValido(texto: String): Boolean = Patterns.EMAIL_ADDRESS.matcher(texto.trim()).matches()

fun contrasenaValida(texto: String): Boolean = texto.length >= 8 && texto.any { it.isDigit() }

fun esAdmin(hogar: Hogar): Boolean = hogar.id != 0 && hogar.creador.id == Sesion.usuarioId

fun puedeEditarTareas(hogar: Hogar): Boolean = esAdmin(hogar) || (hogar.id != 0 && hogar.miembrosPuedenEditar)