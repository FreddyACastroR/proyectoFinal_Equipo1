package mx.itson.hogarea.datos

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoVence = DateTimeFormatter.ofPattern("d 'de' MMMM", Locale.forLanguageTag("es-MX"))
private val formatoUnion = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-MX"))

fun textoVence(hogar: Hogar, hoy: LocalDate = LocalDate.now()): String {
    val vence = hogar.codigoVence
    return when {
        vence.isBefore(hoy) -> "Venció el ${vence.format(formatoVence)}"
        vence == hoy -> "Vence hoy"
        vence == hoy.plusDays(1) -> "Vence mañana"
        else -> "Vence el ${vence.format(formatoVence)}"
    }
}

fun fechaUnion(hogar: Hogar, persona: Persona): String = hogar.unidos[persona.id]?.format(formatoUnion) ?: "Sin fecha"

suspend fun generarOtroCodigo(hogar: Hogar) {
    val codigo = Repositorio.codigoUnico(hogar.nombre)
    Repositorio.base.hogarDao().cambiarCodigo(hogar.id, codigo, LocalDate.now().plusDays(7))
}