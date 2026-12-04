package mx.itson.hogarea.datos

import java.time.LocalDate

data class Persona(
    val id: Int,
    val nombre: String,
    val correo: String,
    val genero: String = "",
    val nacimiento: LocalDate? = null,
    val recordatorios: Boolean = true,
    val huella: Boolean = false,
) {
    val inicial: String get() = nombre.trim().take(1).uppercase()

    val corto: String get() = nombre.trim().substringBefore(" ")

    companion object {
        val NADIE = Persona(0, "", "")
    }
}

data class Hogar(
    val id: Int = 0,
    val nombre: String,
    val creador: Persona,
    val miembros: List<Persona>,
    val codigo: String,
    val miembrosPuedenEditar: Boolean,
    val icono: Int = 0,
    val color: Int = 0,
    val roles: Map<Int, String> = emptyMap(),
    val unidos: Map<Int, LocalDate> = emptyMap(),
    val codigoVence: LocalDate = LocalDate.now().plusDays(7),
    val recordatorios: Boolean = true,
) {
    companion object {
        val VACIO = Hogar(
            nombre = "Sin hogar",
            creador = Persona.NADIE,
            miembros = emptyList(),
            codigo = "",
            miembrosPuedenEditar = false,
        )
    }
}

data class Habitacion(
    val nombre: String,
    val predeterminadas: List<String>,
    val icono: Int = 14,
    val color: Int = 0,
    val id: Int = 0,
    val hogarId: Int = 0,
)

enum class Estado { PENDIENTE, COMPLETADA, PAUSADA }

data class Tarea(
    val id: Int,
    val nombre: String,
    val hogar: String,
    val habitacion: String,
    val asignados: List<Persona>,
    val descripcion: String = "",
    val recurrencia: String = "Semanal",
    val reparto: String = "Solo una persona",
    val tipo: String = "Manual",
    val dias: Set<Int> = emptySet(),
    val fecha: LocalDate? = null,
    val fechaInicio: LocalDate? = null,
    val pausadaDesde: LocalDate? = null,
    val pausadaHasta: LocalDate? = null,
    val hogarId: Int = 0,
)

data class Notificacion(val titulo: String, val detalle: String, val hora: String, val cuando: String)

data class Completada(
    val tarea: String,
    val detalle: String,
    val quienes: List<Persona>,
    val puntos: Int,
    val fecha: LocalDate,
    val hogarId: Int = 0,
    val tareaId: Int? = null,
    val ocurrencia: LocalDate? = null,
) {
    val dia: LocalDate get() = ocurrencia ?: fecha
}

data class Recompensa(val nombre: String, val costo: Int, val id: Int = 0)

data class Canje(val persona: Persona, val recompensa: String, val costo: Int)

data class Reconocimiento(val titulo: String, val persona: Persona, val motivo: String)
