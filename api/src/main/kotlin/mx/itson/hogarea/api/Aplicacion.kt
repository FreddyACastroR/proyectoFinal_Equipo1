package mx.itson.hogarea.api

import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.createApplicationPlugin
import io.ktor.server.application.hooks.ResponseSent
import io.ktor.server.application.install
import io.ktor.server.auth.Authentication
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.bearer
import io.ktor.server.auth.principal
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import mx.itson.hogarea.api.dto.ErrorDto
import mx.itson.hogarea.api.dto.SaludDto
import mx.itson.hogarea.api.firestore.Operaciones
import mx.itson.hogarea.api.rutas.rutasHabitaciones
import mx.itson.hogarea.api.rutas.rutasHogares
import mx.itson.hogarea.api.rutas.rutasInvitaciones
import mx.itson.hogarea.api.rutas.rutasMiembros
import mx.itson.hogarea.api.rutas.rutasPerfil
import mx.itson.hogarea.api.rutas.rutasPredeterminadas
import mx.itson.hogarea.api.rutas.rutasRecompensas
import mx.itson.hogarea.api.rutas.rutasTareas
import mx.itson.hogarea.api.rutas.rutasTurnos
import mx.itson.hogarea.api.sembrado.Sembrado
import org.slf4j.LoggerFactory
import kotlin.system.exitProcess

private const val SESION = "sesion"
private val registro = LoggerFactory.getLogger("Hogarea")

val jsonApi = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

fun main(argumentos: Array<String>) {
    if (argumentos.firstOrNull() == "sembrar") {
        Sembrado.ejecutar()
        exitProcess(0)
    }
    val dependencias = Configuracion.dependencias()
    registro.info("Hogarea API en http://0.0.0.0:${Configuracion.puerto}")
    embeddedServer(Netty, port = Configuracion.puerto, host = "0.0.0.0") { modulo(dependencias) }.start(wait = true)
}

private val registroDePeticiones = createApplicationPlugin("RegistroDePeticiones") {
    on(ResponseSent) { call ->
        val ruta = call.request.path()
        if (ruta != "/salud") {
            val quien = call.principal<Identidad>()?.uid ?: "sin sesión"
            registro.info("{} {} -> {} ({})", call.request.httpMethod.value, ruta, call.response.status()?.value, quien)
        }
    }
}

fun Application.modulo(dependencias: Dependencias) {
    install(registroDePeticiones)
    install(ContentNegotiation) { json(jsonApi) }
    install(StatusPages) {
        exception<ErrorApi> { call, error -> call.respond(error.estado, ErrorDto(error.codigo, error.message)) }
        exception<BadRequestException> { call, _ ->
            call.respond(HttpStatusCode.BadRequest, ErrorDto("DATOS_INVALIDOS", "La petición no tiene el formato esperado."))
        }
        exception<Throwable> { call, error ->
            registro.error("Error sin atender", error)
            call.respond(HttpStatusCode.InternalServerError, ErrorDto("ERROR", "El servidor no pudo completar la operación."))
        }
        status(HttpStatusCode.Unauthorized) { call, estado ->
            call.respond(estado, ErrorDto("SIN_SESION", "Tu sesión venció. Vuelve a iniciar sesión."))
        }
        status(HttpStatusCode.NotFound) { call, estado ->
            call.respond(estado, ErrorDto("NO_ENCONTRADO", "Esa ruta no existe en la API."))
        }
    }
    install(Authentication) {
        bearer(SESION) {
            authenticate { credencial -> dependencias.verificador.verificar(credencial.token) }
        }
    }
    routing {
        get("/salud") { call.respond(SaludDto("ok")) }
        authenticate(SESION) {
            rutasPerfil(dependencias)
            rutasHogares(dependencias)
            rutasInvitaciones(dependencias)
            rutasMiembros(dependencias)
            rutasHabitaciones(dependencias)
            rutasPredeterminadas(dependencias)
            rutasTareas(dependencias)
            rutasTurnos(dependencias)
            rutasRecompensas(dependencias)
        }
    }
}

val ApplicationCall.identidad: Identidad get() = principal<Identidad>() ?: sinSesion()

fun ApplicationCall.parametro(nombre: String): String = parameters[nombre]?.takeIf { it.isNotBlank() } ?: invalido("Falta $nombre en la ruta.")

suspend inline fun <reified T : Any> ApplicationCall.cuerpo(): T = try {
    receive<T>()
} catch (e: BadRequestException) {
    invalido("La petición no tiene el formato esperado.")
}

suspend fun <T> Dependencias.transaccion(bloque: (Operaciones) -> T): T =
    withContext(Dispatchers.IO) { almacen.transaccion(bloque) }
