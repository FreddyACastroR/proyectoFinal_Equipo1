package mx.itson.hogarea.api

import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HogaresTest {
    private val casa =
        """{"nombre":"Casa Nainari","icono":1,"color":2,"miembrosPuedenEditar":true,"habitaciones":["Cocina","Sala","Cocina"," "]}"""

    @Test
    fun saludRespondeSinSesion() = prueba {
        val respuesta = client.get("/salud")
        assertEquals(HttpStatusCode.OK, respuesta.status)
        assertEquals("""{"estado":"ok"}""", respuesta.bodyAsText())
    }

    @Test
    fun sinTokenOConTokenInvalidoResponde401() = prueba {
        val sinToken = client.post("/hogares") { json(casa) }
        assertEquals(HttpStatusCode.Unauthorized, sinToken.status)
        assertTrue(sinToken.bodyAsText().contains("SIN_SESION"))
        val invalido = client.post("/hogares") {
            json(casa)
            como("")
        }
        assertEquals(HttpStatusCode.Unauthorized, invalido.status)
    }

    @Test
    fun unaRutaQueNoExisteResponde404() = prueba {
        val respuesta = client.get("/no-existe") { como("angel") }
        assertEquals(HttpStatusCode.NotFound, respuesta.status)
        assertTrue(respuesta.bodyAsText().contains("NO_ENCONTRADO"))
    }

    @Test
    fun crearHogarDejaAlCreadorComoAdminSinParentesco() = prueba { almacen ->
        almacen.poner("usuarios/angel", mapOf("nombre" to "Ángel", "correo" to "angel@correo.com"))
        val respuesta = client.post("/hogares") {
            como("angel")
            json(casa)
        }
        assertEquals(HttpStatusCode.Created, respuesta.status)
        val id = respuesta.bodyAsText().substringAfter("\"id\":\"").substringBefore("\"")
        val hogar = almacen.documentos.getValue("hogares/$id")
        assertEquals("Casa Nainari", hogar["nombre"])
        assertEquals(listOf("angel"), hogar["miembrosIds"])
        assertEquals("2026-12-14", hogar["codigoVence"])
        val miembro = almacen.documentos.getValue("hogares/$id/miembros/angel")
        assertEquals("ADMIN", miembro["permiso"])
        assertEquals("", miembro["parentesco"])
        assertEquals("Ángel", miembro["nombre"])
        assertEquals("2026-12-07", miembro["unidoEl"])
        assertEquals(listOf("Cocina", "Sala"), almacen.coleccion("hogares/$id/habitaciones").map { it.second["nombre"] })
        val codigo = hogar["codigo"].toString()
        assertTrue(codigo.startsWith("CASA-"))
        assertEquals(id, almacen.documentos.getValue("codigos/$codigo")["hogarId"])
    }

    @Test
    fun crearHogarValidaElNombre() = prueba {
        val vacio = client.post("/hogares") {
            como("angel")
            json("""{"nombre":"  "}""")
        }
        assertEquals(HttpStatusCode.BadRequest, vacio.status)
        val roto = client.post("/hogares") {
            como("angel")
            json("""{"nombre":""")
        }
        assertEquals(HttpStatusCode.BadRequest, roto.status)
    }

    @Test
    fun noSePuedeRepetirElNombreEntreMisHogares() = prueba {
        val primero = client.post("/hogares") {
            como("angel")
            json(casa)
        }
        assertEquals(HttpStatusCode.Created, primero.status)
        val repetido = client.post("/hogares") {
            como("angel")
            json("""{"nombre":"casa nainari"}""")
        }
        assertEquals(HttpStatusCode.Conflict, repetido.status)
        assertTrue(repetido.bodyAsText().contains("HOGAR_REPETIDO"))
        val deOtro = client.post("/hogares") {
            como("ruben")
            json(casa)
        }
        assertEquals(HttpStatusCode.Created, deOtro.status)
    }
}
