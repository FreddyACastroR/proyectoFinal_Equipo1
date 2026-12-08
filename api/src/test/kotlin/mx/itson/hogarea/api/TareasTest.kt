package mx.itson.hogarea.api

import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TareasTest {
    private val barrer =
        """{"nombre":"Barrer la sala","icono":"escoba","habitacion":"Sala","descripcion":"Con escoba","predeterminada":true,
           "recurrencia":"Semanal","reparto":"Dividir días · manual","dias":[4,0],"fecha":null,"asignados":["ruben","angel"]}"""
    private val cortinas =
        """{"nombre":"Lavar las cortinas","icono":"lavadora","habitacion":"Sala","predeterminada":false,
           "dias":[],"fecha":"2026-12-09","asignados":["ruben"]}"""

    private fun idDe(cuerpo: String) = cuerpo.substringAfter("\"id\":\"").substringBefore("\"")

    @Test
    fun elAdminCreaUnaTareaConIconoYAvisaALosAsignados() = prueba(casa()) { almacen ->
        val respuesta = client.post("/hogares/casa/tareas") {
            como("angel")
            json(barrer)
        }
        assertEquals(HttpStatusCode.Created, respuesta.status)
        val tarea = almacen.documentos.getValue("hogares/casa/tareas/${idDe(respuesta.bodyAsText())}")
        assertEquals("escoba", tarea["icono"])
        assertEquals("PREDETERMINADA", tarea["origen"])
        assertEquals(listOf(0L, 4L), tarea["dias"])
        assertEquals(listOf("ruben", "angel"), tarea["asignados"])
        assertEquals("2026-12-07", tarea["fechaInicio"])
        assertEquals("angel", tarea["creadaPor"])
        val avisos = almacen.coleccion("usuarios/ruben/avisos")
        assertEquals(1, avisos.size)
        assertEquals("Te asignaron: Barrer la sala", avisos.single().second["titulo"])
        assertEquals("escoba", avisos.single().second["icono"])
        assertEquals("Casa Nainari · por Ángel", avisos.single().second["detalle"])
        assertTrue(almacen.coleccion("usuarios/angel/avisos").isEmpty())
    }

    @Test
    fun unaTareaDeUnaSolaFechaQuedaComoPropiaYEnEquipoSiSonVarios() = prueba(casa()) { almacen ->
        val respuesta = client.post("/hogares/casa/tareas") {
            como("angel")
            json(cortinas.replace("""["ruben"]""", """["ruben","andre"]"""))
        }
        assertEquals(HttpStatusCode.Created, respuesta.status)
        val tarea = almacen.documentos.getValue("hogares/casa/tareas/${idDe(respuesta.bodyAsText())}")
        assertEquals("PROPIA", tarea["origen"])
        assertEquals("Una sola vez", tarea["recurrencia"])
        assertEquals("En equipo", tarea["reparto"])
        assertEquals("2026-12-09", tarea["fecha"])
    }

    @Test
    fun elMiembroSoloCreaSiElHogarLoPermite() = prueba(casa(puedenEditar = false)) { almacen ->
        val miembro = client.post("/hogares/casa/tareas") {
            como("ruben")
            json(barrer)
        }
        assertEquals(HttpStatusCode.Forbidden, miembro.status)
        assertTrue(miembro.bodyAsText().contains("SOLO_LECTURA"))
        almacen.poner("hogares/casa", almacen.documentos.getValue("hogares/casa") + ("miembrosPuedenEditar" to true))
        val conPermiso = client.post("/hogares/casa/tareas") {
            como("ruben")
            json(barrer)
        }
        assertEquals(HttpStatusCode.Created, conPermiso.status)
    }

    @Test
    fun quienNoEsMiembroRecibe403YUnHogarQueNoExiste404() = prueba(casa()) {
        val ajeno = client.post("/hogares/casa/tareas") {
            como("fantasma")
            json(barrer)
        }
        assertEquals(HttpStatusCode.Forbidden, ajeno.status)
        val sinHogar = client.post("/hogares/otro/tareas") {
            como("angel")
            json(barrer)
        }
        assertEquals(HttpStatusCode.NotFound, sinHogar.status)
    }

    @Test
    fun validaLosDatosDeLaTarea() = prueba(casa()) {
        val casos = listOf(
            barrer.replace("Barrer la sala", " "),
            barrer.replace("escoba", "dragon"),
            barrer.replace("""["ruben","angel"]""", """[]"""),
            barrer.replace("""["ruben","angel"]""", """["fantasma"]"""),
            barrer.replace("[4,0]", "[9]"),
            barrer.replace("Semanal", "Diario"),
            cortinas.replace("2026-12-09", "2026-12-01"),
            cortinas.replace("\"2026-12-09\"", "null"),
        )
        casos.forEach { cuerpo ->
            val respuesta = client.post("/hogares/casa/tareas") {
                como("angel")
                json(cuerpo)
            }
            assertEquals(cuerpo, HttpStatusCode.BadRequest, respuesta.status)
        }
    }

    @Test
    fun editarConservaLosTurnosSiNoCambianYLosReiniciaSiCambian() = prueba(casa()) { almacen ->
        val id = idDe(
            client.post("/hogares/casa/tareas") {
                como("angel")
                json(barrer)
            }.bodyAsText(),
        )
        val ruta = "hogares/casa/tareas/$id"
        almacen.poner(ruta, almacen.documentos.getValue(ruta) + mapOf("fechaInicio" to "2026-11-30", "pausadaDesde" to "2026-12-07", "pausadaHasta" to "2026-12-10"))

        val soloTexto = client.put("/hogares/casa/tareas/$id") {
            como("angel")
            json(barrer.replace("Con escoba", "Debajo de los sillones"))
        }
        assertEquals(HttpStatusCode.OK, soloTexto.status)
        assertEquals("2026-11-30", almacen.documentos.getValue(ruta)["fechaInicio"])
        assertEquals("Debajo de los sillones", almacen.documentos.getValue(ruta)["descripcion"])
        assertEquals("2026-12-10", almacen.documentos.getValue(ruta)["pausadaHasta"])

        val otrosAsignados = client.put("/hogares/casa/tareas/$id") {
            como("angel")
            json(barrer.replace("""["ruben","angel"]""", """["ruben","angel","andre"]"""))
        }
        assertEquals(HttpStatusCode.OK, otrosAsignados.status)
        assertEquals("2026-12-07", almacen.documentos.getValue(ruta)["fechaInicio"])
        assertEquals(1, almacen.coleccion("usuarios/andre/avisos").size)
        assertEquals(1, almacen.coleccion("usuarios/ruben/avisos").size)
    }

    @Test
    fun eliminarBorraLaTareaYConservaElHistorial() = prueba(casa()) { almacen ->
        val id = idDe(
            client.post("/hogares/casa/tareas") {
                como("angel")
                json(barrer)
            }.bodyAsText(),
        )
        almacen.poner("hogares/casa/historial/${id}_2026-12-07", mapOf("tareaId" to id, "tarea" to "Barrer la sala"))
        assertEquals(HttpStatusCode.NoContent, client.delete("/hogares/casa/tareas/$id") { como("angel") }.status)
        assertNull(almacen.documentos["hogares/casa/tareas/$id"])
        assertEquals(1, almacen.coleccion("hogares/casa/historial").size)
        assertEquals(HttpStatusCode.NotFound, client.delete("/hogares/casa/tareas/$id") { como("angel") }.status)
    }

    @Test
    fun unMiembroQuePuedeEditarCreaYEditaPeroNoElimina() = prueba(casa(puedenEditar = true)) { almacen ->
        val creada = client.post("/hogares/casa/tareas") {
            como("ruben")
            json(barrer)
        }
        assertEquals(HttpStatusCode.Created, creada.status)
        val id = idDe(creada.bodyAsText())
        val editada = client.put("/hogares/casa/tareas/$id") {
            como("ruben")
            json(barrer.replace("Con escoba", "Y sacudir el tapete"))
        }
        assertEquals(HttpStatusCode.OK, editada.status)

        val borrada = client.delete("/hogares/casa/tareas/$id") { como("ruben") }
        assertEquals(HttpStatusCode.Forbidden, borrada.status)
        assertTrue(borrada.bodyAsText().contains("SOLO_ADMIN"))
        assertEquals("Y sacudir el tapete", almacen.documentos.getValue("hogares/casa/tareas/$id")["descripcion"])
        assertEquals(HttpStatusCode.Forbidden, client.delete("/hogares/casa/tareas/$id") { como("fantasma") }.status)
        assertEquals(HttpStatusCode.NoContent, client.delete("/hogares/casa/tareas/$id") { como("angel") }.status)
    }

    @Test
    fun unMiembroAgregaPredeterminadasPeroSoloUnAdministradorLasQuita() = prueba(casa(puedenEditar = true)) { almacen ->
        val nueva = client.post("/hogares/casa/predeterminadas") {
            como("ruben")
            json("""{"nombre":"Pasear al perro","icono":"mascota","habitacion":"Patio"}""")
        }
        assertEquals(HttpStatusCode.Created, nueva.status)
        val id = idDe(nueva.bodyAsText())
        val quitada = client.delete("/hogares/casa/predeterminadas/$id") { como("ruben") }
        assertEquals(HttpStatusCode.Forbidden, quitada.status)
        assertTrue(quitada.bodyAsText().contains("SOLO_ADMIN"))
        assertTrue(almacen.documentos.containsKey("hogares/casa/predeterminadas/$id"))
        assertEquals(HttpStatusCode.NoContent, client.delete("/hogares/casa/predeterminadas/$id") { como("angel") }.status)
    }

    @Test
    fun noSeAvisaSiElHogarOLaPersonaApagaronLosRecordatorios() = prueba(casa()) { almacen ->
        almacen.poner("usuarios/ruben", almacen.documentos.getValue("usuarios/ruben") + ("recordatorios" to false))
        client.post("/hogares/casa/tareas") {
            como("angel")
            json(barrer.replace("""["ruben","angel"]""", """["ruben","andre"]"""))
        }
        assertTrue(almacen.coleccion("usuarios/ruben/avisos").isEmpty())
        assertEquals(1, almacen.coleccion("usuarios/andre/avisos").size)
        almacen.poner("hogares/casa", almacen.documentos.getValue("hogares/casa") + ("recordatorios" to false))
        client.post("/hogares/casa/tareas") {
            como("angel")
            json(cortinas.replace("""["ruben"]""", """["andre"]"""))
        }
        assertEquals(1, almacen.coleccion("usuarios/andre/avisos").size)
    }

    @Test
    fun elHogarAgregaYQuitaSusPropiasPredeterminadas() = prueba(casa()) { almacen ->
        val nueva = client.post("/hogares/casa/predeterminadas") {
            como("ruben")
            json("""{"nombre":"Pasear al perro","icono":"mascota","habitacion":"Patio"}""")
        }
        assertEquals(HttpStatusCode.Created, nueva.status)
        val id = idDe(nueva.bodyAsText())
        assertEquals("mascota", almacen.documentos.getValue("hogares/casa/predeterminadas/$id")["icono"])

        val repetidaDelCatalogo = client.post("/hogares/casa/predeterminadas") {
            como("angel")
            json("""{"nombre":"barrer la sala","icono":"escoba","habitacion":"Sala"}""")
        }
        assertEquals(HttpStatusCode.Conflict, repetidaDelCatalogo.status)
        val repetidaDelHogar = client.post("/hogares/casa/predeterminadas") {
            como("angel")
            json("""{"nombre":"Pasear al perro","icono":"mascota","habitacion":"Patio"}""")
        }
        assertEquals(HttpStatusCode.Conflict, repetidaDelHogar.status)

        assertEquals(HttpStatusCode.NoContent, client.delete("/hogares/casa/predeterminadas/$id") { como("angel") }.status)
        assertEquals(HttpStatusCode.NotFound, client.delete("/hogares/casa/predeterminadas/$id") { como("angel") }.status)
    }

    @Test
    fun enUnHogarDeSoloLecturaElMiembroNoAgregaPredeterminadas() = prueba(casa(puedenEditar = false)) {
        val respuesta = client.post("/hogares/casa/predeterminadas") {
            como("ruben")
            json("""{"nombre":"Pasear al perro","icono":"mascota","habitacion":"Patio"}""")
        }
        assertEquals(HttpStatusCode.Forbidden, respuesta.status)
    }
}
