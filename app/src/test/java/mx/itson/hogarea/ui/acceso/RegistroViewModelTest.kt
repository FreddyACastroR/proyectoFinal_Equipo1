package mx.itson.hogarea.ui.acceso

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.itson.hogarea.dominio.reglas.MENSAJE_EDAD_MAXIMA
import mx.itson.hogarea.dominio.reglas.MENSAJE_NACIMIENTO_FUTURO
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class RegistroViewModelTest {
    private val hoy = LocalDate.of(2026, 12, 6)
    private val sesion = SesionFalsa()

    @Before
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun limpiar() = Dispatchers.resetMain()

    private fun lleno(nacimiento: LocalDate?) = RegistroViewModel(sesion) { hoy }.apply {
        cambiarNombre("Lía Fierro")
        cambiarCorreo("lia@correo.com")
        cambiarContrasena("hogarea123")
        cambiarConfirmar("hogarea123")
        cambiarTerminos(true)
        cambiarNacimiento(nacimiento)
    }

    @Test
    fun elCalendarioVaDeHaceCientoVeinteAnosAHoy() {
        val estado = lleno(null).estado.value
        assertEquals(hoy, estado.hoy)
        assertEquals(LocalDate.of(1906, 12, 6), estado.nacimientoMasAntiguo)
        assertNull(estado.errorNacimiento)
        assertFalse(estado.puedeCrear)
    }

    @Test
    fun unaFechaFuturaNoDejaCrearLaCuenta() = runTest {
        val vm = lleno(hoy.plusDays(1))
        assertEquals(MENSAJE_NACIMIENTO_FUTURO, vm.estado.value.errorNacimiento)
        assertFalse(vm.estado.value.puedeCrear)
        vm.crearCuenta { }
        assertTrue(sesion.registros.isEmpty())
    }

    @Test
    fun conMenosDeTreceAnosExplicaPorQueNo() = runTest {
        val vm = lleno(LocalDate.of(2013, 12, 7))
        assertEquals("Debes tener al menos 13 años para usar Hogarea.", vm.estado.value.errorNacimiento)
        assertFalse(vm.estado.value.puedeCrear)
        vm.crearCuenta { }
        assertTrue(sesion.registros.isEmpty())
    }

    @Test
    fun conMasDeCientoVeinteAnosTampoco() {
        val vm = lleno(LocalDate.of(1906, 12, 5))
        assertEquals(MENSAJE_EDAD_MAXIMA, vm.estado.value.errorNacimiento)
        assertFalse(vm.estado.value.puedeCrear)
    }

    @Test
    fun conTreceAnosCumplidosCreaLaCuenta() = runTest {
        val nacimiento = LocalDate.of(2013, 12, 6)
        val vm = lleno(nacimiento)
        assertNull(vm.estado.value.errorNacimiento)
        assertTrue(vm.estado.value.puedeCrear)
        var creada = false
        vm.crearCuenta { creada = true }
        assertEquals(listOf<LocalDate?>(nacimiento), sesion.registros)
        assertTrue(creada)
    }
}
