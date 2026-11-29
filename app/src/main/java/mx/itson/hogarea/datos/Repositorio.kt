package mx.itson.hogarea.datos

import android.content.Context
import android.util.Log
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import mx.itson.hogarea.datos.local.CanjeEntidad
import mx.itson.hogarea.datos.local.DatosIniciales
import mx.itson.hogarea.datos.local.HabitacionEntidad
import mx.itson.hogarea.datos.local.HogarEntidad
import mx.itson.hogarea.datos.local.HogareaDatabase
import mx.itson.hogarea.datos.local.MiembroEntidad
import mx.itson.hogarea.datos.local.RecompensaEntidad
import mx.itson.hogarea.datos.local.TareaEntidad
import mx.itson.hogarea.datos.local.UsuarioEntidad
import java.time.LocalDate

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
    private var filasCanjes by mutableStateOf(emptyList<CanjeEntidad>())
    private var filasReconocimientos by mutableStateOf(DatosIniciales.reconocimientos)
    private var filasHistorial by mutableStateOf(DatosIniciales.historial)
    private var filasNotificaciones by mutableStateOf(DatosIniciales.notificaciones)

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
            observar(base.puntosDao().reconocimientos()) { filasReconocimientos = it }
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

    private val todosLosHogares: List<Hogar> by derivedStateOf {
        filasHogares.map { h -> h.aHogar(filasMiembros.filter { it.hogarId == h.id }) }
    }

    val hogares: List<Hogar> by derivedStateOf {
        todosLosHogares.filter { h -> h.miembros.any { it.id == Sesion.usuarioId } }
    }

    fun hogar(id: Int): Hogar = hogares.firstOrNull { it.id == id } ?: Hogar.VACIO

    fun rolDe(hogar: Hogar, persona: Persona): String = hogar.roles[persona.id] ?: "Roomie"

    fun guardarHogar(hogar: Hogar) = escribir {
        hogarDao().actualizar(hogar.id, hogar.nombre, hogar.miembrosPuedenEditar, hogar.icono, hogar.color)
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
        escribir { hogarDao().quitarMiembro(hogar.id, persona.id) }
        if (persona.id == Sesion.usuarioId && Sesion.hogarActivo.id == hogar.id) {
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
        escribir { habitacionDao().guardar(habitacion.aEntidad(hogarId)) }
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

    fun cambiarEstado(id: Int, estado: Estado) {
        val antes = tarea(id) ?: return
        escribir {
            tareaDao().cambiarEstado(id, estado)
            if (estado == Estado.COMPLETADA && antes.estado != Estado.COMPLETADA) {
                antes.asignados.forEach { puntosDao().sumar(it.id, 10) }
            }
        }
    }

    fun eliminarTarea(id: Int) = escribir { tareaDao().eliminar(id) }


    fun ganados(persona: Persona): Int = filasPuntos.firstOrNull { it.usuarioId == persona.id }?.ganados ?: 0

    fun disponibles(persona: Persona): Int = filasPuntos.firstOrNull { it.usuarioId == persona.id }?.disponibles ?: 0

    fun completadasDelMes(persona: Persona): Int = filasPuntos.firstOrNull { it.usuarioId == persona.id }?.completadas ?: 0

    fun podio(hogar: Hogar): List<Pair<Persona, Int>> = hogar.miembros.map { it to ganados(it) }.sortedByDescending { it.second }

    fun recompensas(hogar: Hogar): List<Recompensa> =
        filasRecompensas.filter { it.hogarId == hogar.id }.map { Recompensa(it.nombre, it.costo, it.id) }

    fun canjesDe(persona: Persona): List<Canje> =
        filasCanjes.filter { it.usuarioId == persona.id }.map { Canje(persona, it.recompensa, it.costo) }

    fun reconocimientos(hogar: Hogar): List<Reconocimiento> = filasReconocimientos.mapNotNull { r ->
        hogar.miembros.firstOrNull { it.id == r.usuarioId }?.let { Reconocimiento(r.titulo, it, r.motivo) }
    }

    fun canjear(persona: Persona, recompensa: Recompensa): Boolean {
        if (disponibles(persona) < recompensa.costo) return false
        escribir { puntosDao().canjear(persona.id, recompensa.nombre, recompensa.costo) }
        return true
    }

    fun agregarRecompensa(hogar: Hogar, nombre: String, costo: Int) = escribir {
        puntosDao().agregarRecompensa(RecompensaEntidad(hogarId = hogar.id, nombre = nombre, costo = costo))
    }


    val historial: List<Completada> by derivedStateOf {
        val mios = hogares.map { it.id }.toSet()
        filasHistorial.filter { it.hogarId in mios }.map { c ->
            Completada(c.tarea, c.detalle, c.quienes.mapNotNull { usuario(it) }, c.puntos, etiquetaDia(c.fecha))
        }
    }

    val notificaciones: List<Notificacion> by derivedStateOf {
        filasNotificaciones.filter { it.usuarioId == Sesion.usuarioId }.map { n ->
            Notificacion(n.titulo, n.detalle, n.hora, etiquetaDia(n.fecha, corta = true))
        }
    }


    private fun UsuarioEntidad.aPersona() = Persona(id, nombre, correo, genero, nacimiento)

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
    )

    private fun HabitacionEntidad.aHabitacion() = Habitacion(nombre, predeterminadas, icono, color, id, hogarId)

    private fun Habitacion.aEntidad(hogarId: Int) = HabitacionEntidad(id, hogarId, nombre, icono, color, predeterminadas)

    private fun TareaEntidad.aTarea(nombreHogar: String, asignados: List<Persona>) = Tarea(
        id = id, nombre = nombre, subtitulo = subtitulo, dia = dia, hogar = nombreHogar, habitacion = habitacion,
        asignados = asignados, estado = estado, descripcion = descripcion, recurrencia = recurrencia,
        reparto = reparto, tipo = tipo, dias = dias, fecha = fecha, pausadaHasta = pausadaHasta, hogarId = hogarId,
    )

    private fun Tarea.aEntidad() = TareaEntidad(
        id = id, hogarId = hogarId, nombre = nombre, subtitulo = subtitulo, dia = dia, habitacion = habitacion,
        estado = estado, descripcion = descripcion, recurrencia = recurrencia, reparto = reparto, tipo = tipo,
        dias = dias, fecha = fecha, pausadaHasta = pausadaHasta,
    )
}