package mx.itson.hogarea.ui.tareas

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
import mx.itson.hogarea.dominio.reglas.DIVIDIR_AL_AZAR
import mx.itson.hogarea.dominio.reglas.DIVIDIR_MANUAL
import mx.itson.hogarea.dominio.reglas.EN_EQUIPO
import mx.itson.hogarea.dominio.reglas.ICONO_TAREA
import mx.itson.hogarea.dominio.reglas.SOLO_UNA_PERSONA
import mx.itson.hogarea.dominio.reglas.TODA_LA_CASA
import mx.itson.hogarea.dominio.reglas.UNA_VEZ
import mx.itson.hogarea.dominio.reglas.catalogoPredeterminadas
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

private val hoy: LocalDate = LocalDate.of(2026, 12, 7)
private val angel = Persona("angel", "Ángel López", "angel@correo.com")
private val ruben = Persona("ruben", "Rubén Soto", "ruben@correo.com")
private val andre = Persona("andre", "André Ruiz", "andre@correo.com")
private val casa = Hogar(
    id = "casa",
    nombre = "Casa Nainari",
    creadorId = "angel",
    miembros = listOf(Miembro(angel, Permiso.ADMIN, "Papá"), Miembro(ruben), Miembro(andre)),
    miembrosPuedenEditar = true,
)
private val depa = Hogar(
    id = "depa",
    nombre = "Depa Obregón",
    creadorId = "ruben",
    miembros = listOf(Miembro(ruben, Permiso.ADMIN), Miembro(angel)),
    miembrosPuedenEditar = false,
)
private val oficina = Hogar(
    id = "oficina",
    nombre = "Oficina",
    creadorId = "angel",
    miembros = listOf(Miembro(angel, Permiso.ADMIN), Miembro(andre)),
)

private class SesionFalsa(usuarioId: String?) : RepositorioSesion {
    override val usuarioId: StateFlow<String?> = MutableStateFlow(usuarioId)
    override val correo: String = "angel@correo.com"
    override val cargado: StateFlow<Boolean> = MutableStateFlow(true)
    override val despertando: StateFlow<Boolean> = MutableStateFlow(false)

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

private class PerfilFalso(hogarActivoId: String?) : RepositorioPerfil {
    override val perfil = MutableStateFlow<Persona?>(angel)
    override val temaOscuro = MutableStateFlow<Boolean?>(null)
    override val hogarActivoId = MutableStateFlow(hogarActivoId)

    override fun cambiarTema(oscuro: Boolean) = Unit
    override fun elegirHogar(hogarId: String) = Unit
    override fun guardarRecordatorios(encendidos: Boolean) = Unit
    override suspend fun actualizar(nombre: String, genero: String, nacimiento: LocalDate?): Resultado<Unit> = Resultado.Exito(Unit)
}

private class HogaresFalsos : RepositorioHogares {
    override val hogares = MutableStateFlow(listOf(casa, depa, oficina))
    override val habitaciones = MutableStateFlow(
        listOf(
            Habitacion("Cocina", listOf("Lavar los trastes", "Limpiar el horno"), id = "h1", hogarId = "casa"),
            Habitacion("Patio", id = "h2", hogarId = "casa"),
            Habitacion("Cubículo", id = "h3", hogarId = "oficina"),
        ),
    )
    override val predeterminadas = MutableStateFlow(
        listOf(
            Predeterminada("Bañar a Firulais", "mascota", "Patio", id = "p1", hogarId = "casa"),
            Predeterminada("Regar el cactus", "plantas", "Cubículo", id = "p2", hogarId = "oficina"),
        ),
    )
    var resultadoAgregar: Resultado<Unit> = Resultado.Exito(Unit)
    val agregadas = mutableListOf<Predeterminada>()

