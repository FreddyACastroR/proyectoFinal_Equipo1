package mx.itson.hogarea.datos

import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.dominio.repositorio.mensaje

data class HogarEncontrado(
    val id: String,
    val codigo: String,
    val nombre: String,
    val creador: String,
    val miembros: List<Persona>,
    val puedenEditar: Boolean,
)

sealed interface ResultadoCodigo {
    data class Encontrado(val hogar: HogarEncontrado) : ResultadoCodigo
    data class Problema(val mensaje: String) : ResultadoCodigo
}

suspend fun buscarHogar(codigo: String): ResultadoCodigo =
    when (val resultado = Repositorio.contenedor.hogares.buscarInvitacion(codigo)) {
        is Resultado.Exito -> resultado.valor.let {
            ResultadoCodigo.Encontrado(HogarEncontrado(it.hogarId, it.codigo, it.nombre, it.creador, it.miembros, it.miembrosPuedenEditar))
        }
        else -> ResultadoCodigo.Problema(resultado.mensaje.orEmpty())
    }

suspend fun unirseAlHogar(hogar: HogarEncontrado): Boolean {
    val resultado = Repositorio.contenedor.hogares.unirse(hogar.codigo)
    if (resultado !is Resultado.Exito) {
        Repositorio.mensaje = resultado.mensaje
        return false
    }
    Repositorio.esperar { Repositorio.hogares.any { it.id == resultado.valor } }
    Sesion.elegirHogar(resultado.valor)
    return true
}
