package mx.itson.hogarea.datos

import android.content.Context
import android.util.Log
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.room.withTransaction
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import mx.itson.hogarea.datos.local.CompletadaEntidad
import mx.itson.hogarea.datos.local.DatosIniciales
import mx.itson.hogarea.datos.local.HabitacionEntidad
import mx.itson.hogarea.datos.local.HogarEntidad
import mx.itson.hogarea.datos.local.HogareaDatabase
import mx.itson.hogarea.datos.local.MiembroEntidad
import mx.itson.hogarea.datos.local.RecompensaEntidad
import mx.itson.hogarea.datos.local.TareaEntidad
import mx.itson.hogarea.datos.local.UsuarioEntidad
import java.time.LocalDate
import java.time.YearMonth

object Repositorio {
    private var db: HogareaDatabase? = null

    val base: HogareaDatabase get() = checkNotNull(db) { "Falta llamar a Repositorio.iniciar() en HogareaApp" }

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val pendientes = Channel<suspend HogareaDatabase.() -> Unit>(Channel.UNLIMITED)

    private var filasUsuarios by mutableStateOf(DatosIniciales.usuarios)
    private var filasHogares by mutableStateOf(DatosIniciales.hogares)
    private var filasMiembros by mutableStateOf(DatosIniciales.miembros)
    private var filasHabitaciones by mutableStateOf(DatosIniciales.habitaciones)
    private var filasTareas by mutableStateOf(DatosIniciales.tareas)
    private var filasAsignaciones by mutableStateOf(DatosIniciales.asignaciones)
    private var filasPuntos by mutableStateOf(DatosIniciales.puntos)
    private var filasRecompensas by mutableStateOf(DatosIniciales.recompensas)
    private var filasCanjes by mutableStateOf(DatosIniciales.canjes)
    private var filasHistorial by mutableStateOf(DatosIniciales.historial.asReversed())
    private var filasNotificaciones by mutableStateOf(DatosIniciales.notificaciones.asReversed())

    var listo by mutableStateOf(false)
        private set

    fun iniciar(context: Context) {
        if (db != null) return
        val base = HogareaDatabase.obtener(context)
        db = base
        alcance.launch {
            DatosIniciales.sembrar(base)
            Sesion.cargar()
            observar(base.usuarioDao().todos()) { filasUsuarios = it }
            observar(base.hogarDao().hogares()) { filasHogares = it }
            observar(base.hogarDao().miembros()) { filasMiembros = it }
            observar(base.habitacionDao().todas()) { filasHabitaciones = it }
            observar(base.tareaDao().todas()) { filasTareas = it }
            observar(base.tareaDao().asignaciones()) { filasAsignaciones = it }
            observar(base.puntosDao().puntos()) { filasPuntos = it }
            observar(base.puntosDao().recompensas()) { filasRecompensas = it }
            observar(base.puntosDao().canjes()) { filasCanjes = it }
            observar(base.historialDao().historial()) { filasHistorial = it }
            observar(base.historialDao().notificaciones()) { filasNotificaciones = it }
            listo = true
        }
        alcance.launch {
            for (escritura in pendientes) {
                try {
                    base.escritura()
                } catch (e: Exception) {
                    Log.e("Repositorio", "No se pudo guardar", e)
                }
            }
        }
    }

    private suspend fun <T> CoroutineScope.observar(flujo: Flow<T>, guardar: (T) -> Unit) {
        val primera = CompletableDeferred<Unit>()
        launch {
            flujo.collect {
                guardar(it)
                primera.complete(Unit)
            }
        }
        primera.await()
    }

    fun escribir(escritura: suspend HogareaDatabase.() -> Unit) {
        if (db != null) pendientes.trySend(escritura)
    }

    suspend fun esperar(condicion: () -> Boolean) {
        withTimeoutOrNull(2_000) { snapshotFlow { condicion() }.first { it } }
    }

    val usuarios: List<Persona> by derivedStateOf { filasUsuarios.map { it.aPersona() } }

    fun usuario(id: Int): Persona? = usuarios.firstOrNull { it.id == id }

    internal fun cuenta(correo: String): UsuarioEntidad? = filasUsuarios.firstOrNull { it.correo == correo.trim().lowercase() }

