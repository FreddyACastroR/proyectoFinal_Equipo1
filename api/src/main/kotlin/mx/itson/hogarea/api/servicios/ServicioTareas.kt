package mx.itson.hogarea.api.servicios

import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.Identidad
import mx.itson.hogarea.api.conflicto
import mx.itson.hogarea.api.dto.PredeterminadaPeticion
import mx.itson.hogarea.api.dto.TareaPeticion
import mx.itson.hogarea.api.firestore.ORIGEN_PREDETERMINADA
import mx.itson.hogarea.api.firestore.ORIGEN_PROPIA
import mx.itson.hogarea.api.firestore.Operaciones
import mx.itson.hogarea.api.firestore.PredeterminadaDoc
import mx.itson.hogarea.api.firestore.TareaDoc
import mx.itson.hogarea.api.firestore.aDocumento
import mx.itson.hogarea.api.firestore.aMapa
import mx.itson.hogarea.api.invalido
import mx.itson.hogarea.api.noEncontrado
import mx.itson.hogarea.api.prohibido
import mx.itson.hogarea.api.transaccion
import mx.itson.hogarea.dominio.modelo.TipoAviso
import mx.itson.hogarea.dominio.reglas.DIVIDIR_AL_AZAR
import mx.itson.hogarea.dominio.reglas.DIVIDIR_MANUAL
import mx.itson.hogarea.dominio.reglas.EN_EQUIPO
import mx.itson.hogarea.dominio.reglas.SOLO_UNA_PERSONA
import mx.itson.hogarea.dominio.reglas.UNA_VEZ
import mx.itson.hogarea.dominio.reglas.catalogoPredeterminadas
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.iconosTarea
import mx.itson.hogarea.dominio.reglas.puedeAdministrarTareas
import mx.itson.hogarea.dominio.reglas.puedeEditarTareas
import mx.itson.hogarea.dominio.reglas.recurrencias
import java.time.LocalDate

class ServicioTareas(private val dependencias: Dependencias) {
    suspend fun crear(identidad: Identidad, hogarId: String, peticion: TareaPeticion): String {
        val hoy = fechaDeHoy(dependencias.reloj)
        return dependencias.transaccion { ops ->
            val hogar = ops.hogarQueEdita(hogarId, identidad.uid)
            val tarea = peticion.aDocumento(hogar, hoy, null).copy(fechaInicio = hoy.toString(), creadaPor = identidad.uid)
            val avisados = ops.quienesRecibenAvisos(hogar, tarea.asignados, identidad.uid)
            val id = ops.nuevoId()
            ops.guardar("hogares/$hogarId/tareas/$id", tarea.aMapa())
            ops.avisarAsignacion(avisados, tarea, hogar, identidad.uid)
            id
        }
    }

    suspend fun editar(identidad: Identidad, hogarId: String, tareaId: String, peticion: TareaPeticion) {
        val hoy = fechaDeHoy(dependencias.reloj)
        dependencias.transaccion { ops ->
            val hogar = ops.hogarQueEdita(hogarId, identidad.uid)
            val anterior = ops.tarea(hogarId, tareaId)
            val nueva = peticion.aDocumento(hogar, hoy, anterior)
            val mismosTurnos = anterior.dias == nueva.dias && anterior.fecha == nueva.fecha &&
                anterior.recurrencia == nueva.recurrencia && anterior.reparto == nueva.reparto && anterior.asignados == nueva.asignados
            val tarea = nueva.copy(
                fechaInicio = if (mismosTurnos) anterior.fechaInicio ?: hoy.toString() else hoy.toString(),
                pausadaDesde = anterior.pausadaDesde,
                pausadaHasta = anterior.pausadaHasta,
                creadaPor = anterior.creadaPor,
            )
            val avisados = ops.quienesRecibenAvisos(hogar, tarea.asignados - anterior.asignados.toSet(), identidad.uid)
            ops.guardar("hogares/$hogarId/tareas/$tareaId", tarea.aMapa())
            ops.avisarAsignacion(avisados, tarea, hogar, identidad.uid)
        }
    }

    suspend fun eliminar(identidad: Identidad, hogarId: String, tareaId: String) {
        dependencias.transaccion { ops ->
            ops.hogarQueAdministraTareas(hogarId, identidad.uid)
            ops.tarea(hogarId, tareaId)
            ops.borrar("hogares/$hogarId/tareas/$tareaId")
        }
    }

