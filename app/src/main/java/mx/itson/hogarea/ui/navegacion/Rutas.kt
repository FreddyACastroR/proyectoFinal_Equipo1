package mx.itson.hogarea.ui.navegacion

import java.time.LocalDate

object Rutas {
    const val LOGIN = "login"
    const val RECUPERAR = "recuperar"
    const val REGISTRO = "registro"

    const val BIENVENIDA = "hogar/bienvenida"
    const val CREAR_HOGAR = "hogar/crear"
    const val HOGAR_CREADO = "hogar/creado"
    const val UNIRSE = "hogar/unirse"

    const val MIS_TAREAS = "tareas"

    const val NUEVA_TAREA = "tarea/nueva"
    const val ASIGNAR_TAREA = "tarea/asignar"
    const val EDITAR_TAREA = "tarea/editar/{id}"
    const val EDITAR_ASIGNACION = "tarea/editar/{id}/asignar"
    fun editarTarea(id: Int) = "tarea/editar/$id"
    fun editarAsignacion(id: Int) = "tarea/editar/$id/asignar"

    const val DETALLE = "tarea/detalle/{id}?fecha={fecha}"
    fun detalle(id: Int, fecha: LocalDate) = "tarea/detalle/$id?fecha=${fecha.toEpochDay()}"

    const val CONFIG_HOGAR = "config"
    const val HABITACIONES = "config/habitaciones"
    const val MIEMBROS = "config/miembros"
    const val MIEMBRO = "config/miembro/{id}"
    const val EDITAR_HABITACION = "config/habitacion/editar/{id}"
    fun miembro(id: Int) = "config/miembro/$id"
    fun editarHabitacion(id: Int) = "config/habitacion/editar/$id"
    const val AGREGAR_HABITACION = "config/habitacion/agregar"

    const val ESTADISTICAS = "estadisticas"

    const val PERFIL = "perfil"
    const val EDITAR_PERFIL = "perfil/editar"

    const val HISTORIAL = "historial"
    const val PUNTOS = "puntos"
    const val NOTIFICACIONES = "notificaciones"
}
