package mx.itson.hogarea.ui.hogar

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class CrearHogarViewModelTest {
    private val casa = Hogar(id = "casa", nombre = "Casa Nainari", codigo = "CASA-7K2M")
    private val hogares = HogaresFalso(casa)
    private val perfil = PerfilFalso("casa")

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun TestScope.modelo(): CrearHogarViewModel {
        val modelo = CrearHogarViewModel(perfil, hogares)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { modelo.estado.collect {} }
        return modelo
    }

    @Test
    fun elNombreVacioNoDejaCrear() = runTest {
        val modelo = modelo()

        modelo.cambiarNombre("   ")
        modelo.crear {}

        assertFalse(modelo.estado.value.puedeCrear)
        assertTrue(hogares.creados.isEmpty())
    }

    @Test
    fun elNombreRepetidoNoDejaCrear() = runTest {
        val modelo = modelo()
        var creado = false

        modelo.cambiarNombre(" Casa Nainari ")

        assertTrue(modelo.estado.value.nombreRepetido)
        assertFalse(modelo.estado.value.puedeCrear)

        modelo.crear { creado = true }

        assertTrue(hogares.creados.isEmpty())
        assertFalse(creado)
        assertFalse(modelo.estado.value.creando)

        modelo.cambiarNombre("Depa Obregón")

        assertFalse(modelo.estado.value.nombreRepetido)
        assertTrue(modelo.estado.value.puedeCrear)
    }

    @Test
    fun elErrorDeLaApiSeMuestraYElBotonVuelve() = runTest {
        val modelo = modelo()
        hogares.respuesta = Resultado.Error("No se pudo crear el hogar")
        var creado = false

        modelo.cambiarNombre("Depa Obregón")
        modelo.crear { creado = true }

        val estado = modelo.estado.value
        assertEquals("No se pudo crear el hogar", estado.mensaje)
        assertFalse(estado.creando)
        assertTrue(estado.puedeCrear)
        assertNull(estado.hogarCreado)
        assertFalse(creado)
        assertEquals("casa", perfil.hogarActivoId.value)

        modelo.mensajeVisto()

        assertNull(modelo.estado.value.mensaje)
    }

    @Test
    fun laCreacionCorrectaEligeElHogarYMuestraSuCodigo() = runTest {
        val modelo = modelo()
        var creado = false

        modelo.cambiarNombre(" Depa Obregón ")
        modelo.cambiarIcono(2)
        modelo.cambiarColor(3)
        modelo.cambiarEdicion(false)
        modelo.alternarHabitacion("Patio")
        modelo.agregarHabitacion(" Estudio ")
        modelo.crear { creado = true }

        assertEquals(
            listOf("Depa Obregón false 2 3 [Cocina, Sala, Baño, Recámara principal, Estudio]"),
            hogares.creados,
        )
        assertTrue(creado)
        assertEquals("nuevo", perfil.hogarActivoId.value)
        val estado = modelo.estado.value
        assertEquals("DEPA-4X9B", estado.hogarCreado?.codigo)
        assertEquals("Depa Obregón", estado.hogarCreado?.nombre)
        assertFalse(estado.creando)
        assertFalse(estado.nombreRepetido)
        assertNull(estado.mensaje)
    }

    @Test
    fun esperaAQueElHogarLlegueAntesDeSeguir() = runTest {
        val modelo = modelo()
        hogares.sincronizar = false
        var creado = false

        modelo.cambiarNombre("Depa Obregón")
        modelo.crear { creado = true }
        advanceTimeBy(1_000)

        assertFalse(creado)
        assertTrue(modelo.estado.value.creando)
        assertFalse(modelo.estado.value.puedeCrear)

        hogares.hogares.value += Hogar(id = "nuevo", nombre = "Depa Obregón", codigo = "DEPA-4X9B")

        assertTrue(creado)
        assertEquals("nuevo", perfil.hogarActivoId.value)
        assertEquals("DEPA-4X9B", modelo.estado.value.hogarCreado?.codigo)
    }

    @Test
    fun siElHogarNoLlegaSigueDespuesDelLimite() = runTest {
        val modelo = modelo()
        hogares.sincronizar = false
        var creado = false

        modelo.cambiarNombre("Depa Obregón")
        modelo.crear { creado = true }
        advanceTimeBy(4_000)

        assertFalse(creado)

        advanceTimeBy(1_500)

        assertTrue(creado)
        assertEquals("nuevo", perfil.hogarActivoId.value)
        assertNull(modelo.estado.value.hogarCreado)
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

    private class HogaresFalso(vararg iniciales: Hogar) : RepositorioHogares {
        override val hogares = MutableStateFlow(iniciales.toList())
        override val habitaciones = MutableStateFlow(emptyList<Habitacion>())
        override val predeterminadas = MutableStateFlow(emptyList<Predeterminada>())
        val creados = mutableListOf<String>()
        var respuesta: Resultado<String> = Resultado.Exito("nuevo")
        var sincronizar = true

        override suspend fun crear(nombre: String, puedenEditar: Boolean, icono: Int, color: Int, habitaciones: List<String>): Resultado<String> {
            creados += "$nombre $puedenEditar $icono $color $habitaciones"
            val creado = respuesta
            if (creado is Resultado.Exito && sincronizar) {
                hogares.value += Hogar(id = creado.valor, nombre = nombre, codigo = "DEPA-4X9B")
            }
            return creado
        }
        override suspend fun buscarInvitacion(codigo: String): Resultado<Invitacion> = Resultado.SinConexion
        override suspend fun unirse(codigo: String): Resultado<String> = Resultado.Exito("")
        override suspend fun actualizar(
            hogarId: String,
            nombre: String?,
            icono: Int?,
            color: Int?,
            miembrosPuedenEditar: Boolean?,
            recordatorios: Boolean?,
        ): Resultado<Unit> = Resultado.Exito(Unit)
        override suspend fun generarCodigo(hogarId: String): Resultado<Unit> = Resultado.Exito(Unit)
        override suspend fun cambiarPermiso(hogarId: String, usuarioId: String, permiso: Permiso): Resultado<Unit> = Resultado.Exito(Unit)
        override suspend fun cambiarParentesco(hogarId: String, usuarioId: String, parentesco: String): Resultado<Unit> =
            Resultado.Exito(Unit)
        override suspend fun sacar(hogarId: String, usuarioId: String): Resultado<Unit> = Resultado.Exito(Unit)
        override suspend fun guardarHabitacion(habitacion: Habitacion): Resultado<Unit> = Resultado.Exito(Unit)
        override suspend fun eliminarHabitacion(hogarId: String, id: String): Resultado<Unit> = Resultado.Exito(Unit)
        override suspend fun agregarPredeterminada(hogarId: String, nombre: String, icono: String, habitacion: String): Resultado<Unit> =
            Resultado.Exito(Unit)
        override suspend fun eliminarPredeterminada(hogarId: String, id: String): Resultado<Unit> = Resultado.Exito(Unit)
    }
}
