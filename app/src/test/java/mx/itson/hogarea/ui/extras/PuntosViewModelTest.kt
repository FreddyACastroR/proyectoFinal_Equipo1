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
import mx.itson.hogarea.dominio.modelo.Canje
import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Habitacion
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Invitacion
import mx.itson.hogarea.dominio.modelo.Miembro
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Predeterminada
import mx.itson.hogarea.dominio.modelo.Recompensa
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioPuntos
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

private val freddy = Persona("4", "Freddy Castro", "freddy@correo.com")
private val angel = Persona("1", "Ángel Ruiz", "angel@correo.com")

private val nainari = Hogar(
    id = "a",
    nombre = "Casa Nainari",
    miembros = listOf(Miembro(angel, Permiso.ADMIN, puntos = 90), Miembro(freddy, puntos = 60)),
)
private val obregon = Hogar(
    id = "b",
    nombre = "Depa Obregón",
    miembros = listOf(Miembro(freddy, Permiso.ADMIN, puntos = 5)),
)

private class SesionFalsa : RepositorioSesion {
    override val usuarioId = MutableStateFlow<String?>(freddy.id)
    override val correo = freddy.correo
    override val cargado = MutableStateFlow(true)
    override val despertando = MutableStateFlow(false)

    override suspend fun iniciar(correo: String, contrasena: String) = Resultado.Exito(Unit)

    override suspend fun registrar(nombre: String, genero: String, nacimiento: LocalDate?, correo: String, contrasena: String) =
        Resultado.Exito(Unit)

    override suspend fun recuperar(correo: String) = Resultado.Exito(Unit)

    override suspend fun verificarContrasena(contrasena: String) = Resultado.Exito(Unit)

    override suspend fun cerrar() = Unit
}

private class PerfilDePuntos(activo: String) : RepositorioPerfil {
    override val perfil = MutableStateFlow<Persona?>(freddy)
    override val temaOscuro = MutableStateFlow<Boolean?>(null)
    override val hogarActivoId = MutableStateFlow<String?>(activo)

    override fun cambiarTema(oscuro: Boolean) = Unit

    override fun elegirHogar(hogarId: String) {
        hogarActivoId.value = hogarId
    }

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

private class TareasDePuntos : RepositorioTareas {
    private val hoy = fechaDeHoy()
    override val tareas = MutableStateFlow(emptyList<Tarea>())
    override val historial = MutableStateFlow(
        listOf(
            Completada("Barrer", "Sala", listOf(freddy), 10, hoy, hogarId = "a"),
            Completada("Trastes", "Cocina", listOf(freddy), 10, hoy, hogarId = "a"),
            Completada("Basura", "Patio", listOf(freddy), 10, hoy, hogarId = "b"),
            Completada("Trapear", "Sala", listOf(angel), 10, hoy, hogarId = "a"),
        ),
    )

    override suspend fun guardar(tarea: Tarea) = Resultado.Exito(Unit)

    override suspend fun eliminar(hogarId: String, tareaId: String) = Resultado.Exito(Unit)

    override suspend fun pausar(hogarId: String, tareaId: String, desde: LocalDate, hasta: LocalDate) = Resultado.Exito(Unit)

    override suspend fun reanudar(hogarId: String, tareaId: String) = Resultado.Exito(Unit)

    override suspend fun completar(hogarId: String, tareaId: String, fecha: LocalDate) = Resultado.Exito(Unit)

    override suspend fun desmarcar(hogarId: String, tareaId: String, fecha: LocalDate) = Resultado.Exito(Unit)
}

private class PuntosFalsos(var resultado: Resultado<Unit> = Resultado.Exito(Unit)) : RepositorioPuntos {
    override val recompensas = MutableStateFlow(
        listOf(
            Recompensa("Elegir la película", 50, "r1", "a"),
            Recompensa("Día sin trastes", 100, "r2", "a"),
            Recompensa("Postre", 20, "r3", "b"),
        ),
    )
    override val canjes = MutableStateFlow(
        listOf(
            Canje(freddy, "Elegir la película", 50, hogarId = "a"),
            Canje(angel, "Elegir la película", 50, hogarId = "a"),
            Canje(freddy, "Postre", 20, hogarId = "b"),
        ),
    )
    val canjeados = mutableListOf<Pair<String, String>>()
    val agregadas = mutableListOf<Triple<String, String, Int>>()

