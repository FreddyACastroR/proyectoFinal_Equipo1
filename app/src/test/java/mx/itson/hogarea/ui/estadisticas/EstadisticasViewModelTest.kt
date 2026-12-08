package mx.itson.hogarea.ui.estadisticas

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.RepositorioTareas
import mx.itson.hogarea.dominio.repositorio.Resultado
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

private val angel = Persona("1", "Ángel Ruiz", "angel@correo.com")
private val ruben = Persona("2", "Rubén Soto", "ruben@correo.com")

private val nainari = Hogar(id = "a", nombre = "Casa Nainari", miembros = listOf(Miembro(angel, Permiso.ADMIN), Miembro(ruben)))
private val obregon = Hogar(id = "b", nombre = "Depa Obregón", miembros = listOf(Miembro(ruben, Permiso.ADMIN), Miembro(angel)))

private class SesionFalsa : RepositorioSesion {
    override val usuarioId = MutableStateFlow<String?>(angel.id)
    override val correo = angel.correo
    override val cargado = MutableStateFlow(true)
    override val despertando = MutableStateFlow(false)

    override suspend fun iniciar(correo: String, contrasena: String) = Resultado.Exito(Unit)

    override suspend fun registrar(nombre: String, genero: String, nacimiento: LocalDate?, correo: String, contrasena: String) =
        Resultado.Exito(Unit)

    override suspend fun recuperar(correo: String) = Resultado.Exito(Unit)

    override suspend fun verificarContrasena(contrasena: String) = Resultado.Exito(Unit)

    override suspend fun cerrar() = Unit
}

private class PerfilFalso : RepositorioPerfil {
    override val perfil = MutableStateFlow<Persona?>(angel)
    override val temaOscuro = MutableStateFlow<Boolean?>(null)
    override val hogarActivoId = MutableStateFlow<String?>("a")

    override fun cambiarTema(oscuro: Boolean) = Unit

    override fun elegirHogar(hogarId: String) = Unit

    override fun guardarRecordatorios(encendidos: Boolean) = Unit

    override suspend fun actualizar(nombre: String, genero: String, nacimiento: LocalDate?) = Resultado.Exito(Unit)
}

private class HogaresFalsos : RepositorioHogares {
    private val sinUso = Resultado.Error("sin uso")
    override val hogares = MutableStateFlow(listOf(nainari, obregon))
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

private class TareasFalsas : RepositorioTareas {
    private val hoy = fechaDeHoy()
    override val tareas = MutableStateFlow(emptyList<Tarea>())
    override val historial = MutableStateFlow(
        listOf(
            Completada("Barrer", "Sala", listOf(angel), 10, hoy, hogarId = "a"),
            Completada("Trastes", "Cocina", listOf(ruben), 10, hoy, hogarId = "b"),
            Completada("Basura", "Patio", listOf(ruben), 10, hoy, hogarId = "b"),
        ),
    )

    override suspend fun guardar(tarea: Tarea) = Resultado.Exito(Unit)

    override suspend fun eliminar(hogarId: String, tareaId: String) = Resultado.Exito(Unit)

    override suspend fun pausar(hogarId: String, tareaId: String, desde: LocalDate, hasta: LocalDate) = Resultado.Exito(Unit)

    override suspend fun reanudar(hogarId: String, tareaId: String) = Resultado.Exito(Unit)

    override suspend fun completar(hogarId: String, tareaId: String, fecha: LocalDate) = Resultado.Exito(Unit)

    override suspend fun desmarcar(hogarId: String, tareaId: String, fecha: LocalDate) = Resultado.Exito(Unit)
}

@OptIn(ExperimentalCoroutinesApi::class)
class EstadisticasViewModelTest {
    private val sesion = SesionFalsa()
    private val hogares = HogaresFalsos()
    private val tareas = TareasFalsas()

    @Before
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun limpiar() = Dispatchers.resetMain()

    private fun modelo() = EstadisticasViewModel(sesion, PerfilFalso(), hogares, tareas)

    private fun TestScope.observar(vm: EstadisticasViewModel): Job =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }

    private fun EstadisticasViewModel.moverFiltros() {
        elegirPestana(1)
        elegirHogar("b")
        elegirGranularidad(2)
        alternarVerTodas()
        elegirHogarDeTodos("b")
    }

    @Test
    fun empiezaEnElHogarActivoYPorMes() = runTest {
        val vm = modelo()
        observar(vm)
        val estado = vm.estado.value
        assertEquals(0, estado.pestana)
        assertEquals("Casa Nainari", estado.porHogar?.hogar)
        assertEquals(GRANULARIDAD_MES, estado.porHogar?.granularidad)
        assertEquals(1, estado.porHogar?.completadas)
        assertEquals(100, estado.porHogar?.cumplimiento)
        assertEquals(listOf(angel to 1, ruben to 0), estado.porHogar?.porMiembro)
        assertNull(estado.todos?.hogar)
        assertEquals(3, estado.todos?.completadas)
        assertEquals(2, estado.todos?.participas)
    }

    @Test
    fun losFiltrosSeConservanAlSalirYVolver() = runTest {
        val vm = modelo()
        val primera = observar(vm)
        vm.moverFiltros()
        primera.cancel()
        advanceTimeBy(10_000)

        observar(vm)
        tareas.historial.value = tareas.historial.value + Completada("Trapear", "Sala", listOf(ruben), 10, fechaDeHoy(), hogarId = "b")
        val estado = vm.estado.value
        assertEquals(1, estado.pestana)
        assertEquals("Depa Obregón", estado.porHogar?.hogar)
        assertEquals(2, estado.porHogar?.granularidad)
        assertEquals("${fechaDeHoy().year}", estado.porHogar?.periodo)
        assertTrue(estado.porHogar?.verTodas == true)
        assertEquals(3, estado.porHogar?.completadas)
        assertEquals("Depa Obregón", estado.todos?.hogar)
        assertEquals(3, estado.todos?.completadas)
    }

    @Test
    fun losFiltrosSeReinicianAlCambiarDeUsuario() = runTest {
        val vm = modelo()
        observar(vm)
        vm.moverFiltros()
        assertEquals(1, vm.estado.value.pestana)

        sesion.usuarioId.value = ruben.id
        val estado = vm.estado.value
        assertEquals(0, estado.pestana)
        assertEquals("Casa Nainari", estado.porHogar?.hogar)
        assertEquals(GRANULARIDAD_MES, estado.porHogar?.granularidad)
        assertFalse(estado.porHogar?.verTodas == true)
        assertNull(estado.todos?.hogar)
    }

    @Test
    fun sinHogaresNoHayEstadisticas() = runTest {
        hogares.hogares.value = emptyList()
        val vm = modelo()
        observar(vm)
        assertNull(vm.estado.value.porHogar)
        assertNull(vm.estado.value.todos)
    }
}
