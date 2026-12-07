package mx.itson.hogarea.datos

import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import mx.itson.hogarea.Contenedor
import mx.itson.hogarea.dominio.modelo.Aviso
import mx.itson.hogarea.dominio.modelo.Canje
import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.dominio.modelo.Habitacion
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Recompensa
import mx.itson.hogarea.dominio.modelo.Reconocimiento
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.modelo.Turno
import mx.itson.hogarea.dominio.reglas.Ventana
import mx.itson.hogarea.dominio.reglas.completadasDe
import mx.itson.hogarea.dominio.reglas.etiquetaDia
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.podioDelMes
import mx.itson.hogarea.dominio.reglas.puedeCompletar
import mx.itson.hogarea.dominio.reglas.puntosDe
import mx.itson.hogarea.dominio.reglas.reconocimientosDelMes
import mx.itson.hogarea.dominio.reglas.textoHora
import mx.itson.hogarea.dominio.reglas.turnoDe
import mx.itson.hogarea.dominio.reglas.turnosEn
import mx.itson.hogarea.dominio.reglas.ventana
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.dominio.repositorio.mensaje
import java.time.LocalDate
import java.time.YearMonth

data class Notificacion(val titulo: String, val detalle: String, val hora: String, val cuando: String)

object Repositorio {
    internal lateinit var contenedor: Contenedor
        private set

    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    var listo by mutableStateOf(false)
        private set

    var mensaje by mutableStateOf<String?>(null)

    internal var sesionId by mutableStateOf<String?>(null)
    internal var perfil by mutableStateOf<Persona?>(null)
    internal var tema by mutableStateOf<Boolean?>(null)
    internal var hogarActivoId by mutableStateOf<String?>(null)

    var hogares by mutableStateOf<List<Hogar>>(emptyList())
        private set
    var tareas by mutableStateOf<List<Tarea>>(emptyList())
        private set
    var historial by mutableStateOf<List<Completada>>(emptyList())
        private set

    private var todasLasHabitaciones by mutableStateOf<List<Habitacion>>(emptyList())
    private var todasLasRecompensas by mutableStateOf<List<Recompensa>>(emptyList())
    private var todosLosCanjes by mutableStateOf<List<Canje>>(emptyList())
    private var avisos by mutableStateOf<List<Aviso>>(emptyList())

    internal var filtroHogarId by mutableStateOf("")
        private set
    internal var filtroTodoElHogar by mutableStateOf(false)
        private set