    override suspend fun agregarRecompensa(hogarId: String, nombre: String, costo: Int): Resultado<Unit> {
        agregadas += Triple(hogarId, nombre, costo)
        return resultado
    }

    override suspend fun canjear(hogarId: String, recompensaId: String): Resultado<Unit> {
        canjeados += hogarId to recompensaId
        return resultado
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PuntosViewModelTest {
    private val puntos = PuntosFalsos()

    @Before
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun limpiar() = Dispatchers.resetMain()

    private fun TestScope.modelo(perfil: PerfilDePuntos = PerfilDePuntos("a")): PuntosViewModel {
        val vm = PuntosViewModel(SesionFalsa(), perfil, HogaresFalsos(), TareasDePuntos(), puntos)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        return vm
    }

    @Test
    fun losPuntosSonLosDelHogarActivo() = runTest {
        val perfil = PerfilDePuntos("a")
        val vm = modelo(perfil)
        val enNainari = vm.estado.value
        assertEquals("Casa Nainari", enNainari.hogar)
        assertEquals(60, enNainari.disponibles)
        assertEquals(20, enNainari.ganados)
        assertEquals(listOf("r1", "r2"), enNainari.recompensas.map { it.id })
        assertEquals(listOf("Elegir la película"), enNainari.canjes.map { it.recompensa })
        assertEquals(listOf(freddy to 20, angel to 10), enNainari.podio)
        assertFalse(enNainari.puedeAgregar)

        perfil.elegirHogar("b")
        val enObregon = vm.estado.value
        assertEquals("Depa Obregón", enObregon.hogar)
        assertEquals(5, enObregon.disponibles)
        assertEquals(10, enObregon.ganados)
        assertEquals(listOf("r3"), enObregon.recompensas.map { it.id })
        assertEquals(listOf("Postre"), enObregon.canjes.map { it.recompensa })
        assertTrue(enObregon.puedeAgregar)
    }

    @Test
    fun siNoAlcanzanElCanjeEstaDeshabilitado() = runTest {
        val vm = modelo()
        val cara = vm.estado.value.recompensas.first { it.id == "r2" }
        assertFalse(cara.alcanza)
        assertEquals(40, cara.faltan)
        assertEquals(cara, vm.estado.value.siguiente)
        vm.pedirCanje("r2")
        assertNull(vm.estado.value.porCanjear)
        vm.confirmarCanje()
        assertTrue(puntos.canjeados.isEmpty())
    }

    @Test
    fun canjearPideConfirmacionYLlamaALaApiConElHogar() = runTest {
        val vm = modelo()
        vm.pedirCanje("r1")
        assertEquals("r1", vm.estado.value.porCanjear?.id)
        assertTrue(puntos.canjeados.isEmpty())
        vm.confirmarCanje()
        assertEquals(listOf("a" to "r1"), puntos.canjeados)
        assertNull(vm.estado.value.porCanjear)
        assertNull(vm.estado.value.mensaje)
    }

    @Test
    fun elErrorDeLaApiSeMuestra() = runTest {
        puntos.resultado = Resultado.Error("No te alcanzan los puntos para esa recompensa.")
        val vm = modelo()
        vm.pedirCanje("r1")
        vm.confirmarCanje()
        assertEquals("No te alcanzan los puntos para esa recompensa.", vm.estado.value.mensaje)
        assertFalse(vm.estado.value.canjeando)
        vm.mensajeVisto()
        assertNull(vm.estado.value.mensaje)
    }

    @Test
    fun soloQuienAdministraAgregaRecompensas() = runTest {
        val perfil = PerfilDePuntos("a")
        val vm = modelo(perfil)
        vm.abrirNueva()
        assertFalse(vm.estado.value.nuevaAbierta)
        vm.agregarRecompensa("Pizza", 80)
        assertTrue(puntos.agregadas.isEmpty())

        perfil.elegirHogar("b")
        vm.abrirNueva()
        assertTrue(vm.estado.value.nuevaAbierta)
        vm.agregarRecompensa(" Pizza ", 80)
        assertEquals(listOf(Triple("b", "Pizza", 80)), puntos.agregadas)
        assertFalse(vm.estado.value.nuevaAbierta)
    }
}
