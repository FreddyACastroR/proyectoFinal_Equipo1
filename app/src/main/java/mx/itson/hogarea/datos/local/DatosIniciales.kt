package mx.itson.hogarea.datos.local

import androidx.room.withTransaction
import mx.itson.hogarea.datos.CONTRASENA_MUESTRA
import mx.itson.hogarea.datos.DIVIDIR_AL_AZAR
import mx.itson.hogarea.datos.DIVIDIR_MANUAL
import mx.itson.hogarea.datos.EN_EQUIPO
import mx.itson.hogarea.datos.PUNTOS_POR_TAREA
import mx.itson.hogarea.datos.Persona
import mx.itson.hogarea.datos.SOLO_UNA_PERSONA
import mx.itson.hogarea.datos.Tarea
import mx.itson.hogarea.datos.UNA_VEZ
import mx.itson.hogarea.datos.aQuienLeToca
import mx.itson.hogarea.datos.cifrar
import mx.itson.hogarea.datos.lugarDe
import mx.itson.hogarea.datos.lunesDe
import mx.itson.hogarea.datos.nombresDia
import mx.itson.hogarea.datos.numeroDeTurno
import mx.itson.hogarea.datos.ocurrencias
import mx.itson.hogarea.datos.pausadaEn
import java.time.LocalDate

object DatosIniciales {
    const val FREDDY = 1
    const val RUBEN = 2
    const val ANGEL = 3
    const val ANDRE = 4
    const val CASA_NAINARI = 1
    const val DEPA_OBREGON = 2

    private val hoy = LocalDate.now()
    private val ayer = hoy.minusDays(1)
    private val inicio = lunesDe(hoy).minusWeeks(5)
    private val inicioMensual = lunesDe(hoy).minusWeeks(4)
    private val clave = cifrar(CONTRASENA_MUESTRA)
    private val diaDeHoy = hoy.dayOfWeek.value - 1

    private fun dias(vararg mas: Int): Set<Int> = mas.map { (diaDeHoy + it) % 7 }.toSet()

    val usuarios = listOf(
        UsuarioEntidad(FREDDY, "Freddy Castro", "freddy@correo.com", clave, "Masculino", LocalDate.of(2003, 8, 17)),
        UsuarioEntidad(RUBEN, "Rubén", "ruben@correo.com", clave, "Masculino", LocalDate.of(2004, 1, 30)),
        UsuarioEntidad(ANGEL, "Ángel", "angel@correo.com", clave, "Masculino", LocalDate.of(2004, 3, 12)),
        UsuarioEntidad(ANDRE, "André", "andre@correo.com", clave, "Masculino", LocalDate.of(2003, 11, 9)),
    )

    private val personas = usuarios.associate { it.id to Persona(it.id, it.nombre, it.correo) }

    val hogares = listOf(
        HogarEntidad(CASA_NAINARI, "Casa Nainari", ANGEL, "CASA-7Q29", hoy.plusDays(7), miembrosPuedenEditar = true),
        HogarEntidad(DEPA_OBREGON, "Depa Obregón", RUBEN, "DEPA-K3M8", hoy.plusDays(7), miembrosPuedenEditar = false, icono = 2, color = 2),
    )

    private val nombreHogar = hogares.associate { it.id to it.nombre }

    val miembros = listOf(
        MiembroEntidad(1, CASA_NAINARI, ANGEL, unidoEl = inicio.minusDays(3)),
        MiembroEntidad(2, CASA_NAINARI, FREDDY, unidoEl = inicio),
        MiembroEntidad(3, CASA_NAINARI, RUBEN, unidoEl = inicio),
        MiembroEntidad(4, CASA_NAINARI, ANDRE, unidoEl = inicio),
        MiembroEntidad(5, DEPA_OBREGON, RUBEN, unidoEl = inicio.minusDays(3)),
        MiembroEntidad(6, DEPA_OBREGON, ANGEL, unidoEl = inicio),
        MiembroEntidad(7, DEPA_OBREGON, FREDDY, unidoEl = inicio),
        MiembroEntidad(8, DEPA_OBREGON, ANDRE, unidoEl = inicio),
    )

    val habitaciones = listOf(
        HabitacionEntidad(1, CASA_NAINARI, "Cocina", 0, 2, listOf("Lavar los trastes", "Limpiar la estufa", "Trapear la cocina")),
        HabitacionEntidad(2, CASA_NAINARI, "Sala", 1, 0, listOf("Barrer la sala", "Sacudir muebles", "Limpiar ventanas")),
        HabitacionEntidad(3, CASA_NAINARI, "Baño", 2, 1, listOf("Limpiar el baño", "Cambiar toallas")),
        HabitacionEntidad(4, CASA_NAINARI, "Recámara principal", 3, 7, listOf("Tender la cama", "Cambiar sábanas")),
        HabitacionEntidad(5, CASA_NAINARI, "Patio", 4, 3, listOf("Sacar la basura", "Tender la ropa")),
        HabitacionEntidad(6, DEPA_OBREGON, "Cocina", 0, 2, listOf("Lavar los trastes", "Limpiar el refri")),
        HabitacionEntidad(7, DEPA_OBREGON, "Baño", 2, 1, listOf("Limpiar el baño")),
        HabitacionEntidad(8, DEPA_OBREGON, "Patio", 4, 3, listOf("Sacar la basura", "Regar las plantas")),
    )

