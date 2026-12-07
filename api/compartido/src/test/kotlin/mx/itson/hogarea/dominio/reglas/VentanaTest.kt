package mx.itson.hogarea.dominio.reglas

import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Tarea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class VentanaTest {
    private val angel = Persona("3", "Ángel", "angel@correo.com")
    private val lunes = LocalDate.of(2026, 11, 30)
    private val miercoles = lunes.plusDays(2)

    private fun fija(dias: Set<Int>, recurrencia: String = "Semanal") = Tarea(
        id = "1", nombre = "Barrer la sala", hogar = "Casa Nainari", habitacion = "Sala", asignados = listOf(angel),
        recurrencia = recurrencia, predeterminada = true, dias = dias, fechaInicio = lunes, hogarId = "1",
    )

    private fun unica(fecha: LocalDate) = Tarea(
        id = "2", nombre = "Lavar las cortinas", hogar = "Casa Nainari", habitacion = "Sala", asignados = listOf(angel),
        recurrencia = UNA_VEZ, fecha = fecha, hogarId = "1",
    )

    @Test
    fun nuncaAntesDeSuFecha() {
        assertEquals(Ventana.TodaviaNo(miercoles), ventana(fija(setOf(0, 2)), miercoles, lunes))
        assertEquals(Ventana.TodaviaNo(miercoles), ventana(unica(miercoles), miercoles, lunes))
    }

    @Test
    fun recurrenteAbreEnSuFechaYCierraCuandoVuelveATocar() {
        val tarea = fija(setOf(0, 2))
        assertEquals(Ventana.Abierta, ventana(tarea, lunes, lunes))
        assertEquals(Ventana.Abierta, ventana(tarea, lunes, lunes.plusDays(1)))
        assertEquals(Ventana.Cerrada(miercoles), ventana(tarea, lunes, miercoles))
        assertEquals(Ventana.Cerrada(miercoles), ventana(tarea, lunes, lunes.plusWeeks(3)))
    }

    @Test
    fun laVentanaSigueLaRecurrencia() {
        val quincenal = fija(setOf(0), "Cada 15 días")
        assertEquals(Ventana.Abierta, ventana(quincenal, lunes, lunes.plusDays(13)))
        assertEquals(Ventana.Cerrada(lunes.plusWeeks(2)), ventana(quincenal, lunes, lunes.plusWeeks(2)))
    }

    @Test
    fun unaSolaVezDuraSieteDiasYLuegoVence() {
        val tarea = unica(lunes)
        assertEquals(Ventana.Abierta, ventana(tarea, lunes, lunes))
        assertEquals(Ventana.Abierta, ventana(tarea, lunes, lunes.plusDays(7)))
        assertEquals(Ventana.Vencida(lunes.plusDays(7)), ventana(tarea, lunes, lunes.plusDays(8)))
    }

    @Test
    fun diariaSoloSeCompletaEseDia() {
        val diaria = fija(setOf(0, 1, 2, 3, 4, 5, 6))
        assertEquals(Ventana.Abierta, ventana(diaria, lunes, lunes))
        assertEquals(Ventana.Cerrada(lunes.plusDays(1)), ventana(diaria, lunes, lunes.plusDays(1)))
        assertEquals(lunes, limiteDe(diaria, lunes))
    }

    @Test
    fun semanalConVariosDiasLlegaHastaElDiaAnteriorAlSiguienteMarcado() {
        val lunesYViernes = fija(setOf(0, 4))
        val viernes = LocalDate.of(2026, 12, 4)
        val domingo = LocalDate.of(2026, 12, 6)
        val lunesSiguiente = LocalDate.of(2026, 12, 7)
        assertEquals(Ventana.Abierta, ventana(lunesYViernes, viernes, viernes))
        assertEquals(Ventana.Abierta, ventana(lunesYViernes, viernes, domingo))
        assertEquals(Ventana.Cerrada(lunesSiguiente), ventana(lunesYViernes, viernes, lunesSiguiente))
        assertEquals(domingo, limiteDe(lunesYViernes, viernes))
        assertEquals(Ventana.Abierta, ventana(lunesYViernes, lunes, lunes.plusDays(3)))
        assertEquals(Ventana.Cerrada(viernes), ventana(lunesYViernes, lunes, viernes))
        assertEquals(lunes.plusDays(3), limiteDe(lunesYViernes, lunes))
    }

    @Test
    fun mensualLlegaHastaAntesDelSiguienteTurno() {
        val mensual = fija(setOf(0), "Mensual")
        val siguiente = lunes.plusWeeks(4)
        assertEquals(Ventana.NoToca, ventana(mensual, lunes.plusWeeks(1), lunes.plusWeeks(1)))
        assertEquals(Ventana.Abierta, ventana(mensual, lunes, siguiente.minusDays(1)))
        assertEquals(Ventana.Cerrada(siguiente), ventana(mensual, lunes, siguiente))
        assertEquals(siguiente.minusDays(1), limiteDe(mensual, lunes))
    }

    @Test
    fun unTurnoPasadoConVentanaAbiertaEstaAtrasadoYDiceHastaCuando() {
        val lunesYViernes = fija(setOf(0, 4))
        val viernes = LocalDate.of(2026, 12, 4)
        val domingo = LocalDate.of(2026, 12, 6)
        assertNull(atrasadaHasta(lunesYViernes, viernes, viernes))
        assertEquals(domingo, atrasadaHasta(lunesYViernes, viernes, domingo))
        assertNull(atrasadaHasta(lunesYViernes, viernes, domingo.plusDays(1)))
        assertEquals("Atrasada · puedes marcarla hasta el domingo 6 de diciembre", textoAtrasada(domingo))
        val unaVez = unica(lunes)
        assertNull(atrasadaHasta(unaVez, lunes, lunes))
        assertEquals(lunes.plusDays(7), atrasadaHasta(unaVez, lunes, lunes.plusDays(3)))
        assertNull(atrasadaHasta(unaVez, lunes, lunes.plusDays(8)))
    }

    @Test
    fun pausadaNoSeCompleta() {
        val tarea = fija(setOf(0, 2)).copy(pausadaDesde = lunes, pausadaHasta = miercoles)
        assertEquals(Ventana.Pausada(miercoles), ventana(tarea, lunes, lunes))
        assertEquals(Ventana.Abierta, ventana(tarea, lunes.plusWeeks(1), lunes.plusWeeks(1)))
    }

    @Test
    fun unDiaQueNoTocaNoTieneVentana() {
        assertEquals(Ventana.NoToca, ventana(fija(setOf(0)), miercoles, miercoles))
        assertEquals(Ventana.NoToca, ventana(unica(lunes), miercoles, miercoles))
    }

    @Test
    fun hoyEsElDiaDeHermosilloAunqueElServidorEsteEnUtc() {
        val dosDeLaMananaEnUtc = Clock.fixed(Instant.parse("2026-12-07T02:00:00Z"), ZoneOffset.UTC)
        assertEquals(LocalDate.of(2026, 12, 6), fechaDeHoy(dosDeLaMananaEnUtc))
        assertEquals("19:00", horaDeAhora(dosDeLaMananaEnUtc))
        val ochoDeLaMananaEnUtc = Clock.fixed(Instant.parse("2026-12-07T08:00:00Z"), ZoneOffset.UTC)
        assertEquals(LocalDate.of(2026, 12, 7), fechaDeHoy(ochoDeLaMananaEnUtc))
    }
}