    override suspend fun crear(nombre: String, puedenEditar: Boolean, icono: Int, color: Int, habitaciones: List<String>): Resultado<String> =
        Resultado.Exito("")
    override suspend fun buscarInvitacion(codigo: String): Resultado<Invitacion> = Resultado.Error("No se usa")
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
    override suspend fun cambiarParentesco(hogarId: String, usuarioId: String, parentesco: String): Resultado<Unit> = Resultado.Exito(Unit)
    override suspend fun sacar(hogarId: String, usuarioId: String): Resultado<Unit> = Resultado.Exito(Unit)
    override suspend fun guardarHabitacion(habitacion: Habitacion): Resultado<Unit> = Resultado.Exito(Unit)
    override suspend fun eliminarHabitacion(hogarId: String, id: String): Resultado<Unit> = Resultado.Exito(Unit)
    override suspend fun agregarPredeterminada(hogarId: String, nombre: String, icono: String, habitacion: String): Resultado<Unit> {
        if (resultadoAgregar is Resultado.Exito) agregadas += Predeterminada(nombre, icono, habitacion, hogarId = hogarId)
        return resultadoAgregar
    }
    override suspend fun eliminarPredeterminada(hogarId: String, id: String): Resultado<Unit> = Resultado.Exito(Unit)
}

private class TareasFalsas(iniciales: List<Tarea> = emptyList()) : RepositorioTareas {
    override val tareas = MutableStateFlow(iniciales)
    override val historial = MutableStateFlow(emptyList<Completada>())
    var resultado: Resultado<Unit> = Resultado.Exito(Unit)
    var espera: CompletableDeferred<Unit>? = null
    val guardadas = mutableListOf<Tarea>()

    override suspend fun guardar(tarea: Tarea): Resultado<Unit> {
        espera?.await()
        guardadas += tarea
        return resultado
    }
    override suspend fun eliminar(hogarId: String, tareaId: String): Resultado<Unit> = Resultado.Exito(Unit)
    override suspend fun pausar(hogarId: String, tareaId: String, desde: LocalDate, hasta: LocalDate): Resultado<Unit> = Resultado.Exito(Unit)
    override suspend fun reanudar(hogarId: String, tareaId: String): Resultado<Unit> = Resultado.Exito(Unit)
    override suspend fun completar(hogarId: String, tareaId: String, fecha: LocalDate): Resultado<Unit> = Resultado.Exito(Unit)
    override suspend fun desmarcar(hogarId: String, tareaId: String, fecha: LocalDate): Resultado<Unit> = Resultado.Exito(Unit)
}

@OptIn(ExperimentalCoroutinesApi::class)
class FormularioTareaViewModelTest {
    private val hogares = HogaresFalsos()
    private var tareas = TareasFalsas()

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun TestScope.crear(
        usuarioId: String = "angel",
        hogarActivoId: String? = "casa",
        tareaId: String? = null,
    ): FormularioTareaViewModel {
        val vm = FormularioTareaViewModel(SesionFalsa(usuarioId), PerfilFalso(hogarActivoId), hogares, tareas, tareaId) { hoy }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.estado.collect {} }
        return vm
    }

    @Test
    fun elHogarInicialEsElActivoSiSePuedeEditarYSiNoElPrimeroEditable() = runTest {
        val enCasa = crear(hogarActivoId = "casa").estado.value
        assertEquals("casa", enCasa.hogar.id)
        assertEquals(listOf("casa", "oficina"), enCasa.hogares.map { it.id })
        assertEquals(listOf(angel), enCasa.asignados)
        assertEquals("Cocina", enCasa.habitacion)
        assertFalse(enCasa.cargando)

        assertEquals("casa", crear(hogarActivoId = "depa").estado.value.hogar.id)
        assertEquals("depa", crear(usuarioId = "ruben", hogarActivoId = "depa").estado.value.hogar.id)
    }

    @Test
    fun unaTareaNuevaAbreEnPredeterminada() = runTest {
        assertTrue(crear().estado.value.predeterminada)
    }