    private fun fija(
        id: Int,
        hogarId: Int,
        nombre: String,
        habitacion: String,
        descripcion: String,
        dias: Set<Int>,
        quienes: List<Int>,
        reparto: String = SOLO_UNA_PERSONA,
        recurrencia: String = "Semanal",
        desde: LocalDate = inicio,
    ) = Tarea(
        id = id, nombre = nombre, hogar = nombreHogar.getValue(hogarId), habitacion = habitacion,
        asignados = quienes.map { personas.getValue(it) }, descripcion = descripcion, recurrencia = recurrencia,
        reparto = reparto, tipo = "Predeterminada de $habitacion", dias = dias, fechaInicio = desde, hogarId = hogarId,
    )

    private fun unica(
        id: Int,
        hogarId: Int,
        nombre: String,
        habitacion: String,
        descripcion: String,
        fecha: LocalDate,
        quienes: List<Int>,
        reparto: String = SOLO_UNA_PERSONA,
    ) = Tarea(
        id = id, nombre = nombre, hogar = nombreHogar.getValue(hogarId), habitacion = habitacion,
        asignados = quienes.map { personas.getValue(it) }, descripcion = descripcion, recurrencia = UNA_VEZ,
        reparto = reparto, tipo = "Manual", fecha = fecha, fechaInicio = hoy, hogarId = hogarId,
    )

    private fun Tarea.hoyLeTocaA(id: Int): Tarea {
        val turno = numeroDeTurno(this, hoy) % asignados.size
        val giro = (asignados.indexOfFirst { it.id == id } - turno).mod(asignados.size)
        return copy(asignados = asignados.drop(giro) + asignados.take(giro))
    }

    private val plantilla = listOf(
        fija(
            1, CASA_NAINARI, "Barrer la sala", "Sala",
            "Barrer debajo de los sillones y la mesa de centro, y sacudir el tapete en el patio.",
            dias(0, 2, 4), listOf(ANGEL, FREDDY), DIVIDIR_AL_AZAR,
        ).hoyLeTocaA(ANGEL),
        fija(
            2, DEPA_OBREGON, "Limpiar el baño", "Baño",
            "Tallar regadera, lavabo y taza, y cambiar la toalla de manos.",
            dias(0, 3), listOf(ANGEL, ANDRE, RUBEN), DIVIDIR_MANUAL,
        ).hoyLeTocaA(ANGEL),
        fija(
            3, CASA_NAINARI, "Limpiar ventanas", "Sala",
            "Por dentro y por fuera, con limpiavidrios y papel periódico.",
            dias(0), listOf(ANGEL), recurrencia = "Mensual", desde = inicioMensual,
        ).copy(pausadaDesde = hoy, pausadaHasta = hoy.plusDays(5)),
        fija(
            4, CASA_NAINARI, "Lavar los trastes", "Cocina",
            "Lavar, secar y guardar. La estufa queda limpia al terminar.",
            dias(0, 1, 3, 5), listOf(ANGEL, RUBEN), EN_EQUIPO,
        ),
        fija(
            5, CASA_NAINARI, "Sacar la basura", "Patio",
            "Juntar los botes de cocina y baños, y sacarlos antes de las 8.",
            dias(0, 3), listOf(ANGEL),
        ),
        fija(
            6, CASA_NAINARI, "Tender la ropa", "Patio",
            "Tender lo de la lavadora y recoger lo que ya esté seco.",
            dias(0, 4), listOf(ANDRE, ANGEL), EN_EQUIPO,
        ),
        fija(
            7, CASA_NAINARI, "Trapear la cocina", "Cocina",
            "Barrer primero y trapear con desengrasante.",
            dias(1, 5), listOf(ANGEL),
        ),
        unica(
            8, DEPA_OBREGON, "Comprar despensa", "Toda la casa",
            "Con la lista del refrigerador. Se divide el total entre los tres.",
            hoy.plusDays(1), listOf(ANGEL, RUBEN, ANDRE), EN_EQUIPO,
        ),
        fija(
            9, DEPA_OBREGON, "Lavar los trastes", "Cocina",
            "Los de la comida y la cena.",
            dias(0, 2, 4, 6), listOf(RUBEN),
        ),
        fija(
            10, DEPA_OBREGON, "Regar las plantas", "Patio",
            "Las del balcón y las de adentro, sin encharcar las macetas.",
            dias(0, 3), listOf(ANDRE), recurrencia = "Cada 15 días", desde = inicioMensual,
        ),
        fija(
            11, DEPA_OBREGON, "Sacar la basura", "Patio",
            "El camión pasa tres veces por semana, temprano.",
            dias(1, 3, 5), listOf(ANDRE),
        ),
        fija(
            12, CASA_NAINARI, "Sacudir muebles", "Sala",
            "Libreros, mesa de centro y repisas, con trapo húmedo.",
            dias(2, 6), listOf(FREDDY),
        ),
        unica(
            13, CASA_NAINARI, "Lavar las cortinas", "Sala",
            "Descolgarlas, lavarlas en ciclo delicado y volver a colgarlas húmedas.",
            hoy.plusDays(2), listOf(RUBEN),
        ),
    )

