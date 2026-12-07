package mx.itson.hogarea.dominio.reglas

import mx.itson.hogarea.dominio.modelo.Tarea
import java.time.LocalDate

const val DIAS_PARA_UNA_VEZ = 7L

sealed interface Ventana {
    data object Abierta : Ventana
    data object NoToca : Ventana
    data class TodaviaNo(val desde: LocalDate) : Ventana
    data class Cerrada(val siguiente: LocalDate) : Ventana
    data class Vencida(val hasta: LocalDate) : Ventana
    data class Pausada(val hasta: LocalDate) : Ventana
}

fun ventana(tarea: Tarea, fecha: LocalDate, hoy: LocalDate = fechaDeHoy()): Ventana {
    if (!tocaEn(tarea, fecha)) return Ventana.NoToca
    val pausadaHasta = tarea.pausadaHasta
    if (pausadaHasta != null && pausadaEn(tarea, fecha)) return Ventana.Pausada(pausadaHasta)
    if (hoy < fecha) return Ventana.TodaviaNo(fecha)
    if (!tarea.esRecurrente) {
        val limite = fecha.plusDays(DIAS_PARA_UNA_VEZ)
        return if (hoy > limite) Ventana.Vencida(limite) else Ventana.Abierta
    }
    val siguiente = proximas(tarea, fecha.plusDays(1), 1).firstOrNull()
    return if (siguiente != null && hoy >= siguiente) Ventana.Cerrada(siguiente) else Ventana.Abierta
}

fun limiteDe(tarea: Tarea, fecha: LocalDate): LocalDate? =
    if (tarea.esRecurrente) {
        proximas(tarea, fecha.plusDays(1), 1).firstOrNull()?.minusDays(1)
    } else {
        fecha.plusDays(DIAS_PARA_UNA_VEZ)
    }

fun atrasadaHasta(tarea: Tarea, fecha: LocalDate, hoy: LocalDate = fechaDeHoy()): LocalDate? =
    if (fecha < hoy && ventana(tarea, fecha, hoy) == Ventana.Abierta) limiteDe(tarea, fecha) else null

fun textoAtrasada(hasta: LocalDate): String = "Atrasada · puedes marcarla hasta el ${fechaLarga(hasta).lowercase()}"

fun motivoDe(ventana: Ventana): String = when (ventana) {
    Ventana.Abierta -> ""
    Ventana.NoToca -> "Esta tarea no toca ese día."
    is Ventana.TodaviaNo -> "Se podrá completar a partir del ${fechaLarga(ventana.desde).lowercase()}."
    is Ventana.Cerrada -> "Ya pasó su turno: volvió a tocar el ${fechaLarga(ventana.siguiente).lowercase()}."
    is Ventana.Vencida -> "Venció el ${fechaLarga(ventana.hasta).lowercase()}: se podía completar hasta 7 días después de su fecha."
    is Ventana.Pausada -> "Está pausada hasta el ${fechaLarga(ventana.hasta).lowercase()}."
}
