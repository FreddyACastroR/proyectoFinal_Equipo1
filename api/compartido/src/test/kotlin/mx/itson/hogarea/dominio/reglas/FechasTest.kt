package mx.itson.hogarea.dominio.reglas

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class FechasTest {
    private val viernes = LocalDate.of(2026, 12, 4)

    @Test
    fun lunesDeLaSemana() {
        assertEquals(LocalDate.of(2026, 11, 30), lunesDe(viernes))
        assertEquals(LocalDate.of(2026, 11, 30), lunesDe(LocalDate.of(2026, 11, 30)))
        assertEquals(LocalDate.of(2026, 11, 30), lunesDe(LocalDate.of(2026, 12, 6)))
    }

    @Test
    fun tituloDelDiaSegunQueTanCercaEsta() {
        assertEquals("Hoy, viernes 4", tituloDia(viernes, viernes))
        assertEquals("Mañana, sábado 5", tituloDia(viernes.plusDays(1), viernes))
        assertEquals("Ayer, jueves 3", tituloDia(viernes.minusDays(1), viernes))
        assertEquals("Lunes 7 de diciembre", tituloDia(viernes.plusDays(3), viernes))
    }

    @Test
    fun etiquetaDelDia() {
        assertEquals("Hoy · viernes 4", etiquetaDia(viernes, hoy = viernes))
        assertEquals("Ayer", etiquetaDia(viernes.minusDays(1), corta = true, hoy = viernes))
        assertEquals("Lunes 30 de noviembre", etiquetaDia(LocalDate.of(2026, 11, 30), hoy = viernes))
    }

    @Test
    fun nombreDelMes() {
        assertEquals("Diciembre 2026", nombreMes(YearMonth.of(2026, 12)))
    }

    @Test
    fun diasEnTexto() {
        assertEquals("Lunes", textoDias(setOf(0)))
        assertEquals("Lunes y jueves", textoDias(setOf(3, 0)))
        assertEquals("Lunes, miércoles y viernes", textoDias(setOf(0, 2, 4)))
        assertEquals("", textoDias(emptySet()))
    }

    @Test
    fun enumerarNombres() {
        assertEquals("", enumerar(emptyList()))
        assertEquals("Ángel", enumerar(listOf("Ángel")))
        assertEquals("Ángel y Rubén", enumerar(listOf("Ángel", "Rubén")))
        assertEquals("Ángel, Rubén y André", enumerar(listOf("Ángel", "Rubén", "André")))
    }
}
