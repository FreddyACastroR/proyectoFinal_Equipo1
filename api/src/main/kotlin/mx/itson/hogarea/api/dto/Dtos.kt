package mx.itson.hogarea.api.dto

import kotlinx.serialization.Serializable

@Serializable
data class ErrorDto(val codigo: String, val mensaje: String)

@Serializable
data class SaludDto(val estado: String)

@Serializable
data class IdDto(val id: String)

@Serializable
data class PerfilPeticion(val nombre: String = "", val genero: String = "", val nacimiento: String? = null)

@Serializable
data class HogarNuevoPeticion(
    val nombre: String = "",
    val icono: Int = 0,
    val color: Int = 0,
    val miembrosPuedenEditar: Boolean = false,
    val habitaciones: List<String> = emptyList(),
)

@Serializable
data class HogarCambiosPeticion(
    val nombre: String? = null,
    val icono: Int? = null,
    val color: Int? = null,
    val miembrosPuedenEditar: Boolean? = null,
    val recordatorios: Boolean? = null,
)

@Serializable
data class CodigoDto(val codigo: String, val vence: String)

@Serializable
data class MiembroResumenDto(val id: String, val nombre: String)

@Serializable
data class InvitacionDto(
    val hogarId: String,
    val nombre: String,
    val creador: String,
    val miembros: List<MiembroResumenDto>,
    val miembrosPuedenEditar: Boolean,
    val icono: Int,
    val color: Int,
)

@Serializable
data class MiembroCambiosPeticion(val permiso: String? = null, val parentesco: String? = null)

@Serializable
data class HabitacionPeticion(
    val nombre: String = "",
    val icono: Int = 14,
    val color: Int = 0,
    val predeterminadas: List<String> = emptyList(),
)

@Serializable
data class PredeterminadaPeticion(val nombre: String = "", val icono: String = "tarea", val habitacion: String = "")

@Serializable
data class TareaPeticion(
    val nombre: String = "",
    val icono: String = "tarea",
    val habitacion: String = "",
    val descripcion: String = "",
    val predeterminada: Boolean = false,
    val recurrencia: String = "",
    val reparto: String = "",
    val dias: List<Int> = emptyList(),
    val fecha: String? = null,
    val asignados: List<String> = emptyList(),
)

@Serializable
data class PausaPeticion(val desde: String = "", val hasta: String = "")

@Serializable
data class RecompensaPeticion(val nombre: String = "", val costo: Int = 0)
