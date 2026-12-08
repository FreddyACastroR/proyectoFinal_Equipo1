package mx.itson.hogarea.api

import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InvitacionesTest {
    @Test
    fun elCodigoMuestraElHogarAntesDeUnirse() = prueba(casa()) {
        val respuesta = client.get("/invitaciones/casa-7q29") { como("fantasma") }
        assertEquals(HttpStatusCode.OK, respuesta.status)
        val cuerpo = respuesta.bodyAsText()
        assertTrue(cuerpo.contains("\"hogarId\":\"casa\""))
        assertTrue(cuerpo.contains("\"nombre\":\"Casa Nainari\""))
        assertTrue(cuerpo.contains("\"creador\":\"Ángel\""))
        assertEquals(3, Regex("\"id\":").findAll(cuerpo).count())
    }

    @Test
    fun codigoQueNoExisteVencidoODeUnHogarDondeYaEstoy() = prueba(casa()) { almacen ->
        assertEquals(HttpStatusCode.NotFound, client.get("/invitaciones/OTRO-1234") { como("fantasma") }.status)
        assertEquals(HttpStatusCode.NotFound, client.get("/invitaciones/hola") { como("fantasma") }.status)
        val miembro = client.get("/invitaciones/CASA-7Q29") { como("ruben") }
        assertEquals(HttpStatusCode.Conflict, miembro.status)
        assertTrue(miembro.bodyAsText().contains("YA_ERES_MIEMBRO"))
        almacen.poner("hogares/casa", almacen.documentos.getValue("hogares/casa") + ("codigoVence" to "2026-12-06"))
        val vencido = client.get("/invitaciones/CASA-7Q29") { como("fantasma") }
        assertEquals(HttpStatusCode.Gone, vencido.status)
        assertTrue(vencido.bodyAsText().contains("CODIGO_VENCIDO"))
        assertEquals(HttpStatusCode.Gone, client.post("/invitaciones/CASA-7Q29/miembros") { como("fantasma") }.status)
    }

    @Test
    fun unirseEntraComoMiembroSinParentescoYAvisaAlHogar() = prueba(casa()) { almacen ->
        val respuesta = client.post("/invitaciones/CASA-7Q29/miembros") { como("fantasma") }
        assertEquals(HttpStatusCode.Created, respuesta.status)
        assertTrue(respuesta.bodyAsText().contains("\"id\":\"casa\""))
        val miembro = almacen.documentos.getValue("hogares/casa/miembros/fantasma")
        assertEquals("MIEMBRO", miembro["permiso"])
        assertEquals("", miembro["parentesco"])
        assertEquals("Fantasma", miembro["nombre"])
        assertEquals("2026-12-07", miembro["unidoEl"])
        assertEquals(listOf("angel", "ruben", "andre", "fantasma"), almacen.documentos.getValue("hogares/casa")["miembrosIds"])
        listOf("angel", "ruben", "andre").forEach {
            assertEquals("Fantasma se unió a Casa Nainari", almacen.coleccion("usuarios/$it/avisos").single().second["titulo"])
        }
        assertEquals(HttpStatusCode.Conflict, client.post("/invitaciones/CASA-7Q29/miembros") { como("fantasma") }.status)
    }
}
