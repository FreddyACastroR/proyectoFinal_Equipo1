package mx.itson.hogarea.api

import io.ktor.http.HttpStatusCode

class ErrorApi(val estado: HttpStatusCode, val codigo: String, override val message: String) : RuntimeException(message)

fun invalido(mensaje: String, codigo: String = "DATOS_INVALIDOS"): Nothing = throw ErrorApi(HttpStatusCode.BadRequest, codigo, mensaje)

fun sinSesion(): Nothing = throw ErrorApi(HttpStatusCode.Unauthorized, "SIN_SESION", "Tu sesión venció. Vuelve a iniciar sesión.")

fun prohibido(mensaje: String = "No tienes permiso para hacer esto.", codigo: String = "SIN_PERMISO"): Nothing =
    throw ErrorApi(HttpStatusCode.Forbidden, codigo, mensaje)

fun noEncontrado(mensaje: String, codigo: String = "NO_ENCONTRADO"): Nothing = throw ErrorApi(HttpStatusCode.NotFound, codigo, mensaje)

fun conflicto(mensaje: String, codigo: String): Nothing = throw ErrorApi(HttpStatusCode.Conflict, codigo, mensaje)

fun vencido(mensaje: String, codigo: String): Nothing = throw ErrorApi(HttpStatusCode.Gone, codigo, mensaje)
