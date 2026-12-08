package mx.itson.hogarea.ui.perfil

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import mx.itson.hogarea.dominio.modelo.Habitacion
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Invitacion
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Predeterminada
import mx.itson.hogarea.dominio.reglas.MENSAJE_EDAD_MINIMA
import mx.itson.hogarea.dominio.reglas.MENSAJE_NACIMIENTO_FUTURO
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.Resultado
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class EditarPerfilViewModelTest {
    private val hoy = LocalDate.of(2026, 12, 6)
    private val angel = Persona("angel", "Ángel Soto", "angel@correo.com", nacimiento = LocalDate.of(2004, 3, 12))
    private val perfil = PerfilEditable(angel)

    @Before
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun limpiar() = Dispatchers.resetMain()

    private fun modelo() = EditarPerfilViewModel(perfil, SinHogares()) { hoy }

    @Test
    fun unaFechaFuturaOConMenosDeTreceAnosNoSeGuarda() = runTest {
        val vm = modelo()
        var terminado = false
        vm.cambiarNacimiento(hoy.plusDays(1))
        vm.guardar { terminado = true }
        vm.cambiarNacimiento(LocalDate.of(2014, 1, 1))
        vm.guardar { terminado = true }
        assertTrue(perfil.guardados.isEmpty())
        assertFalse(terminado)
    }

    @Test
    fun elEstadoExplicaElProblemaDeLaFecha() {
        val futura = EditarPerfilUiState(nombre = "Ángel", nacimiento = hoy.plusDays(1), hoy = hoy)
        assertEquals(MENSAJE_NACIMIENTO_FUTURO, futura.errorNacimiento)
        assertFalse(futura.puedeGuardar)
        val menor = futura.copy(nacimiento = LocalDate.of(2014, 1, 1))
        assertEquals(MENSAJE_EDAD_MINIMA, menor.errorNacimiento)
        assertFalse(menor.puedeGuardar)
        val bien = futura.copy(nacimiento = LocalDate.of(2004, 3, 12))
        assertNull(bien.errorNacimiento)
        assertTrue(bien.puedeGuardar)
        assertEquals(LocalDate.of(1906, 12, 6), bien.nacimientoMasAntiguo)
        assertTrue(futura.copy(nacimiento = null).puedeGuardar)
    }

    @Test
    fun unaFechaValidaSeGuarda() = runTest {
        val vm = modelo()
        var terminado = false
        vm.cambiarNacimiento(LocalDate.of(2004, 3, 13))
        vm.guardar { terminado = true }
        assertEquals(listOf<LocalDate?>(LocalDate.of(2004, 3, 13)), perfil.guardados)
        assertTrue(terminado)
    }

    private class PerfilEditable(persona: Persona) : RepositorioPerfil {
        override val perfil = MutableStateFlow<Persona?>(persona)
        override val temaOscuro = MutableStateFlow<Boolean?>(null)
        override val hogarActivoId = MutableStateFlow<String?>(null)
        val guardados = mutableListOf<LocalDate?>()

        override fun cambiarTema(oscuro: Boolean) = Unit

        override fun elegirHogar(hogarId: String) = Unit

        override fun guardarRecordatorios(encendidos: Boolean) = Unit

        override suspend fun actualizar(nombre: String, genero: String, nacimiento: LocalDate?): Resultado<Unit> {
            guardados += nacimiento
            return Resultado.Exito(Unit)
        }
    }

    private class SinHogares : RepositorioHogares {
        private val sinUso = Resultado.Error("sin uso")
        override val hogares = MutableStateFlow(emptyList<Hogar>())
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
}
