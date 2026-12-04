package mx.itson.hogarea.datos

import mx.itson.hogarea.datos.local.MiembroEntidad
import mx.itson.hogarea.datos.local.PuntosEntidad
import java.time.LocalDate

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

suspend fun unirseAlHogar(hogarId: Int) {
    val db = Repositorio.base
    val lista = Repositorio.cualquierHogar(hogarId)?.let {
        avisos(it, "${Sesion.usuario.corto} se unió a ${it.nombre}", "Ya se le pueden asignar tareas")
    }.orEmpty()
    db.hogarDao().agregarMiembro(MiembroEntidad(hogarId = hogarId, usuarioId = Sesion.usuarioId))
    db.puntosDao().crear(PuntosEntidad(usuarioId = Sesion.usuarioId))
    db.historialDao().avisar(lista)
    Repositorio.esperar { Repositorio.hogares.any { it.id == hogarId } }
    Sesion.elegirHogar(hogarId)
}
