package mx.itson.hogarea.api.servicios

import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.Identidad
import mx.itson.hogarea.api.conflicto
import mx.itson.hogarea.api.dto.PausaPeticion
import mx.itson.hogarea.api.firestore.CompletadaDoc
import mx.itson.hogarea.api.firestore.ORIGEN_PREDETERMINADA
import mx.itson.hogarea.api.firestore.Operaciones
import mx.itson.hogarea.api.firestore.TareaDoc
import mx.itson.hogarea.api.firestore.aDocumento
import mx.itson.hogarea.api.firestore.aMapa
import mx.itson.hogarea.api.invalido
import mx.itson.hogarea.api.noEncontrado
import mx.itson.hogarea.api.prohibido
import mx.itson.hogarea.api.transaccion
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.modelo.TipoAviso
import mx.itson.hogarea.dominio.reglas.PUNTOS_POR_TAREA
import mx.itson.hogarea.dominio.reglas.Ventana
import mx.itson.hogarea.dominio.reglas.aQuienLeToca
import mx.itson.hogarea.dominio.reglas.fechaCorta
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.horaDeAhora
import mx.itson.hogarea.dominio.reglas.lugarDe
import mx.itson.hogarea.dominio.reglas.motivoDe
import mx.itson.hogarea.dominio.reglas.puedeCompletar
import mx.itson.hogarea.dominio.reglas.ventana
import java.time.LocalDate

class ServicioTurnos(private val dependencias: Dependencias) {
    suspend fun completar(identidad: Identidad, hogarId: String, tareaId: String, fechaTexto: String) {
        val fecha = fechaDe(fechaTexto) ?: invalido("La fecha del turno no es válida.")
        val hoy = fechaDeHoy(dependencias.reloj)
        dependencias.transaccion { ops ->
            val hogar = ops.hogarDe(hogarId, identidad.uid)
            val tarea = ops.tarea(hogarId, tareaId).aDominio(tareaId, hogar)
            exigirVentanaAbierta(tarea, fecha, hoy)
            val ruta = "hogares/$hogarId/historial/${tareaId}_$fecha"
            if (ops.leer(ruta) != null) conflicto("Ese turno ya está completado.", "YA_COMPLETADA")
            val quienes = aQuienLeToca(tarea, fecha).map { it.id }
            if (quienes.isEmpty()) conflicto("Nadie tiene asignada esta tarea.", "SIN_ASIGNAR")
            if (!puedeCompletar(hogar.dominio, identidad.uid, quienes)) {
                prohibido("Solo la completa a quien le toca o un administrador del hogar.", "NO_TE_TOCA")
            }
            val autor = hogar.corto(identidad.uid)
            val ganan = ops.quienesRecibenAvisos(hogar, quienes, identidad.uid)
            val enteran = ops.quienesRecibenAvisos(hogar, hogar.miembros.keys - quienes.toSet(), identidad.uid)
            ops.guardar(
                ruta,
                CompletadaDoc(
                    tareaId = tareaId,
                    tarea = tarea.nombre,
                    icono = tarea.icono,
                    detalle = "${lugarDe(tarea)} · ${horaDeAhora(dependencias.reloj)}",
                    ocurrencia = fecha.toString(),
                    fecha = hoy.toString(),
                    quienes = quienes,
                    puntos = PUNTOS_POR_TAREA,
                    completadaPor = identidad.uid,
                ).aMapa(),
            )
            quienes.forEach { uid -> ops.sumarPuntos(hogar, uid, PUNTOS_POR_TAREA) }
            val ahora = dependencias.reloj.millis()
            val clave = claveDeAviso(tareaId, fecha)
            ops.quitarAvisos(hogar, clave, menosA = ganan + enteran)
            ops.avisar(
                ganan, TipoAviso.PUNTOS, "Ganaste $PUNTOS_POR_TAREA puntos",
                "$autor completó ${tarea.nombre} · ${hogar.doc.nombre}", hogarId, ahora, tarea.icono, clave,
            )
            ops.avisar(
                enteran, TipoAviso.COMPLETADA, "$autor completó ${tarea.nombre}", hogar.doc.nombre, hogarId, ahora, tarea.icono, clave,
            )
        }
    }

