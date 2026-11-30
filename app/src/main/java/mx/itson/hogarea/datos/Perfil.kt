package mx.itson.hogarea.datos

import java.time.LocalDate

// Guarda en la tabla usuarios los cambios del perfil de quien inició sesión.
// El correo no se cambia: es con lo que se entra.
fun guardarPerfil(nombre: String, genero: String, nacimiento: LocalDate?) {
    val id = Sesion.usuarioId
    Repositorio.escribir { usuarioDao().actualizarPerfil(id, nombre.trim(), genero, nacimiento) }
}