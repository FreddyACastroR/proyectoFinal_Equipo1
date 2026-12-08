package mx.itson.hogarea.api.servicios

import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.Identidad
import mx.itson.hogarea.api.conflicto
import mx.itson.hogarea.api.dto.CodigoDto
import mx.itson.hogarea.api.dto.HabitacionPeticion
import mx.itson.hogarea.api.dto.HogarCambiosPeticion
import mx.itson.hogarea.api.dto.MiembroCambiosPeticion
import mx.itson.hogarea.api.firestore.CodigoDoc
import mx.itson.hogarea.api.firestore.HabitacionDoc
import mx.itson.hogarea.api.firestore.Operaciones
import mx.itson.hogarea.api.firestore.PERMISO_ADMIN
import mx.itson.hogarea.api.firestore.PERMISO_MIEMBRO
import mx.itson.hogarea.api.firestore.TareaDoc
import mx.itson.hogarea.api.firestore.aDocumento
import mx.itson.hogarea.api.firestore.aMapa
import mx.itson.hogarea.api.invalido
import mx.itson.hogarea.api.noEncontrado
import mx.itson.hogarea.api.prohibido
import mx.itson.hogarea.api.transaccion
import mx.itson.hogarea.dominio.modelo.TipoAviso
import mx.itson.hogarea.dominio.reglas.DIAS_DE_CODIGO
import mx.itson.hogarea.dominio.reglas.esUltimoAdmin
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.parentescos
import mx.itson.hogarea.dominio.reglas.puedeCambiarParentesco
import mx.itson.hogarea.dominio.reglas.puedeCambiarPermiso
import mx.itson.hogarea.dominio.reglas.puedeConfigurar

class ServicioMiembros(private val dependencias: Dependencias) {
    suspend fun actualizarHogar(identidad: Identidad, hogarId: String, cambios: HogarCambiosPeticion) {
        val nombre = cambios.nombre?.trim()
        if (nombre != null && (nombre.isEmpty() || nombre.length > ServicioHogares.LARGO_NOMBRE)) {
            invalido("Escribe un nombre de hasta ${ServicioHogares.LARGO_NOMBRE} caracteres para el hogar.")
        }
        if ((cambios.icono ?: 0) < 0 || (cambios.color ?: 0) < 0) invalido("El ícono o el color no son válidos.")
        val campos = listOfNotNull(
            nombre?.let { "nombre" to it },
            cambios.icono?.let { "icono" to it },
            cambios.color?.let { "color" to it },
            cambios.miembrosPuedenEditar?.let { "miembrosPuedenEditar" to it },
            cambios.recordatorios?.let { "recordatorios" to it },
        ).toMap()
        dependencias.transaccion { ops ->
            ops.hogarQueAdministra(hogarId, identidad.uid)
            if (campos.isNotEmpty()) ops.cambiar("hogares/$hogarId", campos)
        }
    }

    suspend fun generarCodigo(identidad: Identidad, hogarId: String): CodigoDto {
        val vence = fechaDeHoy(dependencias.reloj).plusDays(DIAS_DE_CODIGO).toString()
        return dependencias.transaccion { ops ->
            val hogar = ops.hogarQueAdministra(hogarId, identidad.uid)
            val codigo = ops.codigoLibre(hogar.doc.nombre)
            if (hogar.doc.codigo.isNotEmpty()) ops.borrar("codigos/${hogar.doc.codigo}")
            ops.guardar("codigos/$codigo", CodigoDoc(hogarId).aMapa())
            ops.cambiar("hogares/$hogarId", mapOf("codigo" to codigo, "codigoVence" to vence))
            CodigoDto(codigo, vence)
        }
    }

