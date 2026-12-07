package mx.itson.hogarea.api.sembrado

import mx.itson.hogarea.api.firestore.AvisoDoc
import mx.itson.hogarea.api.firestore.CanjeDoc
import mx.itson.hogarea.api.firestore.CodigoDoc
import mx.itson.hogarea.api.firestore.CompletadaDoc
import mx.itson.hogarea.api.firestore.HabitacionDoc
import mx.itson.hogarea.api.firestore.HogarDoc
import mx.itson.hogarea.api.firestore.Mapa
import mx.itson.hogarea.api.firestore.MiembroDoc
import mx.itson.hogarea.api.firestore.ORIGEN_PREDETERMINADA
import mx.itson.hogarea.api.firestore.ORIGEN_PROPIA
import mx.itson.hogarea.api.firestore.PERMISO_ADMIN
import mx.itson.hogarea.api.firestore.PERMISO_MIEMBRO
import mx.itson.hogarea.api.firestore.RecompensaDoc
import mx.itson.hogarea.api.firestore.TareaDoc
import mx.itson.hogarea.api.firestore.UsuarioDoc
import mx.itson.hogarea.api.firestore.aMapa
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.modelo.TipoAviso
import mx.itson.hogarea.dominio.reglas.DIAS_DE_CODIGO
import mx.itson.hogarea.dominio.reglas.DIVIDIR_AL_AZAR
import mx.itson.hogarea.dominio.reglas.DIVIDIR_MANUAL
import mx.itson.hogarea.dominio.reglas.EN_EQUIPO
import mx.itson.hogarea.dominio.reglas.PUNTOS_POR_TAREA
import mx.itson.hogarea.dominio.reglas.SOLO_UNA_PERSONA
import mx.itson.hogarea.dominio.reglas.UNA_VEZ
import mx.itson.hogarea.dominio.reglas.ZONA_HOGAREA
import mx.itson.hogarea.dominio.reglas.aQuienLeToca
import mx.itson.hogarea.dominio.reglas.iconoDePredeterminada
import mx.itson.hogarea.dominio.reglas.lugarDe
import mx.itson.hogarea.dominio.reglas.lunesDe
import mx.itson.hogarea.dominio.reglas.nombresDia
import mx.itson.hogarea.dominio.reglas.numeroDeTurno
import mx.itson.hogarea.dominio.reglas.ocurrencias
import mx.itson.hogarea.dominio.reglas.pausadaEn
import java.time.LocalDate

data class Cuenta(val clave: String, val nombre: String, val correo: String, val genero: String, val nacimiento: String)

class DocumentoDemo(val ruta: String, val datos: Mapa)

object DatosDemo {
    const val CONTRASENA = "hogarea123"
    const val CASA = "demo-casa-nainari"
    const val DEPA = "demo-depa-obregon"
    const val CODIGO_CASA = "CASA-7Q29"
    const val CODIGO_DEPA = "DEPA-K3M8"
    private const val FREDDY = "freddy"
    private const val RUBEN = "ruben"
    private const val ANGEL = "angel"
    private const val ANDRE = "andre"

    val cuentas = listOf(
        Cuenta(FREDDY, "Freddy Castro", "freddy@correo.com", "Masculino", "2003-08-17"),
        Cuenta(RUBEN, "Rubén", "ruben@correo.com", "Masculino", "2004-01-30"),
        Cuenta(ANGEL, "Ángel", "angel@correo.com", "Masculino", "2004-03-12"),
        Cuenta(ANDRE, "André", "andre@correo.com", "Masculino", "2003-11-09"),
    )

    private val nombres = mapOf(CASA to "Casa Nainari", DEPA to "Depa Obregón")
    private val creadores = mapOf(CASA to ANGEL, DEPA to RUBEN)
    private val codigos = mapOf(CASA to CODIGO_CASA, DEPA to CODIGO_DEPA)
    private val hechasHoy = setOf(4, 5, 6, 10)

    private val miembros = mapOf(
        CASA to listOf(ANGEL to "Hijo o hija", FREDDY to "Roomie", RUBEN to "Roomie", ANDRE to "Otro"),
        DEPA to listOf(RUBEN to "Roomie", ANGEL to "Roomie", FREDDY to "", ANDRE to "Roomie"),
    )

