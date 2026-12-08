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
import mx.itson.hogarea.dominio.modelo.Miembro
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Predeterminada
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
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
class ConfiguracionHogarViewModelTest {
    private val hoy = LocalDate.of(2026, 12, 6)
    private val angel = Persona("angel", "Ángel Castro", "angel@correo.com")
    private val ruben = Persona("ruben", "Rubén Soto", "ruben@correo.com")

    private fun hogar(id: String, nombre: String, vararg administradores: String) = Hogar(
        id = id,
        nombre = nombre,
        creadorId = administradores.first(),
        miembros = listOf(angel, ruben).map {
            Miembro(it, if (it.id in administradores) Permiso.ADMIN else Permiso.MIEMBRO)
        },
        codigo = "CASA-7K2M",
        codigoVence = LocalDate.of(2026, 12, 14),
        miembrosPuedenEditar = true,
    )

    private val casa = hogar("casa", "Casa Nainari", "angel")
    private val depa = hogar("depa", "Depa Obregón", "ruben")
    private val hogares = HogaresFalso()
    private val perfil = PerfilFalso("casa")

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun TestScope.modelo(miUid: String, vararg misHogares: Hogar): ConfiguracionHogarViewModel {
        hogares.hogares.value = misHogares.toList()
        val modelo = ConfiguracionHogarViewModel(SesionFalsa(miUid), perfil, hogares) { hoy }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { modelo.estado.collect {} }
        return modelo
    }

    @Test
    fun laConfiguracionSoloEsParaElAdministrador() = runTest {
        hogares.habitaciones.value = listOf(
            Habitacion("Cocina", listOf("Lavar los trastes", "Limpiar la estufa"), id = "cocina", hogarId = "casa"),
            Habitacion("Sala", listOf("Barrer la sala"), id = "sala", hogarId = "casa"),
            Habitacion("Baño", listOf("Limpiar el baño"), id = "bano", hogarId = "depa"),
        )

        val deAngel = modelo("angel", casa, depa).estado.value
        val deRuben = modelo("ruben", casa, depa).estado.value

        assertTrue(deAngel.puedeConfigurar)
        assertFalse(deRuben.puedeConfigurar)
        assertEquals("Casa Nainari", deAngel.hogar?.nombre)
        assertEquals(listOf("Casa Nainari", "Depa Obregón"), deAngel.hogares.map { it.nombre })
        assertEquals(2, deAngel.habitaciones)
        assertEquals(3, deAngel.predeterminadas)
        assertEquals("Vence el 14 de diciembre", deAngel.textoVence)
    }

    @Test
    fun elegirOtroHogarCambiaLoQuePuedoHacer() = runTest {
        val modelo = modelo("angel", casa, depa)

        modelo.elegirHogar("depa")

        assertEquals("Depa Obregón", modelo.estado.value.hogar?.nombre)
        assertFalse(modelo.estado.value.puedeConfigurar)
    }

    @Test
    fun salirSeDeshabilitaParaElUnicoAdministrador() = runTest {
        val modelo = modelo("angel", casa)
        var salio = false

        assertFalse(modelo.estado.value.puedeSalir)

        modelo.salir { salio = true }

        assertTrue(hogares.llamadas.isEmpty())
        assertFalse(salio)
        assertFalse(modelo.estado.value.guardando)
    }

    @Test
    fun salirSeHabilitaParaUnMiembroYCuandoHayDosAdministradores() = runTest {
        assertTrue(modelo("ruben", casa).estado.value.puedeSalir)
        assertTrue(modelo("angel", hogar("casa", "Casa Nainari", "angel", "ruben")).estado.value.puedeSalir)
    }

    @Test
    fun alSalirQuedaActivoElOtroHogar() = runTest {
        val modelo = modelo("ruben", casa, depa)
        var quedaOtro: Boolean? = null

        modelo.salir { quedaOtro = it }

        assertEquals(listOf("sacar casa ruben"), hogares.llamadas)
        assertEquals("depa", perfil.hogarActivoId.value)
        assertEquals(true, quedaOtro)
    }

    @Test
    fun alSalirDelUltimoHogarNoQuedaOtro() = runTest {
        val modelo = modelo("ruben", casa)
        var quedaOtro: Boolean? = null

        modelo.salir { quedaOtro = it }

        assertEquals(listOf("sacar casa ruben"), hogares.llamadas)
        assertEquals("casa", perfil.hogarActivoId.value)
        assertEquals(false, quedaOtro)
    }

