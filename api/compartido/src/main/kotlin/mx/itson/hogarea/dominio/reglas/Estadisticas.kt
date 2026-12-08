package mx.itson.hogarea.dominio.reglas

import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Reconocimiento
import mx.itson.hogarea.dominio.modelo.Tarea
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

data class Periodo(val etiqueta: String, val desde: LocalDate, val hasta: LocalDate)

data class Faltante(val tarea: Tarea, val fecha: LocalDate, val quienes: List<Persona>)

fun periodoDelMes(mes: YearMonth): Periodo = Periodo(nombreMes(mes), mes.atDay(1), mes.atEndOfMonth())

fun periodos(granularidad: Int, historial: List<Completada>, hoy: LocalDate = fechaDeHoy()): List<Periodo> = when (granularidad) {
    0 -> (0L..6L).map { hoy.minusDays(it) }.map {
        Periodo(if (it >= hoy.minusDays(1)) etiquetaDia(it, corta = true, hoy = hoy) else fechaCorta(it), it, it)
    }
    2 -> (historial.map { it.dia.year } + hoy.year).distinct().sortedDescending().map {
        Periodo("$it", LocalDate.of(it, 1, 1), LocalDate.of(it, 12, 31))
    }
    else -> (historial.map { YearMonth.from(it.dia) } + YearMonth.from(hoy)).distinct().sortedDescending().map { periodoDelMes(it) }
}

fun completadasEn(historial: List<Completada>, periodo: Periodo, hogares: Set<String>): List<Completada> =
    historial.filter { it.hogarId in hogares && it.dia >= periodo.desde && it.dia <= periodo.hasta }

fun faltantesEn(
    tareas: List<Tarea>,
    historial: List<Completada>,
    periodo: Periodo,
    hogares: Set<String>,
    hoy: LocalDate = fechaDeHoy(),
): List<Faltante> {
    val hechas = historial.mapNotNull { c -> c.tareaId?.let { it to c.dia } }.toSet()
    val hasta = minOf(periodo.hasta, hoy.minusDays(1))
    return tareas.filter { it.hogarId in hogares }
        .flatMap { tarea ->
            ocurrencias(tarea, periodo.desde, hasta)
                .filter { !pausadaEn(tarea, it) && (tarea.id to it) !in hechas }
                .map { Faltante(tarea, it, aQuienLeToca(tarea, it)) }
        }
        .sortedByDescending { it.fecha }
}

fun cumplimiento(completadas: Int, faltantes: Int): Int {
    val total = completadas + faltantes
    return if (total == 0) 0 else (completadas * 100f / total).roundToInt()
}

fun porMiembro(completadas: List<Completada>, miembros: List<Persona>): List<Pair<Persona, Int>> =
    miembros.map { m -> m to completadas.count { c -> c.quienes.any { it.id == m.id } } }.sortedByDescending { it.second }

fun cuentanTareasEnEquipo(porMiembro: List<Pair<Persona, Int>>, completadas: Int): Boolean =
    porMiembro.sumOf { it.second } > completadas

fun porSemana(completadas: List<Completada>, periodo: Periodo): List<Pair<String, Int>> =
    generateSequence(periodo.desde) { it.plusDays(7) }.takeWhile { it <= periodo.hasta }.map { inicio ->
        val fin = minOf(inicio.plusDays(6), periodo.hasta)
        "${inicio.dayOfMonth}–${fin.dayOfMonth}" to completadas.count { it.dia >= inicio && it.dia <= fin }
    }.toList()

private fun delMes(historial: List<Completada>, persona: Persona, mes: YearMonth, hogarId: String?): List<Completada> =
    historial.filter { c ->
        YearMonth.from(c.dia) == mes && (hogarId == null || c.hogarId == hogarId) && c.quienes.any { it.id == persona.id }
    }

fun completadasDe(historial: List<Completada>, persona: Persona, mes: YearMonth, hogarId: String? = null): Int =
    delMes(historial, persona, mes, hogarId).size

fun puntosDe(historial: List<Completada>, persona: Persona, mes: YearMonth, hogarId: String? = null): Int =
    delMes(historial, persona, mes, hogarId).sumOf { it.puntos }

fun podioDelMes(historial: List<Completada>, hogar: Hogar, mes: YearMonth): List<Pair<Persona, Int>> =
    hogar.personas.map { it to puntosDe(historial, it, mes, hogar.id) }.sortedByDescending { it.second }

fun rachaMasLarga(dias: Collection<LocalDate>): Int {
    var mejor = 0
    var actual = 0
    var anterior: LocalDate? = null
    dias.distinct().sorted().forEach { dia ->
        actual = if (anterior?.plusDays(1) == dia) actual + 1 else 1
        mejor = maxOf(mejor, actual)
        anterior = dia
    }
    return mejor
}

fun reconocimientosDelMes(historial: List<Completada>, hogar: Hogar, mes: YearMonth): List<Reconocimiento> {
    val porPersona = hogar.personas.associateWith { delMes(historial, it, mes, hogar.id) }.filterValues { it.isNotEmpty() }
    val masActiva = porPersona.maxByOrNull { it.value.size }?.let { (persona, suyas) ->
        Reconocimiento("Más tareas completadas", persona, if (suyas.size == 1) "1 tarea" else "${suyas.size} tareas")
    }
    val masPuntual = porPersona.mapValues { (_, suyas) -> suyas.filter { it.ocurrencia != null } }
        .filterValues { it.isNotEmpty() }
        .maxWithOrNull(
            compareBy<Map.Entry<Persona, List<Completada>>> { (_, suyas) -> suyas.count { it.fecha <= it.dia } * 1000 / suyas.size }
                .thenBy { it.value.size },
        )
        ?.let { (persona, suyas) ->
            val aTiempo = suyas.count { it.fecha <= it.dia }
            Reconocimiento("Más puntual", persona, "$aTiempo de ${suyas.size} tareas a tiempo")
        }
    val mejorRacha = porPersona.mapValues { (_, suyas) -> rachaMasLarga(suyas.map { it.fecha }) }
        .filterValues { it >= 2 }
        .maxByOrNull { it.value }
        ?.let { (persona, dias) -> Reconocimiento("Racha más larga", persona, "$dias días seguidos") }
    return listOfNotNull(masActiva, masPuntual, mejorRacha)
}