    private val habitaciones = mapOf(
        CASA to listOf(
            HabitacionDoc("Cocina", 0, 2, listOf("Lavar los trastes", "Limpiar la estufa", "Trapear la cocina")),
            HabitacionDoc("Sala", 1, 0, listOf("Barrer la sala", "Sacudir muebles", "Limpiar ventanas")),
            HabitacionDoc("Baño", 2, 1, listOf("Limpiar el baño", "Cambiar toallas")),
            HabitacionDoc("Recámara principal", 3, 7, listOf("Tender la cama", "Cambiar sábanas")),
            HabitacionDoc("Patio", 4, 3, listOf("Sacar la basura", "Tender la ropa")),
        ),
        DEPA to listOf(
            HabitacionDoc("Cocina", 0, 2, listOf("Lavar los trastes", "Limpiar el refri")),
            HabitacionDoc("Baño", 2, 1, listOf("Limpiar el baño")),
            HabitacionDoc("Patio", 4, 3, listOf("Sacar la basura", "Regar las plantas")),
        ),
    )

    private val recompensas = listOf("Elegir la película" to 150, "Un día sin lavar trastes" to 200, "Fin de semana sin tareas" to 600)

    private class Plantilla(val numero: Int, val tarea: Tarea)

    fun generar(hoy: LocalDate, uids: Map<String, String>, ahora: Long): List<DocumentoDemo> {
        val personas = cuentas.associate { it.clave to Persona(uids.getValue(it.clave), it.nombre, it.correo) }
        val uid = { clave: String -> personas.getValue(clave).id }
        val ayer = hoy.minusDays(1)
        val inicio = lunesDe(hoy).minusWeeks(5)
        val plantillas = plantillas(hoy, personas)
        val documentos = mutableListOf<DocumentoDemo>()
        val ganados = mutableMapOf<Pair<String, String>, Int>()

        plantillas.forEach { plantilla ->
            val t = plantilla.tarea
            documentos += DocumentoDemo(
                "hogares/${t.hogarId}/tareas/${t.id}",
                TareaDoc(
                    nombre = t.nombre, icono = t.icono, habitacion = t.habitacion, descripcion = t.descripcion,
                    origen = if (t.predeterminada) ORIGEN_PREDETERMINADA else ORIGEN_PROPIA, recurrencia = t.recurrencia,
                    reparto = t.reparto, dias = t.dias.sorted(), fecha = t.fecha?.toString(), fechaInicio = t.fechaInicio?.toString(),
                    pausadaDesde = t.pausadaDesde?.toString(), pausadaHasta = t.pausadaHasta?.toString(),
                    asignados = t.asignados.map { it.id }, creadaPor = uid(creadores.getValue(t.hogarId)),
                ).aMapa(),
            )
            ocurrencias(t, inicio, hoy).forEach { dia ->
                val semilla = plantilla.numero * 7 + dia.toEpochDay()
                val hecha = if (dia == hoy) plantilla.numero in hechasHoy else semilla % 9 != 0L
                if (!hecha || pausadaEn(t, dia)) return@forEach
                val tarde = dia < ayer && semilla % 6 == 0L
                val reloj = plantilla.numero * 37 + dia.toEpochDay()
                val quienes = aQuienLeToca(t, dia).map { it.id }
                quienes.forEach { ganados.merge(t.hogarId to it, PUNTOS_POR_TAREA, Int::plus) }
                documentos += DocumentoDemo(
                    "hogares/${t.hogarId}/historial/${t.id}_$dia",
                    CompletadaDoc(
                        tareaId = t.id, tarea = t.nombre, icono = t.icono,
                        detalle = "${lugarDe(t)} · %d:%02d".format(8 + reloj % 12, reloj * 7 % 60),
                        ocurrencia = dia.toString(), fecha = (if (tarde) dia.plusDays(1) else dia).toString(),
                        quienes = quienes, puntos = PUNTOS_POR_TAREA, completadaPor = quienes.first(),
                    ).aMapa(),
                )
            }
        }

        val canjes = listOf(
            Triple(CASA, ANGEL, CanjeDoc(uid(ANGEL), "Elegir la película", 150, hoy.minusDays(9).toString())),
            Triple(DEPA, ANDRE, CanjeDoc(uid(ANDRE), "Un día sin lavar trastes", 200, hoy.minusDays(4).toString())),
        ).filter { (hogarId, clave, canje) -> (ganados[hogarId to uid(clave)] ?: 0) >= canje.costo }
        canjes.forEachIndexed { i, (hogarId, _, canje) ->
            documentos += DocumentoDemo("hogares/$hogarId/canjes/$hogarId-canje-${i + 1}", canje.aMapa())
        }

        nombres.forEach { (hogarId, nombre) ->
            val esCasa = hogarId == CASA
            val creador = creadores.getValue(hogarId)
            val codigo = codigos.getValue(hogarId)
            documentos += DocumentoDemo(
                "hogares/$hogarId",
                HogarDoc(
                    nombre = nombre, icono = if (esCasa) 0 else 2, color = if (esCasa) 0 else 2, codigo = codigo,
                    codigoVence = hoy.plusDays(DIAS_DE_CODIGO).toString(), miembrosPuedenEditar = esCasa, creadorId = uid(creador),
                    miembrosIds = miembros.getValue(hogarId).map { uid(it.first) }, creadoEn = ahora,
                ).aMapa(),
            )
            documentos += DocumentoDemo("codigos/$codigo", CodigoDoc(hogarId).aMapa())
            miembros.getValue(hogarId).forEach { (clave, parentesco) ->
                val persona = personas.getValue(clave)
                val gastado = canjes.filter { it.first == hogarId && it.second == clave }.sumOf { it.third.costo }
                documentos += DocumentoDemo(
                    "hogares/$hogarId/miembros/${persona.id}",
                    MiembroDoc(
                        nombre = persona.nombre, correo = persona.correo,
                        permiso = if (clave == creador) PERMISO_ADMIN else PERMISO_MIEMBRO, parentesco = parentesco,
                        unidoEl = (if (clave == creador) inicio.minusDays(3) else inicio).toString(),
                        puntos = (ganados[hogarId to persona.id] ?: 0) - gastado,
                    ).aMapa(),
                )
            }
            habitaciones.getValue(hogarId).forEachIndexed { i, habitacion ->
                documentos += DocumentoDemo("hogares/$hogarId/habitaciones/$hogarId-habitacion-${i + 1}", habitacion.aMapa())
            }
            recompensas.forEachIndexed { i, (recompensa, costo) ->
                documentos += DocumentoDemo("hogares/$hogarId/recompensas/$hogarId-recompensa-${i + 1}", RecompensaDoc(recompensa, costo).aMapa())
            }
        }

        cuentas.forEach { cuenta ->
            documentos += DocumentoDemo(
                "usuarios/${uid(cuenta.clave)}",
                UsuarioDoc(cuenta.nombre, cuenta.correo, cuenta.genero, cuenta.nacimiento, hogarActivoId = CASA).aMapa(),
            )
        }

        avisosDeAngel(hoy).forEachIndexed { i, aviso ->
            documentos += DocumentoDemo("usuarios/${uid(ANGEL)}/avisos/aviso-demo-${i + 1}", aviso.aMapa())
        }
        return documentos
    }

