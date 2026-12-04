package mx.itson.hogarea.datos.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DatosInicialesTest {
    private val hoy = LocalDate.now()
    private val tareas = DatosIniciales.tareas.associateBy { it.id }
    private val historial = DatosIniciales.historial

    @Test
    fun cadaOcurrenciaSeCompletaUnaSolaVez() {
        val claves = historial.map { it.tareaId to it.ocurrencia }
        assertEquals(claves.size, claves.toSet().size)
        assertEquals(historial.indices.map { it + 1 }, historial.map { it.id })
    }

    @Test
    fun elHistorialApuntaATareasDelMismoHogar() {
        historial.forEach { fila ->
            val tarea = tareas.getValue(fila.tareaId!!)
            assertEquals(tarea.hogarId, fila.hogarId)
            assertEquals(tarea.nombre, fila.tarea)
            assertTrue(fila.quienes.isNotEmpty())
            assertTrue(fila.fecha <= hoy)
            assertTrue(fila.ocurrencia!! <= fila.fecha)
        }
    }

    @Test
    fun losPuntosSalenDelHistorialYDeLosCanjes() {
        DatosIniciales.puntos.forEach { fila ->
            val suyas = historial.filter { fila.usuarioId in it.quienes }
            val gastados = DatosIniciales.canjes.filter { it.usuarioId == fila.usuarioId }.sumOf { it.costo }
            assertEquals(suyas.sumOf { it.puntos }, fila.ganados)
            assertEquals(suyas.size, fila.completadas)
            assertEquals(fila.ganados - gastados, fila.disponibles)
        }
    }

    @Test
    fun hayHistorialDeSemanasPasadasYDeHoy() {
        assertTrue(historial.any { it.fecha <= hoy.minusWeeks(4) })
        assertTrue(historial.any { it.fecha > it.ocurrencia!! })
        assertEquals(setOf(4, 5, 6, 10), historial.filter { it.ocurrencia == hoy }.map { it.tareaId }.toSet())
    }

    @Test
    fun laHuellaEmpiezaApagada() {
        assertTrue(DatosIniciales.usuarios.none { it.huella })
        assertTrue(DatosIniciales.usuarios.all { it.recordatorios })
        assertFalse(UsuarioEntidad(nombre = "Nueva", correo = "nueva@correo.com", contrasena = "x").huella)
        assertTrue("ALTER TABLE usuarios ADD COLUMN huella INTEGER NOT NULL DEFAULT 0" in sentenciasMigracion1a2)
        assertTrue(sentenciasMigracion1a2.none { "huella" in it && "DEFAULT 1" in it })
    }

    @Test
    fun angelTieneTresDeCincoHoy() {
        val suyas = DatosIniciales.asignaciones.filter { it.usuarioId == DatosIniciales.ANGEL }.map { it.tareaId }.toSet()
        assertTrue(suyas.containsAll(listOf(1, 2, 3, 4, 5, 6)))
        val turnoDeBarrer = DatosIniciales.asignaciones.filter { it.tareaId == 1 }.sortedBy { it.orden }.map { it.usuarioId }
        assertEquals(setOf(DatosIniciales.ANGEL, DatosIniciales.FREDDY), turnoDeBarrer.toSet())
        assertEquals(hoy, tareas.getValue(3).pausadaDesde)
        assertTrue(tareas.getValue(1).dias.contains(hoy.dayOfWeek.value - 1))
        assertTrue(tareas.getValue(2).dias.contains(hoy.dayOfWeek.value - 1))
    }
}
