package mx.itson.hogarea.api.rutas

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.cuerpo
import mx.itson.hogarea.api.dto.IdDto
import mx.itson.hogarea.api.dto.TareaPeticion
import mx.itson.hogarea.api.identidad
import mx.itson.hogarea.api.parametro
import mx.itson.hogarea.api.servicios.ServicioTareas

fun Route.rutasTareas(dependencias: Dependencias) {
    val servicio = ServicioTareas(dependencias)

    post("/hogares/{hogar}/tareas") {
        val id = servicio.crear(call.identidad, call.parametro("hogar"), call.cuerpo<TareaPeticion>())
        call.respond(HttpStatusCode.Created, IdDto(id))
    }

    put("/hogares/{hogar}/tareas/{tarea}") {
        servicio.editar(call.identidad, call.parametro("hogar"), call.parametro("tarea"), call.cuerpo<TareaPeticion>())
        call.respond(HttpStatusCode.OK, IdDto(call.parametro("tarea")))
    }

    delete("/hogares/{hogar}/tareas/{tarea}") {
        servicio.eliminar(call.identidad, call.parametro("hogar"), call.parametro("tarea"))
        call.respond(HttpStatusCode.NoContent)
    }
}
