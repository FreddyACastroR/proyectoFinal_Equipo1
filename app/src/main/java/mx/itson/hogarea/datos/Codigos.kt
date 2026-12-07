package mx.itson.hogarea.datos

import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.repositorio.mensaje
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoVence = DateTimeFormatter.ofPattern("d 'de' MMMM", Locale.forLanguageTag("es-MX"))
private val formatoUnion = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("es-MX"))

fun textoVence(hogar: Hogar, hoy: LocalDate = fechaDeHoy()): String {
    val vence = hogar.codigoVence ?: return "Sin fecha de vencimiento"
    return when {
        vence.isBefore(hoy) -> "Venció el ${vence.format(formatoVence)}"
        vence == hoy -> "Vence hoy"
        vence == hoy.plusDays(1) -> "Vence mañana"
        else -> "Vence el ${vence.format(formatoVence)}"
    }
}

fun fechaUnion(hogar: Hogar, persona: Persona): String = hogar.miembro(persona.id)?.unidoEl?.format(formatoUnion) ?: "Sin fecha"

suspend fun generarOtroCodigo(hogar: Hogar) {
    Repositorio.contenedor.hogares.generarCodigo(hogar.id).mensaje?.let { Repositorio.mensaje = it }
}
