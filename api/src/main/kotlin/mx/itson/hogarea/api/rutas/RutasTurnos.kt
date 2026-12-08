package mx.itson.hogarea.api.rutas

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.put
import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.cuerpo
import mx.itson.hogarea.api.dto.PausaPeticion
import mx.itson.hogarea.api.identidad
import mx.itson.hogarea.api.parametro
import mx.itson.hogarea.api.servicios.ServicioTurnos

fun Route.rutasTurnos(dependencias: Dependencias) {
    val servicio = ServicioTurnos(dependencias)

    put("/hogares/{hogar}/tareas/{tarea}/turnos/{fecha}/completada") {
        servicio.completar(call.identidad, call.parametro("hogar"), call.parametro("tarea"), call.parametro("fecha"))
        call.respond(HttpStatusCode.Created)
    }

    delete("/hogares/{hogar}/tareas/{tarea}/turnos/{fecha}/completada") {
        servicio.desmarcar(call.identidad, call.parametro("hogar"), call.parametro("tarea"), call.parametro("fecha"))
        call.respond(HttpStatusCode.NoContent)
    }

    put("/hogares/{hogar}/tareas/{tarea}/pausa") {
        servicio.pausar(call.identidad, call.parametro("hogar"), call.parametro("tarea"), call.cuerpo<PausaPeticion>())
        call.respond(HttpStatusCode.OK)
    }

    delete("/hogares/{hogar}/tareas/{tarea}/pausa") {
        servicio.reanudar(call.identidad, call.parametro("hogar"), call.parametro("tarea"))
        call.respond(HttpStatusCode.NoContent)
    }
}
