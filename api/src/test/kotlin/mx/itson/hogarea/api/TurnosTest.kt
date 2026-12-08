package mx.itson.hogarea.api

import io.ktor.client.request.delete
import io.ktor.client.request.put
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class TurnosTest {
    private val turno = "/hogares/casa/tareas/barrer/turnos/2026-12-07/completada"

    private fun conTareas(puedenEditar: Boolean = true, dias: List<Int> = listOf(0, 2)) = casa(puedenEditar).apply {
        poner(
            "hogares/casa/tareas/barrer",
            mapOf(
                "nombre" to "Barrer la sala", "icono" to "escoba", "habitacion" to "Sala", "origen" to "PREDETERMINADA",
                "recurrencia" to "Semanal", "reparto" to "Dividir días · manual", "dias" to dias, "fechaInicio" to "2026-11-30",
                "asignados" to listOf("ruben", "angel"),
            ),
        )
        poner(
            "hogares/casa/tareas/cortinas",
            mapOf(
                "nombre" to "Lavar las cortinas", "icono" to "lavadora", "habitacion" to "Sala", "origen" to "PROPIA",
                "recurrencia" to "Una sola vez", "reparto" to "Solo una persona", "dias" to emptyList<Int>(),
                "fecha" to "2026-11-30", "fechaInicio" to "2026-11-28", "asignados" to listOf("andre"),
            ),
        )
    }

    private fun AlmacenMemoria.puntosDe(uid: String) = (documentos.getValue("hogares/casa/miembros/$uid")["puntos"] as Number).toInt()

    @Test
    fun aQuienLeTocaCompletaSuTurnoYGanaPuntos() = prueba(conTareas()) { almacen ->
        assertEquals(HttpStatusCode.Created, client.put(turno) { como("ruben") }.status)
        val hecha = almacen.documentos.getValue("hogares/casa/historial/barrer_2026-12-07")
        assertEquals("ruben", hecha["completadaPor"])
        assertEquals(listOf("ruben"), hecha["quienes"])
        assertEquals("2026-12-07", hecha["fecha"])
        assertEquals("escoba", hecha["icono"])
        assertEquals("Sala · Casa Nainari · 11:00", hecha["detalle"])
        assertEquals(10, almacen.puntosDe("ruben"))
        assertEquals(0, almacen.puntosDe("angel"))
        assertEquals("Rubén completó Barrer la sala", almacen.coleccion("usuarios/angel/avisos").single().second["titulo"])
        assertEquals(1, almacen.coleccion("usuarios/andre/avisos").size)
        assertTrue(almacen.coleccion("usuarios/ruben/avisos").isEmpty())
    }

    @Test
    fun unAdminCompletaPorOtroYQuedaRegistradoQuienLoHizo() = prueba(conTareas()) { almacen ->
        assertEquals(HttpStatusCode.Created, client.put(turno) { como("angel") }.status)
        val hecha = almacen.documentos.getValue("hogares/casa/historial/barrer_2026-12-07")
        assertEquals("angel", hecha["completadaPor"])
        assertEquals(listOf("ruben"), hecha["quienes"])
        assertEquals(10, almacen.puntosDe("ruben"))
        assertEquals("Ganaste 10 puntos", almacen.coleccion("usuarios/ruben/avisos").single().second["titulo"])
    }

    @Test
    fun unMiembroNoCompletaElTurnoDeOtroNiQuienNoEsDelHogar() = prueba(conTareas()) { almacen ->
        val miembro = client.put(turno) { como("andre") }
        assertEquals(HttpStatusCode.Forbidden, miembro.status)
        assertTrue(miembro.bodyAsText().contains("NO_TE_TOCA"))
        assertEquals(HttpStatusCode.Forbidden, client.put(turno) { como("fantasma") }.status)
        assertNull(almacen.documentos["hogares/casa/historial/barrer_2026-12-07"])
    }

    @Test
    fun unTurnoNoSeCompletaDosVeces() = prueba(conTareas()) { almacen ->
        client.put(turno) { como("ruben") }
        val otraVez = client.put(turno) { como("angel") }
        assertEquals(HttpStatusCode.Conflict, otraVez.status)
        assertTrue(otraVez.bodyAsText().contains("YA_COMPLETADA"))
        assertEquals(10, almacen.puntosDe("ruben"))
    }

    @Test
    fun laVentanaSeValidaEnElServidor() = prueba(conTareas()) { almacen ->
        val casos = mapOf(
            "2026-12-09" to (HttpStatusCode.Conflict to "TODAVIA_NO"),
            "2026-11-30" to (HttpStatusCode.Conflict to "VENTANA_CERRADA"),
            "2026-12-08" to (HttpStatusCode.BadRequest to "NO_TOCA"),
            "ayer" to (HttpStatusCode.BadRequest to "DATOS_INVALIDOS"),
        )
        casos.forEach { (fecha, esperado) ->
            val respuesta = client.put("/hogares/casa/tareas/barrer/turnos/$fecha/completada") { como("angel") }
            assertEquals(fecha, esperado.first, respuesta.status)
            assertTrue(fecha, respuesta.bodyAsText().contains(esperado.second))
        }
        almacen.poner(
            "hogares/casa/tareas/barrer",
            almacen.documentos.getValue("hogares/casa/tareas/barrer") + mapOf("pausadaDesde" to "2026-12-07", "pausadaHasta" to "2026-12-10"),
        )
        val pausada = client.put(turno) { como("ruben") }
        assertEquals(HttpStatusCode.Conflict, pausada.status)
        assertTrue(pausada.bodyAsText().contains("PAUSADA"))
        assertEquals(HttpStatusCode.NotFound, client.put("/hogares/casa/tareas/otra/turnos/2026-12-07/completada") { como("angel") }.status)
    }

    @Test
    fun unaTareaDeUnaSolaVezDuraSieteDias() = prueba(conTareas()) { almacen ->
        assertEquals(HttpStatusCode.Created, client.put("/hogares/casa/tareas/cortinas/turnos/2026-11-30/completada") { como("andre") }.status)
        almacen.poner("hogares/casa/tareas/cortinas", almacen.documentos.getValue("hogares/casa/tareas/cortinas") + ("fecha" to "2026-11-29"))
        val vencida = client.put("/hogares/casa/tareas/cortinas/turnos/2026-11-29/completada") { como("andre") }
        assertEquals(HttpStatusCode.Conflict, vencida.status)
        assertTrue(vencida.bodyAsText().contains("VENCIDA"))
    }

    @Test
    fun hoyEsElDiaDeHermosilloAunqueElServidorYaEsteEnMartes() {
        val lunesPorLaNoche = Clock.fixed(Instant.parse("2026-12-08T02:00:00Z"), ZoneOffset.UTC)
        prueba(conTareas(dias = listOf(0, 1)), lunesPorLaNoche) {
            val martes = client.put("/hogares/casa/tareas/barrer/turnos/2026-12-08/completada") { como("angel") }
            assertEquals(HttpStatusCode.Conflict, martes.status)
            assertTrue(martes.bodyAsText().contains("TODAVIA_NO"))
            assertEquals(HttpStatusCode.Created, client.put(turno) { como("angel") }.status)
        }
    }

    @Test
    fun laVentanaLlegaHastaAntesDelSiguienteDiaProgramado() {
        fun reloj(dia: String) = Clock.fixed(Instant.parse("${dia}T18:00:00Z"), ZoneOffset.UTC)
        fun conTarea(id: String, dias: List<Int>, recurrencia: String = "Semanal") = casa().apply {
            poner(
                "hogares/casa/tareas/$id",
                mapOf(
                    "nombre" to "Trapear la cocina", "icono" to "trapeador", "habitacion" to "Cocina", "origen" to "PREDETERMINADA",
                    "recurrencia" to recurrencia, "reparto" to "Solo una persona", "dias" to dias, "fechaInicio" to "2026-11-30",
                    "asignados" to listOf("angel"),
                ),
            )
        }
        fun ruta(id: String, fecha: String) = "/hogares/casa/tareas/$id/turnos/$fecha/completada"

        prueba(conTarea("trapear", listOf(0, 4)), reloj("2026-12-06")) { almacen ->
            assertEquals(HttpStatusCode.Created, client.put(ruta("trapear", "2026-12-04")) { como("angel") }.status)
            assertEquals(HttpStatusCode.NoContent, client.delete(ruta("trapear", "2026-12-04")) { como("angel") }.status)
            assertEquals(HttpStatusCode.Created, client.put(ruta("trapear", "2026-12-04")) { como("angel") }.status)
            assertEquals(10, almacen.puntosDe("angel"))
        }
        prueba(conTarea("trapear", listOf(0, 4)), reloj("2026-12-07")) {
            val cerrada = client.put(ruta("trapear", "2026-12-04")) { como("angel") }
            assertEquals(HttpStatusCode.Conflict, cerrada.status)
            assertTrue(cerrada.bodyAsText().contains("VENTANA_CERRADA"))
        }
        prueba(conTarea("diaria", listOf(0, 1, 2, 3, 4, 5, 6)), reloj("2026-12-06")) {
            assertEquals(HttpStatusCode.Created, client.put(ruta("diaria", "2026-12-06")) { como("angel") }.status)
            val ayer = client.put(ruta("diaria", "2026-12-05")) { como("angel") }
            assertEquals(HttpStatusCode.Conflict, ayer.status)
            assertTrue(ayer.bodyAsText().contains("VENTANA_CERRADA"))
        }
        prueba(conTarea("mensual", listOf(0), "Mensual"), reloj("2026-12-27")) {
            assertEquals(HttpStatusCode.Created, client.put(ruta("mensual", "2026-11-30")) { como("angel") }.status)
        }
        prueba(conTarea("mensual", listOf(0), "Mensual"), reloj("2026-12-28")) {
            val cerrada = client.put(ruta("mensual", "2026-11-30")) { como("angel") }
            assertEquals(HttpStatusCode.Conflict, cerrada.status)
            assertTrue(cerrada.bodyAsText().contains("VENTANA_CERRADA"))
        }
    }

    @Test
    fun completarDesmarcarYCompletarNoDuplicaPuntosNiAvisos() = prueba(conTareas()) { almacen ->
        fun titulos(uid: String) = almacen.coleccion("usuarios/$uid/avisos").map { it.second["titulo"] }

        client.put(turno) { como("angel") }
        assertEquals(listOf("Ganaste 10 puntos"), titulos("ruben"))
        assertEquals(listOf("Ángel completó Barrer la sala"), titulos("andre"))

        client.delete(turno) { como("angel") }
        assertEquals(0, almacen.puntosDe("ruben"))
        assertEquals(listOf("Ángel desmarcó Barrer la sala"), titulos("ruben"))
        assertTrue(titulos("andre").isEmpty())

        assertEquals(HttpStatusCode.Created, client.put(turno) { como("angel") }.status)
        assertEquals(10, almacen.puntosDe("ruben"))
        assertEquals(0, almacen.puntosDe("angel"))
        assertEquals(1, almacen.coleccion("hogares/casa/historial").size)
        assertEquals(listOf("Ganaste 10 puntos"), titulos("ruben"))
        assertEquals(listOf("Ángel completó Barrer la sala"), titulos("andre"))
        assertTrue(titulos("angel").isEmpty())

        client.delete(turno) { como("angel") }
        client.put(turno) { como("ruben") }
        assertEquals(10, almacen.puntosDe("ruben"))
        assertTrue(titulos("ruben").isEmpty())
        assertEquals(listOf("Rubén completó Barrer la sala"), titulos("angel"))
        assertEquals(listOf("Rubén completó Barrer la sala"), titulos("andre"))
    }

    @Test
    fun soloQuienCompletoPuedeDesmarcar() = prueba(conTareas()) { almacen ->
        client.put(turno) { como("ruben") }
        val admin = client.delete(turno) { como("angel") }
        assertEquals(HttpStatusCode.Forbidden, admin.status)
        assertTrue(admin.bodyAsText().contains("NO_LA_COMPLETASTE"))
        assertTrue(admin.bodyAsText().contains("Rubén"))
        assertEquals(HttpStatusCode.Forbidden, client.delete(turno) { como("andre") }.status)
        assertEquals(10, almacen.puntosDe("ruben"))

        assertEquals(HttpStatusCode.NoContent, client.delete(turno) { como("ruben") }.status)
        assertNull(almacen.documentos["hogares/casa/historial/barrer_2026-12-07"])
        assertEquals(0, almacen.puntosDe("ruben"))
        assertEquals(HttpStatusCode.NotFound, client.delete(turno) { como("ruben") }.status)
    }

    @Test
    fun desmarcarDevuelveLosPuntosDeQuienesLosGanaron() = prueba(conTareas()) { almacen ->
        client.put(turno) { como("angel") }
        assertEquals(HttpStatusCode.NoContent, client.delete(turno) { como("angel") }.status)
        assertEquals(0, almacen.puntosDe("ruben"))
        val avisos = almacen.coleccion("usuarios/ruben/avisos").map { it.second["titulo"] }
        assertTrue(avisos.contains("Ángel desmarcó Barrer la sala"))
    }

    @Test
    fun noSeDesmarcaSiLosPuntosYaSeCanjearonOLaVentanaCerro() = prueba(conTareas()) { almacen ->
        client.put(turno) { como("ruben") }
        almacen.poner("hogares/casa/miembros/ruben", almacen.documentos.getValue("hogares/casa/miembros/ruben") + ("puntos" to 0))
        val canjeados = client.delete(turno) { como("ruben") }
        assertEquals(HttpStatusCode.Conflict, canjeados.status)
        assertTrue(canjeados.bodyAsText().contains("PUNTOS_CANJEADOS"))

        almacen.poner(
            "hogares/casa/historial/barrer_2026-11-30",
            mapOf("tareaId" to "barrer", "tarea" to "Barrer la sala", "ocurrencia" to "2026-11-30", "quienes" to listOf("ruben"), "puntos" to 10, "completadaPor" to "ruben"),
        )
        val cerrada = client.delete("/hogares/casa/tareas/barrer/turnos/2026-11-30/completada") { como("ruben") }
        assertEquals(HttpStatusCode.Conflict, cerrada.status)
        assertTrue(cerrada.bodyAsText().contains("VENTANA_CERRADA"))
    }

    @Test
    fun unMiembroNoPausaNiReanudaAunqueElHogarLoDejeEditar() = prueba(conTareas(puedenEditar = true)) { almacen ->
        val pausa = "/hogares/casa/tareas/barrer/pausa"
        val miembro = client.put(pausa) {
            como("ruben")
            json("""{"desde":"2026-12-07","hasta":"2026-12-14"}""")
        }
        assertEquals(HttpStatusCode.Forbidden, miembro.status)
        assertTrue(miembro.bodyAsText().contains("SOLO_ADMIN"))
        assertNull(almacen.documentos.getValue("hogares/casa/tareas/barrer")["pausadaHasta"])

        client.put(pausa) {
            como("angel")
            json("""{"desde":"2026-12-07","hasta":"2026-12-14"}""")
        }
        assertEquals(HttpStatusCode.Forbidden, client.delete(pausa) { como("ruben") }.status)
        assertEquals("2026-12-14", almacen.documentos.getValue("hogares/casa/tareas/barrer")["pausadaHasta"])
        val ajeno = client.put(pausa) {
            como("fantasma")
            json("""{"desde":"2026-12-07","hasta":"2026-12-14"}""")
        }
        assertEquals(HttpStatusCode.Forbidden, ajeno.status)
    }

    @Test
    fun pausarYReanudarAvisanYRespetanElPermiso() = prueba(conTareas(puedenEditar = false)) { almacen ->
        val pausa = "/hogares/casa/tareas/barrer/pausa"
        val miembro = client.put(pausa) {
            como("ruben")
            json("""{"desde":"2026-12-07","hasta":"2026-12-14"}""")
        }
        assertEquals(HttpStatusCode.Forbidden, miembro.status)
        val alReves = client.put(pausa) {
            como("angel")
            json("""{"desde":"2026-12-10","hasta":"2026-12-08"}""")
        }
        assertEquals(HttpStatusCode.BadRequest, alReves.status)
        val bien = client.put(pausa) {
            como("angel")
            json("""{"desde":"2026-12-07","hasta":"2026-12-14"}""")
        }
        assertEquals(HttpStatusCode.OK, bien.status)
        assertEquals("2026-12-14", almacen.documentos.getValue("hogares/casa/tareas/barrer")["pausadaHasta"])
        assertEquals("Ángel pausó Barrer la sala", almacen.coleccion("usuarios/ruben/avisos").single().second["titulo"])

        assertEquals(HttpStatusCode.Forbidden, client.delete(pausa) { como("ruben") }.status)
        assertEquals(HttpStatusCode.NoContent, client.delete(pausa) { como("angel") }.status)
        assertNull(almacen.documentos.getValue("hogares/casa/tareas/barrer")["pausadaHasta"])
        assertEquals(2, almacen.coleccion("usuarios/ruben/avisos").size)
    }
}
