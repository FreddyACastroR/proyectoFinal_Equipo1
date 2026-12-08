package mx.itson.hogarea.api.rutas

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.dto.IdDto
import mx.itson.hogarea.api.identidad
import mx.itson.hogarea.api.parametro
import mx.itson.hogarea.api.servicios.ServicioInvitaciones

fun Route.rutasInvitaciones(dependencias: Dependencias) {
    val servicio = ServicioInvitaciones(dependencias)

    get("/invitaciones/{codigo}") {
        call.respond(servicio.buscar(call.identidad, call.parametro("codigo")))
    }

    post("/invitaciones/{codigo}/miembros") {
        val hogarId = servicio.unirse(call.identidad, call.parametro("codigo"))
        call.respond(HttpStatusCode.Created, IdDto(hogarId))
    }
}
