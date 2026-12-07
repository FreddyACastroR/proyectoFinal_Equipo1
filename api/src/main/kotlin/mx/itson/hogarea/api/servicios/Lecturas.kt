package mx.itson.hogarea.api.servicios

import mx.itson.hogarea.api.firestore.AvisoDoc
import mx.itson.hogarea.api.firestore.HogarDoc
import mx.itson.hogarea.api.firestore.MiembroDoc
import mx.itson.hogarea.api.firestore.Operaciones
import mx.itson.hogarea.api.firestore.PERMISO_ADMIN
import mx.itson.hogarea.api.firestore.UsuarioDoc
import mx.itson.hogarea.api.firestore.aDocumento
import mx.itson.hogarea.api.firestore.aMapa
import mx.itson.hogarea.api.noEncontrado
import mx.itson.hogarea.api.prohibido
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Miembro
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.TipoAviso
import java.time.LocalDate
import java.time.format.DateTimeParseException

fun fechaDe(texto: String?): LocalDate? = try {
    texto?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) }
} catch (e: DateTimeParseException) {
    null
}

class HogarCargado(val id: String, val doc: HogarDoc, val miembros: Map<String, MiembroDoc>) {
    val dominio: Hogar = Hogar(
        id = id,
        nombre = doc.nombre,
        creadorId = doc.creadorId,
        miembros = miembros.map { (uid, miembro) ->
            Miembro(
                persona = Persona(uid, miembro.nombre, miembro.correo),
                permiso = if (miembro.permiso == PERMISO_ADMIN) Permiso.ADMIN else Permiso.MIEMBRO,
                parentesco = miembro.parentesco,
                unidoEl = fechaDe(miembro.unidoEl),
                puntos = miembro.puntos,
            )
        },
        codigo = doc.codigo,
        codigoVence = fechaDe(doc.codigoVence),
        miembrosPuedenEditar = doc.miembrosPuedenEditar,
        icono = doc.icono,
        color = doc.color,
        recordatorios = doc.recordatorios,
    )

    fun corto(uid: String): String = miembros[uid]?.nombre?.trim()?.substringBefore(" ").orEmpty()
}

fun Operaciones.usuario(uid: String, correo: String = ""): UsuarioDoc =
    leer("usuarios/$uid")?.aDocumento<UsuarioDoc>() ?: UsuarioDoc(nombre = correo.substringBefore("@"), correo = correo)

fun Operaciones.hogar(hogarId: String): HogarCargado {
    val doc = leer("hogares/$hogarId")?.aDocumento<HogarDoc>() ?: noEncontrado("Ese hogar no existe.", "HOGAR_NO_EXISTE")
    val miembros = listar("hogares/$hogarId/miembros").associate { (uid, datos) -> uid to datos.aDocumento<MiembroDoc>() }
    return HogarCargado(hogarId, doc, miembros)
}

fun Operaciones.hogarDe(hogarId: String, uid: String): HogarCargado {
    val hogar = hogar(hogarId)
    if (uid !in hogar.miembros) prohibido("No eres miembro de este hogar.", "NO_ES_MIEMBRO")
    return hogar
}

fun Operaciones.quienesRecibenAvisos(hogar: HogarCargado, para: Collection<String>, autor: String): List<String> {
    if (!hogar.doc.recordatorios) return emptyList()
    return para.distinct().filter { it != autor && it in hogar.miembros && usuario(it).recordatorios }
}

fun Operaciones.avisar(
    para: Collection<String>,
    tipo: TipoAviso,
    titulo: String,
    detalle: String,
    hogarId: String,
    creadoEn: Long,
    icono: String = "",
    clave: String? = null,
) {
    val aviso = AvisoDoc(tipo.name, titulo, detalle, icono, hogarId, creadoEn).aMapa()
    para.forEach { uid -> guardar("usuarios/$uid/avisos/${clave ?: nuevoId()}", aviso) }
}

fun Operaciones.quitarAvisos(hogar: HogarCargado, clave: String, menosA: Collection<String>) {
    (hogar.miembros.keys - menosA.toSet()).forEach { uid -> borrar("usuarios/$uid/avisos/$clave") }
}
