package mx.itson.hogarea.datos

import mx.itson.hogarea.datos.local.MiembroEntidad
import mx.itson.hogarea.datos.local.PuntosEntidad
import java.time.LocalDate

// Lo que se enseña de un hogar antes de unirse
data class HogarEncontrado(
    val id: Int,
    val nombre: String,
    val creador: String,
    val miembros: List<Persona>,
    val puedenEditar: Boolean,
)

sealed interface ResultadoCodigo {
    data class Encontrado(val hogar: HogarEncontrado) : ResultadoCodigo
    data class Problema(val mensaje: String) : ResultadoCodigo
}

// Busca el código en la tabla hogares, aunque todavía no seas miembro
suspend fun buscarHogar(codigo: String): ResultadoCodigo {
    val db = Repositorio.base
    val hogar = db.hogarDao().porCodigo(codigo.trim().uppercase())
        ?: return ResultadoCodigo.Problema("Ese código no existe. Revisa que esté bien escrito.")
    if (hogar.codigoVence.isBefore(LocalDate.now())) {
        return ResultadoCodigo.Problema("Ese código ya venció. Pídele uno nuevo a quien administra el hogar.")
    }
    val miembros = db.hogarDao().miembrosDe(hogar.id)
    if (miembros.any { it.usuarioId == Sesion.usuarioId }) {
        return ResultadoCodigo.Problema("Ya eres miembro de ${hogar.nombre}.")
    }
    return ResultadoCodigo.Encontrado(
        HogarEncontrado(
            id = hogar.id,
            nombre = hogar.nombre,
            creador = Repositorio.usuario(hogar.creadorId)?.nombre.orEmpty(),
            miembros = miembros.mapNotNull { Repositorio.usuario(it.usuarioId) },
            puedenEditar = hogar.miembrosPuedenEditar,
        ),
    )
}

// Te agrega como miembro (rol Roomie) y deja ese hogar como el activo
suspend fun unirseAlHogar(hogarId: Int) {
    val db = Repositorio.base
    db.hogarDao().agregarMiembro(MiembroEntidad(hogarId = hogarId, usuarioId = Sesion.usuarioId))
    db.puntosDao().crear(PuntosEntidad(usuarioId = Sesion.usuarioId)) // si ya tenía puntos, no hace nada
    Repositorio.esperar { Repositorio.hogares.any { it.id == hogarId } }
    Sesion.elegirHogar(hogarId)
}
