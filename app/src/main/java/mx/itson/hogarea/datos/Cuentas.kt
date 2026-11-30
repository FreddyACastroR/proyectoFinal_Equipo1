package mx.itson.hogarea.datos

import android.database.sqlite.SQLiteConstraintException
import mx.itson.hogarea.datos.local.PuntosEntidad
import mx.itson.hogarea.datos.local.UsuarioEntidad
import java.time.LocalDate


suspend fun crearCuenta(
    nombre: String,
    genero: String,
    nacimiento: LocalDate?,
    correo: String,
    contrasena: String,
): Boolean {
    val db = Repositorio.base
    val limpio = correo.trim().lowercase()
    if (db.usuarioDao().porCorreo(limpio) != null) return false
    val id = try {
        db.usuarioDao().insertar(
            UsuarioEntidad(
                nombre = nombre.trim(),
                correo = limpio,
                contrasena = cifrar(contrasena),
                genero = genero,
                nacimiento = nacimiento,
            ),
        ).toInt()
    } catch (e: SQLiteConstraintException) {
        return false
    }
    db.puntosDao().crear(PuntosEntidad(usuarioId = id))
    Repositorio.esperar { Repositorio.usuario(id) != null }
    Sesion.entrar(id)
    return true
}

suspend fun existeCuenta(correo: String): Boolean =
    Repositorio.base.usuarioDao().porCorreo(correo.trim().lowercase()) != null