    private fun avisosDeAngel(hoy: LocalDate): List<AvisoDoc> {
        val ayer = hoy.minusDays(1)
        val momento = { dia: LocalDate, hora: Int, minuto: Int -> dia.atTime(hora, minuto).atZone(ZONA_HOGAREA).toInstant().toEpochMilli() }
        val diaDeHoy = nombresDia[hoy.dayOfWeek.value - 1].lowercase()
        return listOf(
            AvisoDoc(TipoAviso.PUNTOS.name, "Ganaste 10 puntos", "Rubén completó Lavar los trastes · Casa Nainari", "trastes", CASA, momento(ayer, 8, 10)),
            AvisoDoc(TipoAviso.ASIGNADA.name, "Te asignaron: Limpiar el baño", "Depa Obregón · por Rubén", "bano", DEPA, momento(ayer, 18, 30)),
            AvisoDoc(TipoAviso.COMPLETADA.name, "André completó Regar las plantas", "Depa Obregón", "plantas", DEPA, momento(hoy, 8, 0)),
            AvisoDoc(TipoAviso.COMPLETADA.name, "Rubén completó Lavar los trastes", "Casa Nainari", "trastes", CASA, momento(hoy, 9, 20)),
            AvisoDoc(TipoAviso.ASIGNADA.name, "Te toca: Barrer la sala", "Casa Nainari · hoy $diaDeHoy", "escoba", CASA, momento(hoy, 9, 0)),
        )
    }

