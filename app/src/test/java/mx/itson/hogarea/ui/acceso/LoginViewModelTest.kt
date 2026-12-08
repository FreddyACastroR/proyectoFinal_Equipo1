package mx.itson.hogarea.ui.acceso

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.itson.hogarea.datos.huella.AlmacenHuella
import mx.itson.hogarea.datos.huella.Credenciales
import mx.itson.hogarea.datos.huella.Vinculacion
import mx.itson.hogarea.dominio.modelo.Habitacion
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Invitacion
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Predeterminada
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.Resultado
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import javax.crypto.Cipher

private const val CREDENCIALES_MALAS = "Correo o contraseña incorrectos. Revisa e inténtalo de nuevo."

internal class SesionFalsa(var resultado: Resultado<Unit> = Resultado.Exito(Unit)) : RepositorioSesion {
    override val usuarioId = MutableStateFlow<String?>(null)
    override val correo = ""
    override val cargado = MutableStateFlow(true)
    override val despertando = MutableStateFlow(false)
    override val hogaresEnServidor = MutableStateFlow<Int?>(null)
    val inicios = mutableListOf<Pair<String, String>>()
    val registros = mutableListOf<LocalDate?>()
    var cerrada = false

    override suspend fun iniciar(correo: String, contrasena: String): Resultado<Unit> {
        inicios += correo to contrasena
        return resultado
    }

    override suspend fun registrar(nombre: String, genero: String, nacimiento: LocalDate?, correo: String, contrasena: String): Resultado<Unit> {
        registros += nacimiento
        return resultado
    }

    override suspend fun recuperar(correo: String) = resultado

    override suspend fun verificarContrasena(contrasena: String) = resultado

    override suspend fun cerrar() {
        cerrada = true
        usuarioId.value = null
        hogaresEnServidor.value = null
    }
}

internal class HogaresFalsos(lista: List<Hogar> = emptyList()) : RepositorioHogares {
    private val sinUso = Resultado.Error("sin uso")
    override val hogares = MutableStateFlow(lista)
    override val habitaciones = MutableStateFlow(emptyList<Habitacion>())
    override val predeterminadas = MutableStateFlow(emptyList<Predeterminada>())

    override suspend fun crear(nombre: String, puedenEditar: Boolean, icono: Int, color: Int, habitaciones: List<String>): Resultado<String> = sinUso

    override suspend fun buscarInvitacion(codigo: String): Resultado<Invitacion> = sinUso

    override suspend fun unirse(codigo: String): Resultado<String> = sinUso

    override suspend fun actualizar(
        hogarId: String,
        nombre: String?,
        icono: Int?,
        color: Int?,
        miembrosPuedenEditar: Boolean?,
        recordatorios: Boolean?,
    ): Resultado<Unit> = sinUso

    override suspend fun generarCodigo(hogarId: String): Resultado<Unit> = sinUso

    override suspend fun cambiarPermiso(hogarId: String, usuarioId: String, permiso: Permiso): Resultado<Unit> = sinUso

    override suspend fun cambiarParentesco(hogarId: String, usuarioId: String, parentesco: String): Resultado<Unit> = sinUso

    override suspend fun sacar(hogarId: String, usuarioId: String): Resultado<Unit> = sinUso

    override suspend fun guardarHabitacion(habitacion: Habitacion): Resultado<Unit> = sinUso

    override suspend fun eliminarHabitacion(hogarId: String, id: String): Resultado<Unit> = sinUso

    override suspend fun agregarPredeterminada(hogarId: String, nombre: String, icono: String, habitacion: String): Resultado<Unit> = sinUso

    override suspend fun eliminarPredeterminada(hogarId: String, id: String): Resultado<Unit> = sinUso
}

