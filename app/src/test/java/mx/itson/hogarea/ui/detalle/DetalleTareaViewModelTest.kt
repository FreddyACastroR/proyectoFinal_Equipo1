package mx.itson.hogarea.ui.detalle

import androidx.lifecycle.SavedStateHandle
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
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.dominio.modelo.Habitacion
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Invitacion
import mx.itson.hogarea.dominio.modelo.Miembro
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Predeterminada
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.reglas.UNA_VEZ
import mx.itson.hogarea.dominio.reglas.Ventana
import mx.itson.hogarea.dominio.reglas.motivoDe
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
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
class DetalleTareaViewModelTest {
    private val lunes = LocalDate.of(2026, 12, 7)
    private val hoy = LocalDate.of(2026, 12, 9)
    private val viernes = LocalDate.of(2026, 12, 11)

    private val angel = Persona("angel", "Ángel Soto", "angel@correo.com")
    private val ruben = Persona("ruben", "Rubén Díaz", "ruben@correo.com")
    private val andre = Persona("andre", "Andre Ruiz", "andre@correo.com")

    private val hogar = Hogar(
        id = "h1",
        nombre = "Casa Nainari",
        creadorId = "angel",
        miembros = listOf(Miembro(angel, Permiso.ADMIN), Miembro(ruben), Miembro(andre)),
    )

    private val semanal = Tarea(
        id = "t1",
        nombre = "Barrer la sala",
        hogar = "Casa Nainari",
        habitacion = "Sala",
        asignados = listOf(ruben),
        dias = setOf(0, 2, 4),
        fechaInicio = LocalDate.of(2026, 11, 2),
        hogarId = "h1",
    )

