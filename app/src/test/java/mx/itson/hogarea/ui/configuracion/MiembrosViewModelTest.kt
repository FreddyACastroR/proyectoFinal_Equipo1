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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MiembrosViewModelTest {
    private val hoy = LocalDate.of(2026, 12, 6)
    private val angel = Persona("angel", "Ángel Castro", "angel@correo.com")
    private val ruben = Persona("ruben", "Rubén Soto", "ruben@correo.com")
    private val andre = Persona("andre", "Andre Luna", "andre@correo.com")

    private fun casa(vararg administradores: String) = Hogar(
        id = "casa",
        nombre = "Casa Nainari",
        creadorId = "angel",
        miembros = listOf(angel, ruben, andre).map {
            Miembro(
                persona = it,
                permiso = if (it.id in administradores) Permiso.ADMIN else Permiso.MIEMBRO,
                parentesco = if (it == ruben) "Roomie" else "",
                unidoEl = LocalDate.of(2026, 11, 4),
            )
        },
        codigo = "CASA-7K2M",
        codigoVence = hoy.plusDays(1),
    )

    private val hogares = HogaresFalso()
    private val tareas = TareasFalso()

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun TestScope.modelo(hogar: Hogar, miUid: String, miembroId: String?): MiembrosViewModel {
        hogares.hogares.value = listOf(hogar)
        val modelo = MiembrosViewModel(SesionFalsa(miUid), PerfilFalso(hogar.id), hogares, tareas, miembroId) { hoy }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { modelo.estado.collect {} }
        return modelo
    }

    @Test
    fun unAdministradorVeTodosLosBotonesSobreOtroMiembro() = runTest {
        val estado = modelo(casa("angel"), "angel", "ruben").estado.value
        val detalle = estado.detalle!!

        assertTrue(estado.puedeConfigurar)
        assertFalse(detalle.esAdmin)
        assertFalse(detalle.soyYo)
        assertTrue(detalle.puedeCambiarPermiso)
        assertTrue(detalle.puedeCambiarParentesco)
        assertTrue(detalle.puedeSacar)
    }

    @Test
    fun unMiembroSobreSiMismoSoloCambiaSuParentesco() = runTest {
        val estado = modelo(casa("angel"), "ruben", "ruben").estado.value
        val detalle = estado.detalle!!

        assertFalse(estado.puedeConfigurar)
        assertTrue(detalle.soyYo)
        assertFalse(detalle.puedeCambiarPermiso)
        assertTrue(detalle.puedeCambiarParentesco)
        assertFalse(detalle.puedeSacar)
    }

    @Test
    fun unMiembroSobreOtroNoVeNingunBoton() = runTest {
        val modelo = modelo(casa("angel"), "ruben", "andre")
        val detalle = modelo.estado.value.detalle!!

        assertFalse(detalle.puedeCambiarPermiso)
        assertFalse(detalle.puedeCambiarParentesco)
        assertFalse(detalle.puedeSacar)

        modelo.cambiarPermiso(Permiso.ADMIN)
        modelo.cambiarParentesco("Papá")
        modelo.sacar {}
        modelo.generarCodigo()

        assertTrue(hogares.llamadas.isEmpty())
    }

    @Test
    fun quitarAdministradorSeDeshabilitaParaElUnicoAdministrador() = runTest {
        val modelo = modelo(casa("angel"), "angel", "angel")
        val detalle = modelo.estado.value.detalle!!

        assertTrue(detalle.esAdmin)
        assertTrue(detalle.puedeCambiarPermiso)
        assertFalse(detalle.puedeQuitarAdmin)
        assertFalse(detalle.puedeSacar)

        modelo.cambiarPermiso(Permiso.MIEMBRO)

        assertTrue(hogares.llamadas.isEmpty())
    }

    @Test
    fun quitarAdministradorSeHabilitaCuandoHayDos() = runTest {
        val modelo = modelo(casa("angel", "ruben"), "angel", "ruben")
        val detalle = modelo.estado.value.detalle!!

        assertTrue(detalle.esAdmin)
        assertTrue(detalle.puedeQuitarAdmin)

        modelo.cambiarPermiso(Permiso.MIEMBRO)

        assertEquals(listOf("cambiarPermiso casa ruben MIEMBRO"), hogares.llamadas)
        assertFalse(modelo.estado.value.guardando)
    }

    @Test
    fun unAdministradorHaceAdministradorCambiaParentescoYQuita() = runTest {
        val modelo = modelo(casa("angel"), "angel", "ruben")
        var regreso = false

        modelo.cambiarPermiso(Permiso.ADMIN)
        modelo.cambiarParentesco("")
        modelo.sacar { regreso = true }

        assertEquals(listOf("cambiarPermiso casa ruben ADMIN", "cambiarParentesco casa ruben ", "sacar casa ruben"), hogares.llamadas)
        assertTrue(regreso)
    }

    @Test
    fun elErrorDeLaApiSeMuestraYNoRegresa() = runTest {
        val modelo = modelo(casa("angel"), "angel", "ruben")
        hogares.respuesta = Resultado.Error("No se pudo quitar")
        var regreso = false

        modelo.sacar { regreso = true }

        assertEquals("No se pudo quitar", modelo.estado.value.mensaje)
        assertFalse(regreso)

        modelo.mensajeVisto()

        assertNull(modelo.estado.value.mensaje)
    }

    @Test
    fun soloQuienConfiguraGeneraOtroCodigo() = runTest {
        val modelo = modelo(casa("angel"), "angel", null)

        assertNull(modelo.estado.value.detalle)
        assertEquals("Vence mañana", modelo.estado.value.textoVence)

        modelo.generarCodigo()

        assertEquals(listOf("generarCodigo casa"), hogares.llamadas)
        assertFalse(modelo.estado.value.generando)
    }

    @Test
    fun elDetalleMuestraLaUnionYLasCompletadasDelMes() = runTest {
        tareas.historial.value = listOf(
            Completada("Lavar los trastes", "Cocina", listOf(ruben), 10, hoy, hogarId = "casa"),
            Completada("Barrer la sala", "Sala", listOf(ruben, andre), 10, hoy.minusDays(2), hogarId = "casa"),
            Completada("Regar las plantas", "Patio", listOf(ruben), 10, hoy, hogarId = "depa"),
            Completada("Tender la cama", "Recámara principal", listOf(ruben), 10, hoy.minusMonths(1), hogarId = "casa"),
        )

        val detalle = modelo(casa("angel"), "angel", "ruben").estado.value.detalle!!

        assertEquals("4 nov 2026", detalle.unidoEl)
        assertEquals(2, detalle.completadasDelMes)
        assertEquals("Roomie", detalle.miembro.parentesco)
    }

    @Test
    fun elTextoDelVencimientoDependeDeHoy() {
        assertEquals("Sin fecha de vencimiento", textoVence(null, hoy))
        assertEquals("Vence hoy", textoVence(hoy, hoy))
        assertEquals("Vence mañana", textoVence(hoy.plusDays(1), hoy))
        assertEquals("Vence el 14 de diciembre", textoVence(LocalDate.of(2026, 12, 14), hoy))
        assertEquals("Venció el 1 de diciembre", textoVence(LocalDate.of(2026, 12, 1), hoy))
        assertEquals("Sin fecha", textoUnion(null))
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
        ): Resultado<Unit> = anotar("actualizar $hogarId")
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

    private class TareasFalso : RepositorioTareas {
        override val tareas = MutableStateFlow(emptyList<Tarea>())
        override val historial = MutableStateFlow(emptyList<Completada>())

        override suspend fun guardar(tarea: Tarea): Resultado<Unit> = Resultado.Exito(Unit)
        override suspend fun eliminar(hogarId: String, tareaId: String): Resultado<Unit> = Resultado.Exito(Unit)
        override suspend fun pausar(hogarId: String, tareaId: String, desde: LocalDate, hasta: LocalDate): Resultado<Unit> =
            Resultado.Exito(Unit)
        override suspend fun reanudar(hogarId: String, tareaId: String): Resultado<Unit> = Resultado.Exito(Unit)
        override suspend fun completar(hogarId: String, tareaId: String, fecha: LocalDate): Resultado<Unit> = Resultado.Exito(Unit)
        override suspend fun desmarcar(hogarId: String, tareaId: String, fecha: LocalDate): Resultado<Unit> = Resultado.Exito(Unit)
    }
}
