package mx.itson.hogarea.ui.hogar

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.itson.hogarea.dominio.modelo.Habitacion
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Invitacion
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Predeterminada
import mx.itson.hogarea.dominio.repositorio.MENSAJE_SIN_CONEXION
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.ui.inicio.VistaTareas
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

private const val CODIGO = "DEPA-4K81"

@OptIn(ExperimentalCoroutinesApi::class)
class UnirseViewModelTest {
    private val ruben = Persona("ruben", "Rubén Díaz", "ruben@correo.com")
    private val depa = Hogar(id = "h2", nombre = "Depa Obregón", creadorId = "ruben", miembrosPuedenEditar = false)
    private val invitacion = Invitacion(CODIGO, "h2", "Depa Obregón", "Rubén", listOf(ruben), miembrosPuedenEditar = false)

    private val perfil = PerfilFalso()
    private val vista = VistaTareas()

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun crear(hogares: HogaresFalsos) = UnirseViewModel(hogares, perfil, vista)

    @Test
    fun elCodigoSeEscribeEnMayusculasYConNueveCaracteresComoMaximo() = runTest {
        val hogares = HogaresFalsos(busqueda = Resultado.Exito(invitacion))
        val viewModel = crear(hogares)

        viewModel.cambiarCodigo("depa-4k")
        advanceUntilIdle()
        assertEquals("DEPA-4K", viewModel.estado.value.codigo)
        assertTrue(hogares.buscados.isEmpty())
        assertNull(viewModel.estado.value.invitacion)
        assertFalse(viewModel.estado.value.puedeUnirse)

        viewModel.cambiarCodigo("depa-4k81xyz")
        advanceUntilIdle()
        assertEquals(CODIGO, viewModel.estado.value.codigo)
        assertEquals(listOf(CODIGO), hogares.buscados)
        assertEquals(invitacion, viewModel.estado.value.invitacion)
        assertTrue(viewModel.estado.value.puedeUnirse)

        viewModel.cambiarCodigo("DEPA-4K8")
        advanceUntilIdle()
        assertNull(viewModel.estado.value.invitacion)
        assertFalse(viewModel.estado.value.puedeUnirse)
    }

    @Test
    fun unCodigoInvalidoMuestraElErrorYNoDejaUnirse() = runTest {
        val hogares = HogaresFalsos(busqueda = Resultado.Error("Ese código no existe o ya venció.", "CODIGO_INVALIDO", 404))
        val viewModel = crear(hogares)
        var unido = false

        viewModel.cambiarCodigo("NADA-0000")
        advanceUntilIdle()
        assertEquals("Ese código no existe o ya venció.", viewModel.estado.value.error)
        assertNull(viewModel.estado.value.invitacion)
        assertFalse(viewModel.estado.value.buscando)
        assertFalse(viewModel.estado.value.puedeUnirse)

        viewModel.unirme { unido = true }
        advanceUntilIdle()
        assertTrue(hogares.unidos.isEmpty())
        assertFalse(unido)

        viewModel.cambiarCodigo("NADA-000")
        advanceUntilIdle()
        assertNull(viewModel.estado.value.error)
    }

    @Test
    fun sinConexionAlBuscarTambienSeExplica() = runTest {
        val viewModel = crear(HogaresFalsos(busqueda = Resultado.SinConexion))

        viewModel.cambiarCodigo(CODIGO)
        advanceUntilIdle()
        assertEquals(MENSAJE_SIN_CONEXION, viewModel.estado.value.error)
    }

    @Test
    fun siLaApiFallaAlUnirseMuestraElMensajeYHabilitaElBoton() = runTest {
        val hogares = HogaresFalsos(
            busqueda = Resultado.Exito(invitacion),
            union = Resultado.Error("Ya eres miembro de este hogar.", "YA_ES_MIEMBRO", 409),
        )
        val viewModel = crear(hogares)
        var unido = false

        viewModel.cambiarCodigo(CODIGO)
        viewModel.unirme { unido = true }
        advanceUntilIdle()

        assertEquals(listOf(CODIGO), hogares.unidos)
        assertFalse(unido)
        assertEquals("Ya eres miembro de este hogar.", viewModel.estado.value.mensaje)
        assertFalse(viewModel.estado.value.uniendo)
        assertTrue(viewModel.estado.value.puedeUnirse)
        assertTrue(perfil.elegidos.isEmpty())
        assertEquals("", vista.hogarId.value)

        viewModel.mensajeVisto()
        assertNull(viewModel.estado.value.mensaje)
    }

    @Test
    fun alUnirseDejaElHogarComoActivoYMuestraTodoSiNoPuedeEditar() = runTest {
        val hogares = HogaresFalsos(busqueda = Resultado.Exito(invitacion), union = Resultado.Exito("h2"), alUnirse = depa)
        val viewModel = crear(hogares)
        var unido = false

        viewModel.cambiarCodigo(CODIGO)
        viewModel.unirme { unido = true }
        advanceUntilIdle()

        assertEquals(listOf(CODIGO), hogares.unidos)
        assertTrue(unido)
        assertEquals(listOf("h2"), perfil.elegidos)
        assertEquals("h2", vista.hogarId.value)
        assertTrue(vista.todoElHogar.value)
        assertEquals(0L, currentTime)
    }

