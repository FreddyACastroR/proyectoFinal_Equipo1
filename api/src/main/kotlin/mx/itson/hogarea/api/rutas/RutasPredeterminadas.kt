package mx.itson.hogarea.api.rutas

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.post
import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.cuerpo
import mx.itson.hogarea.api.dto.IdDto
import mx.itson.hogarea.api.dto.PredeterminadaPeticion
import mx.itson.hogarea.api.identidad
import mx.itson.hogarea.api.parametro
import mx.itson.hogarea.api.servicios.ServicioTareas

fun Route.rutasPredeterminadas(dependencias: Dependencias) {
    val servicio = ServicioTareas(dependencias)

    post("/hogares/{hogar}/predeterminadas") {
        val id = servicio.agregarPredeterminada(call.identidad, call.parametro("hogar"), call.cuerpo<PredeterminadaPeticion>())
        call.respond(HttpStatusCode.Created, IdDto(id))
    }

    delete("/hogares/{hogar}/predeterminadas/{id}") {
        servicio.eliminarPredeterminada(call.identidad, call.parametro("hogar"), call.parametro("id"))
        call.respond(HttpStatusCode.NoContent)
    }
}
