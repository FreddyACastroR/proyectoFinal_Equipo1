package mx.itson.hogarea.datos.remoto.api.mapeo

import mx.itson.hogarea.datos.remoto.api.dto.HabitacionPeticion
import mx.itson.hogarea.datos.remoto.api.dto.InvitacionDto
import mx.itson.hogarea.datos.remoto.api.dto.TareaPeticion
import mx.itson.hogarea.dominio.modelo.Habitacion
import mx.itson.hogarea.dominio.modelo.Invitacion
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Tarea

fun Tarea.aPeticion() = TareaPeticion(
    nombre = nombre,
    icono = icono,
    habitacion = habitacion,
    descripcion = descripcion,
    predeterminada = predeterminada,
    recurrencia = recurrencia,
    reparto = reparto,
    dias = dias.sorted(),
    fecha = fecha?.toString(),
    asignados = asignados.map { it.id },
)

fun Habitacion.aPeticion() = HabitacionPeticion(nombre, icono, color, predeterminadas)

fun InvitacionDto.aInvitacion(codigo: String) = Invitacion(
    codigo = codigo,
    hogarId = hogarId,
    nombre = nombre,
    creador = creador,
    miembros = miembros.map { Persona(it.id, it.nombre, "") },
    miembrosPuedenEditar = miembrosPuedenEditar,
    icono = icono,
    color = color,
)
