package mx.itson.hogarea.datos

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.repositorio.mensaje
import mx.itson.hogarea.dominio.reglas.esAdmin as esAdminDe
import mx.itson.hogarea.dominio.reglas.puedeEditarTareas as puedeEditarTareasDe

object Sesion {
    val usuarioId: String get() = Repositorio.sesionId.orEmpty()

    val conectado: Boolean get() = Repositorio.sesionId != null

    val temaOscuro: Boolean? get() = Repositorio.tema

    val usuario: Persona
        get() = Repositorio.perfil
            ?: if (conectado) Persona(usuarioId, "", Repositorio.contenedor.sesion.correo) else Persona.NADIE

    var hogarActivo: Hogar
        get() = Repositorio.hogares.firstOrNull { it.id == Repositorio.hogarActivoId } ?: Repositorio.hogares.firstOrNull() ?: Hogar.VACIO
        set(value) = elegirHogar(value.id)

    suspend fun iniciar(correo: String, contrasena: String): String? {
        val error = Repositorio.contenedor.sesion.iniciar(correo, contrasena).mensaje
        if (error == null) {
            Repositorio.esperar { conectado }
            Repositorio.refrescar()
        }
        return error
    }

    suspend fun recuperar(correo: String): String? = Repositorio.contenedor.sesion.recuperar(correo).mensaje

    fun elegirHogar(id: String) {
        if (id.isEmpty()) return
        Repositorio.hogarActivoId = id
        Repositorio.contenedor.perfil.elegirHogar(id)
    }

    fun salir(alTerminar: () -> Unit) {
        CoroutineScope(Dispatchers.Main.immediate).launch {
            Repositorio.contenedor.sesion.cerrar()
            Repositorio.esperar { !conectado }
            alTerminar()
        }
    }

    fun cambiarTema(oscuro: Boolean) {
        Repositorio.tema = oscuro
        Repositorio.contenedor.perfil.cambiarTema(oscuro)
    }
}

fun esAdmin(hogar: Hogar): Boolean = esAdminDe(hogar, Sesion.usuarioId)

fun puedeEditarTareas(hogar: Hogar): Boolean = puedeEditarTareasDe(hogar, Sesion.usuarioId)
