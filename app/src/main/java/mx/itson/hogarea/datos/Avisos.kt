package mx.itson.hogarea.datos

import mx.itson.hogarea.datos.local.NotificacionEntidad
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val formatoHora = DateTimeFormatter.ofPattern("H:mm")

internal fun horaActual(): String = LocalTime.now().format(formatoHora)

internal fun avisos(
    hogar: Hogar,
    titulo: String,
    detalle: String,
    para: List<Persona> = hogar.miembros,
): List<NotificacionEntidad> {
    if (!hogar.recordatorios) return emptyList()
    val hora = horaActual()
    return para.filter { it.id != Sesion.usuarioId && it.recordatorios }
        .map { NotificacionEntidad(usuarioId = it.id, titulo = titulo, detalle = detalle, hora = hora) }
}

fun avisarAsignados(tarea: String, hogar: Hogar, nuevos: List<Persona>) {
    val lista = avisos(hogar, "Te asignaron: $tarea", "${hogar.nombre} · por ${Sesion.usuario.corto}", nuevos)
    if (lista.isNotEmpty()) Repositorio.escribir { historialDao().avisar(lista) }
}
