package mx.itson.hogarea.datos.local

import androidx.room.withTransaction
import mx.itson.hogarea.datos.CONTRASENA_MUESTRA
import mx.itson.hogarea.datos.Estado
import mx.itson.hogarea.datos.cifrar
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object DatosIniciales {
    const val FREDDY = 1
    const val RUBEN = 2
    const val ANGEL = 3
    const val ANDRE = 4
    const val CASA_NAINARI = 1
    const val DEPA_OBREGON = 2

    private val formatoPausa = DateTimeFormatter.ofPattern("EEE d MMM", Locale.forLanguageTag("es-MX"))

    private val hoy = LocalDate.now()
    private val ayer = hoy.minusDays(1)
    private val octubre15 = LocalDate.of(2026, 10, 15)
    private val clave = cifrar(CONTRASENA_MUESTRA)
    private val pausa = hoy.plusDays(5)

    val usuarios = listOf(
        UsuarioEntidad(FREDDY, "Freddy Castro", "freddy@correo.com", clave, "Masculino", LocalDate.of(2003, 8, 17)),
        UsuarioEntidad(RUBEN, "Rubén", "ruben@correo.com", clave, "Masculino", LocalDate.of(2004, 1, 30)),
        UsuarioEntidad(ANGEL, "Ángel", "angel@correo.com", clave, "Masculino", LocalDate.of(2004, 3, 12)),
        UsuarioEntidad(ANDRE, "André", "andre@correo.com", clave, "Masculino", LocalDate.of(2003, 11, 9)),
    )

    val hogares = listOf(
        HogarEntidad(CASA_NAINARI, "Casa Nainari", ANGEL, "CASA-7Q29", hoy.plusDays(7), miembrosPuedenEditar = true),
        HogarEntidad(DEPA_OBREGON, "Depa Obregón", RUBEN, "DEPA-K3M8", hoy.plusDays(7), miembrosPuedenEditar = false, icono = 2, color = 2),
    )

    val miembros = listOf(
        MiembroEntidad(1, CASA_NAINARI, ANGEL, unidoEl = octubre15.minusDays(3)),
        MiembroEntidad(2, CASA_NAINARI, FREDDY, unidoEl = octubre15),
        MiembroEntidad(3, CASA_NAINARI, RUBEN, unidoEl = octubre15),
        MiembroEntidad(4, CASA_NAINARI, ANDRE, unidoEl = octubre15),
        MiembroEntidad(5, DEPA_OBREGON, RUBEN, unidoEl = octubre15.minusDays(3)),
        MiembroEntidad(6, DEPA_OBREGON, ANGEL, unidoEl = octubre15),
        MiembroEntidad(7, DEPA_OBREGON, FREDDY, unidoEl = octubre15),
        MiembroEntidad(8, DEPA_OBREGON, ANDRE, unidoEl = octubre15),
    )

    val habitaciones = listOf(
        HabitacionEntidad(1, CASA_NAINARI, "Cocina", 0, 2, listOf("Lavar los trastes", "Limpiar la estufa", "Trapear la cocina")),
        HabitacionEntidad(2, CASA_NAINARI, "Sala", 1, 0, listOf("Barrer la sala", "Sacudir muebles")),
        HabitacionEntidad(3, CASA_NAINARI, "Baño", 2, 1, listOf("Limpiar el baño", "Cambiar toallas")),
        HabitacionEntidad(4, CASA_NAINARI, "Recámara principal", 3, 7, listOf("Tender la cama", "Cambiar sábanas")),
        HabitacionEntidad(5, CASA_NAINARI, "Patio", 4, 3, listOf("Sacar la basura", "Tender la ropa")),
        HabitacionEntidad(6, DEPA_OBREGON, "Cocina", 0, 2, listOf("Lavar los trastes", "Limpiar el refri")),
        HabitacionEntidad(7, DEPA_OBREGON, "Baño", 2, 1, listOf("Limpiar el baño")),
        HabitacionEntidad(8, DEPA_OBREGON, "Patio", 4, 3, listOf("Sacar la basura", "Regar las plantas")),
    )

    val tareas = listOf(
        TareaEntidad(
            1, CASA_NAINARI, "Barrer la sala", "Sala · Casa Nainari · tu turno", "Hoy · jueves 15", "Sala",
            descripcion = "Barrer debajo de los sillones y la mesa de centro, y sacudir el tapete en el patio.",
            reparto = "Dividir días · al azar", tipo = "Predeterminada de Sala", dias = setOf(3),
        ),
        TareaEntidad(
            2, DEPA_OBREGON, "Limpiar el baño", "Baño · Depa Obregón", "Hoy · jueves 15", "Baño",
            descripcion = "Tallar regadera, lavabo y taza, y cambiar la toalla de manos.",
        ),
        TareaEntidad(
            3, CASA_NAINARI, "Limpiar ventanas", "Pausada hasta el ${pausa.format(formatoPausa)}", "Hoy · jueves 15", "Toda la casa",
            Estado.PAUSADA, descripcion = "Por dentro y por fuera, con limpiavidrios y papel periódico.", pausadaHasta = pausa,
        ),
        TareaEntidad(
            4, CASA_NAINARI, "Lavar los trastes", "Cocina · Casa Nainari · en equipo", "Hoy · jueves 15", "Cocina", Estado.COMPLETADA,
            descripcion = "Lavar, secar y guardar. La estufa queda limpia al terminar.",
            reparto = "En equipo",
        ),
        TareaEntidad(
            5, CASA_NAINARI, "Sacar la basura", "Patio · Casa Nainari", "Hoy · jueves 15", "Patio", Estado.COMPLETADA,
            descripcion = "Juntar los botes de cocina y baños, y sacarlos antes de las 8.",
        ),
        TareaEntidad(
            6, CASA_NAINARI, "Tender la ropa", "Patio · Casa Nainari", "Hoy · jueves 15", "Patio", Estado.COMPLETADA,
            descripcion = "Tender lo de la lavadora y recoger lo que ya esté seco.",
        ),
        TareaEntidad(
            7, CASA_NAINARI, "Trapear la cocina", "Cocina · Casa Nainari", "Viernes 16", "Cocina",
            descripcion = "Barrer primero y trapear con desengrasante.",
        ),
        TareaEntidad(
            8, DEPA_OBREGON, "Comprar despensa", "Toda la casa · Depa Obregón", "Viernes 16", "Toda la casa",
            descripcion = "Con la lista del refrigerador. Se divide el total entre los tres.",
            reparto = "En equipo",
        ),
        TareaEntidad(
            9, DEPA_OBREGON, "Lavar los trastes", "Cocina · asignada a Rubén", "Hoy · jueves 15", "Cocina",
            descripcion = "Los de la comida y la cena.",
        ),
        TareaEntidad(
            10, DEPA_OBREGON, "Regar las plantas", "Toda la casa · André", "Hoy · jueves 15", "Toda la casa", Estado.COMPLETADA,
            descripcion = "Las del balcón cada tercer día; las de adentro, una vez por semana.",
        ),
        TareaEntidad(
            11, DEPA_OBREGON, "Sacar la basura", "Patio · asignada a André", "Viernes 16", "Patio",
            descripcion = "El camión pasa lunes, miércoles y viernes.",
        ),
    )

    val asignaciones = mapOf(
        1 to listOf(ANGEL, FREDDY),
        2 to listOf(ANGEL),
        3 to listOf(ANGEL),
        4 to listOf(ANGEL, RUBEN),
        5 to listOf(ANGEL),
        6 to listOf(ANDRE, ANGEL),
        7 to listOf(ANGEL),
        8 to listOf(ANGEL, RUBEN, ANDRE),
        9 to listOf(RUBEN),
        10 to listOf(ANDRE),
        11 to listOf(ANDRE),
    ).flatMap { (tarea, quienes) -> quienes.mapIndexed { turno, u -> AsignacionEntidad(tarea, u, turno) } }

    val puntos = listOf(
        PuntosEntidad(FREDDY, ganados = 90, disponibles = 90, completadas = 10),
        PuntosEntidad(RUBEN, ganados = 105, disponibles = 105, completadas = 12),
        PuntosEntidad(ANGEL, ganados = 55, disponibles = 55, completadas = 6),
        PuntosEntidad(ANDRE, ganados = 120, disponibles = 120, completadas = 14),
    )

    val recompensas = listOf(CASA_NAINARI, DEPA_OBREGON).flatMap { hogar ->
        listOf(
            RecompensaEntidad(hogarId = hogar, nombre = "Elegir la película", costo = 150),
            RecompensaEntidad(hogarId = hogar, nombre = "Un día sin lavar trastes", costo = 200),
        )
    }

    val reconocimientos = listOf(
        ReconocimientoEntidad(1, "Más puntual", RUBEN, "11 de 12 tareas a tiempo"),
        ReconocimientoEntidad(2, "Racha más larga", FREDDY, "6 días seguidos"),
    )

    val historial = listOf(
        CompletadaEntidad(1, CASA_NAINARI, "Limpiar la estufa", "Cocina · Casa Nainari · 14:15", listOf(RUBEN), 10, ayer),
        CompletadaEntidad(2, CASA_NAINARI, "Sacudir muebles", "Sala · Casa Nainari · 18:10", listOf(FREDDY), 5, ayer),
        CompletadaEntidad(3, DEPA_OBREGON, "Regar las plantas", "Depa Obregón · 19:30", listOf(RUBEN), 10, ayer),
        CompletadaEntidad(4, CASA_NAINARI, "Sacar la basura", "Patio · Casa Nainari · 8:05", listOf(ANGEL), 10, hoy),
        CompletadaEntidad(5, CASA_NAINARI, "Tender la ropa", "Patio · Casa Nainari · 8:40", listOf(ANDRE, ANGEL), 10, hoy),
        CompletadaEntidad(6, CASA_NAINARI, "Lavar los trastes", "Cocina · Casa Nainari · 9:20", listOf(ANGEL, RUBEN), 10, hoy),
    )

    val notificaciones = listOf(
        NotificacionEntidad(1, ANGEL, "Freddy se unió a Casa Nainari", "Ya puedes asignarle tareas", "7:00 a. m.", ayer),
        NotificacionEntidad(2, ANGEL, "Ganaste 10 puntos", "Por completar Sacar la basura a tiempo", "8:10 a. m.", ayer),
        NotificacionEntidad(3, ANGEL, "Rubén pausó Limpiar el refri", "Depa Obregón · hasta el jue 22 oct", "6:30 p. m.", ayer),
        NotificacionEntidad(4, ANGEL, "Rubén completó Lavar los trastes", "Casa Nainari", "9:20", hoy),
        NotificacionEntidad(5, ANGEL, "Recordatorio: Limpiar el baño", "Depa Obregón · vence hoy", "8:00", hoy),
        NotificacionEntidad(6, ANGEL, "Te toca: Barrer la sala", "Casa Nainari · hoy jueves", "9:00", hoy),
    )

    suspend fun sembrar(db: HogareaDatabase) = db.withTransaction {
        if (db.usuarioDao().contar() > 0) return@withTransaction
        val s = db.semillaDao()
        s.usuarios(usuarios)
        s.hogares(hogares)
        s.miembros(miembros)
        s.habitaciones(habitaciones)
        s.tareas(tareas)
        s.asignaciones(asignaciones)
        s.puntos(puntos)
        s.recompensas(recompensas)
        s.reconocimientos(reconocimientos)
        s.historial(historial)
        s.notificaciones(notificaciones)
    }
}