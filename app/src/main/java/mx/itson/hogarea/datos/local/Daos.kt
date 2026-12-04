package mx.itson.hogarea.datos.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface UsuarioDao {
    @Query("SELECT * FROM usuarios ORDER BY id")
    fun todos(): Flow<List<UsuarioEntidad>>

    @Query("SELECT * FROM usuarios WHERE correo = :correo LIMIT 1")
    suspend fun porCorreo(correo: String): UsuarioEntidad?

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contar(): Int

    @Insert
    suspend fun insertar(usuario: UsuarioEntidad): Long

    @Update
    suspend fun actualizar(usuario: UsuarioEntidad)

    @Query("UPDATE usuarios SET nombre = :nombre, genero = :genero, nacimiento = :nacimiento WHERE id = :id")
    suspend fun actualizarPerfil(id: Int, nombre: String, genero: String, nacimiento: LocalDate?)

    @Query("UPDATE usuarios SET recordatorios = :recordatorios, huella = :huella WHERE id = :id")
    suspend fun actualizarPreferencias(id: Int, recordatorios: Boolean, huella: Boolean)
}

@Dao
interface HogarDao {
    @Query("SELECT * FROM hogares ORDER BY id")
    fun hogares(): Flow<List<HogarEntidad>>

    @Query("SELECT * FROM miembros ORDER BY id")
    fun miembros(): Flow<List<MiembroEntidad>>

    @Query("SELECT * FROM hogares WHERE codigo = :codigo LIMIT 1")
    suspend fun porCodigo(codigo: String): HogarEntidad?

    @Query("SELECT EXISTS(SELECT 1 FROM hogares WHERE codigo = :codigo)")
    suspend fun existeCodigo(codigo: String): Boolean

    @Query("SELECT * FROM miembros WHERE hogarId = :hogarId ORDER BY id")
    suspend fun miembrosDe(hogarId: Int): List<MiembroEntidad>

    @Insert
    suspend fun insertar(hogar: HogarEntidad): Long

    @Query(
        """UPDATE hogares SET nombre = :nombre, miembrosPuedenEditar = :puedenEditar, icono = :icono, color = :color,
           recordatorios = :recordatorios WHERE id = :id""",
    )
    suspend fun actualizar(id: Int, nombre: String, puedenEditar: Boolean, icono: Int, color: Int, recordatorios: Boolean)

    @Query("UPDATE hogares SET codigo = :codigo, codigoVence = :vence WHERE id = :id")
    suspend fun cambiarCodigo(id: Int, codigo: String, vence: LocalDate)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun agregarMiembro(miembro: MiembroEntidad): Long

    @Query("DELETE FROM miembros WHERE hogarId = :hogarId AND usuarioId = :usuarioId")
    suspend fun quitarMiembro(hogarId: Int, usuarioId: Int)

    @Query("DELETE FROM asignaciones WHERE usuarioId = :usuarioId AND tareaId IN (SELECT id FROM tareas WHERE hogarId = :hogarId)")
    suspend fun quitarAsignaciones(hogarId: Int, usuarioId: Int)

    @Transaction
    suspend fun sacar(hogarId: Int, usuarioId: Int) {
        quitarAsignaciones(hogarId, usuarioId)
        quitarMiembro(hogarId, usuarioId)
    }

    @Query("UPDATE miembros SET rol = :rol WHERE hogarId = :hogarId AND usuarioId = :usuarioId")
    suspend fun cambiarRol(hogarId: Int, usuarioId: Int, rol: String)
}

@Dao
interface HabitacionDao {
    @Query("SELECT * FROM habitaciones ORDER BY id")
    fun todas(): Flow<List<HabitacionEntidad>>

    @Insert
    suspend fun insertar(habitaciones: List<HabitacionEntidad>)

    @Upsert
    suspend fun guardar(habitacion: HabitacionEntidad)

    @Query(
        """UPDATE tareas SET habitacion = :nuevo,
           tipo = CASE WHEN tipo LIKE 'Predeterminada%' THEN 'Predeterminada de ' || :nuevo ELSE tipo END
           WHERE hogarId = :hogarId AND habitacion = :anterior""",
    )
    suspend fun renombrarEnTareas(hogarId: Int, anterior: String, nuevo: String)

    @Transaction
    suspend fun guardarConNombre(habitacion: HabitacionEntidad, anterior: String?) {
        guardar(habitacion)
        if (anterior != null && anterior != habitacion.nombre) renombrarEnTareas(habitacion.hogarId, anterior, habitacion.nombre)
    }

    @Query("DELETE FROM habitaciones WHERE id = :id")
    suspend fun eliminar(id: Int)
}

