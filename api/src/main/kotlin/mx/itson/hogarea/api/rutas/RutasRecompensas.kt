package mx.itson.hogarea.api.rutas

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.cuerpo
import mx.itson.hogarea.api.dto.IdDto
import mx.itson.hogarea.api.dto.RecompensaPeticion
import mx.itson.hogarea.api.identidad
import mx.itson.hogarea.api.parametro
import mx.itson.hogarea.api.servicios.ServicioPuntos

fun Route.rutasRecompensas(dependencias: Dependencias) {
    val servicio = ServicioPuntos(dependencias)

    post("/hogares/{hogar}/recompensas") {
        val id = servicio.agregarRecompensa(call.identidad, call.parametro("hogar"), call.cuerpo<RecompensaPeticion>())
        call.respond(HttpStatusCode.Created, IdDto(id))
    }

    post("/hogares/{hogar}/recompensas/{recompensa}/canjes") {
        val id = servicio.canjear(call.identidad, call.parametro("hogar"), call.parametro("recompensa"))
        call.respond(HttpStatusCode.Created, IdDto(id))
    }
}
