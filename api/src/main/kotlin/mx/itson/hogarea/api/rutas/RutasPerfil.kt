package mx.itson.hogarea.api.rutas

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.put
import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.cuerpo
import mx.itson.hogarea.api.dto.PerfilPeticion
import mx.itson.hogarea.api.identidad
import mx.itson.hogarea.api.servicios.ServicioPuntos

fun Route.rutasPerfil(dependencias: Dependencias) {
    val servicio = ServicioPuntos(dependencias)

    put("/yo") {
        servicio.actualizarPerfil(call.identidad, call.cuerpo<PerfilPeticion>())
        call.respond(HttpStatusCode.OK)
    }
}
