package mx.itson.hogarea.ui.navegacion

// Todas las rutas de la app.
object Rutas {
    // Acceso
    const val LOGIN = "login"
    const val RECUPERAR = "recuperar"
    const val REGISTRO = "registro"

    // Crear o unirse a un hogar
    const val BIENVENIDA = "hogar/bienvenida"
    const val CREAR_HOGAR = "hogar/crear"
    const val HOGAR_CREADO = "hogar/creado"
    const val UNIRSE = "hogar/unirse"

    // Mis tareas
    const val MIS_TAREAS = "tareas"
    const val TAREAS_HOGAR = "tareas/hogar"

    // Crear y editar tareas
    const val NUEVA_TAREA = "tarea/nueva"
    const val ASIGNAR_TAREA = "tarea/asignar"
    const val EDITAR_TAREA = "tarea/editar/{id}"
    const val EDITAR_ASIGNACION = "tarea/editar/{id}/asignar"
    fun editarTarea(id: Int) = "tarea/editar/$id"
    fun editarAsignacion(id: Int) = "tarea/editar/$id/asignar"

    // Detalle de tarea
    const val DETALLE = "tarea/detalle/{id}"
    const val DETALLE_LECTURA = "tarea/lectura/{id}"
    fun detalle(id: Int) = "tarea/detalle/$id"
    fun detalleLectura(id: Int) = "tarea/lectura/$id"

    // Configurar el hogar
    const val CONFIG_HOGAR = "config"
    const val HABITACIONES = "config/habitaciones"
    const val MIEMBROS = "config/miembros"
    const val MIEMBRO = "config/miembro/{id}"
    const val EDITAR_HABITACION = "config/habitacion/editar/{id}"
    fun miembro(id: Int) = "config/miembro/$id"
    fun editarHabitacion(id: Int) = "config/habitacion/editar/$id"
    const val AGREGAR_HABITACION = "config/habitacion/agregar"
    const val HOGAR_MIEMBRO = "config/vista-miembro"

    // Estadísticas
    const val ESTADISTICAS = "estadisticas"

    // Perfil y modo oscuro
    const val PERFIL = "perfil"
    const val EDITAR_PERFIL = "perfil/editar"

    // Extras
    const val HISTORIAL = "historial"
    const val PUNTOS = "puntos"
    const val NOTIFICACIONES = "notificaciones"
}