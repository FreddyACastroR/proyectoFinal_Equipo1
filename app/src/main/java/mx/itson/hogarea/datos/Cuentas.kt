package mx.itson.hogarea.datos

import mx.itson.hogarea.dominio.repositorio.mensaje
import java.time.LocalDate

suspend fun crearCuenta(
    nombre: String,
    genero: String,
    nacimiento: LocalDate?,
    correo: String,
    contrasena: String,
): String? {
    val error = Repositorio.contenedor.sesion.registrar(nombre, genero, nacimiento, correo, contrasena).mensaje
    if (error == null) {
        Repositorio.esperar { Sesion.conectado && Repositorio.perfil != null }
        Repositorio.refrescar()
    }
    return error
}

fun guardarPerfil(nombre: String, genero: String, nacimiento: LocalDate?) =
    Repositorio.lanzar { perfil.actualizar(nombre, genero, nacimiento) }
