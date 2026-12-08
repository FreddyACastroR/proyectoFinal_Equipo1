package mx.itson.hogarea.dominio.reglas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ValidacionesTest {
    private val hoy = LocalDate.of(2026, 12, 6)

    @Test
    fun elNacimientoNoPuedeSerFuturo() {
        assertEquals(MENSAJE_NACIMIENTO_FUTURO, problemaDeNacimiento(hoy.plusDays(1), hoy))
    }

    @Test
    fun hacenFaltaTreceAnosCumplidos() {
        assertEquals(MENSAJE_EDAD_MINIMA, problemaDeNacimiento(hoy, hoy))
        assertEquals(MENSAJE_EDAD_MINIMA, problemaDeNacimiento(LocalDate.of(2013, 12, 7), hoy))
        assertNull(problemaDeNacimiento(LocalDate.of(2013, 12, 6), hoy))
        assertEquals("Debes tener al menos 13 años para usar Hogarea.", MENSAJE_EDAD_MINIMA)
    }

    @Test
    fun elMaximoSonCientoVeinteAnos() {
        assertNull(problemaDeNacimiento(LocalDate.of(1906, 12, 6), hoy))
        assertEquals(MENSAJE_EDAD_MAXIMA, problemaDeNacimiento(LocalDate.of(1906, 12, 5), hoy))
    }

    @Test
    fun unaFechaNormalPasa() {
        assertNull(problemaDeNacimiento(LocalDate.of(2004, 3, 12), hoy))
    }
}