    private val hechasHoy = setOf(4, 5, 6, 10)

    val tareas = plantilla.map { t ->
        TareaEntidad(
            id = t.id, hogarId = t.hogarId, nombre = t.nombre, habitacion = t.habitacion, descripcion = t.descripcion,
            recurrencia = t.recurrencia, reparto = t.reparto, tipo = t.tipo, dias = t.dias, fecha = t.fecha,
            pausadaHasta = t.pausadaHasta, fechaInicio = t.fechaInicio, pausadaDesde = t.pausadaDesde,
        )
    }

    val asignaciones = plantilla.flatMap { t -> t.asignados.mapIndexed { turno, persona -> AsignacionEntidad(t.id, persona.id, turno) } }

    private fun hora(tarea: Tarea, fecha: LocalDate): String {
        val semilla = tarea.id * 37 + fecha.toEpochDay()
        return "%d:%02d".format(8 + semilla % 12, semilla * 7 % 60)
    }

    val historial = plantilla.flatMap { t ->
        ocurrencias(t, inicio, hoy).mapNotNull { dia ->
            val semilla = t.id * 7 + dia.toEpochDay()
            val hecha = if (dia == hoy) t.id in hechasHoy else semilla % 9 != 0L
            if (!hecha || pausadaEn(t, dia)) return@mapNotNull null
            val tarde = dia < ayer && semilla % 6 == 0L
            CompletadaEntidad(
                hogarId = t.hogarId,
                tarea = t.nombre,
                detalle = "${lugarDe(t)} · ${hora(t, dia)}",
                quienes = aQuienLeToca(t, dia).map { it.id },
                puntos = PUNTOS_POR_TAREA,
                fecha = if (tarde) dia.plusDays(1) else dia,
                tareaId = t.id,
                ocurrencia = dia,
            )
        }
    }.sortedWith(compareBy({ it.fecha }, { it.tareaId })).mapIndexed { i, fila -> fila.copy(id = i + 1) }

    val recompensas = listOf(CASA_NAINARI, DEPA_OBREGON).flatMap { hogar ->
        listOf(
            RecompensaEntidad(hogarId = hogar, nombre = "Elegir la película", costo = 150),
            RecompensaEntidad(hogarId = hogar, nombre = "Un día sin lavar trastes", costo = 200),
            RecompensaEntidad(hogarId = hogar, nombre = "Fin de semana sin tareas", costo = 600),
        )
    }

    val canjes = listOf(
        CanjeEntidad(1, ANGEL, "Elegir la película", 150, hoy.minusDays(9)),
        CanjeEntidad(2, ANDRE, "Un día sin lavar trastes", 200, hoy.minusDays(4)),
    )

    val puntos = usuarios.map { usuario ->
        val suyas = historial.filter { usuario.id in it.quienes }
        val ganados = suyas.sumOf { it.puntos }
        val gastados = canjes.filter { it.usuarioId == usuario.id }.sumOf { it.costo }
        PuntosEntidad(usuario.id, ganados = ganados, disponibles = (ganados - gastados).coerceAtLeast(0), completadas = suyas.size)
    }

    val notificaciones = listOf(
        NotificacionEntidad(1, ANGEL, "Ganaste 10 puntos", "Rubén completó Lavar los trastes · Casa Nainari", "8:10", ayer),
        NotificacionEntidad(2, ANGEL, "Te asignaron: Limpiar el baño", "Depa Obregón · por Rubén", "18:30", ayer),
        NotificacionEntidad(3, ANGEL, "André completó Regar las plantas", "Depa Obregón", "8:00", hoy),
        NotificacionEntidad(4, ANGEL, "Rubén completó Lavar los trastes", "Casa Nainari", "9:20", hoy),
        NotificacionEntidad(5, ANGEL, "Te toca: Barrer la sala", "Casa Nainari · hoy ${nombresDia[diaDeHoy].lowercase()}", "9:00", hoy),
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
        s.canjes(canjes)
        s.historial(historial)
        s.notificaciones(notificaciones)
    }
}
