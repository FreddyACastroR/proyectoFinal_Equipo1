package mx.itson.hogarea.datos.remoto.firestore.dto

data class Documento<T>(val id: String, val datos: T)

data class PerfilDoc(
    val nombre: String = "",
    val correo: String = "",
    val genero: String = "",
    val nacimiento: String? = null,
    val recordatorios: Boolean = true,
    val temaOscuro: Boolean? = null,
    val hogarActivoId: String? = null,
)

data class HogarDoc(
    val nombre: String = "",
    val icono: Int = 0,
    val color: Int = 0,
    val codigo: String = "",
    val codigoVence: String? = null,
    val miembrosPuedenEditar: Boolean = false,
    val recordatorios: Boolean = true,
    val creadorId: String = "",
    val miembrosIds: List<String> = emptyList(),
    val creadoEn: Long = 0,
)

data class MiembroDoc(
    val nombre: String = "",
    val correo: String = "",
    val permiso: String = "MIEMBRO",
    val parentesco: String = "",
    val unidoEl: String? = null,
    val puntos: Int = 0,
)

data class HabitacionDoc(
    val nombre: String = "",
    val icono: Int = 14,
    val color: Int = 0,
    val predeterminadas: List<String> = emptyList(),
)

data class PredeterminadaDoc(
    val nombre: String = "",
    val icono: String = "tarea",
    val habitacion: String = "",
)

data class TareaDoc(
    val nombre: String = "",
    val icono: String = "tarea",
    val habitacion: String = "",
    val descripcion: String = "",
    val origen: String = "PROPIA",
    val recurrencia: String = "",
    val reparto: String = "",
    val dias: List<Int> = emptyList(),
    val fecha: String? = null,
    val fechaInicio: String? = null,
    val pausadaDesde: String? = null,
    val pausadaHasta: String? = null,
    val asignados: List<String> = emptyList(),
    val creadaPor: String = "",
)

data class CompletadaDoc(
    val tareaId: String? = null,
    val tarea: String = "",
    val icono: String = "tarea",
    val detalle: String = "",
    val ocurrencia: String? = null,
    val fecha: String? = null,
    val quienes: List<String> = emptyList(),
    val puntos: Int = 0,
    val completadaPor: String = "",
)

data class RecompensaDoc(
    val nombre: String = "",
    val costo: Int = 0,
)

data class CanjeDoc(
    val usuarioId: String = "",
    val recompensa: String = "",
    val costo: Int = 0,
    val fecha: String? = null,
)

data class AvisoDoc(
    val tipo: String = "",
    val titulo: String = "",
    val detalle: String = "",
    val icono: String = "",
    val hogarId: String = "",
    val creadoEn: Long = 0,
)
