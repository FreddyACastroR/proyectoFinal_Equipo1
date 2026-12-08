package mx.itson.hogarea.api

import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PuntosTest {
    private fun conPuntos(puntos: Int) = casa().apply {
        poner("hogares/casa/miembros/ruben", documentos.getValue("hogares/casa/miembros/ruben") + ("puntos" to puntos))
        poner("hogares/casa/recompensas/pelicula", mapOf("nombre" to "Elegir la película", "costo" to 150))
    }

    @Test
    fun canjearDescuentaLosPuntosDelHogarYRegistraElCanje() = prueba(conPuntos(200)) { almacen ->
        val respuesta = client.post("/hogares/casa/recompensas/pelicula/canjes") { como("ruben") }
        assertEquals(HttpStatusCode.Created, respuesta.status)
        assertEquals(50L, (almacen.documentos.getValue("hogares/casa/miembros/ruben")["puntos"] as Number).toLong())
        val canje = almacen.coleccion("hogares/casa/canjes").single().second
        assertEquals("ruben", canje["usuarioId"])
        assertEquals("Elegir la película", canje["recompensa"])
        assertEquals("2026-12-07", canje["fecha"])
    }

    @Test
    fun sinPuntosSuficientesResponde409YNoCambiaNada() = prueba(conPuntos(140)) { almacen ->
        val respuesta = client.post("/hogares/casa/recompensas/pelicula/canjes") { como("ruben") }
        assertEquals(HttpStatusCode.Conflict, respuesta.status)
        assertTrue(respuesta.bodyAsText().contains("PUNTOS_INSUFICIENTES"))
        assertEquals(140L, (almacen.documentos.getValue("hogares/casa/miembros/ruben")["puntos"] as Number).toLong())
        assertTrue(almacen.coleccion("hogares/casa/canjes").isEmpty())
        assertEquals(HttpStatusCode.NotFound, client.post("/hogares/casa/recompensas/otra/canjes") { como("ruben") }.status)
        assertEquals(HttpStatusCode.Forbidden, client.post("/hogares/casa/recompensas/pelicula/canjes") { como("fantasma") }.status)
    }

    @Test
    fun soloUnAdminAgregaRecompensas() = prueba(casa()) { almacen ->
        val miembro = client.post("/hogares/casa/recompensas") {
            como("ruben")
            json("""{"nombre":"Día libre","costo":300}""")
        }
        assertEquals(HttpStatusCode.Forbidden, miembro.status)
        val sinCosto = client.post("/hogares/casa/recompensas") {
            como("angel")
            json("""{"nombre":"Día libre","costo":0}""")
        }
        assertEquals(HttpStatusCode.BadRequest, sinCosto.status)
        val admin = client.post("/hogares/casa/recompensas") {
            como("angel")
            json("""{"nombre":" Día libre ","costo":300}""")
        }
        assertEquals(HttpStatusCode.Created, admin.status)
        assertEquals("Día libre", almacen.coleccion("hogares/casa/recompensas").single().second["nombre"])
    }

    @Test
    fun cambiarElNombreLoCopiaATodosMisHogares() = prueba(casa()) { almacen ->
        almacen.poner("hogares/depa", mapOf("nombre" to "Depa", "miembrosIds" to listOf("ruben")))
        almacen.poner("hogares/depa/miembros/ruben", mapOf("nombre" to "Rubén", "permiso" to "ADMIN"))
        val respuesta = client.put("/yo") {
            como("ruben")
            json("""{"nombre":"Rubén Soto","genero":"Masculino","nacimiento":"2004-01-30"}""")
        }
        assertEquals(HttpStatusCode.OK, respuesta.status)
        val perfil = almacen.documentos.getValue("usuarios/ruben")
        assertEquals("Rubén Soto", perfil["nombre"])
        assertEquals("2004-01-30", perfil["nacimiento"])
        assertEquals("ruben@correo.com", perfil["correo"])
        assertEquals("Rubén Soto", almacen.documentos.getValue("hogares/casa/miembros/ruben")["nombre"])
        assertEquals("Rubén Soto", almacen.documentos.getValue("hogares/depa/miembros/ruben")["nombre"])
        assertEquals("Ángel", almacen.documentos.getValue("hogares/casa/miembros/angel")["nombre"])
    }

    @Test
    fun elPerfilSeValida() = prueba(casa()) {
        val sinNombre = client.put("/yo") {
            como("ruben")
            json("""{"nombre":" "}""")
        }
        assertEquals(HttpStatusCode.BadRequest, sinNombre.status)
        val futuro = client.put("/yo") {
            como("ruben")
            json("""{"nombre":"Rubén","nacimiento":"2030-01-01"}""")
        }
        assertEquals(HttpStatusCode.BadRequest, futuro.status)
    }

    @Test
    fun elNacimientoPideEntreTreceYCientoVeinteAnos() = prueba(casa()) { almacen ->
        suspend fun guardar(nacimiento: String) = client.put("/yo") {
            como("ruben")
            json("""{"nombre":"Rubén","nacimiento":"$nacimiento"}""")
        }
        val menor = guardar("2013-12-08")
        assertEquals(HttpStatusCode.BadRequest, menor.status)
        assertTrue(menor.bodyAsText().contains("Debes tener al menos 13 años para usar Hogarea."))
        assertEquals(HttpStatusCode.BadRequest, guardar("1906-12-06").status)
        assertNull(almacen.documentos.getValue("usuarios/ruben")["nacimiento"])
        assertEquals(HttpStatusCode.OK, guardar("2013-12-07").status)
        assertEquals(HttpStatusCode.OK, guardar("1906-12-07").status)
        assertEquals("1906-12-07", almacen.documentos.getValue("usuarios/ruben")["nacimiento"])
    }
}
