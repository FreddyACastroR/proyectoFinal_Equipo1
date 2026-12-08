package mx.itson.hogarea.ui.extras

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.itson.hogarea.dominio.modelo.Aviso
import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.modelo.TipoAviso
import mx.itson.hogarea.dominio.repositorio.RepositorioAvisos
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioTareas
import mx.itson.hogarea.dominio.repositorio.Resultado
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

private val hoy: LocalDate = LocalDate.of(2026, 12, 7)
private val angel = Persona("angel", "Ángel López", "angel@correo.com")
private val ruben = Persona("ruben", "Rubén Soto", "ruben@correo.com")

private class AvisosFalsos : RepositorioAvisos {
    override val avisos = MutableStateFlow(emptyList<Aviso>())
}

private class PerfilFalso : RepositorioPerfil {
    override val perfil = MutableStateFlow<Persona?>(angel)
    override val temaOscuro = MutableStateFlow<Boolean?>(null)
    override val hogarActivoId = MutableStateFlow<String?>(null)

    override fun cambiarTema(oscuro: Boolean) = Unit
    override fun elegirHogar(hogarId: String) = Unit
    override fun guardarRecordatorios(encendidos: Boolean) = Unit
    override suspend fun actualizar(nombre: String, genero: String, nacimiento: LocalDate?): Resultado<Unit> = Resultado.Exito(Unit)
}

private class TareasFalsas : RepositorioTareas {
    override val tareas = MutableStateFlow(emptyList<Tarea>())
    override val historial = MutableStateFlow(emptyList<Completada>())

    override suspend fun guardar(tarea: Tarea): Resultado<Unit> = Resultado.Exito(Unit)
    override suspend fun eliminar(hogarId: String, tareaId: String): Resultado<Unit> = Resultado.Exito(Unit)
    override suspend fun pausar(hogarId: String, tareaId: String, desde: LocalDate, hasta: LocalDate): Resultado<Unit> = Resultado.Exito(Unit)
    override suspend fun reanudar(hogarId: String, tareaId: String): Resultado<Unit> = Resultado.Exito(Unit)
    override suspend fun completar(hogarId: String, tareaId: String, fecha: LocalDate): Resultado<Unit> = Resultado.Exito(Unit)
    override suspend fun desmarcar(hogarId: String, tareaId: String, fecha: LocalDate): Resultado<Unit> = Resultado.Exito(Unit)
}

@OptIn(ExperimentalCoroutinesApi::class)
class NotificacionesViewModelTest {
    private val avisos = AvisosFalsos()
    private val perfil = PerfilFalso()
    private val tareas = TareasFalsas()

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun TestScope.crear(): NotificacionesViewModel {
        val vm = NotificacionesViewModel(avisos, perfil, tareas) { hoy }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        return vm
    }

    private fun tarea(id: String, nombre: String, asignados: List<Persona>, fecha: LocalDate = hoy) = Tarea(
        id = id,
        nombre = nombre,
        hogar = "Casa Nainari",
        habitacion = "Cocina",
        asignados = asignados,
        recurrencia = "Una sola vez",
        fecha = fecha,
        hogarId = "casa",
    )

    @Test
    fun agrupaLosAvisosPorDiaConSuHoraYSuIcono() = runTest {
        avisos.avisos.value = listOf(
            Aviso("a1", TipoAviso.UNION, "André se unió a Casa Nainari", "Ya puede recibir tareas", creadoEn = hoy.minusDays(1).atTime(18, 2)),
            Aviso("a2", TipoAviso.ASIGNADA, "Te asignaron: Lavar los trastes", "Casa Nainari", "trastes", "casa", hoy.atTime(9, 5)),
            Aviso("a3", TipoAviso.COMPLETADA, "Rubén completó: Barrer la sala", "Casa Nainari", "escoba", "casa", hoy.atTime(11, 30)),
            Aviso("a4", TipoAviso.SALIDA, "Rubén salió de Depa Obregón", "Depa Obregón", creadoEn = hoy.minusDays(5).atTime(7, 0)),
        )
        val estado = crear().estado.value

        assertEquals(listOf("Hoy", "Ayer", "Miércoles 2 de diciembre"), estado.grupos.map { it.dia })
        assertEquals(listOf("a3", "a2"), estado.grupos[0].avisos.map { it.id })
        assertEquals(listOf("11:30", "9:05"), estado.grupos[0].avisos.map { it.hora })
        assertEquals(listOf("escoba", "trastes"), estado.grupos[0].avisos.map { it.icono })
        val union = estado.grupos[1].avisos.single()
        assertEquals("", union.icono)
        assertEquals(TipoAviso.UNION, union.tipo)
        assertEquals("18:02", union.hora)
    }

    @Test
    fun elRecordatorioUsaMiPrimerTurnoPendienteDeHoy() = runTest {
        tareas.tareas.value = listOf(
            tarea("t1", "Barrer la sala", listOf(ruben)),
            tarea("t2", "Lavar los trastes", listOf(angel)),
            tarea("t3", "Sacar la basura", listOf(angel)),
            tarea("t4", "Regar las plantas", listOf(angel), fecha = hoy.plusDays(1)),
        )
        tareas.historial.value = listOf(
            Completada("Lavar los trastes", "Cocina", listOf(angel), 10, hoy, "casa", "t2", hoy),
        )
        val vm = crear()

        assertEquals("Te toca: Sacar la basura", vm.estado.value.tituloRecordatorio)
        assertEquals("Casa Nainari · hoy lunes", vm.estado.value.textoRecordatorio)
        assertTrue(vm.estado.value.recordatorios)

        tareas.historial.value += Completada("Sacar la basura", "Cocina", listOf(angel), 10, hoy, "casa", "t3", hoy)
        perfil.perfil.value = angel.copy(recordatorios = false)

        assertEquals(SIN_PENDIENTES_HOY, vm.estado.value.tituloRecordatorio)
        assertEquals("Hogarea", vm.estado.value.textoRecordatorio)
        assertFalse(vm.estado.value.recordatorios)
    }
}
