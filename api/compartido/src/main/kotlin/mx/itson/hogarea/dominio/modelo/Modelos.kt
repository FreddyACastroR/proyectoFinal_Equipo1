package mx.itson.hogarea.dominio.modelo

import java.time.LocalDate
import java.time.LocalDateTime

data class Persona(
    val id: String,
    val nombre: String,
    val correo: String,
    val genero: String = "",
    val nacimiento: LocalDate? = null,
    val recordatorios: Boolean = true,
) {
    val inicial: String get() = nombre.trim().take(1).uppercase()

    val corto: String get() = nombre.trim().substringBefore(" ")

    companion object {
        val NADIE = Persona("", "", "")
    }
}

enum class Permiso { ADMIN, MIEMBRO }

data class Miembro(
    val persona: Persona,
    val permiso: Permiso = Permiso.MIEMBRO,
    val parentesco: String = "",
    val unidoEl: LocalDate? = null,
    val puntos: Int = 0,
)

data class Hogar(
    val id: String = "",
    val nombre: String,
    val creadorId: String = "",
    val miembros: List<Miembro> = emptyList(),
    val codigo: String = "",
    val codigoVence: LocalDate? = null,
    val miembrosPuedenEditar: Boolean = false,
    val icono: Int = 0,
    val color: Int = 0,
    val recordatorios: Boolean = true,
) {
    val personas: List<Persona> get() = miembros.map { it.persona }

    val creador: Persona get() = miembro(creadorId)?.persona ?: Persona.NADIE

    val administradores: List<Persona> get() = miembros.filter { it.permiso == Permiso.ADMIN }.map { it.persona }

    fun miembro(usuarioId: String): Miembro? = miembros.firstOrNull { it.persona.id == usuarioId }

    companion object {
        val VACIO = Hogar(nombre = "Sin hogar")
    }
}

data class Habitacion(
    val nombre: String,
    val predeterminadas: List<String> = emptyList(),
    val icono: Int = 14,
    val color: Int = 0,
    val id: String = "",
    val hogarId: String = "",
)

data class Predeterminada(
    val nombre: String,
    val icono: String,
    val habitacion: String,
    val id: String = "",
    val hogarId: String = "",
)

enum class Estado { PENDIENTE, COMPLETADA, PAUSADA }

data class Tarea(
    val id: String,
    val nombre: String,
    val hogar: String,
    val habitacion: String,
    val asignados: List<Persona>,
    val descripcion: String = "",
    val recurrencia: String = "Semanal",
    val reparto: String = "Solo una persona",
    val predeterminada: Boolean = false,
    val dias: Set<Int> = emptySet(),
    val fecha: LocalDate? = null,
    val fechaInicio: LocalDate? = null,
    val pausadaDesde: LocalDate? = null,
    val pausadaHasta: LocalDate? = null,
    val hogarId: String = "",
    val icono: String = "tarea",
)

data class Completada(
    val tarea: String,
    val detalle: String,
    val quienes: List<Persona>,
    val puntos: Int,
    val fecha: LocalDate,
    val hogarId: String = "",
    val tareaId: String? = null,
    val ocurrencia: LocalDate? = null,
    val icono: String = "tarea",
    val completadaPor: String = "",
) {
    val dia: LocalDate get() = ocurrencia ?: fecha
}

data class Turno(
    val tarea: Tarea,
    val fecha: LocalDate,
    val quienes: List<Persona>,
    val estado: Estado,
    val hecha: Completada? = null,
)

data class Recompensa(val nombre: String, val costo: Int, val id: String = "", val hogarId: String = "")

data class Canje(
    val persona: Persona,
    val recompensa: String,
    val costo: Int,
    val fecha: LocalDate? = null,
    val hogarId: String = "",
)

data class Invitacion(
    val codigo: String,
    val hogarId: String,
    val nombre: String,
    val creador: String,
    val miembros: List<Persona>,
    val miembrosPuedenEditar: Boolean,
    val icono: Int = 0,
    val color: Int = 0,
)

enum class TipoAviso { ASIGNADA, COMPLETADA, PUNTOS, DESMARCADA, PAUSA, REANUDA, UNION, SALIDA, PERMISO }

data class Aviso(
    val id: String,
    val tipo: TipoAviso,
    val titulo: String,
    val detalle: String,
    val icono: String = "",
    val hogarId: String = "",
    val creadoEn: LocalDateTime,
)

data class Reconocimiento(val titulo: String, val persona: Persona, val motivo: String)