    suspend fun cambiarMiembro(identidad: Identidad, hogarId: String, usuarioId: String, cambios: MiembroCambiosPeticion) {
        val permiso = cambios.permiso
        val parentesco = cambios.parentesco?.trim()
        if (permiso == null && parentesco == null) invalido("Indica el permiso o el parentesco que cambia.")
        if (permiso != null && permiso !in listOf(PERMISO_ADMIN, PERMISO_MIEMBRO)) invalido("El permiso es ADMIN o MIEMBRO.")
        if (!parentesco.isNullOrEmpty() && parentesco !in parentescos) invalido("Ese parentesco no está en la lista.")
        dependencias.transaccion { ops ->
            val hogar = ops.hogarDe(hogarId, identidad.uid)
            val miembro = hogar.miembros[usuarioId] ?: noEncontrado("Esa persona no es miembro del hogar.", "MIEMBRO_NO_EXISTE")
            val campos = mutableMapOf<String, Any?>()
            var avisados = emptyList<String>()
            if (permiso != null && permiso != miembro.permiso) {
                if (!puedeCambiarPermiso(hogar.dominio, identidad.uid)) {
                    prohibido("Solo un administrador da o quita el permiso de administrador.", "SOLO_ADMIN")
                }
                if (permiso == PERMISO_MIEMBRO && esUltimoAdmin(hogar.dominio, usuarioId)) {
                    conflicto("Es el único administrador. Antes dale el permiso a otro miembro.", "ULTIMO_ADMIN")
                }
                campos["permiso"] = permiso
                avisados = ops.quienesRecibenAvisos(hogar, listOf(usuarioId), identidad.uid)
            }
            if (parentesco != null && parentesco != miembro.parentesco) {
                if (!puedeCambiarParentesco(hogar.dominio, identidad.uid, usuarioId)) {
                    prohibido("Solo un administrador cambia el parentesco de otra persona.", "SOLO_ADMIN")
                }
                campos["parentesco"] = parentesco
            }
            if (campos.isEmpty()) return@transaccion
            ops.cambiar("hogares/$hogarId/miembros/$usuarioId", campos)
            val esAdmin = campos["permiso"] == PERMISO_ADMIN
            ops.avisar(
                avisados, TipoAviso.PERMISO,
                if (esAdmin) "Ahora administras ${hogar.doc.nombre}" else "Ya no administras ${hogar.doc.nombre}",
                "${hogar.corto(identidad.uid)} ${if (esAdmin) "te dio" else "te quitó"} el permiso de administrador",
                hogarId, dependencias.reloj.millis(),
            )
        }
    }

    suspend fun sacar(identidad: Identidad, hogarId: String, usuarioId: String) {
        dependencias.transaccion { ops ->
            val hogar = ops.hogarDe(hogarId, identidad.uid)
            val seSale = usuarioId == identidad.uid
            if (usuarioId !in hogar.miembros) noEncontrado("Esa persona no es miembro del hogar.", "MIEMBRO_NO_EXISTE")
            if (!seSale && !puedeConfigurar(hogar.dominio, identidad.uid)) {
                prohibido("Solo un administrador puede quitar a otra persona del hogar.", "SOLO_ADMIN")
            }
            if (esUltimoAdmin(hogar.dominio, usuarioId)) {
                conflicto("Eres el único administrador. Antes de salir, dale el permiso a otro miembro.", "ULTIMO_ADMIN")
            }
            val tareas = ops.listar("hogares/$hogarId/tareas").map { (id, datos) -> id to datos.aDocumento<TareaDoc>() }
                .filter { usuarioId in it.second.asignados }
            val resto = ops.quienesRecibenAvisos(hogar, hogar.miembros.keys - usuarioId, identidad.uid)
            val alQueSacan = if (seSale) emptyList() else ops.quienesRecibenAvisos(hogar, listOf(usuarioId), identidad.uid)
            ops.borrar("hogares/$hogarId/miembros/$usuarioId")
            ops.cambiar("hogares/$hogarId", mapOf("miembrosIds" to hogar.doc.miembrosIds - usuarioId))
            tareas.forEach { (id, tarea) -> ops.cambiar("hogares/$hogarId/tareas/$id", mapOf("asignados" to tarea.asignados - usuarioId)) }
            val ahora = dependencias.reloj.millis()
            val nombre = hogar.corto(usuarioId)
            ops.avisar(
                resto, TipoAviso.SALIDA,
                if (seSale) "$nombre salió de ${hogar.doc.nombre}" else "$nombre ya no está en ${hogar.doc.nombre}",
                "Revisa las tareas que tenía asignadas", hogarId, ahora,
            )
            ops.avisar(
                alQueSacan, TipoAviso.SALIDA, "Ya no eres miembro de ${hogar.doc.nombre}",
                "Te quitó ${hogar.corto(identidad.uid)}", hogarId, ahora,
            )
        }
    }

