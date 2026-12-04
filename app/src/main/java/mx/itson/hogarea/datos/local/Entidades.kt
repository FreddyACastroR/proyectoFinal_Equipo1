package mx.itson.hogarea.datos.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import mx.itson.hogarea.datos.Estado
import java.time.LocalDate

@Entity(tableName = "usuarios", indices = [Index(value = ["correo"], unique = true)])
data class UsuarioEntidad(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val correo: String,
    val contrasena: String,
    val genero: String = "",
    val nacimiento: LocalDate? = null,
    @ColumnInfo(defaultValue = "1") val recordatorios: Boolean = true,
    @ColumnInfo(defaultValue = "0") val huella: Boolean = false,
)

@Entity(
    tableName = "hogares",
    foreignKeys = [ForeignKey(entity = UsuarioEntidad::class, parentColumns = ["id"], childColumns = ["creadorId"])],
    indices = [Index(value = ["codigo"], unique = true), Index("creadorId")],
)
data class HogarEntidad(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val creadorId: Int,
    val codigo: String,
    val codigoVence: LocalDate,
    val miembrosPuedenEditar: Boolean,
    val icono: Int = 0,
    val color: Int = 0,
    @ColumnInfo(defaultValue = "1") val recordatorios: Boolean = true,
)

@Entity(
    tableName = "miembros",
    foreignKeys = [
        ForeignKey(entity = HogarEntidad::class, parentColumns = ["id"], childColumns = ["hogarId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = UsuarioEntidad::class, parentColumns = ["id"], childColumns = ["usuarioId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index(value = ["hogarId", "usuarioId"], unique = true), Index("usuarioId")],
)
data class MiembroEntidad(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hogarId: Int,
    val usuarioId: Int,
    val rol: String = "Roomie",
    val unidoEl: LocalDate = LocalDate.now(),
)

@Entity(
    tableName = "habitaciones",
    foreignKeys = [ForeignKey(entity = HogarEntidad::class, parentColumns = ["id"], childColumns = ["hogarId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("hogarId")],
)
data class HabitacionEntidad(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hogarId: Int,
    val nombre: String,
    val icono: Int,
    val color: Int,
    val predeterminadas: List<String>,
)

@Entity(
    tableName = "tareas",
    foreignKeys = [ForeignKey(entity = HogarEntidad::class, parentColumns = ["id"], childColumns = ["hogarId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("hogarId")],
)
data class TareaEntidad(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hogarId: Int,
    val nombre: String,
    val subtitulo: String = "",
    val dia: String = "",
    val habitacion: String,
    val estado: Estado = Estado.PENDIENTE,
    val descripcion: String = "",
    val recurrencia: String = "Semanal",
    val reparto: String = "Solo una persona",
    val tipo: String = "Manual",
    val dias: Set<Int> = emptySet(),
    val fecha: LocalDate? = null,
    val pausadaHasta: LocalDate? = null,
    val fechaInicio: LocalDate? = null,
    val pausadaDesde: LocalDate? = null,
)

@Entity(
    tableName = "asignaciones",
    primaryKeys = ["tareaId", "usuarioId"],
    foreignKeys = [
        ForeignKey(entity = TareaEntidad::class, parentColumns = ["id"], childColumns = ["tareaId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = UsuarioEntidad::class, parentColumns = ["id"], childColumns = ["usuarioId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("usuarioId")],
)
data class AsignacionEntidad(val tareaId: Int, val usuarioId: Int, val orden: Int)

@Entity(
    tableName = "puntos",
    foreignKeys = [ForeignKey(entity = UsuarioEntidad::class, parentColumns = ["id"], childColumns = ["usuarioId"], onDelete = ForeignKey.CASCADE)],
)
data class PuntosEntidad(
    @PrimaryKey val usuarioId: Int,
    val ganados: Int = 0,
    val disponibles: Int = 0,
    val completadas: Int = 0,
)

@Entity(
    tableName = "recompensas",
    foreignKeys = [ForeignKey(entity = HogarEntidad::class, parentColumns = ["id"], childColumns = ["hogarId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("hogarId")],
)
data class RecompensaEntidad(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hogarId: Int,
    val nombre: String,
    val costo: Int,
)

@Entity(
    tableName = "canjes",
    foreignKeys = [ForeignKey(entity = UsuarioEntidad::class, parentColumns = ["id"], childColumns = ["usuarioId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("usuarioId")],
)
data class CanjeEntidad(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val usuarioId: Int,
    val recompensa: String,
    val costo: Int,
    val fecha: LocalDate = LocalDate.now(),
)

@Entity(
    tableName = "historial",
    foreignKeys = [
        ForeignKey(entity = HogarEntidad::class, parentColumns = ["id"], childColumns = ["hogarId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = TareaEntidad::class, parentColumns = ["id"], childColumns = ["tareaId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("hogarId"), Index(value = ["tareaId", "ocurrencia"], unique = true)],
)
data class CompletadaEntidad(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hogarId: Int,
    val tarea: String,
    val detalle: String,
    val quienes: List<Int>,
    val puntos: Int,
    val fecha: LocalDate = LocalDate.now(),
    val tareaId: Int? = null,
    val ocurrencia: LocalDate? = null,
)

@Entity(
    tableName = "notificaciones",
    foreignKeys = [ForeignKey(entity = UsuarioEntidad::class, parentColumns = ["id"], childColumns = ["usuarioId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("usuarioId")],
)
data class NotificacionEntidad(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val usuarioId: Int,
    val titulo: String,
    val detalle: String,
    val hora: String,
    val fecha: LocalDate = LocalDate.now(),
)

@Entity(tableName = "sesion")
data class SesionEntidad(
    @PrimaryKey val id: Int = 1,
    val usuarioId: Int? = null,
    val hogarActivoId: Int? = null,
    val temaOscuro: Boolean? = null,
)