    private fun plantillas(hoy: LocalDate, personas: Map<String, Persona>): List<Plantilla> {
        val inicio = lunesDe(hoy).minusWeeks(5)
        val inicioMensual = lunesDe(hoy).minusWeeks(4)
        val diaDeHoy = hoy.dayOfWeek.value - 1
        val dias = { mas: List<Int> -> mas.map { (diaDeHoy + it) % 7 }.toSet() }

        fun fija(
            numero: Int,
            hogarId: String,
            nombre: String,
            habitacion: String,
            descripcion: String,
            cuando: List<Int>,
            quienes: List<String>,
            reparto: String = SOLO_UNA_PERSONA,
            recurrencia: String = "Semanal",
            desde: LocalDate = inicio,
            leTocaHoy: String? = null,
        ): Plantilla {
            val tarea = Tarea(
                id = "t%02d".format(numero), nombre = nombre, hogar = nombres.getValue(hogarId), habitacion = habitacion,
                asignados = quienes.map { personas.getValue(it) }, descripcion = descripcion, recurrencia = recurrencia,
                reparto = reparto, predeterminada = true, dias = dias(cuando), fechaInicio = desde, hogarId = hogarId,
                icono = iconoDePredeterminada(nombre),
            )
            if (leTocaHoy == null) return Plantilla(numero, tarea)
            val turno = numeroDeTurno(tarea, hoy) % tarea.asignados.size
            val giro = (tarea.asignados.indexOfFirst { it.id == personas.getValue(leTocaHoy).id } - turno).mod(tarea.asignados.size)
            return Plantilla(numero, tarea.copy(asignados = tarea.asignados.drop(giro) + tarea.asignados.take(giro)))
        }

        fun unica(
            numero: Int,
            hogarId: String,
            nombre: String,
            habitacion: String,
            descripcion: String,
            fecha: LocalDate,
            quienes: List<String>,
            icono: String,
            reparto: String = SOLO_UNA_PERSONA,
        ) = Plantilla(
            numero,
            Tarea(
                id = "t%02d".format(numero), nombre = nombre, hogar = nombres.getValue(hogarId), habitacion = habitacion,
                asignados = quienes.map { personas.getValue(it) }, descripcion = descripcion, recurrencia = UNA_VEZ,
                reparto = reparto, fecha = fecha, fechaInicio = hoy, hogarId = hogarId, icono = icono,
            ),
        )

        val limpiarVentanas = fija(
            3, CASA, "Limpiar ventanas", "Sala", "Por dentro y por fuera, con limpiavidrios y papel periódico.",
            listOf(0), listOf(ANGEL), recurrencia = "Mensual", desde = inicioMensual,
        )
        return listOf(
            fija(
                1, CASA, "Barrer la sala", "Sala", "Barrer debajo de los sillones y la mesa de centro, y sacudir el tapete en el patio.",
                listOf(0, 2, 4), listOf(ANGEL, FREDDY), DIVIDIR_AL_AZAR, leTocaHoy = ANGEL,
            ),
            fija(
                2, DEPA, "Limpiar el baño", "Baño", "Tallar regadera, lavabo y taza, y cambiar la toalla de manos.",
                listOf(0, 3), listOf(ANGEL, ANDRE, RUBEN), DIVIDIR_MANUAL, leTocaHoy = ANGEL,
            ),
            Plantilla(3, limpiarVentanas.tarea.copy(pausadaDesde = hoy, pausadaHasta = hoy.plusDays(5))),
            fija(
                4, CASA, "Lavar los trastes", "Cocina", "Lavar, secar y guardar. La estufa queda limpia al terminar.",
                listOf(0, 1, 3, 5), listOf(ANGEL, RUBEN), EN_EQUIPO,
            ),
            fija(5, CASA, "Sacar la basura", "Patio", "Juntar los botes de cocina y baños, y sacarlos antes de las 8.", listOf(0, 3), listOf(ANGEL)),
            fija(
                6, CASA, "Tender la ropa", "Patio", "Tender lo de la lavadora y recoger lo que ya esté seco.",
                listOf(0, 4), listOf(ANDRE, ANGEL), EN_EQUIPO,
            ),
            fija(7, CASA, "Trapear la cocina", "Cocina", "Barrer primero y trapear con desengrasante.", listOf(1, 5), listOf(ANGEL)),
            unica(
                8, DEPA, "Comprar despensa", "Toda la casa", "Con la lista del refrigerador. Se divide el total entre los tres.",
                hoy.plusDays(1), listOf(ANGEL, RUBEN, ANDRE), "despensa", EN_EQUIPO,
            ),
            fija(9, DEPA, "Lavar los trastes", "Cocina", "Los de la comida y la cena.", listOf(0, 2, 4, 6), listOf(RUBEN)),
            fija(
                10, DEPA, "Regar las plantas", "Patio", "Las del balcón y las de adentro, sin encharcar las macetas.",
                listOf(0, 3), listOf(ANDRE), recurrencia = "Cada 15 días", desde = inicioMensual,
            ),
            fija(11, DEPA, "Sacar la basura", "Patio", "El camión pasa tres veces por semana, temprano.", listOf(1, 3, 5), listOf(ANDRE)),
            fija(12, CASA, "Sacudir muebles", "Sala", "Libreros, mesa de centro y repisas, con trapo húmedo.", listOf(2, 6), listOf(FREDDY)),
            unica(
                13, CASA, "Lavar las cortinas", "Sala", "Descolgarlas, lavarlas en ciclo delicado y volver a colgarlas húmedas.",
                hoy.plusDays(2), listOf(RUBEN), "lavadora",
            ),
        )
    }
}
