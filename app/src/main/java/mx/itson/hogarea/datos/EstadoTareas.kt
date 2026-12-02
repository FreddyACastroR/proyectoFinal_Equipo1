package mx.itson.hogarea.datos

import androidx.room.withTransaction
import mx.itson.hogarea.datos.local.CompletadaEntidad
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

const val PUNTOS_POR_TAREA = 10

private val formatoHora = DateTimeFormatter.ofPattern("H:mm")

// Completar: cambia el estado, suma los puntos a cada asignado y la apunta en el historial.
// Las tres cosas van en una transacción: o se guardan todas o ninguna.
fun completarTarea(tarea: Tarea) {
    if (tarea.estado == Estado.COMPLETADA) return
    val lugar = listOf(tarea.habitacion, tarea.hogar).filter { it.isNotBlank() && it != "Toda la casa" && it != "No aplica" }
    val detalle = (lugar + LocalTime.now().format(formatoHora)).joinToString(" · ")
    Repositorio.escribir {
        withTransaction {
            tareaDao().cambiarEstado(tarea.id, Estado.COMPLETADA)
            tarea.asignados.forEach { puntosDao().sumar(it.id, PUNTOS_POR_TAREA) }
            historialDao().agregar(
                CompletadaEntidad(
                    hogarId = tarea.hogarId,
                    tarea = tarea.nombre,
                    detalle = detalle,
                    quienes = tarea.asignados.map { it.id },
                    puntos = PUNTOS_POR_TAREA,
                ),
            )
        }
    }
}

// Las tareas pausadas cuya fecha ya pasó vuelven solas a pendientes
fun reanudarPausadas() = Repositorio.escribir { tareaDao().reanudarVencidas(LocalDate.now()) }
