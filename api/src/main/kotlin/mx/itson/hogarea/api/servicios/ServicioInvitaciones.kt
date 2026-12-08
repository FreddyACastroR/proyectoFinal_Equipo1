package mx.itson.hogarea.api.servicios

import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.Identidad
import mx.itson.hogarea.api.conflicto
import mx.itson.hogarea.api.dto.InvitacionDto
import mx.itson.hogarea.api.dto.MiembroResumenDto
import mx.itson.hogarea.api.firestore.CodigoDoc
import mx.itson.hogarea.api.firestore.MiembroDoc
import mx.itson.hogarea.api.firestore.Operaciones
import mx.itson.hogarea.api.firestore.PERMISO_MIEMBRO
import mx.itson.hogarea.api.firestore.aDocumento
import mx.itson.hogarea.api.firestore.aMapa
import mx.itson.hogarea.api.noEncontrado
import mx.itson.hogarea.api.transaccion
import mx.itson.hogarea.api.vencido
import mx.itson.hogarea.dominio.modelo.TipoAviso
import mx.itson.hogarea.dominio.reglas.codigoValido
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import java.time.LocalDate

class ServicioInvitaciones(private val dependencias: Dependencias) {
    suspend fun buscar(identidad: Identidad, codigo: String): InvitacionDto {
        val hoy = fechaDeHoy(dependencias.reloj)
        return dependencias.transaccion { ops ->
            val hogar = ops.hogarInvitado(codigo, identidad.uid, hoy)
            InvitacionDto(
                hogarId = hogar.id,
                nombre = hogar.doc.nombre,
                creador = hogar.miembros[hogar.doc.creadorId]?.nombre.orEmpty(),
                miembros = hogar.miembros.map { (uid, miembro) -> MiembroResumenDto(uid, miembro.nombre) },
                miembrosPuedenEditar = hogar.doc.miembrosPuedenEditar,
                icono = hogar.doc.icono,
                color = hogar.doc.color,
            )
        }
    }

    suspend fun unirse(identidad: Identidad, codigo: String): String {
        val hoy = fechaDeHoy(dependencias.reloj)
        return dependencias.transaccion { ops ->
            val hogar = ops.hogarInvitado(codigo, identidad.uid, hoy)
            val usuario = ops.usuario(identidad.uid, identidad.correo)
            val avisados = ops.quienesRecibenAvisos(hogar, hogar.miembros.keys, identidad.uid)
            ops.guardar(
                "hogares/${hogar.id}/miembros/${identidad.uid}",
                MiembroDoc(usuario.nombre, usuario.correo, PERMISO_MIEMBRO, unidoEl = hoy.toString()).aMapa(),
            )
            ops.cambiar("hogares/${hogar.id}", mapOf("miembrosIds" to hogar.doc.miembrosIds + identidad.uid))
            ops.avisar(
                avisados, TipoAviso.UNION, "${usuario.nombre.trim().substringBefore(" ")} se unió a ${hogar.doc.nombre}",
                "Ya se le pueden asignar tareas", hogar.id, dependencias.reloj.millis(),
            )
            hogar.id
        }
    }

    private fun Operaciones.hogarInvitado(codigo: String, uid: String, hoy: LocalDate): HogarCargado {
        val limpio = codigo.trim().uppercase()
        val referencia = limpio.takeIf { codigoValido(it) }?.let { leer("codigos/$it")?.aDocumento<CodigoDoc>() }
        val hogar = referencia?.let { hogar(it.hogarId) }?.takeIf { it.doc.codigo == limpio }
            ?: noEncontrado("Ese código no existe. Revisa que esté bien escrito.", "CODIGO_NO_EXISTE")
        val vence = fechaDe(hogar.doc.codigoVence)
        if (vence != null && vence < hoy) {
            vencido("Ese código ya venció. Pídele uno nuevo a quien administra el hogar.", "CODIGO_VENCIDO")
        }
        if (uid in hogar.miembros) conflicto("Ya eres miembro de ${hogar.doc.nombre}.", "YA_ERES_MIEMBRO")
        return hogar
    }
}
