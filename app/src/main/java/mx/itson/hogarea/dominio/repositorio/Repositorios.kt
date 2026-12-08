package mx.itson.hogarea.dominio.repositorio

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import mx.itson.hogarea.dominio.modelo.Aviso
import mx.itson.hogarea.dominio.modelo.Canje
import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Habitacion
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Invitacion
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Predeterminada
import mx.itson.hogarea.dominio.modelo.Recompensa
import mx.itson.hogarea.dominio.modelo.Tarea
import java.time.LocalDate

fun hogarActivoDe(hogares: List<Hogar>, activoId: String?): Hogar? =
    hogares.firstOrNull { it.id == activoId } ?: hogares.firstOrNull()

interface RepositorioSesion {
    val usuarioId: StateFlow<String?>
    val correo: String
    val cargado: StateFlow<Boolean>
    val despertando: StateFlow<Boolean>
    val hogaresEnServidor: Flow<Int?> get() = flowOf(null)

    suspend fun iniciar(correo: String, contrasena: String): Resultado<Unit>
    suspend fun registrar(nombre: String, genero: String, nacimiento: LocalDate?, correo: String, contrasena: String): Resultado<Unit>
    suspend fun recuperar(correo: String): Resultado<Unit>
    suspend fun verificarContrasena(contrasena: String): Resultado<Unit>
    suspend fun cerrar()
}

interface RepositorioPerfil {
    val perfil: Flow<Persona?>
    val temaOscuro: Flow<Boolean?>
    val hogarActivoId: Flow<String?>

    fun cambiarTema(oscuro: Boolean)
    fun elegirHogar(hogarId: String)
    fun guardarRecordatorios(encendidos: Boolean)
    suspend fun actualizar(nombre: String, genero: String, nacimiento: LocalDate?): Resultado<Unit>
}

interface RepositorioHogares {
    val hogares: Flow<List<Hogar>>
    val habitaciones: Flow<List<Habitacion>>
    val predeterminadas: Flow<List<Predeterminada>>

    suspend fun crear(nombre: String, puedenEditar: Boolean, icono: Int, color: Int, habitaciones: List<String>): Resultado<String>
    suspend fun buscarInvitacion(codigo: String): Resultado<Invitacion>
    suspend fun unirse(codigo: String): Resultado<String>
    suspend fun actualizar(
        hogarId: String,
        nombre: String? = null,
        icono: Int? = null,
        color: Int? = null,
        miembrosPuedenEditar: Boolean? = null,
        recordatorios: Boolean? = null,
    ): Resultado<Unit>
    suspend fun generarCodigo(hogarId: String): Resultado<Unit>
    suspend fun cambiarPermiso(hogarId: String, usuarioId: String, permiso: Permiso): Resultado<Unit>
    suspend fun cambiarParentesco(hogarId: String, usuarioId: String, parentesco: String): Resultado<Unit>
    suspend fun sacar(hogarId: String, usuarioId: String): Resultado<Unit>
    suspend fun guardarHabitacion(habitacion: Habitacion): Resultado<Unit>
    suspend fun eliminarHabitacion(hogarId: String, id: String): Resultado<Unit>
    suspend fun agregarPredeterminada(hogarId: String, nombre: String, icono: String, habitacion: String): Resultado<Unit>
    suspend fun eliminarPredeterminada(hogarId: String, id: String): Resultado<Unit>
}

interface RepositorioTareas {
    val tareas: Flow<List<Tarea>>
    val historial: Flow<List<Completada>>

    suspend fun guardar(tarea: Tarea): Resultado<Unit>
    suspend fun eliminar(hogarId: String, tareaId: String): Resultado<Unit>
    suspend fun pausar(hogarId: String, tareaId: String, desde: LocalDate, hasta: LocalDate): Resultado<Unit>
    suspend fun reanudar(hogarId: String, tareaId: String): Resultado<Unit>
    suspend fun completar(hogarId: String, tareaId: String, fecha: LocalDate): Resultado<Unit>
    suspend fun desmarcar(hogarId: String, tareaId: String, fecha: LocalDate): Resultado<Unit>
}

interface RepositorioPuntos {
    val recompensas: Flow<List<Recompensa>>
    val canjes: Flow<List<Canje>>

    suspend fun agregarRecompensa(hogarId: String, nombre: String, costo: Int): Resultado<Unit>
    suspend fun canjear(hogarId: String, recompensaId: String): Resultado<Unit>
}

interface RepositorioAvisos {
    val avisos: Flow<List<Aviso>>
}