    @Test
    fun elegirUnaPredeterminadaLlenaNombreIconoYHabitacion() = runTest {
        val vm = crear()
        vm.cambiarTipo(true)
        assertEquals("", vm.estado.value.nombre)
        assertFalse(vm.estado.value.datosCompletos)

        vm.elegirPredeterminada(Predeterminada("Regar las plantas", "plantas", "Patio"))
        val elegida = vm.estado.value
        assertTrue(elegida.predeterminada)
        assertEquals("Regar las plantas", elegida.nombre)
        assertEquals("plantas", elegida.icono)
        assertEquals("Patio", elegida.habitacion)
        assertFalse(elegida.datosCompletos)

        vm.alternarDia(0)
        assertTrue(vm.estado.value.datosCompletos)

        vm.elegirPredeterminada(Predeterminada("Lavar el carro", "carro", "Cochera"))
        assertEquals("carro", vm.estado.value.icono)
        assertEquals(TODA_LA_CASA, vm.estado.value.habitacion)
    }

    @Test
    fun laHojaJuntaElCatalogoConLasDelHogarSinRepetir() = runTest {
        val vm = crear()
        val estado = vm.estado.value
        assertEquals(catalogoPredeterminadas.size, estado.catalogo.sumOf { it.tareas.size })
        assertEquals(catalogoPredeterminadas.map { it.habitacion }.distinct(), estado.catalogo.map { it.habitacion })
        assertEquals(listOf("Bañar a Firulais", "Limpiar el horno"), estado.delHogar.map { it.nombre })
        assertEquals(listOf("mascota", ICONO_TAREA), estado.delHogar.map { it.icono })
        assertEquals(listOf("Patio", "Cocina"), estado.delHogar.map { it.habitacion })

        vm.elegirHogar("oficina")
        val enOficina = vm.estado.value
        assertEquals("oficina", enOficina.hogar.id)
        assertEquals(listOf("Regar el cactus"), enOficina.delHogar.map { it.nombre })
        assertEquals("Cubículo", enOficina.habitacion)
    }

    @Test
    fun agregarOtraLaGuardaEnElHogarYLaDejaElegida() = runTest {
        val vm = crear()
        var cerrado = false
        vm.agregarPredeterminada("  Lavar al perro ", "mascota", "Patio") { cerrado = true }
        assertTrue(cerrado)
        assertEquals(listOf(Predeterminada("Lavar al perro", "mascota", "Patio", hogarId = "casa")), hogares.agregadas)
        val estado = vm.estado.value
        assertTrue(estado.predeterminada)
        assertEquals("Lavar al perro", estado.nombre)
        assertEquals("mascota", estado.icono)
        assertEquals("Patio", estado.habitacion)
        assertNull(estado.errorPredeterminada)
    }

    @Test
    fun agregarOtraMuestraElErrorYNoCierra() = runTest {
        val vm = crear()
        var cerrado = false
        vm.agregarPredeterminada("lavar los trastes", "trastes", "Cocina") { cerrado = true }
        assertEquals("Ya existe una tarea predeterminada con ese nombre.", vm.estado.value.errorPredeterminada)

        hogares.resultadoAgregar = Resultado.Error("No tienes permiso para editar las tareas de este hogar.")
        vm.agregarPredeterminada("Lavar al perro", "mascota", "Patio") { cerrado = true }
        assertEquals("No tienes permiso para editar las tareas de este hogar.", vm.estado.value.errorPredeterminada)
        assertFalse(vm.estado.value.agregando)
        assertFalse(cerrado)
        assertTrue(hogares.agregadas.isEmpty())
        assertEquals("", vm.estado.value.nombre)
    }

    @Test
    fun unaPropiaExigeNombreYFecha() = runTest {
        val vm = crear()
        vm.cambiarTipo(false)
        assertFalse(vm.estado.value.predeterminada)
        assertFalse(vm.estado.value.datosCompletos)

        vm.cambiarNombre("Pintar la reja")
        assertFalse(vm.estado.value.datosCompletos)

        vm.cambiarFecha(hoy.minusDays(1))
        assertNull(vm.estado.value.fecha)
        assertFalse(vm.estado.value.datosCompletos)

        vm.cambiarFecha(hoy.plusDays(2))
        assertTrue(vm.estado.value.datosCompletos)

        vm.cambiarNombre("   ")
        assertFalse(vm.estado.value.datosCompletos)
    }