    suspend fun desmarcar(identidad: Identidad, hogarId: String, tareaId: String, fechaTexto: String) {
        val fecha = fechaDe(fechaTexto) ?: invalido("La fecha del turno no es válida.")
        val hoy = fechaDeHoy(dependencias.reloj)
        dependencias.transaccion { ops ->
            val hogar = ops.hogarDe(hogarId, identidad.uid)
            val ruta = "hogares/$hogarId/historial/${tareaId}_$fecha"
            val hecha = ops.leer(ruta)?.aDocumento<CompletadaDoc>() ?: noEncontrado("Ese turno no está completado.", "NO_COMPLETADA")
            if (hecha.completadaPor != identidad.uid) {
                val quien = hogar.corto(hecha.completadaPor).ifEmpty { "otra persona" }
                prohibido("La completó $quien: solo esa persona puede desmarcarla.", "NO_LA_COMPLETASTE")
            }
            val tarea = ops.tarea(hogarId, tareaId).aDominio(tareaId, hogar)
            exigirVentanaAbierta(tarea, fecha, hoy)
            val conPuntos = hecha.quienes.filter { it in hogar.miembros }
            conPuntos.firstOrNull { hogar.miembros.getValue(it).puntos < hecha.puntos }?.let {
                conflicto("${hogar.corto(it)} ya canjeó esos puntos, así que el turno ya no se puede desmarcar.", "PUNTOS_CANJEADOS")
            }
            val avisados = ops.quienesRecibenAvisos(hogar, conPuntos, identidad.uid)
            ops.borrar(ruta)
            conPuntos.forEach { uid -> ops.sumarPuntos(hogar, uid, -hecha.puntos) }
            val clave = claveDeAviso(tareaId, fecha)
            ops.quitarAvisos(hogar, clave, menosA = avisados)
            ops.avisar(
                avisados, TipoAviso.DESMARCADA, "${hogar.corto(identidad.uid)} desmarcó ${hecha.tarea}",
                "${hogar.doc.nombre} · se descontaron ${hecha.puntos} puntos", hogarId, dependencias.reloj.millis(), hecha.icono, clave,
            )
        }
    }

    suspend fun pausar(identidad: Identidad, hogarId: String, tareaId: String, peticion: PausaPeticion) {
        val desde = fechaDe(peticion.desde) ?: invalido("Elige desde cuándo se pausa.")
        val hasta = fechaDe(peticion.hasta) ?: invalido("Elige hasta cuándo se pausa.")
        val hoy = fechaDeHoy(dependencias.reloj)
        if (hasta < desde) invalido("«Hasta» no puede ser anterior a «Desde».")
        if (hasta < hoy) invalido("La pausa no puede terminar antes de hoy.")
        dependencias.transaccion { ops ->
            val hogar = ops.hogarQueAdministraTareas(hogarId, identidad.uid)
            val tarea = ops.tarea(hogarId, tareaId)
            val avisados = ops.quienesRecibenAvisos(hogar, hogar.miembros.keys, identidad.uid)
            ops.cambiar("hogares/$hogarId/tareas/$tareaId", mapOf("pausadaDesde" to desde.toString(), "pausadaHasta" to hasta.toString()))
            ops.avisar(
                avisados, TipoAviso.PAUSA, "${hogar.corto(identidad.uid)} pausó ${tarea.nombre}",
                "${hogar.doc.nombre} · hasta el ${fechaCorta(hasta)}", hogarId, dependencias.reloj.millis(), tarea.icono,
            )
        }
    }

    suspend fun reanudar(identidad: Identidad, hogarId: String, tareaId: String) {
        dependencias.transaccion { ops ->
            val hogar = ops.hogarQueAdministraTareas(hogarId, identidad.uid)
            val tarea = ops.tarea(hogarId, tareaId)
            if (tarea.pausadaHasta == null) return@transaccion
            val avisados = ops.quienesRecibenAvisos(hogar, hogar.miembros.keys, identidad.uid)
            ops.cambiar("hogares/$hogarId/tareas/$tareaId", mapOf("pausadaDesde" to null, "pausadaHasta" to null))
            ops.avisar(
                avisados, TipoAviso.REANUDA, "${hogar.corto(identidad.uid)} reanudó ${tarea.nombre}",
                hogar.doc.nombre, hogarId, dependencias.reloj.millis(), tarea.icono,
            )
        }
    }

    private fun claveDeAviso(tareaId: String, fecha: LocalDate): String = "turno-$tareaId-$fecha"

    private fun exigirVentanaAbierta(tarea: Tarea, fecha: LocalDate, hoy: LocalDate) {
        when (val estado = ventana(tarea, fecha, hoy)) {
            Ventana.Abierta -> Unit
            Ventana.NoToca -> invalido(motivoDe(estado), "NO_TOCA")
            is Ventana.TodaviaNo -> conflicto(motivoDe(estado), "TODAVIA_NO")
            is Ventana.Cerrada -> conflicto(motivoDe(estado), "VENTANA_CERRADA")
            is Ventana.Vencida -> conflicto(motivoDe(estado), "VENCIDA")
            is Ventana.Pausada -> conflicto(motivoDe(estado), "PAUSADA")
        }
    }
}

fun Operaciones.sumarPuntos(hogar: HogarCargado, uid: String, cuantos: Int) {
    val miembro = hogar.miembros[uid] ?: return
    cambiar("hogares/${hogar.id}/miembros/$uid", mapOf("puntos" to miembro.puntos + cuantos))
}

fun TareaDoc.aDominio(id: String, hogar: HogarCargado): Tarea = Tarea(
    id = id,
    nombre = nombre,
    hogar = hogar.doc.nombre,
    habitacion = habitacion,
    asignados = asignados.mapNotNull { hogar.dominio.miembro(it)?.persona },
    descripcion = descripcion,
    recurrencia = recurrencia,
    reparto = reparto,
    predeterminada = origen == ORIGEN_PREDETERMINADA,
    dias = dias.toSet(),
    fecha = fechaDe(fecha),
    fechaInicio = fechaDe(fechaInicio),
    pausadaDesde = fechaDe(pausadaDesde),
    pausadaHasta = fechaDe(pausadaHasta),
    hogarId = hogar.id,
    icono = icono,
)