    private val unaVez = Tarea(
        id = "t2",
        nombre = "Lavar el carro",
        hogar = "Casa Nainari",
        habitacion = "Cochera",
        asignados = listOf(ruben),
        recurrencia = UNA_VEZ,
        fecha = LocalDate.of(2026, 12, 1),
        hogarId = "h1",
    )

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        Dispatchers.resetMain()
    }

    private fun hecha(tarea: Tarea, dia: LocalDate, por: Persona) = Completada(
        tarea = tarea.nombre,
        detalle = tarea.habitacion,
        quienes = tarea.asignados,
        puntos = 10,
        fecha = dia,
        hogarId = tarea.hogarId,
        tareaId = tarea.id,
        ocurrencia = dia,
        completadaPor = por.id,
    )

    private fun crear(
        yo: Persona,
        tarea: Tarea,
        fecha: LocalDate?,
        tareas: TareasFalsas = TareasFalsas(listOf(tarea)),
        hoy: LocalDate = this.hoy,
        hogar: Hogar = this.hogar,
    ) = DetalleTareaViewModel(
        estadoGuardado = SavedStateHandle(
            mapOf(
                DetalleTareaViewModel.ARGUMENTO_ID to tarea.id,
                DetalleTareaViewModel.ARGUMENTO_FECHA to (fecha?.toEpochDay() ?: -1L),
            ),
        ),
        sesion = SesionFalsa(yo.id),
        hogares = HogaresFalsos(listOf(hogar)),
        tareas = tareas,
        fechaActual = { hoy },
    )

    private val trapear = Tarea(
        id = "t3",
        nombre = "Trapear la cocina",
        hogar = "Casa Nainari",
        habitacion = "Cocina",
        asignados = listOf(angel),
        dias = setOf(0, 4),
        fechaInicio = LocalDate.of(2026, 11, 2),
        hogarId = "h1",
    )

    private fun TestScope.observar(viewModel: DetalleTareaViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.estado.collect {} }
        advanceUntilIdle()
    }

    @Test
    fun seCompletaConVentanaAbiertaYPermiso() = runTest {
        val deQuienLeToca = crear(ruben, semanal, hoy).also { observar(it) }.estado.value
        assertEquals(Estado.PENDIENTE, deQuienLeToca.turno?.estado)
        assertEquals(hoy, deQuienLeToca.turno?.fecha)
        assertTrue(deQuienLeToca.puedeCompletar)
        assertEquals("", deQuienLeToca.motivoCompletar)

        val deAdministrador = crear(angel, semanal, hoy).also { observar(it) }.estado.value
        assertTrue(deAdministrador.puedeCompletar)
        assertEquals("", deAdministrador.motivoCompletar)
    }

    @Test
    fun sinPermisoNoSeCompletaAunqueLaVentanaEsteAbierta() = runTest {
        val estado = crear(andre, semanal, hoy).also { observar(it) }.estado.value
        assertFalse(estado.puedeCompletar)
        assertEquals("Solo la completa a quien le toca o un administrador del hogar.", estado.motivoCompletar)
    }

    @Test
    fun antesDeSuFechaExplicaDesdeCuandoSePuede() = runTest {
        val estado = crear(ruben, semanal, viernes).also { observar(it) }.estado.value
        assertEquals(viernes, estado.turno?.fecha)
        assertFalse(estado.puedeCompletar)
        assertEquals(motivoDe(Ventana.TodaviaNo(viernes)), estado.motivoCompletar)
        assertTrue(estado.motivoCompletar.startsWith("Se podrá completar a partir del"))
    }

    @Test
    fun conVentanaCerradaExplicaQueYaPasoSuTurno() = runTest {
        val estado = crear(ruben, semanal, lunes).also { observar(it) }.estado.value
        assertEquals(lunes, estado.turno?.fecha)
        assertFalse(estado.puedeCompletar)
        assertEquals(motivoDe(Ventana.Cerrada(hoy)), estado.motivoCompletar)
        assertTrue(estado.motivoCompletar.startsWith("Ya pasó su turno"))
    }

    @Test
    fun unTurnoPasadoConVentanaAbiertaSeMuestraAtrasadoYSePuedeCompletar() = runTest {
        val viernes4 = LocalDate.of(2026, 12, 4)
        val domingo = crear(angel, trapear, viernes4, hoy = LocalDate.of(2026, 12, 6))
        observar(domingo)
        assertEquals("Atrasada · puedes marcarla hasta el domingo 6 de diciembre", domingo.estado.value.atrasada)
        assertTrue(domingo.estado.value.puedeCompletar)

        val elMismoDia = crear(angel, trapear, viernes4, hoy = viernes4)
        observar(elMismoDia)
        assertEquals("", elMismoDia.estado.value.atrasada)
        assertTrue(elMismoDia.estado.value.puedeCompletar)

        val lunes7 = crear(angel, trapear, viernes4, hoy = LocalDate.of(2026, 12, 7))
        observar(lunes7)
        assertEquals("", lunes7.estado.value.atrasada)
        assertFalse(lunes7.estado.value.puedeCompletar)
        assertEquals("Ya pasó su turno: volvió a tocar el lunes 7 de diciembre.", lunes7.estado.value.motivoCompletar)
    }

    @Test
    fun unTurnoAtrasadoYaCompletadoNoDiceAtrasada() = runTest {
        val viernes4 = LocalDate.of(2026, 12, 4)
        val tareas = TareasFalsas(listOf(trapear), listOf(hecha(trapear, viernes4, angel)))
        val vm = crear(angel, trapear, viernes4, tareas, hoy = LocalDate.of(2026, 12, 6))
        observar(vm)
        assertEquals("", vm.estado.value.atrasada)
        assertTrue(vm.estado.value.puedeDesmarcar)
    }

    @Test
    fun unaTareaDeUnaVezVenceALosSieteDias() = runTest {
        val estado = crear(ruben, unaVez, unaVez.fecha).also { observar(it) }.estado.value
        assertFalse(estado.puedeCompletar)
        assertEquals(motivoDe(Ventana.Vencida(LocalDate.of(2026, 12, 8))), estado.motivoCompletar)
        assertTrue(estado.motivoCompletar.startsWith("Venció el"))

        val enPlazo = unaVez.copy(fecha = LocalDate.of(2026, 12, 2))
        assertTrue(crear(ruben, enPlazo, enPlazo.fecha).also { observar(it) }.estado.value.puedeCompletar)
    }

    @Test
    fun pausadaNoSeCompleta() = runTest {
        val pausada = semanal.copy(pausadaDesde = LocalDate.of(2026, 12, 8), pausadaHasta = LocalDate.of(2026, 12, 15))
        val estado = crear(ruben, pausada, hoy).also { observar(it) }.estado.value
        assertEquals(Estado.PAUSADA, estado.turno?.estado)
        assertTrue(estado.enPausa)
        assertFalse(estado.puedeCompletar)
        assertEquals(motivoDe(Ventana.Pausada(LocalDate.of(2026, 12, 15))), estado.motivoCompletar)
        assertTrue(estado.motivoCompletar.startsWith("Está pausada hasta el"))
    }

    @Test
    fun sinFechaAbreElSiguienteTurno() = runTest {
        val estado = crear(ruben, semanal, null).also { observar(it) }.estado.value
        assertEquals(hoy, estado.turno?.fecha)

        val diaQueNoToca = crear(ruben, semanal, LocalDate.of(2026, 12, 8)).also { observar(it) }.estado.value
        assertEquals(hoy, diaQueNoToca.turno?.fecha)
    }

    @Test
    fun desmarcarSoloApareceParaQuienLaCompleto() = runTest {
        val tareas = TareasFalsas(listOf(semanal), listOf(hecha(semanal, hoy, ruben)))

        val deQuienCompleto = crear(ruben, semanal, hoy, tareas).also { observar(it) }.estado.value
        assertEquals(Estado.COMPLETADA, deQuienCompleto.turno?.estado)
        assertEquals("Rubén", deQuienCompleto.completadaPor)
        assertTrue(deQuienCompleto.muestraDesmarcar)
        assertTrue(deQuienCompleto.puedeDesmarcar)
        assertEquals("", deQuienCompleto.motivoDesmarcar)
        assertFalse(deQuienCompleto.puedeCompletar)
        assertEquals("", deQuienCompleto.motivoCompletar)

        val deAdministrador = crear(angel, semanal, hoy, tareas).also { observar(it) }.estado.value
        assertEquals("Rubén", deAdministrador.completadaPor)
        assertFalse(deAdministrador.muestraDesmarcar)
        assertFalse(deAdministrador.puedeDesmarcar)

        val deOtroMiembro = crear(andre, semanal, hoy, tareas).also { observar(it) }.estado.value
        assertFalse(deOtroMiembro.muestraDesmarcar)
    }

    @Test
    fun desmarcarSeDeshabilitaCuandoLaVentanaYaCerro() = runTest {
        val tareas = TareasFalsas(listOf(semanal), listOf(hecha(semanal, lunes, ruben)))
        val viewModel = crear(ruben, semanal, lunes, tareas).also { observar(it) }
        val estado = viewModel.estado.value
        assertTrue(estado.muestraDesmarcar)
        assertFalse(estado.puedeDesmarcar)
        assertTrue(estado.motivoDesmarcar.startsWith("Ya no se puede desmarcar: ya pasó su turno"))

        viewModel.desmarcar()
        advanceUntilIdle()
        assertTrue(tareas.llamadas.isEmpty())
    }

    @Test
    fun completarLlamaAlRepositorioYRegresa() = runTest {
        val tareas = TareasFalsas(listOf(semanal))
        val viewModel = crear(ruben, semanal, hoy, tareas).also { observar(it) }
        var regreso = false

        viewModel.completar { regreso = true }
        advanceUntilIdle()

        assertEquals(listOf("completar h1 t1 $hoy"), tareas.llamadas)
        assertTrue(regreso)
        assertNull(viewModel.estado.value.mensaje)
    }

    @Test
    fun completarMuestraElErrorDeLaApiYNoRegresa() = runTest {
        val tareas = TareasFalsas(listOf(semanal), respuesta = Resultado.Error("Ese turno ya está completado.", "YA_COMPLETADA", 409))
        val viewModel = crear(ruben, semanal, hoy, tareas).also { observar(it) }
        var regreso = false

        viewModel.completar { regreso = true }
        advanceUntilIdle()

        assertFalse(regreso)
        assertEquals("Ese turno ya está completado.", viewModel.estado.value.mensaje)
        assertFalse(viewModel.estado.value.enviando)
        viewModel.mensajeVisto()
        advanceUntilIdle()
        assertNull(viewModel.estado.value.mensaje)
    }

    @Test
    fun completarNoHaceNadaSiNoSePuede() = runTest {
        val tareas = TareasFalsas(listOf(semanal))
        val viewModel = crear(andre, semanal, hoy, tareas).also { observar(it) }
        var regreso = false

        viewModel.completar { regreso = true }
        advanceUntilIdle()

        assertTrue(tareas.llamadas.isEmpty())
        assertFalse(regreso)
    }

    @Test
    fun desmarcarQuitaLaCompletadaYVuelveAPendiente() = runTest {
        val tareas = TareasFalsas(listOf(semanal), listOf(hecha(semanal, hoy, ruben)))
        val viewModel = crear(ruben, semanal, hoy, tareas).also { observar(it) }

        viewModel.desmarcar()
        advanceUntilIdle()

        assertEquals(listOf("desmarcar h1 t1 $hoy"), tareas.llamadas)
        assertEquals(Estado.PENDIENTE, viewModel.estado.value.turno?.estado)
        assertFalse(viewModel.estado.value.enviando)
        assertTrue(viewModel.estado.value.puedeCompletar)
    }

    @Test
    fun desmarcarMuestraElErrorDeLaApi() = runTest {
        val error = "Rubén ya canjeó esos puntos, así que el turno ya no se puede desmarcar."
        val tareas = TareasFalsas(
            listOf(semanal),
            listOf(hecha(semanal, hoy, ruben)),
            respuesta = Resultado.Error(error, "PUNTOS_CANJEADOS", 409),
        )
        val viewModel = crear(ruben, semanal, hoy, tareas).also { observar(it) }

        viewModel.desmarcar()
        advanceUntilIdle()

        assertEquals(error, viewModel.estado.value.mensaje)
        assertEquals(Estado.COMPLETADA, viewModel.estado.value.turno?.estado)
        assertFalse(viewModel.estado.value.enviando)
    }

    @Test
    fun pausarYEliminarSonSoloParaQuienPuedeEditar() = runTest {
        val tareas = TareasFalsas(listOf(semanal))
        val miembro = crear(ruben, semanal, hoy, tareas).also { observar(it) }
        assertFalse(miembro.estado.value.puedeEditar)
        assertEquals(listOf("Ángel"), miembro.estado.value.administradores)
        miembro.pausar(hoy, viernes)
        miembro.eliminar {}
        advanceUntilIdle()
        assertTrue(tareas.llamadas.isEmpty())

        val administrador = crear(angel, semanal, hoy, tareas).also { observar(it) }
        assertTrue(administrador.estado.value.puedeEditar)
        assertTrue(administrador.estado.value.puedeAdministrar)
        var regreso = false
        administrador.eliminar { regreso = true }
        advanceUntilIdle()
        assertEquals(listOf("eliminar h1 t1"), tareas.llamadas)
        assertTrue(regreso)
    }

    @Test
    fun unMiembroQuePuedeEditarNoPausaNiElimina() = runTest {
        val abierto = hogar.copy(miembrosPuedenEditar = true)
        val tareas = TareasFalsas(listOf(semanal))
        val miembro = crear(ruben, semanal, hoy, tareas, hogar = abierto).also { observar(it) }
        assertTrue(miembro.estado.value.puedeEditar)
        assertFalse(miembro.estado.value.puedeAdministrar)
        miembro.pausar(hoy, viernes)
        miembro.reanudar()
        miembro.eliminar {}
        advanceUntilIdle()
        assertTrue(tareas.llamadas.isEmpty())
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

private class TareasFalsas(
    lista: List<Tarea>,
    hechas: List<Completada> = emptyList(),
    private val respuesta: Resultado<Unit> = Resultado.Exito(Unit),
) : RepositorioTareas {
    override val tareas = MutableStateFlow(lista)
    override val historial = MutableStateFlow(hechas)
    val llamadas = mutableListOf<String>()

    private fun responder(llamada: String, alSalirBien: () -> Unit = {}): Resultado<Unit> {
        llamadas += llamada
        if (respuesta is Resultado.Exito) alSalirBien()
        return respuesta
    }

    override suspend fun guardar(tarea: Tarea): Resultado<Unit> = responder("guardar ${tarea.id}")

    override suspend fun eliminar(hogarId: String, tareaId: String): Resultado<Unit> = responder("eliminar $hogarId $tareaId")

    override suspend fun pausar(hogarId: String, tareaId: String, desde: LocalDate, hasta: LocalDate): Resultado<Unit> =
        responder("pausar $hogarId $tareaId $desde $hasta")

    override suspend fun reanudar(hogarId: String, tareaId: String): Resultado<Unit> = responder("reanudar $hogarId $tareaId")

    override suspend fun completar(hogarId: String, tareaId: String, fecha: LocalDate): Resultado<Unit> =
        responder("completar $hogarId $tareaId $fecha")

    override suspend fun desmarcar(hogarId: String, tareaId: String, fecha: LocalDate): Resultado<Unit> =
        responder("desmarcar $hogarId $tareaId $fecha") {
            historial.value = historial.value.filterNot { it.tareaId == tareaId && it.ocurrencia == fecha }
        }
}
