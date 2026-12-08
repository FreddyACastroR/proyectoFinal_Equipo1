package mx.itson.hogarea.ui.acceso

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.ui.inicio.VistaTareas
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CargandoViewModelTest {
    private val sesion = SesionFalsa()
    private val casa = Hogar(id = "a", nombre = "Casa Nainari")
    private val vistos = mutableListOf<CargandoUiState>()

    @Before
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun limpiar() = Dispatchers.resetMain()

    private fun TestScope.modelo(enCache: List<Hogar> = emptyList()): Pair<CargandoViewModel, HogaresFalsos> {
        val hogares = HogaresFalsos(enCache)
        val vm = CargandoViewModel(sesion, hogares, VistaTareas())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect { vistos += it } }
        return vm to hogares
    }

    @Test
    fun noDecideMientrasElServidorNoResponde() = runTest {
        val (vm, _) = modelo()
        assertNull(vm.estado.value.destino)
        advanceTimeBy(60_000)
        assertNull(vm.estado.value.destino)
        assertTrue(vm.estado.value.tardando)
    }

    @Test
    fun nuncaMandaABienvenidaAQuienSiTieneHogares() = runTest {
        val (vm, hogares) = modelo()
        advanceTimeBy(15_000)
        hogares.hogares.value = listOf(casa)
        sesion.hogaresEnServidor.value = 2
        assertEquals(DestinoAcceso.MIS_TAREAS, vm.estado.value.destino)
        assertTrue(vistos.none { it.destino == DestinoAcceso.BIENVENIDA })
    }

    @Test
    fun elServidorDiceQueHayHogaresAntesDeQueLleguenALaCache() = runTest {
        val (vm, _) = modelo()
        sesion.hogaresEnServidor.value = 2
        assertEquals(DestinoAcceso.MIS_TAREAS, vm.estado.value.destino)
        assertTrue(vistos.none { it.destino == DestinoAcceso.BIENVENIDA })
    }

    @Test
    fun vaABienvenidaSoloCuandoElServidorConfirmaQueNoHayHogares() = runTest {
        val (vm, _) = modelo()
        assertNull(vm.estado.value.destino)
        sesion.hogaresEnServidor.value = 0
        assertEquals(DestinoAcceso.BIENVENIDA, vm.estado.value.destino)
    }

    @Test
    fun conHogaresGuardadosAbreMisTareasAunSinRespuestaDelServidor() = runTest {
        val (vm, _) = modelo(enCache = listOf(casa))
        assertEquals(DestinoAcceso.MIS_TAREAS, vm.estado.value.destino)
    }

    @Test
    fun siTardaAvisaYDejaCerrarSesion() = runTest {
        val (vm, _) = modelo()
        assertFalse(vm.estado.value.tardando)
        advanceTimeBy(CargandoViewModel.ESPERA_ANTES_DE_AVISAR + 1)
        assertTrue(vm.estado.value.tardando)
        var terminado = false
        vm.cerrarSesion { terminado = true }
        assertTrue(sesion.cerrada)
        assertTrue(terminado)
        assertNull(vm.estado.value.destino)
    }
}
