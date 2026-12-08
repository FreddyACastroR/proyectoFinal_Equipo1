package mx.itson.hogarea.datos.local.entidad

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "perfil")
data class PerfilEntidad(
    @PrimaryKey val id: String,
    val nombre: String,
    val correo: String,
    val genero: String,
    val nacimiento: LocalDate?,
    val recordatorios: Boolean,
    val temaOscuro: Boolean?,
    val hogarActivoId: String?,
)

@Entity(tableName = "hogares")
data class HogarEntidad(
    @PrimaryKey val id: String,
    val nombre: String,
    val creadorId: String,
    val codigo: String,
    val codigoVence: LocalDate?,
    val miembrosPuedenEditar: Boolean,
    val icono: Int,
    val color: Int,
    val recordatorios: Boolean,
)

@Entity(tableName = "miembros", primaryKeys = ["hogarId", "usuarioId"])
data class MiembroEntidad(
    val hogarId: String,
    val usuarioId: String,
    val nombre: String,
    val correo: String,
    val permiso: String,
    val parentesco: String,
    val unidoEl: LocalDate?,
    val puntos: Int,
)

@Entity(tableName = "habitaciones", indices = [Index("hogarId")])
data class HabitacionEntidad(
    @PrimaryKey val id: String,
    val hogarId: String,
    val nombre: String,
    val icono: Int,
    val color: Int,
    val predeterminadas: List<String>,
)

@Entity(tableName = "predeterminadas", indices = [Index("hogarId")])
data class PredeterminadaEntidad(
    @PrimaryKey val id: String,
    val hogarId: String,
    val nombre: String,
    val icono: String,
    val habitacion: String,
)

@Entity(tableName = "tareas", indices = [Index("hogarId")])
data class TareaEntidad(
    @PrimaryKey val id: String,
    val hogarId: String,
    val nombre: String,
    val icono: String,
    val habitacion: String,
    val descripcion: String,
    val recurrencia: String,
    val reparto: String,
    val predeterminada: Boolean,
    val dias: Set<Int>,
    val fecha: LocalDate?,
    val fechaInicio: LocalDate?,
    val pausadaDesde: LocalDate?,
    val pausadaHasta: LocalDate?,
    val asignados: List<String>,
)

@Entity(tableName = "historial", indices = [Index("hogarId")])
data class CompletadaEntidad(
    @PrimaryKey val id: String,
    val hogarId: String,
    val tareaId: String?,
    val tarea: String,
    val icono: String,
    val detalle: String,
    val ocurrencia: LocalDate?,
    val fecha: LocalDate,
    val quienes: List<String>,
    val puntos: Int,
    val completadaPor: String,
)

@Entity(tableName = "recompensas", indices = [Index("hogarId")])
data class RecompensaEntidad(
    @PrimaryKey val id: String,
    val hogarId: String,
    val nombre: String,
    val costo: Int,
)

@Entity(tableName = "canjes", indices = [Index("hogarId")])
data class CanjeEntidad(
    @PrimaryKey val id: String,
    val hogarId: String,
    val usuarioId: String,
    val recompensa: String,
    val costo: Int,
    val fecha: LocalDate?,
)

@Entity(tableName = "avisos")
data class AvisoEntidad(
    @PrimaryKey val id: String,
    val tipo: String,
    val titulo: String,
    val detalle: String,
    val icono: String,
    val hogarId: String,
    val creadoEn: Long,
)