    @Test
    fun elRepartoSeCalculaSegunAsignadosYRecurrencia() = runTest {
        val vm = crear()
        vm.elegirPredeterminada(Predeterminada("Lavar los trastes", "trastes", "Cocina"))
        vm.alternarDia(0)
        vm.alternarDia(2)
        assertEquals(SOLO_UNA_PERSONA, vm.estado.value.reparto)
        assertTrue(vm.estado.value.proximos.isEmpty())

        vm.alternarAsignado(ruben)
        assertEquals(listOf(angel, ruben), vm.estado.value.asignados)
        assertEquals(DIVIDIR_MANUAL, vm.estado.value.reparto)
        assertEquals(
            listOf(
                ProximoTurno(hoy, angel),
                ProximoTurno(hoy.plusDays(2), ruben),
                ProximoTurno(hoy.plusDays(7), angel),
                ProximoTurno(hoy.plusDays(9), ruben),
            ),
            vm.estado.value.proximos,
        )

        vm.mover(1, -1)
        assertEquals(listOf(ruben, angel), vm.estado.value.asignados)
        assertEquals(ruben, vm.estado.value.proximos.first().persona)

        vm.cambiarAlAzar(true)
        assertEquals(DIVIDIR_AL_AZAR, vm.estado.value.reparto)
        assertEquals(setOf(angel, ruben), vm.estado.value.asignados.toSet())

        vm.cambiarDividir(false)
        assertEquals(EN_EQUIPO, vm.estado.value.reparto)
        assertTrue(vm.estado.value.proximos.isEmpty())

        vm.cambiarDividir(true)
        vm.cambiarTipo(false)
        assertEquals(EN_EQUIPO, vm.estado.value.reparto)

        vm.alternarAsignado(ruben)
        assertEquals(SOLO_UNA_PERSONA, vm.estado.value.reparto)

        vm.alternarAsignado(angel)
        assertTrue(vm.estado.value.asignados.isEmpty())
        assertFalse(vm.estado.value.puedeGuardar)
    }

    @Test
    fun guardarMandaElIconoAlRepositorio() = runTest {
        val vm = crear()
        vm.cambiarTipo(false)
        vm.cambiarNombre("  Pintar la reja ")
        vm.cambiarIcono("plantas")
        vm.cambiarHabitacion("Patio")
        vm.cambiarFecha(hoy.plusDays(3))
        vm.alternarAsignado(ruben)
        var termino = false
        vm.guardar { termino = true }

        assertTrue(termino)
        val propia = tareas.guardadas.single()
        assertEquals("", propia.id)
        assertEquals("Pintar la reja", propia.nombre)
        assertEquals("plantas", propia.icono)
        assertEquals("casa", propia.hogarId)
        assertEquals("Patio", propia.habitacion)
        assertFalse(propia.predeterminada)
        assertEquals(UNA_VEZ, propia.recurrencia)
        assertEquals(EN_EQUIPO, propia.reparto)
        assertTrue(propia.dias.isEmpty())
        assertEquals(hoy.plusDays(3), propia.fecha)
        assertEquals(listOf("angel", "ruben"), propia.asignados.map { it.id })

        val otra = crear()
        otra.elegirPredeterminada(Predeterminada("Bañar a Firulais", "mascota", "Patio"))
        otra.alternarDia(5)
        otra.cambiarRecurrencia("Cada 15 días")
        otra.guardar {}
        val predeterminada = tareas.guardadas.last()
        assertEquals("Bañar a Firulais", predeterminada.nombre)
        assertEquals("mascota", predeterminada.icono)
        assertTrue(predeterminada.predeterminada)
        assertEquals(setOf(5), predeterminada.dias)
        assertEquals("Cada 15 días", predeterminada.recurrencia)
        assertNull(predeterminada.fecha)
        assertEquals(SOLO_UNA_PERSONA, predeterminada.reparto)
    }

