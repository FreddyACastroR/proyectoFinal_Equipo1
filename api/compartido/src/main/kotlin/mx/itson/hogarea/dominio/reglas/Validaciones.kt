package mx.itson.hogarea.dominio.reglas

import java.time.LocalDate

private val formatoCorreo = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
private val formatoCodigo = Regex("^[A-Z]{4}-[A-Z0-9]{4}$")

const val LARGO_CODIGO = 9
const val DIAS_DE_CODIGO = 7L
private const val SIMBOLOS_CODIGO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

const val EDAD_MINIMA = 13L
const val EDAD_MAXIMA = 120L
const val MENSAJE_EDAD_MINIMA = "Debes tener al menos $EDAD_MINIMA años para usar Hogarea."
const val MENSAJE_NACIMIENTO_FUTURO = "La fecha de nacimiento no puede ser futura."
const val MENSAJE_EDAD_MAXIMA = "Revisa tu fecha de nacimiento: no puede ser de hace más de $EDAD_MAXIMA años."

fun correoValido(texto: String): Boolean = formatoCorreo.matches(texto.trim())

fun contrasenaValida(texto: String): Boolean = texto.length >= 8 && texto.any { it.isDigit() }

fun codigoValido(texto: String): Boolean = formatoCodigo.matches(texto.trim().uppercase())

fun problemaDeNacimiento(nacimiento: LocalDate, hoy: LocalDate = fechaDeHoy()): String? = when {
    nacimiento > hoy -> MENSAJE_NACIMIENTO_FUTURO
    nacimiento > hoy.minusYears(EDAD_MINIMA) -> MENSAJE_EDAD_MINIMA
    nacimiento < hoy.minusYears(EDAD_MAXIMA) -> MENSAJE_EDAD_MAXIMA
    else -> null
}

fun nuevoCodigo(nombreHogar: String): String {
    val letras = nombreHogar.filter { it in 'A'..'Z' || it in 'a'..'z' }.uppercase().take(4).padEnd(4, 'X')
    return letras + "-" + (1..4).map { SIMBOLOS_CODIGO.random() }.joinToString("")
}
