package mx.itson.hogarea.dominio.repositorio

sealed interface Resultado<out T> {
    data class Exito<T>(val valor: T) : Resultado<T>

    data class Error(val mensaje: String, val codigo: String = "", val http: Int = 0) : Resultado<Nothing>

    data object SinConexion : Resultado<Nothing>
}

const val CODIGO_CREDENCIALES = "CREDENCIALES"
const val CODIGO_CORREO_USADO = "CORREO_USADO"
const val MENSAJE_SIN_CONEXION = "Necesitas conexión a internet para hacer esto."

val Resultado<*>.exito: Boolean get() = this is Resultado.Exito

val Resultado<*>.mensaje: String?
    get() = when (this) {
        is Resultado.Exito -> null
        is Resultado.Error -> mensaje
        Resultado.SinConexion -> MENSAJE_SIN_CONEXION
    }

inline fun <T, R> Resultado<T>.transformar(cambio: (T) -> R): Resultado<R> = when (this) {
    is Resultado.Exito -> Resultado.Exito(cambio(valor))
    is Resultado.Error -> this
    Resultado.SinConexion -> Resultado.SinConexion
}
