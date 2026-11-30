package mx.itson.hogarea.datos

import mx.itson.hogarea.datos.local.NotificacionEntidad
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val formatoHora = DateTimeFormatter.ofPattern("H:mm")


fun avisarAsignados(tarea: String, hogar: Hogar, nuevos: List<Persona>) {
    val yo = Sesion.usuario
    val hora = LocalTime.now().format(formatoHora)
    val avisos = nuevos.filter { it.id != yo.id }.map { persona ->
        NotificacionEntidad(
            usuarioId = persona.id,
            titulo = "Te asignaron: $tarea",
            detalle = "${hogar.nombre} · por ${yo.nombre.substringBefore(" ")}",
            hora = hora,
        )
    }
    if (avisos.isNotEmpty()) Repositorio.escribir { historialDao().avisar(avisos) }
}