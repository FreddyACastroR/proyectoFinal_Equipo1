package mx.itson.hogarea.dominio.reglas

import mx.itson.hogarea.dominio.modelo.Predeterminada
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogoTest {
    @Test
    fun cadaPredeterminadaTieneUnSoloIconoYEsValido() {
        assertEquals(catalogoPredeterminadas.size, catalogoPredeterminadas.map { it.nombre }.distinct().size)
        assertTrue(catalogoPredeterminadas.all { it.icono in iconosTarea && it.habitacion in habitacionesSugeridas })
    }

    @Test
    fun barrerSiempreEsEscoba() {
        val barrer = catalogoPredeterminadas.filter { it.nombre.startsWith("Barrer") }
        assertEquals(3, barrer.size)
        assertTrue(barrer.all { it.icono == "escoba" })
        assertEquals("escoba", iconoDePredeterminada("barrer la sala"))
    }

    @Test
    fun lasDelHogarTienenPrioridadYLasDesconocidasUsanElIconoGeneral() {
        val delHogar = listOf(Predeterminada("Pasear al perro", "mascota", "Patio"))
        assertEquals("mascota", iconoDePredeterminada("Pasear al perro", delHogar))
        assertEquals(ICONO_TAREA, iconoDePredeterminada("Pasear al perro"))
    }

    @Test
    fun codigosDeInvitacion() {
        val codigo = nuevoCodigo("Depa Obregón")
        assertTrue(codigo.startsWith("DEPA-"))
        assertTrue(codigoValido(codigo))
        assertTrue(codigoValido(nuevoCodigo("Ñu")))
        assertFalse(codigoValido("CASA7Q29"))
    }

    @Test
    fun correosYContrasenas() {
        assertTrue(correoValido(" angel@correo.com "))
        assertFalse(correoValido("angel@correo"))
        assertTrue(contrasenaValida("hogarea123"))
        assertFalse(contrasenaValida("hogarea"))
    }
}