@Dao
interface TareaDao {
    @Query("SELECT * FROM tareas ORDER BY id")
    fun todas(): Flow<List<TareaEntidad>>

    @Query("SELECT * FROM asignaciones ORDER BY tareaId, orden")
    fun asignaciones(): Flow<List<AsignacionEntidad>>

    @Query("SELECT * FROM tareas WHERE id = :id")
    suspend fun porId(id: Int): TareaEntidad?

    @Insert
    suspend fun insertar(tarea: TareaEntidad): Long

    @Update
    suspend fun actualizar(tarea: TareaEntidad)

    @Query("DELETE FROM asignaciones WHERE tareaId = :tareaId")
    suspend fun quitarAsignados(tareaId: Int)

    @Insert
    suspend fun asignar(asignaciones: List<AsignacionEntidad>)

    @Transaction
    suspend fun guardarConAsignados(tarea: TareaEntidad, asignados: List<Int>): Int {
        val id = if (tarea.id == 0 || porId(tarea.id) == null) {
            insertar(tarea).toInt()
        } else {
            actualizar(tarea)
            tarea.id
        }
        quitarAsignados(id)
        asignar(asignados.mapIndexed { turno, usuarioId -> AsignacionEntidad(id, usuarioId, turno) })
        return id
    }

    @Query("UPDATE tareas SET pausadaDesde = :desde, pausadaHasta = :hasta WHERE id = :id")
    suspend fun pausar(id: Int, desde: LocalDate?, hasta: LocalDate?)

    @Query("DELETE FROM tareas WHERE id = :id")
    suspend fun eliminar(id: Int)
}

@Dao
interface PuntosDao {
    @Query("SELECT * FROM puntos")
    fun puntos(): Flow<List<PuntosEntidad>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun crear(puntos: PuntosEntidad)

    @Query("UPDATE puntos SET ganados = ganados + :cantidad, disponibles = disponibles + :cantidad, completadas = completadas + 1 WHERE usuarioId = :usuarioId")
    suspend fun sumar(usuarioId: Int, cantidad: Int)

    @Query("UPDATE puntos SET disponibles = disponibles - :costo WHERE usuarioId = :usuarioId AND disponibles >= :costo")
    suspend fun gastar(usuarioId: Int, costo: Int): Int

    @Query("SELECT * FROM recompensas ORDER BY costo")
    fun recompensas(): Flow<List<RecompensaEntidad>>

    @Insert
    suspend fun agregarRecompensa(recompensa: RecompensaEntidad)

    @Query("SELECT * FROM canjes ORDER BY id DESC")
    fun canjes(): Flow<List<CanjeEntidad>>

    @Insert
    suspend fun agregarCanje(canje: CanjeEntidad)

    @Transaction
    suspend fun canjear(usuarioId: Int, recompensa: String, costo: Int): Boolean {
        if (gastar(usuarioId, costo) == 0) return false
        agregarCanje(CanjeEntidad(usuarioId = usuarioId, recompensa = recompensa, costo = costo))
        return true
    }
}

@Dao
interface HistorialDao {
    @Query("SELECT * FROM historial ORDER BY fecha DESC, id DESC")
    fun historial(): Flow<List<CompletadaEntidad>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun agregar(completada: CompletadaEntidad): Long

    @Query("SELECT * FROM notificaciones ORDER BY fecha DESC, id DESC")
    fun notificaciones(): Flow<List<NotificacionEntidad>>

    @Insert
    suspend fun avisar(notificaciones: List<NotificacionEntidad>)
}

@Dao
interface SemillaDao {
    @Insert suspend fun usuarios(filas: List<UsuarioEntidad>)
    @Insert suspend fun hogares(filas: List<HogarEntidad>)
    @Insert suspend fun miembros(filas: List<MiembroEntidad>)
    @Insert suspend fun habitaciones(filas: List<HabitacionEntidad>)
    @Insert suspend fun tareas(filas: List<TareaEntidad>)
    @Insert suspend fun asignaciones(filas: List<AsignacionEntidad>)
    @Insert suspend fun puntos(filas: List<PuntosEntidad>)
    @Insert suspend fun recompensas(filas: List<RecompensaEntidad>)
    @Insert suspend fun canjes(filas: List<CanjeEntidad>)
    @Insert suspend fun historial(filas: List<CompletadaEntidad>)
    @Insert suspend fun notificaciones(filas: List<NotificacionEntidad>)
}

@Dao
interface SesionDao {
    @Query("SELECT * FROM sesion WHERE id = 1")
    suspend fun leer(): SesionEntidad?

    @Upsert
    suspend fun guardar(sesion: SesionEntidad)
}