    @Test
    fun mientrasGuardaDeshabilitaElBoton() = runTest {
        val espera = CompletableDeferred<Unit>()
        tareas.espera = espera
        val vm = crear()
        vm.cambiarTipo(false)
        vm.cambiarNombre("Pintar la reja")
        vm.cambiarFecha(hoy)
        var veces = 0
        vm.guardar { veces++ }
        vm.guardar { veces++ }

        assertTrue(vm.estado.value.guardando)
        assertFalse(vm.estado.value.puedeGuardar)
        assertEquals(0, veces)

        espera.complete(Unit)
        assertEquals(1, veces)
        assertEquals(1, tareas.guardadas.size)
    }

    @Test
    fun conErrorMuestraElMensajeYNoTermina() = runTest {
        tareas.resultado = Resultado.Error("La fecha no puede ser anterior a hoy.")
        val vm = crear()
        vm.cambiarTipo(false)
        vm.cambiarNombre("Pintar la reja")
        vm.cambiarFecha(hoy)
        var termino = false
        vm.guardar { termino = true }

        assertFalse(termino)
        assertEquals("La fecha no puede ser anterior a hoy.", vm.estado.value.mensaje)
        assertFalse(vm.estado.value.guardando)
        assertTrue(vm.estado.value.puedeGuardar)

        vm.mensajeVisto()
        assertNull(vm.estado.value.mensaje)

        tareas.resultado = Resultado.SinConexion
        vm.guardar { termino = true }
        assertFalse(termino)
        assertEquals("Necesitas conexión a internet para hacer esto.", vm.estado.value.mensaje)
    }

    @Test
    fun alEditarCargaLaTareaYConservaLaFechaDeInicioSiNoCambianLosTurnos() = runTest {
        val original = Tarea(
            id = "t1",
            nombre = "Lavar los trastes",
            hogar = "Depa Obregón",
            habitacion = "Cocina",
            asignados = listOf(ruben, angel),
            descripcion = "Después de cenar",
            recurrencia = "Semanal",
            reparto = DIVIDIR_MANUAL,
            predeterminada = true,
            dias = setOf(1, 3),
            fechaInicio = hoy.minusDays(20),
            pausadaDesde = hoy.plusDays(1),
            pausadaHasta = hoy.plusDays(5),
            hogarId = "depa",
            icono = "trastes",
        )
        tareas = TareasFalsas(listOf(original))
        val vm = crear(usuarioId = "ruben", hogarActivoId = "casa", tareaId = "t1")
        val estado = vm.estado.value
        assertTrue(estado.editar)
        assertFalse(estado.cargando)
        assertEquals("depa", estado.hogar.id)
        assertEquals("Lavar los trastes", estado.nombre)
        assertEquals("trastes", estado.icono)
        assertEquals(listOf(ruben, angel), estado.asignados)
        assertEquals(DIVIDIR_MANUAL, estado.reparto)

        vm.elegirHogar("casa")
        assertEquals("depa", vm.estado.value.hogar.id)

        vm.cambiarDescripcion("Antes de dormir")
        vm.guardar {}
        val igual = tareas.guardadas.single()
        assertEquals("t1", igual.id)
        assertEquals("Antes de dormir", igual.descripcion)
        assertEquals(hoy.minusDays(20), igual.fechaInicio)
        assertEquals(hoy.plusDays(5), igual.pausadaHasta)

        val otro = crear(usuarioId = "ruben", tareaId = "t1")
        otro.mover(0, 1)
        otro.guardar {}
        assertEquals(hoy, tareas.guardadas.last().fechaInicio)
        assertEquals(listOf("angel", "ruben"), tareas.guardadas.last().asignados.map { it.id })
    }
}