    suspend fun crearHabitacion(identidad: Identidad, hogarId: String, peticion: HabitacionPeticion): String =
        dependencias.transaccion { ops ->
            ops.hogarQueAdministra(hogarId, identidad.uid)
            val habitacion = peticion.aDocumento(ops, hogarId, null)
            val id = ops.nuevoId()
            ops.guardar("hogares/$hogarId/habitaciones/$id", habitacion.aMapa())
            id
        }

    suspend fun editarHabitacion(identidad: Identidad, hogarId: String, id: String, peticion: HabitacionPeticion) {
        dependencias.transaccion { ops ->
            ops.hogarQueAdministra(hogarId, identidad.uid)
            val anterior = ops.leer("hogares/$hogarId/habitaciones/$id")?.aDocumento<HabitacionDoc>()
                ?: noEncontrado("Esa habitación ya no existe.", "HABITACION_NO_EXISTE")
            val habitacion = peticion.aDocumento(ops, hogarId, id)
            val porRenombrar = if (anterior.nombre == habitacion.nombre) {
                emptyList()
            } else {
                ops.listar("hogares/$hogarId/tareas").filter { it.second.aDocumento<TareaDoc>().habitacion == anterior.nombre }.map { it.first }
            }
            ops.guardar("hogares/$hogarId/habitaciones/$id", habitacion.aMapa())
            porRenombrar.forEach { tareaId -> ops.cambiar("hogares/$hogarId/tareas/$tareaId", mapOf("habitacion" to habitacion.nombre)) }
        }
    }

    suspend fun eliminarHabitacion(identidad: Identidad, hogarId: String, id: String) {
        dependencias.transaccion { ops ->
            ops.hogarQueAdministra(hogarId, identidad.uid)
            ops.leer("hogares/$hogarId/habitaciones/$id") ?: noEncontrado("Esa habitación ya no existe.", "HABITACION_NO_EXISTE")
            ops.borrar("hogares/$hogarId/habitaciones/$id")
        }
    }

    private fun HabitacionPeticion.aDocumento(ops: Operaciones, hogarId: String, propia: String?): HabitacionDoc {
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isEmpty() || nombreLimpio.length > ServicioHogares.LARGO_NOMBRE) {
            invalido("Escribe el nombre de la habitación (hasta ${ServicioHogares.LARGO_NOMBRE} caracteres).")
        }
        if (icono < 0 || color < 0) invalido("El ícono o el color no son válidos.")
        val repetida = ops.listar("hogares/$hogarId/habitaciones")
            .any { (id, datos) -> id != propia && datos.aDocumento<HabitacionDoc>().nombre.equals(nombreLimpio, ignoreCase = true) }
        if (repetida) conflicto("Ya hay una habitación con ese nombre.", "HABITACION_REPETIDA")
        return HabitacionDoc(nombreLimpio, icono, color, predeterminadas.map { it.trim() }.filter { it.isNotEmpty() }.distinct())
    }
}

fun Operaciones.hogarQueAdministra(hogarId: String, uid: String): HogarCargado {
    val hogar = hogarDe(hogarId, uid)
    if (!puedeConfigurar(hogar.dominio, uid)) prohibido("Solo un administrador del hogar puede hacer esto.", "SOLO_ADMIN")
    return hogar
}
