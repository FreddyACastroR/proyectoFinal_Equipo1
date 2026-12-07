package mx.itson.hogarea.api

import mx.itson.hogarea.api.firestore.TareaDoc
import mx.itson.hogarea.api.firestore.aDocumento
import mx.itson.hogarea.api.sembrado.DatosDemo
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.reglas.aQuienLeToca
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SembradoTest {
    private val hoy = LocalDate.of(2026, 12, 7)
    private val uids = DatosDemo.cuentas.associate { it.clave to "uid-${it.clave}" }
    private val documentos = DatosDemo.generar(hoy, uids, 0)
    private val porRuta = documentos.associate { it.ruta to it.datos }

    private fun de(prefijo: String) = documentos.filter { it.ruta.startsWith(prefijo) }

    private fun tarea(hogar: String, id: String): Tarea {
        val doc = porRuta.getValue("hogares/$hogar/tareas/$id").aDocumento<TareaDoc>()
        return Tarea(
            id = id, nombre = doc.nombre, hogar = "", habitacion = doc.habitacion,
            asignados = doc.asignados.map { Persona(it, "", "") }, recurrencia = doc.recurrencia, reparto = doc.reparto,
            dias = doc.dias.toSet(), fechaInicio = LocalDate.parse(doc.fechaInicio), hogarId = hogar,
        )
    }

    @Test
    fun lasCuentasYLosHogaresDeSiempre() {
        assertEquals(
            listOf("freddy@correo.com", "ruben@correo.com", "angel@correo.com", "andre@correo.com"),
            DatosDemo.cuentas.map { it.correo },
        )
        assertEquals(documentos.size, porRuta.size)
        assertEquals("Casa Nainari", porRuta.getValue("hogares/${DatosDemo.CASA}")["nombre"])
        assertEquals("Depa Obregón", porRuta.getValue("hogares/${DatosDemo.DEPA}")["nombre"])
        assertEquals(4, de("hogares/${DatosDemo.CASA}/miembros/").size)
        assertEquals(4, de("usuarios/").count { it.ruta.count { c -> c == '/' } == 1 })
        assertEquals(DatosDemo.CASA, porRuta.getValue("codigos/${DatosDemo.CODIGO_CASA}")["hogarId"])
    }

    @Test
    fun losIdentificadoresNoSeRepitenEntreHogares() {
        listOf("habitaciones", "recompensas", "canjes", "tareas", "historial", "predeterminadas").forEach { coleccion ->
            val ids = documentos.map { it.ruta.split("/") }
                .filter { it.size == 4 && it[0] == "hogares" && it[2] == coleccion }
                .map { it[3] }
            assertEquals(coleccion, ids.size, ids.toSet().size)
        }
        assertEquals(5, de("hogares/${DatosDemo.CASA}/habitaciones/").size)
        assertEquals(3, de("hogares/${DatosDemo.DEPA}/habitaciones/").size)
        assertEquals(de("hogares/${DatosDemo.CASA}/recompensas/").size, de("hogares/${DatosDemo.DEPA}/recompensas/").size)
    }

    @Test
    fun cadaHogarTieneUnAdminYElParentescoVaAparte() {
        listOf(DatosDemo.CASA to "uid-angel", DatosDemo.DEPA to "uid-ruben").forEach { (hogar, admin) ->
            val miembros = de("hogares/$hogar/miembros/")
            assertEquals(listOf("hogares/$hogar/miembros/$admin"), miembros.filter { it.datos["permiso"] == "ADMIN" }.map { it.ruta })
            assertTrue(miembros.none { it.datos["parentesco"] == "Administrador" })
        }
    }

    @Test
    fun lasTareasTraenSuIconoFijo() {
        val tareas = documentos.filter { "/tareas/" in it.ruta }
        assertEquals(13, tareas.size)
        assertEquals("escoba", tareas.first { it.datos["nombre"] == "Barrer la sala" }.datos["icono"])
        assertEquals(setOf("trastes"), tareas.filter { it.datos["nombre"] == "Lavar los trastes" }.map { it.datos["icono"] }.toSet())
        assertTrue(tareas.none { it.datos["icono"] == "tarea" })
    }

    @Test
    fun elHistorialEsUnicoPorTurnoYNoCaeEnPausasNiEnElFuturo() {
        val historial = documentos.filter { "/historial/" in it.ruta }
        assertTrue(historial.size > 50)
        historial.forEach {
            assertEquals("${it.datos["tareaId"]}_${it.datos["ocurrencia"]}", it.ruta.substringAfterLast("/"))
            assertTrue(LocalDate.parse(it.datos["ocurrencia"].toString()) <= hoy)
            assertTrue((it.datos["quienes"] as List<*>).contains(it.datos["completadaPor"]))
        }
        val deHoy = historial.filter { it.datos["ocurrencia"] == hoy.toString() }.map { it.datos["tareaId"] }.toSet()
        assertEquals(setOf("t04", "t05", "t06", "t10"), deHoy)
    }

    @Test
    fun losPuntosSonPorHogarYNuncaNegativos() {
        listOf(DatosDemo.CASA, DatosDemo.DEPA).forEach { hogar ->
            val historial = de("hogares/$hogar/historial/")
            val canjes = de("hogares/$hogar/canjes/")
            de("hogares/$hogar/miembros/").forEach { miembro ->
                val uid = miembro.ruta.substringAfterLast("/")
                val ganados = historial.filter { (it.datos["quienes"] as List<*>).contains(uid) }.sumOf { (it.datos["puntos"] as Number).toInt() }
                val gastados = canjes.filter { it.datos["usuarioId"] == uid }.sumOf { (it.datos["costo"] as Number).toInt() }
                val puntos = (miembro.datos["puntos"] as Number).toInt()
                assertEquals(ganados - gastados, puntos)
                assertTrue(puntos >= 0)
            }
        }
    }

    @Test
    fun hoyLeTocaAAngelBarrerYLimpiarElBano() {
        assertEquals(listOf("uid-angel"), aQuienLeToca(tarea(DatosDemo.CASA, "t01"), hoy).map { it.id })
        assertEquals(listOf("uid-angel"), aQuienLeToca(tarea(DatosDemo.DEPA, "t02"), hoy).map { it.id })
    }
}