    fun guardarPreferencias(recordatorios: Boolean, huella: Boolean) {
        val id = Sesion.usuarioId
        escribir { usuarioDao().actualizarPreferencias(id, recordatorios, huella) }
    }

    private val todosLosHogares: List<Hogar> by derivedStateOf {
        filasHogares.map { h -> h.aHogar(filasMiembros.filter { it.hogarId == h.id }) }
    }

    val hogares: List<Hogar> by derivedStateOf {
        todosLosHogares.filter { h -> h.miembros.any { it.id == Sesion.usuarioId } }
    }

    fun hogar(id: Int): Hogar = hogares.firstOrNull { it.id == id } ?: Hogar.VACIO

    internal fun cualquierHogar(id: Int): Hogar? = todosLosHogares.firstOrNull { it.id == id }

    fun rolDe(hogar: Hogar, persona: Persona): String = hogar.roles[persona.id] ?: "Roomie"

    fun guardarHogar(hogar: Hogar) = escribir {
        hogarDao().actualizar(hogar.id, hogar.nombre, hogar.miembrosPuedenEditar, hogar.icono, hogar.color, hogar.recordatorios)
    }

    suspend fun crearHogar(nombre: String, puedenEditar: Boolean, icono: Int, color: Int, habitaciones: List<String>): Int {
        val db = base
        val yo = Sesion.usuarioId
        val id = db.hogarDao().insertar(
            HogarEntidad(
                nombre = nombre,
                creadorId = yo,
                codigo = codigoUnico(nombre),
                codigoVence = LocalDate.now().plusDays(7),
                miembrosPuedenEditar = puedenEditar,
                icono = icono,
                color = color,
            ),
        ).toInt()
        db.hogarDao().agregarMiembro(MiembroEntidad(hogarId = id, usuarioId = yo))
        db.habitacionDao().insertar(
            habitaciones.map { HabitacionEntidad(hogarId = id, nombre = it, icono = iconoSugerido(it), color = 0, predeterminadas = emptyList()) },
        )
        esperar { hogares.any { it.id == id } }
        Sesion.elegirHogar(id)
        return id
    }

    suspend fun codigoUnico(nombre: String): String {
        val letras = nombre.filter { it.isLetter() }.uppercase().take(4).padEnd(4, 'X')
        val simbolos = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        while (true) {
            val codigo = letras + "-" + (1..4).map { simbolos.random() }.joinToString("")
            if (!base.hogarDao().existeCodigo(codigo)) return codigo
        }
    }

    fun quitarDelHogar(hogar: Hogar, persona: Persona) {
        val yo = Sesion.usuario
        val seSale = persona.id == yo.id
        val lista = if (seSale) {
            avisos(hogar, "${yo.corto} salió de ${hogar.nombre}", "Revisa las tareas que tenía asignadas")
        } else {
            avisos(hogar, "${persona.corto} ya no está en ${hogar.nombre}", "Revisa las tareas que tenía asignadas", hogar.miembros - persona) +
                avisos(hogar, "Ya no eres miembro de ${hogar.nombre}", "Te quitó ${yo.corto}", listOf(persona))
        }
        escribir {
            withTransaction {
                hogarDao().sacar(hogar.id, persona.id)
                historialDao().avisar(lista)
            }
        }
        if (seSale && Sesion.hogarActivo.id == hogar.id) {
            Sesion.elegirHogar(hogares.firstOrNull { it.id != hogar.id }?.id ?: 0)
        }
    }

    fun cambiarRol(hogar: Hogar, persona: Persona, rol: String) = escribir {
        hogarDao().cambiarRol(hogar.id, persona.id, rol)
    }

    private val todasLasHabitaciones: List<Habitacion> by derivedStateOf { filasHabitaciones.map { it.aHabitacion() } }

    fun habitacionesDe(hogarId: Int): List<Habitacion> = todasLasHabitaciones.filter { it.hogarId == hogarId }

    val habitaciones: List<Habitacion> get() = habitacionesDe(Sesion.hogarActivo.id)

    fun habitacion(id: Int): Habitacion? = todasLasHabitaciones.firstOrNull { it.id == id }

