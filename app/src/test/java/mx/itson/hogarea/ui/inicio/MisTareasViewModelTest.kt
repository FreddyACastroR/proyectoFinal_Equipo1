package mx.itson.hogarea.ui.inicio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Habitacion
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Invitacion
import mx.itson.hogarea.dominio.modelo.Miembro
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Predeterminada
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.RepositorioTareas
import mx.itson.hogarea.dominio.repositorio.Resultado
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MisTareasViewModelTest {
    private val hoy = LocalDate.of(2026, 12, 9)
    private val inicio = LocalDate.of(2026, 11, 2)

    private val angel = Persona("angel", "Ángel Soto", "angel@correo.com")
    private val ruben = Persona("ruben", "Rubén Díaz", "ruben@correo.com")

    private val casa = Hogar(
        id = "h1",
        nombre = "Casa Nainari",
        creadorId = "angel",
        miembros = listOf(Miembro(angel, Permiso.ADMIN), Miembro(ruben)),
        miembrosPuedenEditar = true,
    )
    private val depa = Hogar(
        id = "h2",
        nombre = "Depa Obregón",
        creadorId = "ruben",
        miembros = listOf(Miembro(ruben, Permiso.ADMIN), Miembro(angel)),
        miembrosPuedenEditar = false,
    )

    private fun tarea(id: String, hogar: Hogar, quien: Persona, dias: Set<Int>) =
        Tarea(id, "Tarea $id", hogar.nombre, "Sala", listOf(quien), dias = dias, fechaInicio = inicio, hogarId = hogar.id)

    private val tareas = listOf(
        tarea("t1", casa, angel, setOf(0, 2, 4)),
        tarea("t2", casa, ruben, setOf(2)),
        tarea("t3", depa, angel, setOf(2)),
        tarea("t4", depa, ruben, setOf(2)),
    )

    private val perfil = PerfilFalso(angel)
    private val vista = VistaTareas()
    private val repositorioTareas = TareasFalsas(tareas)

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun TestScope.crear(): MisTareasViewModel {
        val viewModel = MisTareasViewModel(
            sesion = SesionFalsa("angel"),
            perfil = perfil,
            hogares = HogaresFalsos(listOf(casa, depa)),
            tareas = repositorioTareas,
            vistaTareas = vista,
            fechaActual = { hoy },
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.estado.collect {} }
        advanceUntilIdle()
        return viewModel
    }

    private fun MisTareasViewModel.ids(): List<String> = estado.value.turnos.map { it.tarea.id }.sorted()

    @Test
    fun alAbrirMuestraMisTareasDeHoyEnTodosMisHogares() = runTest {
        val viewModel = crear()
        val estado = viewModel.estado.value

        assertFalse(estado.cargando)
        assertEquals(angel, estado.yo)
        assertEquals(listOf(casa, depa), estado.hogares)
        assertEquals("", estado.hogarId)
        assertFalse(estado.todoElHogar)
        assertEquals(hoy, estado.dia)
        assertEquals(listOf("t1", "t3"), viewModel.ids())
        assertEquals(2, estado.total)
        assertEquals(0, estado.completadas)
        assertTrue(estado.puedeCrear)
        assertFalse(estado.soloLectura)
    }

    @Test
    fun todoElHogarMuestraTambienLasDeLosDemas() = runTest {
        val viewModel = crear()

        viewModel.verTodoElHogar(true)
        advanceUntilIdle()
        assertTrue(viewModel.estado.value.todoElHogar)
        assertTrue(vista.todoElHogar.value)
        assertEquals(listOf("t1", "t2", "t3", "t4"), viewModel.ids())

        viewModel.verTodoElHogar(false)
        advanceUntilIdle()
        assertEquals(listOf("t1", "t3"), viewModel.ids())
    }

    @Test
    fun elegirUnHogarFiltraSusTareasYLoDejaComoActivo() = runTest {
        val viewModel = crear()

        viewModel.elegirHogar("h2")
        advanceUntilIdle()
        assertEquals("h2", viewModel.estado.value.hogarId)
        assertEquals("h2", vista.hogarId.value)
        assertEquals(listOf("h2"), perfil.elegidos)
        assertEquals(listOf("t3"), viewModel.ids())
        assertTrue(viewModel.estado.value.soloLectura)
        assertFalse(viewModel.estado.value.puedeCrear)

        viewModel.verTodoElHogar(true)
        advanceUntilIdle()
        assertEquals(listOf("t3", "t4"), viewModel.ids())

        viewModel.elegirHogar("h1")
        advanceUntilIdle()
        assertEquals(listOf("t1", "t2"), viewModel.ids())
        assertFalse(viewModel.estado.value.soloLectura)
        assertTrue(viewModel.estado.value.puedeCrear)
    }

    @Test
    fun todosMisHogaresNoCambiaElHogarActivo() = runTest {
        val viewModel = crear()
        viewModel.elegirHogar("h2")
        viewModel.elegirHogar("")
        advanceUntilIdle()

        assertEquals("", viewModel.estado.value.hogarId)
        assertEquals(listOf("h2"), perfil.elegidos)
        assertEquals(listOf("t1", "t3"), viewModel.ids())
        assertTrue(viewModel.estado.value.puedeCrear)
        assertFalse(viewModel.estado.value.soloLectura)
    }

    @Test
    fun losPuntosDeLaSemanaSalenDelEstadoYSiguenAlFiltro() = runTest {
        val viewModel = crear()
        val lunes = LocalDate.of(2026, 12, 7)

        val dias = viewModel.estado.value.diasConTareas
        assertTrue(listOf(lunes, hoy, lunes.plusDays(4), lunes.minusDays(7), lunes.plusDays(7)).all { it in dias })
        assertFalse(lunes.plusDays(1) in dias)
        assertFalse(lunes.plusDays(14) in dias)

        viewModel.elegirHogar("h2")
        advanceUntilIdle()
        assertEquals(setOf(hoy.minusDays(7), hoy, hoy.plusDays(7)), viewModel.estado.value.diasConTareas)

        viewModel.cambiarSemana(1)
        viewModel.elegirDia(4)
        advanceUntilIdle()
        assertEquals(LocalDate.of(2026, 12, 18), viewModel.estado.value.dia)
        assertEquals(4, viewModel.estado.value.diaDeSemana)
        assertEquals(setOf(hoy, hoy.plusDays(7), hoy.plusDays(14)), viewModel.estado.value.diasConTareas)
        assertTrue(viewModel.ids().isEmpty())
    }

    @Test
    fun elProgresoCuentaLasCompletadasYNoLasPausadas() = runTest {
        val viewModel = crear()

        repositorioTareas.historial.value = listOf(
            Completada("Tarea t1", "Sala", listOf(angel), 10, hoy, "h1", "t1", hoy, completadaPor = "angel"),
        )
        advanceUntilIdle()
        assertEquals(1, viewModel.estado.value.completadas)
        assertEquals(2, viewModel.estado.value.total)

        repositorioTareas.tareas.value = tareas.map { if (it.id == "t3") it.copy(pausadaHasta = hoy.plusDays(3)) else it }
        advanceUntilIdle()
        assertEquals(1, viewModel.estado.value.completadas)
        assertEquals(1, viewModel.estado.value.total)
        assertEquals(listOf("t1", "t3"), viewModel.ids())
    }
}