    suspend fun agregarPredeterminada(identidad: Identidad, hogarId: String, peticion: PredeterminadaPeticion): String {
        val nombre = peticion.nombre.trim()
        if (nombre.isEmpty() || nombre.length > LARGO_NOMBRE) invalido("Escribe un nombre de hasta $LARGO_NOMBRE caracteres.")
        if (peticion.icono !in iconosTarea) invalido("Ese ícono no existe.")
        val habitacion = peticion.habitacion.trim().ifEmpty { invalido("Elige una habitación.") }
        return dependencias.transaccion { ops ->
            ops.hogarQueEdita(hogarId, identidad.uid)
            val delHogar = ops.listar("hogares/$hogarId/predeterminadas").map { it.second.aDocumento<PredeterminadaDoc>().nombre }
            val repetida = (delHogar + catalogoPredeterminadas.map { it.nombre }).any { it.equals(nombre, ignoreCase = true) }
            if (repetida) conflicto("Ya existe una tarea predeterminada con ese nombre.", "PREDETERMINADA_REPETIDA")
            val id = ops.nuevoId()
            ops.guardar("hogares/$hogarId/predeterminadas/$id", PredeterminadaDoc(nombre, peticion.icono, habitacion).aMapa())
            id
        }
    }

    suspend fun eliminarPredeterminada(identidad: Identidad, hogarId: String, id: String) {
        dependencias.transaccion { ops ->
            ops.hogarQueAdministraTareas(hogarId, identidad.uid)
            ops.leer("hogares/$hogarId/predeterminadas/$id") ?: noEncontrado("Esa tarea predeterminada no existe.")
            ops.borrar("hogares/$hogarId/predeterminadas/$id")
        }
    }

    private fun TareaPeticion.aDocumento(hogar: HogarCargado, hoy: LocalDate, anterior: TareaDoc?): TareaDoc {
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isEmpty() || nombreLimpio.length > LARGO_NOMBRE) invalido("Escribe un nombre de hasta $LARGO_NOMBRE caracteres.")
        if (icono !in iconosTarea) invalido("Ese ícono no existe.")
        val habitacionLimpia = habitacion.trim().ifEmpty { invalido("Elige una habitación.") }
        val quienes = asignados.distinct()
        if (quienes.isEmpty()) invalido("Elige al menos a una persona.")
        if (quienes.any { it !in hogar.miembros }) invalido("Solo se puede asignar a miembros del hogar.", "ASIGNADO_NO_ES_MIEMBRO")
        val diasLimpios = dias.distinct().sorted()
        if (diasLimpios.any { it !in 0..6 }) invalido("Los días van de 0 (lunes) a 6 (domingo).")
        val recurrente = diasLimpios.isNotEmpty()
        val fechaUnica = if (recurrente) null else fechaDe(fecha) ?: invalido("Elige la fecha de la tarea.")
        if (fechaUnica != null && fechaUnica < hoy && fechaUnica.toString() != anterior?.fecha) {
            invalido("La fecha no puede ser anterior a hoy.", "FECHA_PASADA")
        }
        if (recurrente && recurrencia !in recurrencias) invalido("La recurrencia no es válida.")
        val repartoFinal = when {
            quienes.size == 1 -> SOLO_UNA_PERSONA
            recurrente && reparto in listOf(DIVIDIR_AL_AZAR, DIVIDIR_MANUAL) -> reparto
            else -> EN_EQUIPO
        }
        return TareaDoc(
            nombre = nombreLimpio,
            icono = icono,
            habitacion = habitacionLimpia,
            descripcion = descripcion.trim().take(LARGO_DESCRIPCION),
            origen = if (predeterminada) ORIGEN_PREDETERMINADA else ORIGEN_PROPIA,
            recurrencia = if (recurrente) recurrencia else UNA_VEZ,
            reparto = repartoFinal,
            dias = diasLimpios,
            fecha = fechaUnica?.toString(),
            asignados = quienes,
        )
    }

    private fun Operaciones.avisarAsignacion(para: List<String>, tarea: TareaDoc, hogar: HogarCargado, autor: String) {
        avisar(
            para = para,
            tipo = TipoAviso.ASIGNADA,
            titulo = "Te asignaron: ${tarea.nombre}",
            detalle = "${hogar.doc.nombre} · por ${hogar.corto(autor)}",
            hogarId = hogar.id,
            creadoEn = dependencias.reloj.millis(),
            icono = tarea.icono,
        )
    }

    companion object {
        const val LARGO_NOMBRE = 60
        const val LARGO_DESCRIPCION = 200
    }
}

fun Operaciones.hogarQueEdita(hogarId: String, uid: String): HogarCargado {
    val hogar = hogarDe(hogarId, uid)
    if (!puedeEditarTareas(hogar.dominio, uid)) {
        prohibido("En este hogar solo un administrador puede crear o editar tareas.", "SOLO_LECTURA")
    }
    return hogar
}

fun Operaciones.hogarQueAdministraTareas(hogarId: String, uid: String): HogarCargado {
    val hogar = hogarDe(hogarId, uid)
    if (!puedeAdministrarTareas(hogar.dominio, uid)) {
        prohibido("Solo un administrador del hogar puede pausar o eliminar tareas.", "SOLO_ADMIN")
    }
    return hogar
}

fun Operaciones.tarea(hogarId: String, tareaId: String): TareaDoc =
    leer("hogares/$hogarId/tareas/$tareaId")?.aDocumento<TareaDoc>() ?: noEncontrado("Esa tarea ya no existe.", "TAREA_NO_EXISTE")