    fun guardarHabitacion(habitacion: Habitacion) {
        val hogarId = if (habitacion.hogarId != 0) habitacion.hogarId else Sesion.hogarActivo.id
        val anterior = habitacion(habitacion.id)?.nombre
        escribir { habitacionDao().guardarConNombre(habitacion.aEntidad(hogarId), anterior) }
    }

    fun eliminarHabitacion(id: Int) = escribir { habitacionDao().eliminar(id) }

    val tareas: List<Tarea> by derivedStateOf {
        val mios = hogares.associateBy { it.id }
        filasTareas.filter { it.hogarId in mios }.map { t ->
            val asignados = filasAsignaciones.filter { it.tareaId == t.id }.sortedBy { it.orden }.mapNotNull { usuario(it.usuarioId) }
            t.aTarea(mios.getValue(t.hogarId).nombre, asignados)
        }
    }

    fun tarea(id: Int): Tarea? = tareas.firstOrNull { it.id == id }

    fun guardarTarea(tarea: Tarea) = escribir {
        tareaDao().guardarConAsignados(tarea.aEntidad(), tarea.asignados.map { it.id })
    }

    fun eliminarTarea(id: Int) = escribir { tareaDao().eliminar(id) }

    fun pausar(tarea: Tarea, desde: LocalDate, hasta: LocalDate) {
        val hogar = hogar(tarea.hogarId)
        val lista = avisos(hogar, "${Sesion.usuario.corto} pausó ${tarea.nombre}", "${hogar.nombre} · hasta el ${fechaCorta(hasta)}")
        escribir {
            withTransaction {
                tareaDao().pausar(tarea.id, desde, hasta)
                historialDao().avisar(lista)
            }
        }
    }

    fun reanudar(tarea: Tarea) {
        val hogar = hogar(tarea.hogarId)
        val lista = avisos(hogar, "${Sesion.usuario.corto} reanudó ${tarea.nombre}", hogar.nombre)
        escribir {
            withTransaction {
                tareaDao().pausar(tarea.id, null, null)
                historialDao().avisar(lista)
            }
        }
    }

    val historial: List<Completada> by derivedStateOf {
        val mios = hogares.map { it.id }.toSet()
        filasHistorial.filter { it.hogarId in mios }.map { c ->
            Completada(c.tarea, c.detalle, c.quienes.mapNotNull { usuario(it) }, c.puntos, c.fecha, c.hogarId, c.tareaId, c.ocurrencia)
        }
    }

    private val hechas: Map<Pair<Int, LocalDate>, Completada> by derivedStateOf {
        historial.mapNotNull { c ->
            val tareaId = c.tareaId
            val ocurrencia = c.ocurrencia
            if (tareaId == null || ocurrencia == null) null else (tareaId to ocurrencia) to c
        }.toMap()
    }

    fun completada(tareaId: Int, fecha: LocalDate): Completada? = hechas[tareaId to fecha]

    fun turno(tarea: Tarea, fecha: LocalDate): Turno = turnoDe(tarea, fecha, completada(tarea.id, fecha))

    fun turnosDel(dia: LocalDate): List<Turno> = turnosEn(dia, tareas, hechas)

    fun puedeCompletar(turno: Turno, hoy: LocalDate = LocalDate.now()): Boolean =
        turno.estado == Estado.PENDIENTE && turno.fecha <= hoy && tocaEn(turno.tarea, turno.fecha) &&
            (esAdmin(hogar(turno.tarea.hogarId)) || esDe(turno, Sesion.usuario))

    fun completar(tarea: Tarea, fecha: LocalDate) {
        if (completada(tarea.id, fecha) != null) return
        val hogar = hogar(tarea.hogarId)
        val yo = Sesion.usuario
        val quienes = aQuienLeToca(tarea, fecha)
        val fila = CompletadaEntidad(
            hogarId = tarea.hogarId,
            tarea = tarea.nombre,
            detalle = "${lugarDe(tarea)} · ${horaActual()}",
            quienes = quienes.map { it.id },
            puntos = PUNTOS_POR_TAREA,
            tareaId = tarea.id,
            ocurrencia = fecha,
        )
        val ganan = quienes.filter { it.id != yo.id }
        val lista = avisos(hogar, "Ganaste $PUNTOS_POR_TAREA puntos", "${yo.corto} completó ${tarea.nombre} · ${hogar.nombre}", ganan) +
            avisos(hogar, "${yo.corto} completó ${tarea.nombre}", hogar.nombre, hogar.miembros - ganan.toSet())
        escribir {
            withTransaction {
                if (historialDao().agregar(fila) == -1L) return@withTransaction
                quienes.forEach { puntosDao().sumar(it.id, PUNTOS_POR_TAREA) }
                historialDao().avisar(lista)
            }
        }
    }

