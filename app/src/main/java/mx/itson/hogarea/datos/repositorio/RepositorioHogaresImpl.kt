package mx.itson.hogarea.datos.repositorio

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import mx.itson.hogarea.datos.local.dao.HogarDao
import mx.itson.hogarea.datos.local.mapeo.aHabitacion
import mx.itson.hogarea.datos.local.mapeo.aHogar
import mx.itson.hogarea.datos.local.mapeo.aPredeterminada
import mx.itson.hogarea.datos.remoto.api.HogareaApi
import mx.itson.hogarea.datos.remoto.api.dto.HogarCambiosPeticion
import mx.itson.hogarea.datos.remoto.api.dto.HogarNuevoPeticion
import mx.itson.hogarea.datos.remoto.api.dto.MiembroCambiosPeticion
import mx.itson.hogarea.datos.remoto.api.dto.PredeterminadaPeticion
import mx.itson.hogarea.datos.remoto.api.mapeo.Llamador
import mx.itson.hogarea.datos.remoto.api.mapeo.aInvitacion
import mx.itson.hogarea.datos.remoto.api.mapeo.aPeticion
import mx.itson.hogarea.dominio.modelo.Habitacion
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Invitacion
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Predeterminada
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.dominio.repositorio.transformar

class RepositorioHogaresImpl(
    dao: HogarDao,
    private val api: HogareaApi,
    private val llamador: Llamador,
) : RepositorioHogares {
    override val hogares: Flow<List<Hogar>> = combine(dao.hogares(), dao.miembros()) { hogares, miembros ->
        val porHogar = miembros.groupBy { it.hogarId }
        hogares.map { it.aHogar(porHogar[it.id].orEmpty()) }
    }
    override val habitaciones: Flow<List<Habitacion>> = dao.habitaciones().map { filas -> filas.map { it.aHabitacion() } }
    override val predeterminadas: Flow<List<Predeterminada>> = dao.predeterminadas().map { filas -> filas.map { it.aPredeterminada() } }

    override suspend fun crear(nombre: String, puedenEditar: Boolean, icono: Int, color: Int, habitaciones: List<String>): Resultado<String> =
        llamador.llamar { api.crearHogar(HogarNuevoPeticion(nombre.trim(), icono, color, puedenEditar, habitaciones)).id }

    override suspend fun buscarInvitacion(codigo: String): Resultado<Invitacion> {
        val limpio = codigo.trim().uppercase()
        return llamador.llamar { api.invitacion(limpio) }.transformar { it.aInvitacion(limpio) }
    }

    override suspend fun unirse(codigo: String): Resultado<String> = llamador.llamar { api.unirse(codigo.trim().uppercase()).id }

    override suspend fun actualizar(
        hogarId: String,
        nombre: String?,
        icono: Int?,
        color: Int?,
        miembrosPuedenEditar: Boolean?,
        recordatorios: Boolean?,
    ): Resultado<Unit> = llamador.llamar {
        api.actualizarHogar(hogarId, HogarCambiosPeticion(nombre?.trim(), icono, color, miembrosPuedenEditar, recordatorios))
    }

    override suspend fun generarCodigo(hogarId: String): Resultado<Unit> = llamador.llamar { api.generarCodigo(hogarId) }.transformar { }

    override suspend fun cambiarPermiso(hogarId: String, usuarioId: String, permiso: Permiso): Resultado<Unit> =
        llamador.llamar { api.cambiarMiembro(hogarId, usuarioId, MiembroCambiosPeticion(permiso = permiso.name)) }

    override suspend fun cambiarParentesco(hogarId: String, usuarioId: String, parentesco: String): Resultado<Unit> =
        llamador.llamar { api.cambiarMiembro(hogarId, usuarioId, MiembroCambiosPeticion(parentesco = parentesco)) }

    override suspend fun sacar(hogarId: String, usuarioId: String): Resultado<Unit> =
        llamador.llamar { api.sacarMiembro(hogarId, usuarioId) }

    override suspend fun guardarHabitacion(habitacion: Habitacion): Resultado<Unit> = llamador.llamar {
        if (habitacion.id.isEmpty()) {
            api.crearHabitacion(habitacion.hogarId, habitacion.aPeticion())
        } else {
            api.editarHabitacion(habitacion.hogarId, habitacion.id, habitacion.aPeticion())
        }
    }.transformar { }

    override suspend fun eliminarHabitacion(hogarId: String, id: String): Resultado<Unit> =
        llamador.llamar { api.eliminarHabitacion(hogarId, id) }

    override suspend fun agregarPredeterminada(hogarId: String, nombre: String, icono: String, habitacion: String): Resultado<Unit> =
        llamador.llamar { api.agregarPredeterminada(hogarId, PredeterminadaPeticion(nombre.trim(), icono, habitacion)) }.transformar { }

    override suspend fun eliminarPredeterminada(hogarId: String, id: String): Resultado<Unit> =
        llamador.llamar { api.eliminarPredeterminada(hogarId, id) }
}
