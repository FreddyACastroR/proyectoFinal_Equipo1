package mx.itson.hogarea.api.rutas

import io.ktor.http.HttpStatusCode
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.patch
import io.ktor.server.routing.post
import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.cuerpo
import mx.itson.hogarea.api.dto.HogarCambiosPeticion
import mx.itson.hogarea.api.dto.MiembroCambiosPeticion
import mx.itson.hogarea.api.identidad
import mx.itson.hogarea.api.parametro
import mx.itson.hogarea.api.servicios.ServicioMiembros

fun Route.rutasMiembros(dependencias: Dependencias) {
    val servicio = ServicioMiembros(dependencias)

    patch("/hogares/{hogar}") {
        servicio.actualizarHogar(call.identidad, call.parametro("hogar"), call.cuerpo<HogarCambiosPeticion>())
        call.respond(HttpStatusCode.OK)
    }

    post("/hogares/{hogar}/codigo") {
        call.respond(HttpStatusCode.Created, servicio.generarCodigo(call.identidad, call.parametro("hogar")))
    }

    patch("/hogares/{hogar}/miembros/{usuario}") {
        servicio.cambiarMiembro(call.identidad, call.parametro("hogar"), call.parametro("usuario"), call.cuerpo<MiembroCambiosPeticion>())
        call.respond(HttpStatusCode.OK)
    }

    delete("/hogares/{hogar}/miembros/{usuario}") {
        servicio.sacar(call.identidad, call.parametro("hogar"), call.parametro("usuario"))
        call.respond(HttpStatusCode.NoContent)
    }
}