private class BovedaFalsa(
    override var vinculada: Vinculacion? = null,
    private val contrasena: String = "",
    var llaveInvalidada: Boolean = false,
) : AlmacenHuella {
    override fun disponible() = true

    override fun cifradorParaGuardar(): Cipher = Cipher.getInstance("AES/GCM/NoPadding")

    override fun guardar(cifrador: Cipher, uid: String, nombre: String, correo: String, contrasena: String) {
        vinculada = Vinculacion(uid, nombre, correo)
    }

    override fun cifradorParaLeer(): Cipher? {
        if (llaveInvalidada) {
            borrar()
            return null
        }
        return vinculada?.let { Cipher.getInstance("AES/GCM/NoPadding") }
    }

    override fun leer(cifrador: Cipher) = Credenciales(vinculada?.correo.orEmpty(), contrasena)

    override fun borrar() {
        vinculada = null
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val sesion = SesionFalsa()
    private val destinos = mutableListOf<DestinoAcceso>()
    private val deAngel = Vinculacion("1", "Ángel", "angel@correo.com")

    @Before
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun limpiar() = Dispatchers.resetMain()

    private fun modelo(hogares: List<Hogar> = emptyList(), boveda: AlmacenHuella = BovedaFalsa()) =
        LoginViewModel(sesion, HogaresFalsos(hogares), boveda)

    private fun LoginViewModel.escribir(correo: String, contrasena: String) {
        cambiarCorreo(correo)
        cambiarContrasena(contrasena)
    }

    @Test
    fun empiezaVacioYSinBotonDeHuella() {
        val estado = modelo().estado.value
        assertEquals("", estado.correo)
        assertEquals("", estado.contrasena)
        assertNull(estado.huellaDe)
    }

    @Test
    fun conCorreoInvalidoNoLlamaAlServidor() = runTest {
        val vm = modelo()
        vm.escribir("angel", "hogarea123")
        vm.entrar { destinos += it }
        assertTrue(vm.estado.value.errorCorreo)
        assertTrue(sesion.inicios.isEmpty())
        assertTrue(destinos.isEmpty())
        vm.cambiarCorreo("angel@correo.com")
        assertFalse(vm.estado.value.errorCorreo)
    }

    @Test
    fun conCredencialesMalasMuestraElMensajeYNoNavega() = runTest {
        sesion.resultado = Resultado.Error(CREDENCIALES_MALAS, "CREDENCIALES")
        val vm = modelo()
        vm.escribir("angel@correo.com", "otra12345")
        vm.entrar { destinos += it }
        assertEquals(CREDENCIALES_MALAS, vm.estado.value.error)
        assertFalse(vm.estado.value.entrando)
        assertTrue(destinos.isEmpty())
    }

    @Test
    fun sinHogaresEnElServidorVaALaBienvenida() = runTest {
        sesion.hogaresEnServidor.value = 0
        val vm = modelo()
        vm.escribir("angel@correo.com", "hogarea123")
        vm.entrar { destinos += it }
        assertEquals(listOf(DestinoAcceso.BIENVENIDA), destinos)
        assertEquals(listOf("angel@correo.com" to "hogarea123"), sesion.inicios)
    }

    @Test
    fun conHogaresVaAMisTareas() = runTest {
        sesion.hogaresEnServidor.value = 2
        val vm = modelo(hogares = listOf(Hogar(id = "a", nombre = "Casa Nainari")))
        vm.escribir("angel@correo.com", "hogarea123")
        vm.entrar { destinos += it }
        assertEquals(listOf(DestinoAcceso.MIS_TAREAS), destinos)
    }

    @Test
    fun siElServidorAunNoRespondeNoVaALaBienvenidaSinoALaCarga() = runTest {
        val vm = modelo()
        vm.escribir("freddy@correo.com", "hogarea123")
        vm.entrar { destinos += it }
        assertEquals(listOf(DestinoAcceso.CARGANDO), destinos)
    }

    @Test
    fun elDestinoSoloEsBienvenidaCuandoElServidorDiceQueNoHayHogares() {
        assertEquals(DestinoAcceso.CARGANDO, destinoCon(hogaresEnServidor = null, hayEnCache = false))
        assertEquals(DestinoAcceso.MIS_TAREAS, destinoCon(hogaresEnServidor = null, hayEnCache = true))
        assertEquals(DestinoAcceso.MIS_TAREAS, destinoCon(hogaresEnServidor = 2, hayEnCache = false))
        assertEquals(DestinoAcceso.BIENVENIDA, destinoCon(hogaresEnServidor = 0, hayEnCache = false))
    }

    @Test
    fun laHuellaEntraALaCuentaQueLaEncendio() = runTest {
        val vm = modelo(hogares = listOf(Hogar(id = "a", nombre = "Casa Nainari")), boveda = BovedaFalsa(deAngel, "hogarea123"))
        sesion.hogaresEnServidor.value = 1
        assertEquals("Ángel", vm.estado.value.huellaDe)
        vm.entrarConHuella()
        val cifrador = vm.estado.value.cifrador
        assertNotNull(cifrador)
        vm.huellaLeida(cifrador!!) { destinos += it }
        assertEquals(listOf("angel@correo.com" to "hogarea123"), sesion.inicios)
        assertEquals(listOf(DestinoAcceso.MIS_TAREAS), destinos)
        assertNull(vm.estado.value.cifrador)
    }

    @Test
    fun laHuellaNoEntraSiElCorreoEscritoEsDeOtraCuenta() = runTest {
        val vm = modelo(boveda = BovedaFalsa(deAngel, "hogarea123"))
        vm.cambiarCorreo("ruben@correo.com")
        vm.entrarConHuella()
        assertNull(vm.estado.value.cifrador)
        assertEquals(
            "La huella de este dispositivo está ligada a la cuenta de Ángel. Para entrar con otra cuenta usa su contraseña.",
            vm.estado.value.error,
        )
        assertTrue(sesion.inicios.isEmpty())
        vm.cambiarCorreo("")
        assertNull(vm.estado.value.error)
        vm.entrarConHuella()
        assertNotNull(vm.estado.value.cifrador)
    }

    @Test
    fun laHuellaEntraSiElCorreoEscritoEsElDeLaCuentaLigada() = runTest {
        val vm = modelo(boveda = BovedaFalsa(deAngel, "hogarea123"))
        vm.cambiarCorreo(" Angel@Correo.com ")
        vm.entrarConHuella()
        assertNotNull(vm.estado.value.cifrador)
        assertNull(vm.estado.value.error)
    }

    @Test
    fun siLaLlaveQuedoInvalidadaAvisaYQuitaElBoton() = runTest {
        val vm = modelo(boveda = BovedaFalsa(deAngel, "hogarea123", llaveInvalidada = true))
        vm.entrarConHuella()
        assertNull(vm.estado.value.cifrador)
        assertNull(vm.estado.value.huellaDe)
        assertEquals(LoginViewModel.HUELLA_NUEVA, vm.estado.value.mensaje)
        assertTrue(sesion.inicios.isEmpty())
    }

    @Test
    fun siLaContrasenaCambioBorraLaVinculacion() = runTest {
        sesion.resultado = Resultado.Error(CREDENCIALES_MALAS, "CREDENCIALES")
        val boveda = BovedaFalsa(deAngel, "vieja1234")
        val vm = modelo(boveda = boveda)
        vm.entrarConHuella()
        vm.huellaLeida(vm.estado.value.cifrador!!) { destinos += it }
        assertNull(boveda.vinculada)
        assertNull(vm.estado.value.huellaDe)
        assertEquals(LoginViewModel.HUELLA_VENCIDA, vm.estado.value.mensaje)
        assertTrue(destinos.isEmpty())
    }

    @Test
    fun sinConexionConservaLaVinculacion() = runTest {
        sesion.resultado = Resultado.SinConexion
        val boveda = BovedaFalsa(deAngel, "hogarea123")
        val vm = modelo(boveda = boveda)
        vm.entrarConHuella()
        vm.huellaLeida(vm.estado.value.cifrador!!) { destinos += it }
        assertEquals(deAngel, boveda.vinculada)
        assertEquals("Ángel", vm.estado.value.huellaDe)
        assertNotNull(vm.estado.value.mensaje)
    }
}