private class SesionFalsa(uid: String?) : RepositorioSesion {
    override val usuarioId = MutableStateFlow(uid)
    override val correo = ""
    override val cargado = MutableStateFlow(true)
    override val despertando = MutableStateFlow(false)

    override suspend fun iniciar(correo: String, contrasena: String): Resultado<Unit> = Resultado.Exito(Unit)

    override suspend fun registrar(
        nombre: String,
        genero: String,
        nacimiento: LocalDate?,
        correo: String,
        contrasena: String,
    ): Resultado<Unit> = Resultado.Exito(Unit)

    override suspend fun recuperar(correo: String): Resultado<Unit> = Resultado.Exito(Unit)

    override suspend fun verificarContrasena(contrasena: String): Resultado<Unit> = Resultado.Exito(Unit)

    override suspend fun cerrar() = Unit
}

private class PerfilFalso(persona: Persona?) : RepositorioPerfil {
    override val perfil = MutableStateFlow(persona)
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

private class HogaresFalsos(lista: List<Hogar>) : RepositorioHogares {
    override val hogares = MutableStateFlow(lista)
    override val habitaciones = MutableStateFlow(emptyList<Habitacion>())
    override val predeterminadas = MutableStateFlow(emptyList<Predeterminada>())

    override suspend fun crear(nombre: String, puedenEditar: Boolean, icono: Int, color: Int, habitaciones: List<String>): Resultado<String> =
        Resultado.SinConexion

    override suspend fun buscarInvitacion(codigo: String): Resultado<Invitacion> = Resultado.SinConexion

    override suspend fun unirse(codigo: String): Resultado<String> = Resultado.SinConexion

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

private class TareasFalsas(lista: List<Tarea>) : RepositorioTareas {
    override val tareas = MutableStateFlow(lista)
    override val historial = MutableStateFlow(emptyList<Completada>())

    override suspend fun guardar(tarea: Tarea): Resultado<Unit> = Resultado.Exito(Unit)

    override suspend fun eliminar(hogarId: String, tareaId: String): Resultado<Unit> = Resultado.Exito(Unit)

    override suspend fun pausar(hogarId: String, tareaId: String, desde: LocalDate, hasta: LocalDate): Resultado<Unit> =
        Resultado.Exito(Unit)

    override suspend fun reanudar(hogarId: String, tareaId: String): Resultado<Unit> = Resultado.Exito(Unit)

    override suspend fun completar(hogarId: String, tareaId: String, fecha: LocalDate): Resultado<Unit> = Resultado.Exito(Unit)

    override suspend fun desmarcar(hogarId: String, tareaId: String, fecha: LocalDate): Resultado<Unit> = Resultado.Exito(Unit)
}
