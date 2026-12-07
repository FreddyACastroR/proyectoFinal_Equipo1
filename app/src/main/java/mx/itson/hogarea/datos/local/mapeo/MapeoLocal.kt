package mx.itson.hogarea.datos.local.mapeo

import mx.itson.hogarea.datos.local.entidad.AvisoEntidad
import mx.itson.hogarea.datos.local.entidad.CanjeEntidad
import mx.itson.hogarea.datos.local.entidad.CompletadaEntidad
import mx.itson.hogarea.datos.local.entidad.HabitacionEntidad
import mx.itson.hogarea.datos.local.entidad.HogarEntidad
import mx.itson.hogarea.datos.local.entidad.MiembroEntidad
import mx.itson.hogarea.datos.local.entidad.PerfilEntidad
import mx.itson.hogarea.datos.local.entidad.PredeterminadaEntidad
import mx.itson.hogarea.datos.local.entidad.RecompensaEntidad
import mx.itson.hogarea.datos.local.entidad.TareaEntidad
import mx.itson.hogarea.dominio.modelo.Aviso
import mx.itson.hogarea.dominio.modelo.Canje
import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Habitacion
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Miembro
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Predeterminada
import mx.itson.hogarea.dominio.modelo.Recompensa
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.modelo.TipoAviso
import mx.itson.hogarea.dominio.reglas.ZONA_HOGAREA
import java.time.Instant
import java.time.LocalDateTime

fun PerfilEntidad.aPersona() = Persona(id, nombre, correo, genero, nacimiento, recordatorios)

fun MiembroEntidad.aMiembro() = Miembro(
    persona = Persona(usuarioId, nombre, correo),
    permiso = if (permiso == Permiso.ADMIN.name) Permiso.ADMIN else Permiso.MIEMBRO,
    parentesco = parentesco,
    unidoEl = unidoEl,
    puntos = puntos,
)

fun HogarEntidad.aHogar(miembros: List<MiembroEntidad>) = Hogar(
    id = id,
    nombre = nombre,
    creadorId = creadorId,
    miembros = miembros.map { it.aMiembro() },
    codigo = codigo,
    codigoVence = codigoVence,
    miembrosPuedenEditar = miembrosPuedenEditar,
    icono = icono,
    color = color,
    recordatorios = recordatorios,
)

fun HabitacionEntidad.aHabitacion() = Habitacion(nombre, predeterminadas, icono, color, id, hogarId)

fun PredeterminadaEntidad.aPredeterminada() = Predeterminada(nombre, icono, habitacion, id, hogarId)

fun TareaEntidad.aTarea(hogar: Hogar) = Tarea(
    id = id,
    nombre = nombre,
    hogar = hogar.nombre,
    habitacion = habitacion,
    asignados = asignados.mapNotNull { hogar.miembro(it)?.persona },
    descripcion = descripcion,
    recurrencia = recurrencia,
    reparto = reparto,
    predeterminada = predeterminada,
    dias = dias,
    fecha = fecha,
    fechaInicio = fechaInicio,
    pausadaDesde = pausadaDesde,
    pausadaHasta = pausadaHasta,
    hogarId = hogarId,
    icono = icono,
)

fun CompletadaEntidad.aCompletada(hogar: Hogar) = Completada(
    tarea = tarea,
    detalle = detalle,
    quienes = quienes.mapNotNull { hogar.miembro(it)?.persona },
    puntos = puntos,
    fecha = fecha,
    hogarId = hogarId,
    tareaId = tareaId,
    ocurrencia = ocurrencia,
    icono = icono,
    completadaPor = completadaPor,
)

fun RecompensaEntidad.aRecompensa() = Recompensa(nombre, costo, id, hogarId)

fun CanjeEntidad.aCanje(hogar: Hogar): Canje? = hogar.miembro(usuarioId)?.let { Canje(it.persona, recompensa, costo, fecha, hogarId) }

fun AvisoEntidad.aAviso() = Aviso(
    id = id,
    tipo = TipoAviso.entries.firstOrNull { it.name == tipo } ?: TipoAviso.COMPLETADA,
    titulo = titulo,
    detalle = detalle,
    icono = icono,
    hogarId = hogarId,
    creadoEn = LocalDateTime.ofInstant(Instant.ofEpochMilli(creadoEn), ZONA_HOGAREA),
)