    @Test
    fun elAdministradorCambiaNombrePermisosYRecordatorios() = runTest {
        val modelo = modelo("angel", casa)

        modelo.cambiarNombre(" Casa nueva ")
        modelo.cambiarEdicion(false)
        modelo.cambiarRecordatorios(false)

        assertEquals(
            listOf("actualizar casa nombre=Casa nueva", "actualizar casa miembrosPuedenEditar=false", "actualizar casa recordatorios=false"),
            hogares.llamadas,
        )
    }

    @Test
    fun unMiembroNoCambiaLaConfiguracion() = runTest {
        val modelo = modelo("ruben", casa)

        modelo.cambiarNombre("Otra casa")
        modelo.cambiarEdicion(false)

        assertTrue(hogares.llamadas.isEmpty())
    }

    @Test
    fun elErrorDeLaApiSeMuestraYNoSale() = runTest {
        val modelo = modelo("ruben", casa, depa)
        hogares.respuesta = Resultado.SinConexion
        var salio = false

        modelo.salir { salio = true }

        assertEquals("Necesitas conexión a internet para hacer esto.", modelo.estado.value.mensaje)
        assertFalse(salio)
        assertEquals("casa", perfil.hogarActivoId.value)

        modelo.mensajeVisto()

        assertNull(modelo.estado.value.mensaje)
    }

    private class SesionFalsa(uid: String?) : RepositorioSesion {
        override val usuarioId = MutableStateFlow(uid)
        override val correo = ""
        override val cargado = MutableStateFlow(true)
        override val despertando = MutableStateFlow(false)

        override suspend fun iniciar(correo: String, contrasena: String): Resultado<Unit> = Resultado.Exito(Unit)
        override suspend fun registrar(nombre: String, genero: String, nacimiento: LocalDate?, correo: String, contrasena: String): Resultado<Unit> =
            Resultado.Exito(Unit)
        override suspend fun recuperar(correo: String): Resultado<Unit> = Resultado.Exito(Unit)
        override suspend fun verificarContrasena(contrasena: String): Resultado<Unit> = Resultado.Exito(Unit)
        override suspend fun cerrar() = Unit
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

    private class HogaresFalso : RepositorioHogares {
        override val hogares = MutableStateFlow(emptyList<Hogar>())
        override val habitaciones = MutableStateFlow(emptyList<Habitacion>())
        override val predeterminadas = MutableStateFlow(emptyList<Predeterminada>())
        val llamadas = mutableListOf<String>()
        var respuesta: Resultado<Unit> = Resultado.Exito(Unit)

        private fun anotar(llamada: String): Resultado<Unit> {
            llamadas += llamada
            return respuesta
        }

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
        ): Resultado<Unit> {
            val cambios = listOfNotNull(
                nombre?.let { "nombre=$it" },
                icono?.let { "icono=$it" },
                color?.let { "color=$it" },
                miembrosPuedenEditar?.let { "miembrosPuedenEditar=$it" },
                recordatorios?.let { "recordatorios=$it" },
            )
            return anotar("actualizar $hogarId ${cambios.joinToString()}")
        }
        override suspend fun generarCodigo(hogarId: String) = anotar("generarCodigo $hogarId")
        override suspend fun cambiarPermiso(hogarId: String, usuarioId: String, permiso: Permiso) =
            anotar("cambiarPermiso $hogarId $usuarioId $permiso")
        override suspend fun cambiarParentesco(hogarId: String, usuarioId: String, parentesco: String) =
            anotar("cambiarParentesco $hogarId $usuarioId $parentesco")
        override suspend fun sacar(hogarId: String, usuarioId: String) = anotar("sacar $hogarId $usuarioId")
        override suspend fun guardarHabitacion(habitacion: Habitacion) = anotar("guardarHabitacion ${habitacion.nombre}")
        override suspend fun eliminarHabitacion(hogarId: String, id: String) = anotar("eliminarHabitacion $hogarId $id")
        override suspend fun agregarPredeterminada(hogarId: String, nombre: String, icono: String, habitacion: String) =
            anotar("agregarPredeterminada $hogarId $nombre")
        override suspend fun eliminarPredeterminada(hogarId: String, id: String) = anotar("eliminarPredeterminada $hogarId $id")
    }
}
