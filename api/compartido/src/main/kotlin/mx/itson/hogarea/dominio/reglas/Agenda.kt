package mx.itson.hogarea.dominio.reglas

import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.modelo.Turno
import java.time.LocalDate
import java.time.temporal.ChronoUnit

const val PUNTOS_POR_TAREA = 10
const val UNA_VEZ = "Una sola vez"
const val SOLO_UNA_PERSONA = "Solo una persona"
const val EN_EQUIPO = "En equipo"
const val DIVIDIR_AL_AZAR = "Dividir días · al azar"
const val DIVIDIR_MANUAL = "Dividir días · manual"

val recurrencias = listOf("Semanal", "Cada 15 días", "Mensual")

val Tarea.esRecurrente: Boolean get() = dias.isNotEmpty()

val Tarea.porTurnos: Boolean get() = esRecurrente && asignados.size > 1 && reparto.startsWith("Dividir")

private fun cadaCuantasSemanas(recurrencia: String): Int = when (recurrencia) {
    "Cada 15 días" -> 2
    "Mensual" -> 4
    else -> 1
}

private fun semanasEntre(inicio: LocalDate, fecha: LocalDate): Int =
    ChronoUnit.WEEKS.between(lunesDe(inicio), lunesDe(fecha)).toInt()

fun tocaEn(tarea: Tarea, fecha: LocalDate): Boolean {
    if (!tarea.esRecurrente) return tarea.fecha == fecha
    if (fecha.dayOfWeek.value - 1 !in tarea.dias) return false
    val inicio = tarea.fechaInicio ?: return true
    if (fecha < inicio) return false
    return semanasEntre(inicio, fecha) % cadaCuantasSemanas(tarea.recurrencia) == 0
}

fun pausadaEn(tarea: Tarea, fecha: LocalDate): Boolean {
    val hasta = tarea.pausadaHasta ?: return false
    val desde = tarea.pausadaDesde
    return fecha <= hasta && (desde == null || fecha >= desde)
}

fun ocurrencias(tarea: Tarea, desde: LocalDate, hasta: LocalDate): List<LocalDate> {
    if (!tarea.esRecurrente) return listOfNotNull(tarea.fecha?.takeIf { it in desde..hasta })
    val primera = maxOf(desde, tarea.fechaInicio ?: desde)
    return generateSequence(primera) { it.plusDays(1) }.takeWhile { it <= hasta }.filter { tocaEn(tarea, it) }.toList()
}

fun proximas(tarea: Tarea, desde: LocalDate, cuantas: Int): List<LocalDate> {
    if (!tarea.esRecurrente) return listOfNotNull(tarea.fecha?.takeIf { it >= desde })
    val primera = maxOf(desde, tarea.fechaInicio ?: desde)
    return generateSequence(primera) { it.plusDays(1) }.take(400).filter { tocaEn(tarea, it) }.take(cuantas).toList()
}

fun numeroDeTurno(tarea: Tarea, fecha: LocalDate): Int {
    val inicio = tarea.fechaInicio ?: return 0
    if (!tarea.esRecurrente || fecha <= inicio) return 0
    val cada = cadaCuantasSemanas(tarea.recurrencia)
    val semanas = semanasEntre(inicio, fecha)
    val diaInicio = inicio.dayOfWeek.value - 1
    val diaFecha = fecha.dayOfWeek.value - 1
    var turnos = (semanas + cada - 1) / cada * tarea.dias.size
    if (semanas > 0) turnos -= tarea.dias.count { it < diaInicio }
    if (semanas % cada == 0) turnos += tarea.dias.count { it < diaFecha && (semanas > 0 || it >= diaInicio) }
    return turnos
}

fun aQuienLeToca(tarea: Tarea, fecha: LocalDate): List<Persona> = when {
    tarea.asignados.isEmpty() -> emptyList()
    tarea.porTurnos -> listOf(tarea.asignados[numeroDeTurno(tarea, fecha) % tarea.asignados.size])
    else -> tarea.asignados
}

fun turnoDe(tarea: Tarea, fecha: LocalDate, hecha: Completada?): Turno = Turno(
    tarea = tarea,
    fecha = fecha,
    quienes = hecha?.quienes ?: aQuienLeToca(tarea, fecha),
    estado = when {
        hecha != null -> Estado.COMPLETADA
        pausadaEn(tarea, fecha) -> Estado.PAUSADA
        else -> Estado.PENDIENTE
    },
    hecha = hecha,
)

fun turnosEn(dia: LocalDate, tareas: List<Tarea>, hechas: Map<Pair<String, LocalDate>, Completada>): List<Turno> =
    tareas.filter { tocaEn(it, dia) }
        .map { turnoDe(it, dia, hechas[it.id to dia]) }
        .sortedBy {
            when (it.estado) {
                Estado.PENDIENTE -> 0
                Estado.COMPLETADA -> 1
                Estado.PAUSADA -> 2
            }
        }

fun esDe(turno: Turno, persona: Persona): Boolean = turno.quienes.any { it.id == persona.id }

fun turnosVisibles(turnos: List<Turno>, hogarId: String, todoElHogar: Boolean, yo: Persona): List<Turno> =
    turnos.filter { (hogarId.isEmpty() || it.tarea.hogarId == hogarId) && (todoElHogar || esDe(it, yo)) }

fun lugarDe(tarea: Tarea): String =
    listOf(tarea.habitacion, tarea.hogar).filter { it.isNotBlank() && it != "No aplica" }.joinToString(" · ")

fun textoTurno(turno: Turno, yo: Persona): String {
    val nombres = turno.quienes.map { it.corto }
    val mio = esDe(turno, yo)
    return when {
        nombres.isEmpty() -> "sin asignar"
        nombres.size == 1 && mio -> "tu turno"
        nombres.size == 1 -> "le toca a ${nombres.first()}"
        mio -> "en equipo"
        else -> "en equipo: ${enumerar(nombres)}"
    }
}

fun fechaParaAbrir(tarea: Tarea, hoy: LocalDate = fechaDeHoy()): LocalDate =
    proximas(tarea, hoy, 1).firstOrNull() ?: tarea.fecha ?: hoy
