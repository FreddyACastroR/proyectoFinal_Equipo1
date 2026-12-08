package mx.itson.hogarea.api.rutas

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.post
import io.ktor.server.routing.put
import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.cuerpo
import mx.itson.hogarea.api.dto.HabitacionPeticion
import mx.itson.hogarea.api.dto.IdDto
import mx.itson.hogarea.api.identidad
import mx.itson.hogarea.api.parametro
import mx.itson.hogarea.api.servicios.ServicioMiembros

fun Route.rutasHabitaciones(dependencias: Dependencias) {
    val servicio = ServicioMiembros(dependencias)

    post("/hogares/{hogar}/habitaciones") {
        val id = servicio.crearHabitacion(call.identidad, call.parametro("hogar"), call.cuerpo<HabitacionPeticion>())
        call.respond(HttpStatusCode.Created, IdDto(id))
    }

    put("/hogares/{hogar}/habitaciones/{id}") {
        servicio.editarHabitacion(call.identidad, call.parametro("hogar"), call.parametro("id"), call.cuerpo<HabitacionPeticion>())
        call.respond(HttpStatusCode.OK)
    }

    delete("/hogares/{hogar}/habitaciones/{id}") {
        servicio.eliminarHabitacion(call.identidad, call.parametro("hogar"), call.parametro("id"))
        call.respond(HttpStatusCode.NoContent)
    }
}