    fun disponibles(persona: Persona): Int = filasPuntos.firstOrNull { it.usuarioId == persona.id }?.disponibles ?: 0

    fun completadasDelMes(persona: Persona, hogar: Hogar? = null): Int =
        completadasDe(historial, persona, YearMonth.now(), hogar?.id)

    fun puntosDelMes(persona: Persona, hogar: Hogar): Int = puntosDe(historial, persona, YearMonth.now(), hogar.id)

    fun podio(hogar: Hogar): List<Pair<Persona, Int>> = podioDelMes(historial, hogar, YearMonth.now())

    fun reconocimientos(hogar: Hogar): List<Reconocimiento> = reconocimientosDelMes(historial, hogar, YearMonth.now())

    fun recompensas(hogar: Hogar): List<Recompensa> =
        filasRecompensas.filter { it.hogarId == hogar.id }.map { Recompensa(it.nombre, it.costo, it.id) }

    fun canjesDe(persona: Persona): List<Canje> =
        filasCanjes.filter { it.usuarioId == persona.id }.map { Canje(persona, it.recompensa, it.costo) }

    fun canjear(persona: Persona, recompensa: Recompensa): Boolean {
        if (disponibles(persona) < recompensa.costo) return false
        escribir { puntosDao().canjear(persona.id, recompensa.nombre, recompensa.costo) }
        return true
    }

    fun agregarRecompensa(hogar: Hogar, nombre: String, costo: Int) = escribir {
        puntosDao().agregarRecompensa(RecompensaEntidad(hogarId = hogar.id, nombre = nombre, costo = costo))
    }

    val notificaciones: List<Notificacion> by derivedStateOf {
        filasNotificaciones.filter { it.usuarioId == Sesion.usuarioId }.map { n ->
            Notificacion(n.titulo, n.detalle, n.hora, etiquetaDia(n.fecha, corta = true))
        }
    }

    private fun UsuarioEntidad.aPersona() = Persona(id, nombre, correo, genero, nacimiento, recordatorios, huella)

    private fun HogarEntidad.aHogar(suyos: List<MiembroEntidad>) = Hogar(
        id = id,
        nombre = nombre,
        creador = usuario(creadorId) ?: Persona.NADIE,
        miembros = suyos.mapNotNull { usuario(it.usuarioId) },
        codigo = codigo,
        miembrosPuedenEditar = miembrosPuedenEditar,
        icono = icono,
        color = color,
        roles = suyos.associate { it.usuarioId to it.rol },
        unidos = suyos.associate { it.usuarioId to it.unidoEl },
        codigoVence = codigoVence,
        recordatorios = recordatorios,
    )

    private fun HabitacionEntidad.aHabitacion() = Habitacion(nombre, predeterminadas, icono, color, id, hogarId)

    private fun Habitacion.aEntidad(hogarId: Int) = HabitacionEntidad(id, hogarId, nombre, icono, color, predeterminadas)

    private fun TareaEntidad.aTarea(nombreHogar: String, asignados: List<Persona>) = Tarea(
        id = id, nombre = nombre, hogar = nombreHogar, habitacion = habitacion, asignados = asignados,
        descripcion = descripcion, recurrencia = recurrencia, reparto = reparto, tipo = tipo, dias = dias, fecha = fecha,
        fechaInicio = fechaInicio, pausadaDesde = pausadaDesde, pausadaHasta = pausadaHasta, hogarId = hogarId,
    )

    private fun Tarea.aEntidad() = TareaEntidad(
        id = id, hogarId = hogarId, nombre = nombre, habitacion = habitacion, descripcion = descripcion,
        recurrencia = recurrencia, reparto = reparto, tipo = tipo, dias = dias, fecha = fecha,
        pausadaHasta = pausadaHasta, fechaInicio = fechaInicio, pausadaDesde = pausadaDesde,
    )
}