    fun iniciar(contenedor: Contenedor) {
        if (::contenedor.isInitialized) return
        this.contenedor = contenedor
        alcance.launch {
            observar(contenedor.sesion.usuarioId) { sesionId = it }
            observar(contenedor.perfil.perfil) { perfil = it }
            observar(contenedor.perfil.temaOscuro) { tema = it }
            observar(contenedor.perfil.hogarActivoId) { hogarActivoId = it }
            observar(contenedor.hogares.hogares) { hogares = it }
            observar(contenedor.hogares.habitaciones) { todasLasHabitaciones = it }
            observar(contenedor.tareas.tareas) { tareas = it }
            observar(contenedor.tareas.historial) { historial = it }
            observar(contenedor.puntos.recompensas) { todasLasRecompensas = it }
            observar(contenedor.puntos.canjes) { todosLosCanjes = it }
            observar(contenedor.avisos.avisos) { avisos = it }
            observar(contenedor.vistaTareas.hogarId) { filtroHogarId = it }
            observar(contenedor.vistaTareas.todoElHogar) { filtroTodoElHogar = it }
            listo = true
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

    internal fun lanzar(accion: suspend Contenedor.() -> Resultado<*>) {
        alcance.launch { contenedor.accion().mensaje?.let { mensaje = it } }
    }

    internal suspend fun refrescar() {
        hogares = contenedor.hogares.hogares.first()
        perfil = contenedor.perfil.perfil.first() ?: perfil
    }

    suspend fun esperar(condicion: () -> Boolean) {
        withTimeoutOrNull(5_000) { snapshotFlow { condicion() }.first { it } }
    }

    val usuarios: List<Persona> by derivedStateOf {
        (listOfNotNull(perfil) + hogares.flatMap { it.personas }).distinctBy { it.id }
    }

    fun usuario(id: String): Persona? = usuarios.firstOrNull { it.id == id }

    fun guardarPreferencias(recordatorios: Boolean) = contenedor.perfil.guardarRecordatorios(recordatorios)

    fun hogar(id: String): Hogar = hogares.firstOrNull { it.id == id } ?: Hogar.VACIO

    fun rolDe(hogar: Hogar, persona: Persona): String =
        hogar.miembro(persona.id)?.parentesco?.ifBlank { null } ?: "Sin parentesco"

    fun guardarHogar(hogar: Hogar) = lanzar {
        hogares.actualizar(hogar.id, hogar.nombre, hogar.icono, hogar.color, hogar.miembrosPuedenEditar, hogar.recordatorios)
    }

    suspend fun crearHogar(nombre: String, puedenEditar: Boolean, icono: Int, color: Int, habitaciones: List<String>): Boolean {
        val resultado = contenedor.hogares.crear(nombre, puedenEditar, icono, color, habitaciones)
        if (resultado !is Resultado.Exito) {
            mensaje = resultado.mensaje
            return false
        }
        esperar { hogares.any { it.id == resultado.valor } }
        Sesion.elegirHogar(resultado.valor)
        return true
    }

    fun quitarDelHogar(hogar: Hogar, persona: Persona) {
        val seSale = persona.id == Sesion.usuarioId
        lanzar {
            val resultado = hogares.sacar(hogar.id, persona.id)
            if (resultado is Resultado.Exito && seSale && Sesion.hogarActivo.id == hogar.id) {
                Sesion.elegirHogar(Repositorio.hogares.firstOrNull { it.id != hogar.id }?.id.orEmpty())
            }
            resultado
        }
    }

    fun cambiarRol(hogar: Hogar, persona: Persona, rol: String) = lanzar { hogares.cambiarParentesco(hogar.id, persona.id, rol) }

    fun habitacionesDe(hogarId: String): List<Habitacion> = todasLasHabitaciones.filter { it.hogarId == hogarId }

    val habitaciones: List<Habitacion> get() = habitacionesDe(Sesion.hogarActivo.id)

    fun habitacion(id: String): Habitacion? = todasLasHabitaciones.firstOrNull { it.id == id }

    fun guardarHabitacion(habitacion: Habitacion) {
        val completa = if (habitacion.hogarId.isNotEmpty()) habitacion else habitacion.copy(hogarId = Sesion.hogarActivo.id)
        lanzar { hogares.guardarHabitacion(completa) }
    }

    fun eliminarHabitacion(id: String) {
        val hogarId = habitacion(id)?.hogarId ?: return
        lanzar { hogares.eliminarHabitacion(hogarId, id) }
    }

    fun tarea(id: String): Tarea? = tareas.firstOrNull { it.id == id }

    fun guardarTarea(tarea: Tarea) = lanzar { tareas.guardar(tarea) }

    fun eliminarTarea(id: String) {
        val hogarId = tarea(id)?.hogarId ?: return
        lanzar { tareas.eliminar(hogarId, id) }
    }

    fun pausar(tarea: Tarea, desde: LocalDate, hasta: LocalDate) = lanzar { tareas.pausar(tarea.hogarId, tarea.id, desde, hasta) }

    fun reanudar(tarea: Tarea) = lanzar { tareas.reanudar(tarea.hogarId, tarea.id) }

    private val hechas: Map<Pair<String, LocalDate>, Completada> by derivedStateOf {
        historial.mapNotNull { c ->
            val tareaId = c.tareaId
            val ocurrencia = c.ocurrencia
            if (tareaId == null || ocurrencia == null) null else (tareaId to ocurrencia) to c
        }.toMap()
    }

    fun completada(tareaId: String, fecha: LocalDate): Completada? = hechas[tareaId to fecha]

    fun turno(tarea: Tarea, fecha: LocalDate): Turno = turnoDe(tarea, fecha, completada(tarea.id, fecha))

    fun turnosDel(dia: LocalDate): List<Turno> = turnosEn(dia, tareas, hechas)

    fun puedeCompletar(turno: Turno, hoy: LocalDate = fechaDeHoy()): Boolean =
        turno.estado == Estado.PENDIENTE && ventana(turno.tarea, turno.fecha, hoy) == Ventana.Abierta &&
            puedeCompletar(hogar(turno.tarea.hogarId), Sesion.usuarioId, turno.quienes.map { it.id })

    fun completar(tarea: Tarea, fecha: LocalDate) {
        if (completada(tarea.id, fecha) != null) return
        lanzar { tareas.completar(tarea.hogarId, tarea.id, fecha) }
    }

    fun disponibles(persona: Persona, hogar: Hogar? = null): Int =
        (if (hogar != null) listOf(hogar) else hogares).sumOf { it.miembro(persona.id)?.puntos ?: 0 }

    fun completadasDelMes(persona: Persona, hogar: Hogar? = null): Int =
        completadasDe(historial, persona, YearMonth.from(fechaDeHoy()), hogar?.id)

    fun puntosDelMes(persona: Persona, hogar: Hogar): Int = puntosDe(historial, persona, YearMonth.from(fechaDeHoy()), hogar.id)

    fun podio(hogar: Hogar): List<Pair<Persona, Int>> = podioDelMes(historial, hogar, YearMonth.from(fechaDeHoy()))

    fun reconocimientos(hogar: Hogar): List<Reconocimiento> = reconocimientosDelMes(historial, hogar, YearMonth.from(fechaDeHoy()))

    fun recompensas(hogar: Hogar): List<Recompensa> = todasLasRecompensas.filter { it.hogarId == hogar.id }

    fun canjesDe(persona: Persona, hogar: Hogar? = null): List<Canje> =
        todosLosCanjes.filter { it.persona.id == persona.id && (hogar == null || it.hogarId == hogar.id) }

    fun canjear(persona: Persona, recompensa: Recompensa): Boolean {
        if (disponibles(persona, hogar(recompensa.hogarId)) < recompensa.costo) return false
        lanzar { puntos.canjear(recompensa.hogarId, recompensa.id) }
        return true
    }

    fun agregarRecompensa(hogar: Hogar, nombre: String, costo: Int) = lanzar { puntos.agregarRecompensa(hogar.id, nombre, costo) }

    val notificaciones: List<Notificacion> by derivedStateOf {
        avisos.map { Notificacion(it.titulo, it.detalle, textoHora(it.creadoEn), etiquetaDia(it.creadoEn.toLocalDate(), corta = true)) }
    }
}
