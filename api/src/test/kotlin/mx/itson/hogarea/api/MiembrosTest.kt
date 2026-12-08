package mx.itson.hogarea.api

import io.ktor.client.request.delete
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MiembrosTest {
    private fun AlmacenMemoria.miembro(uid: String) = documentos.getValue("hogares/casa/miembros/$uid")

    @Test
    fun soloUnAdminDaElPermisoYSeAvisaALaPersona() = prueba(casa()) { almacen ->
        val miembro = client.patch("/hogares/casa/miembros/andre") {
            como("ruben")
            json("""{"permiso":"ADMIN"}""")
        }
        assertEquals(HttpStatusCode.Forbidden, miembro.status)
        assertEquals("MIEMBRO", almacen.miembro("andre")["permiso"])

        val admin = client.patch("/hogares/casa/miembros/ruben") {
            como("angel")
            json("""{"permiso":"ADMIN"}""")
        }
        assertEquals(HttpStatusCode.OK, admin.status)
        assertEquals("ADMIN", almacen.miembro("ruben")["permiso"])
        assertEquals("Roomie", almacen.miembro("ruben")["parentesco"])
        assertEquals("Ahora administras Casa Nainari", almacen.coleccion("usuarios/ruben/avisos").single().second["titulo"])
    }

    @Test
    fun elUltimoAdminNoPierdeElPermisoNiSaleHastaNombrarOtro() = prueba(casa()) { almacen ->
        val quitarse = client.patch("/hogares/casa/miembros/angel") {
            como("angel")
            json("""{"permiso":"MIEMBRO"}""")
        }
        assertEquals(HttpStatusCode.Conflict, quitarse.status)
        assertTrue(quitarse.bodyAsText().contains("ULTIMO_ADMIN"))
        val salir = client.delete("/hogares/casa/miembros/angel") { como("angel") }
        assertEquals(HttpStatusCode.Conflict, salir.status)
        assertTrue(salir.bodyAsText().contains("ULTIMO_ADMIN"))

        client.patch("/hogares/casa/miembros/ruben") {
            como("angel")
            json("""{"permiso":"ADMIN"}""")
        }
        assertEquals(HttpStatusCode.NoContent, client.delete("/hogares/casa/miembros/angel") { como("angel") }.status)
        assertNull(almacen.documentos["hogares/casa/miembros/angel"])
        assertEquals(listOf("ruben", "andre"), almacen.documentos.getValue("hogares/casa")["miembrosIds"])
    }

    @Test
    fun cadaQuienCambiaSuParentescoYElAdminElDeCualquiera() = prueba(casa()) { almacen ->
        val propio = client.patch("/hogares/casa/miembros/andre") {
            como("andre")
            json("""{"parentesco":"Hijo o hija"}""")
        }
        assertEquals(HttpStatusCode.OK, propio.status)
        assertEquals("Hijo o hija", almacen.miembro("andre")["parentesco"])
        assertEquals("MIEMBRO", almacen.miembro("andre")["permiso"])
        val ajeno = client.patch("/hogares/casa/miembros/ruben") {
            como("andre")
            json("""{"parentesco":"Papá"}""")
        }
        assertEquals(HttpStatusCode.Forbidden, ajeno.status)
        val admin = client.patch("/hogares/casa/miembros/ruben") {
            como("angel")
            json("""{"parentesco":"Papá"}""")
        }
        assertEquals(HttpStatusCode.OK, admin.status)
        assertEquals("Papá", almacen.miembro("ruben")["parentesco"])
        val invalido = client.patch("/hogares/casa/miembros/ruben") {
            como("angel")
            json("""{"parentesco":"Administrador"}""")
        }
        assertEquals(HttpStatusCode.BadRequest, invalido.status)
        val nadie = client.patch("/hogares/casa/miembros/fantasma") {
            como("angel")
            json("""{"parentesco":"Papá"}""")
        }
        assertEquals(HttpStatusCode.NotFound, nadie.status)
    }

    @Test
    fun sacarAUnMiembroLoQuitaDeSusTareasYAvisa() = prueba(casa()) { almacen ->
        almacen.poner("hogares/casa/tareas/barrer", mapOf("nombre" to "Barrer la sala", "asignados" to listOf("ruben", "andre")))
        assertEquals(HttpStatusCode.Forbidden, client.delete("/hogares/casa/miembros/andre") { como("ruben") }.status)
        assertEquals(HttpStatusCode.NoContent, client.delete("/hogares/casa/miembros/ruben") { como("angel") }.status)
        assertNull(almacen.documentos["hogares/casa/miembros/ruben"])
        assertEquals(listOf("angel", "andre"), almacen.documentos.getValue("hogares/casa")["miembrosIds"])
        assertEquals(listOf("andre"), almacen.documentos.getValue("hogares/casa/tareas/barrer")["asignados"])
        assertEquals("Ya no eres miembro de Casa Nainari", almacen.coleccion("usuarios/ruben/avisos").single().second["titulo"])
        assertEquals("Rubén ya no está en Casa Nainari", almacen.coleccion("usuarios/andre/avisos").single().second["titulo"])
        assertEquals(HttpStatusCode.NotFound, client.delete("/hogares/casa/miembros/ruben") { como("angel") }.status)
    }

    @Test
    fun unMiembroPuedeSalirDelHogar() = prueba(casa()) { almacen ->
        assertEquals(HttpStatusCode.NoContent, client.delete("/hogares/casa/miembros/andre") { como("andre") }.status)
        assertEquals("André salió de Casa Nainari", almacen.coleccion("usuarios/angel/avisos").single().second["titulo"])
        assertTrue(almacen.coleccion("usuarios/andre/avisos").isEmpty())
    }

    @Test
    fun soloUnAdminConfiguraElHogarYGeneraOtroCodigo() = prueba(casa()) { almacen ->
        val miembro = client.patch("/hogares/casa") {
            como("ruben")
            json("""{"miembrosPuedenEditar":false}""")
        }
        assertEquals(HttpStatusCode.Forbidden, miembro.status)
        val admin = client.patch("/hogares/casa") {
            como("angel")
            json("""{"nombre":" Casa Náinari ","miembrosPuedenEditar":false}""")
        }
        assertEquals(HttpStatusCode.OK, admin.status)
        assertEquals("Casa Náinari", almacen.documentos.getValue("hogares/casa")["nombre"])
        assertEquals(false, almacen.documentos.getValue("hogares/casa")["miembrosPuedenEditar"])
        assertEquals(true, almacen.documentos.getValue("hogares/casa")["recordatorios"])

        assertEquals(HttpStatusCode.Forbidden, client.post("/hogares/casa/codigo") { como("ruben") }.status)
        val codigo = client.post("/hogares/casa/codigo") { como("angel") }
        assertEquals(HttpStatusCode.Created, codigo.status)
        val nuevo = almacen.documentos.getValue("hogares/casa")["codigo"].toString()
        assertTrue(codigo.bodyAsText().contains(nuevo))
        assertTrue(nuevo != "CASA-7Q29")
        assertNull(almacen.documentos["codigos/CASA-7Q29"])
        assertEquals("casa", almacen.documentos.getValue("codigos/$nuevo")["hogarId"])
        assertEquals("2026-12-14", almacen.documentos.getValue("hogares/casa")["codigoVence"])
    }

    @Test
    fun lasHabitacionesSonDelAdminYRenombrarlasActualizaLasTareas() = prueba(casa()) { almacen ->
        val miembro = client.post("/hogares/casa/habitaciones") {
            como("ruben")
            json("""{"nombre":"Sala","icono":1,"color":0}""")
        }
        assertEquals(HttpStatusCode.Forbidden, miembro.status)
        val creada = client.post("/hogares/casa/habitaciones") {
            como("angel")
            json("""{"nombre":"Sala","icono":1,"color":0,"predeterminadas":["Barrer la sala"," "]}""")
        }
        assertEquals(HttpStatusCode.Created, creada.status)
        val id = creada.bodyAsText().substringAfter("\"id\":\"").substringBefore("\"")
        assertEquals(listOf("Barrer la sala"), almacen.documentos.getValue("hogares/casa/habitaciones/$id")["predeterminadas"])
        val repetida = client.post("/hogares/casa/habitaciones") {
            como("angel")
            json("""{"nombre":"sala","icono":1,"color":0}""")
        }
        assertEquals(HttpStatusCode.Conflict, repetida.status)

        almacen.poner("hogares/casa/tareas/barrer", mapOf("nombre" to "Barrer la sala", "habitacion" to "Sala"))
        val editada = client.put("/hogares/casa/habitaciones/$id") {
            como("angel")
            json("""{"nombre":"Sala de estar","icono":1,"color":2}""")
        }
        assertEquals(HttpStatusCode.OK, editada.status)
        assertEquals("Sala de estar", almacen.documentos.getValue("hogares/casa/tareas/barrer")["habitacion"])

        assertEquals(HttpStatusCode.NoContent, client.delete("/hogares/casa/habitaciones/$id") { como("angel") }.status)
        assertEquals(HttpStatusCode.NotFound, client.delete("/hogares/casa/habitaciones/$id") { como("angel") }.status)
    }
}
