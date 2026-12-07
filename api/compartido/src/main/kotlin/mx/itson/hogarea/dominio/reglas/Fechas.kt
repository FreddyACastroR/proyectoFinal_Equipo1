package mx.itson.hogarea.dominio.reglas

import java.time.Clock
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val mexico: Locale = Locale.forLanguageTag("es-MX")
private val formatoDia = DateTimeFormatter.ofPattern("EEEE d", mexico)
private val formatoFecha = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", mexico)
private val formatoCorto = DateTimeFormatter.ofPattern("EEE d MMM", mexico)
private val formatoMes = DateTimeFormatter.ofPattern("MMMM yyyy", mexico)
private val formatoHora = DateTimeFormatter.ofPattern("H:mm")

val ZONA_HOGAREA: ZoneId = ZoneId.of("America/Hermosillo")

fun fechaDeHoy(reloj: Clock = Clock.systemUTC()): LocalDate = LocalDate.now(reloj.withZone(ZONA_HOGAREA))

fun momentoActual(reloj: Clock = Clock.systemUTC()): LocalDateTime = LocalDateTime.now(reloj.withZone(ZONA_HOGAREA))

fun horaDeAhora(reloj: Clock = Clock.systemUTC()): String = LocalTime.now(reloj.withZone(ZONA_HOGAREA)).format(formatoHora)

fun textoHora(momento: LocalDateTime): String = momento.format(formatoHora)

val nombresDia = listOf("Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado", "Domingo")

val letrasDia = listOf("L", "M", "M", "J", "V", "S", "D")

fun lunesDe(fecha: LocalDate): LocalDate = fecha.minusDays((fecha.dayOfWeek.value - 1).toLong())

fun enumerar(nombres: List<String>): String =
    if (nombres.size <= 1) nombres.joinToString() else nombres.dropLast(1).joinToString(", ") + " y " + nombres.last()

fun textoDias(dias: Set<Int>): String =
    enumerar(dias.sorted().map { nombresDia[it].lowercase() }).replaceFirstChar { it.uppercase() }

fun fechaLarga(fecha: LocalDate): String = fecha.format(formatoFecha).replaceFirstChar { it.uppercase() }

fun fechaCorta(fecha: LocalDate): String = fecha.format(formatoCorto).replace(".", "")

fun nombreMes(mes: YearMonth): String = mes.format(formatoMes).replaceFirstChar { it.uppercase() }

fun etiquetaDia(fecha: LocalDate, corta: Boolean = false, hoy: LocalDate = fechaDeHoy()): String = when (fecha) {
    hoy -> if (corta) "Hoy" else "Hoy · ${fecha.format(formatoDia)}"
    hoy.minusDays(1) -> if (corta) "Ayer" else "Ayer · ${fecha.format(formatoDia)}"
    else -> fechaLarga(fecha)
}

fun tituloDia(fecha: LocalDate, hoy: LocalDate = fechaDeHoy()): String = when (fecha) {
    hoy -> "Hoy, ${fecha.format(formatoDia)}"
    hoy.plusDays(1) -> "Mañana, ${fecha.format(formatoDia)}"
    hoy.minusDays(1) -> "Ayer, ${fecha.format(formatoDia)}"
    else -> fechaLarga(fecha)
}
