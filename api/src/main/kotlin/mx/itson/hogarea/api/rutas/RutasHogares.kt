package mx.itson.hogarea.api.rutas

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.cuerpo
import mx.itson.hogarea.api.dto.HogarNuevoPeticion
import mx.itson.hogarea.api.dto.IdDto
import mx.itson.hogarea.api.identidad
import mx.itson.hogarea.api.servicios.ServicioHogares

fun Route.rutasHogares(dependencias: Dependencias) {
    val servicio = ServicioHogares(dependencias)

    post("/hogares") {
        val id = servicio.crear(call.identidad, call.cuerpo<HogarNuevoPeticion>())
        call.respond(HttpStatusCode.Created, IdDto(id))
    }
}