    @Test
    fun siElHogarPermiteEditarNoCambiaLaVista() = runTest {
        val hogares = HogaresFalsos(
            busqueda = Resultado.Exito(invitacion.copy(miembrosPuedenEditar = true)),
            union = Resultado.Exito("h2"),
            alUnirse = depa.copy(miembrosPuedenEditar = true),
        )
        val viewModel = crear(hogares)
        var unido = false

        viewModel.cambiarCodigo(CODIGO)
        viewModel.unirme { unido = true }
        advanceUntilIdle()

        assertTrue(unido)
        assertEquals(listOf("h2"), perfil.elegidos)
        assertEquals("", vista.hogarId.value)
        assertFalse(vista.todoElHogar.value)
    }

    @Test
    fun siElHogarTardaEnLlegarEsperaCincoSegundosYContinua() = runTest {
        val hogares = HogaresFalsos(busqueda = Resultado.Exito(invitacion), union = Resultado.Exito("h2"))
        val viewModel = crear(hogares)
        var unido = false

        viewModel.cambiarCodigo(CODIGO)
        viewModel.unirme { unido = true }
        assertFalse(unido)
        assertTrue(viewModel.estado.value.uniendo)
        advanceUntilIdle()

        assertTrue(unido)
        assertEquals(5_000L, currentTime)
        assertEquals(listOf("h2"), perfil.elegidos)
        assertEquals("h2", vista.hogarId.value)
    }
}

private class PerfilFalso : RepositorioPerfil {
    override val perfil = MutableStateFlow<Persona?>(null)
    override val temaOscuro = MutableStateFlow<Boolean?>(null)
    override val hogarActivoId = MutableStateFlow<String?>(null)
    val elegidos = mutableListOf<String>()

    override fun cambiarTema(oscuro: Boolean) = Unit

    override fun elegirHogar(hogarId: String) {
        elegidos += hogarId
        hogarActivoId.value = hogarId
    }

    override fun guardarRecordatorios(encendidos: Boolean) = Unit

    override suspend fun actualizar(nombre: String, genero: String, nacimiento: LocalDate?): Resultado<Unit> = Resultado.Exito(Unit)
}

private class HogaresFalsos(
    private val busqueda: Resultado<Invitacion>,
    private val union: Resultado<String> = Resultado.SinConexion,
    private val alUnirse: Hogar? = null,
) : RepositorioHogares {
    override val hogares = MutableStateFlow(emptyList<Hogar>())
    override val habitaciones = MutableStateFlow(emptyList<Habitacion>())
    override val predeterminadas = MutableStateFlow(emptyList<Predeterminada>())
    val buscados = mutableListOf<String>()
    val unidos = mutableListOf<String>()

    override suspend fun buscarInvitacion(codigo: String): Resultado<Invitacion> {
        buscados += codigo
        return busqueda
    }

    override suspend fun unirse(codigo: String): Resultado<String> {
        unidos += codigo
        if (union is Resultado.Exito && alUnirse != null) hogares.value += alUnirse
        return union
    }

    override suspend fun crear(nombre: String, puedenEditar: Boolean, icono: Int, color: Int, habitaciones: List<String>): Resultado<String> =
        Resultado.SinConexion

    override suspend fun actualizar(
        hogarId: String,
        nombre: String?,
        icono: Int?,
        color: Int?,
        miembrosPuedenEditar: Boolean?,
        recordatorios: Boolean?,
    ): Resultado<Unit> = Resultado.SinConexion

    override suspend fun generarCodigo(hogarId: String): Resultado<Unit> = Resultado.SinConexion

    override suspend fun cambiarPermiso(hogarId: String, usuarioId: String, permiso: Permiso): Resultado<Unit> = Resultado.SinConexion

    override suspend fun cambiarParentesco(hogarId: String, usuarioId: String, parentesco: String): Resultado<Unit> = Resultado.SinConexion

    override suspend fun sacar(hogarId: String, usuarioId: String): Resultado<Unit> = Resultado.SinConexion

    override suspend fun guardarHabitacion(habitacion: Habitacion): Resultado<Unit> = Resultado.SinConexion

    override suspend fun eliminarHabitacion(hogarId: String, id: String): Resultado<Unit> = Resultado.SinConexion

    override suspend fun agregarPredeterminada(hogarId: String, nombre: String, icono: String, habitacion: String): Resultado<Unit> =
        Resultado.SinConexion

    override suspend fun eliminarPredeterminada(hogarId: String, id: String): Resultado<Unit> = Resultado.SinConexion
}
