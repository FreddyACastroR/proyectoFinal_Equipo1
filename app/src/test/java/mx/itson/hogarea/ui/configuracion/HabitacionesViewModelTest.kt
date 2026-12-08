package mx.itson.hogarea.ui.configuracion

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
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
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.Resultado
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class HabitacionesViewModelTest {
    private val cocina = Habitacion("Cocina", listOf("Lavar los trastes"), icono = 0, color = 2, id = "cocina", hogarId = "casa")
    private val sala = Habitacion("Sala", icono = 1, id = "sala", hogarId = "casa")
    private val bano = Habitacion("Baño", icono = 2, id = "bano", hogarId = "depa")
    private val hogares = HogaresFalso(cocina, sala, bano)

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun TestScope.modelo(habitacionId: String? = null): HabitacionesViewModel {
        val modelo = HabitacionesViewModel(PerfilFalso("casa"), hogares, habitacionId)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { modelo.estado.collect {} }
        return modelo
    }

    @Test
    fun laListaSoloTraeLasHabitacionesDelHogarActivo() = runTest {
        val estado = modelo().estado.value

        assertEquals(listOf("Cocina", "Sala"), estado.habitaciones.map { it.nombre })
        assertFalse(estado.editando)
    }

    @Test
    fun unaHabitacionNuevaSeGuardaSinIdEnElHogarActivo() = runTest {
        val modelo = modelo()
        var regreso = false

        assertFalse(modelo.estado.value.puedeGuardar)

        modelo.cambiarNombre(" Estudio ")
        modelo.cambiarIcono(12)
        modelo.cambiarColor(3)
        modelo.agregarTarea(" Sacudir el escritorio ")
        modelo.agregarTarea("Sacudir el escritorio")
        modelo.guardar { regreso = true }

        assertEquals(listOf(Habitacion("Estudio", listOf("Sacudir el escritorio"), 12, 3, id = "", hogarId = "casa")), hogares.guardadas)
        assertTrue(regreso)
    }

    @Test
    fun alEditarCargaLaHabitacionYConservaSuId() = runTest {
        val modelo = modelo("cocina")

        assertTrue(modelo.estado.value.editando)
        assertEquals("Cocina", modelo.estado.value.nombre)
        assertEquals(listOf("Lavar los trastes"), modelo.estado.value.tareas)

        modelo.quitarTarea("Lavar los trastes")
        modelo.cambiarNombre("Cocina grande")
        modelo.guardar {}

        assertEquals(listOf(Habitacion("Cocina grande", emptyList(), 0, 2, id = "cocina", hogarId = "casa")), hogares.guardadas)
    }

    @Test
    fun elErrorDeLaApiSeMuestraYNoRegresa() = runTest {
        val modelo = modelo()
        hogares.respuesta = Resultado.Error("Ya hay una habitación con ese nombre")
        var regreso = false

        modelo.cambiarNombre("Sala")
        modelo.guardar { regreso = true }

        assertEquals("Ya hay una habitación con ese nombre", modelo.estado.value.mensaje)
        assertFalse(regreso)
        assertTrue(modelo.estado.value.puedeGuardar)
    }

    @Test
    fun eliminarUsaElHogarDeLaHabitacion() = runTest {
        val modelo = modelo()

        modelo.eliminar("sala")

        assertEquals(listOf("casa sala"), hogares.eliminadas)
        assertFalse(modelo.estado.value.guardando)
    }

    private class PerfilFalso(activo: String?) : RepositorioPerfil {
        override val perfil = MutableStateFlow<Persona?>(null)
        override val temaOscuro = MutableStateFlow<Boolean?>(null)
        override val hogarActivoId = MutableStateFlow(activo)

        override fun cambiarTema(oscuro: Boolean) = Unit
        override fun elegirHogar(hogarId: String) {
            hogarActivoId.value = hogarId
        }
        override fun guardarRecordatorios(encendidos: Boolean) = Unit
        override suspend fun actualizar(nombre: String, genero: String, nacimiento: LocalDate?): Resultado<Unit> = Resultado.Exito(Unit)
    }

    private class HogaresFalso(vararg iniciales: Habitacion) : RepositorioHogares {
        override val hogares = MutableStateFlow(listOf(Hogar(id = "casa", nombre = "Casa Nainari"), Hogar(id = "depa", nombre = "Depa Obregón")))
        override val habitaciones = MutableStateFlow(iniciales.toList())
        override val predeterminadas = MutableStateFlow(emptyList<Predeterminada>())
        val guardadas = mutableListOf<Habitacion>()
        val eliminadas = mutableListOf<String>()
        var respuesta: Resultado<Unit> = Resultado.Exito(Unit)

        override suspend fun crear(nombre: String, puedenEditar: Boolean, icono: Int, color: Int, habitaciones: List<String>): Resultado<String> =
            Resultado.Exito("")
        override suspend fun buscarInvitacion(codigo: String): Resultado<Invitacion> = Resultado.SinConexion
        override suspend fun unirse(codigo: String): Resultado<String> = Resultado.Exito("")
        override suspend fun actualizar(
            hogarId: String,
            nombre: String?,
            icono: Int?,
            color: Int?,
            miembrosPuedenEditar: Boolean?,
            recordatorios: Boolean?,
        ): Resultado<Unit> = respuesta
        override suspend fun generarCodigo(hogarId: String): Resultado<Unit> = respuesta
        override suspend fun cambiarPermiso(hogarId: String, usuarioId: String, permiso: Permiso): Resultado<Unit> = respuesta
        override suspend fun cambiarParentesco(hogarId: String, usuarioId: String, parentesco: String): Resultado<Unit> = respuesta
        override suspend fun sacar(hogarId: String, usuarioId: String): Resultado<Unit> = respuesta
        override suspend fun guardarHabitacion(habitacion: Habitacion): Resultado<Unit> {
            guardadas += habitacion
            return respuesta
        }
        override suspend fun eliminarHabitacion(hogarId: String, id: String): Resultado<Unit> {
            eliminadas += "$hogarId $id"
            return respuesta
        }
        override suspend fun agregarPredeterminada(hogarId: String, nombre: String, icono: String, habitacion: String): Resultado<Unit> = respuesta
        override suspend fun eliminarPredeterminada(hogarId: String, id: String): Resultado<Unit> = respuesta
    }
}
