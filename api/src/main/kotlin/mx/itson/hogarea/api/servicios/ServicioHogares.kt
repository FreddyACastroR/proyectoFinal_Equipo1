package mx.itson.hogarea.api.servicios

import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.Identidad
import mx.itson.hogarea.api.conflicto
import mx.itson.hogarea.api.dto.HogarNuevoPeticion
import mx.itson.hogarea.api.firestore.CodigoDoc
import mx.itson.hogarea.api.firestore.HabitacionDoc
import mx.itson.hogarea.api.firestore.HogarDoc
import mx.itson.hogarea.api.firestore.MiembroDoc
import mx.itson.hogarea.api.firestore.Operaciones
import mx.itson.hogarea.api.firestore.PERMISO_ADMIN
import mx.itson.hogarea.api.firestore.aDocumento
import mx.itson.hogarea.api.firestore.aMapa
import mx.itson.hogarea.api.invalido
import mx.itson.hogarea.api.transaccion
import mx.itson.hogarea.dominio.reglas.DIAS_DE_CODIGO
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.iconoSugerido
import mx.itson.hogarea.dominio.reglas.nuevoCodigo

class ServicioHogares(private val dependencias: Dependencias) {
    suspend fun crear(identidad: Identidad, peticion: HogarNuevoPeticion): String {
        val nombre = peticion.nombre.trim()
        if (nombre.isEmpty() || nombre.length > LARGO_NOMBRE) invalido("Escribe un nombre de hasta $LARGO_NOMBRE caracteres para el hogar.")
        if (peticion.icono < 0 || peticion.color < 0) invalido("El ícono o el color no son válidos.")
        val habitaciones = peticion.habitaciones.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (habitaciones.size > MAXIMO_HABITACIONES) invalido("Un hogar puede empezar con hasta $MAXIMO_HABITACIONES habitaciones.")
        val hoy = fechaDeHoy(dependencias.reloj)
        return dependencias.transaccion { ops ->
            val usuario = ops.usuario(identidad.uid, identidad.correo)
            val repetido = ops.listarDonde("hogares", "miembrosIds", identidad.uid)
                .any { (_, datos) -> datos.aDocumento<HogarDoc>().nombre.equals(nombre, ignoreCase = true) }
            if (repetido) conflicto("Ya tienes un hogar con ese nombre.", "HOGAR_REPETIDO")
            val codigo = ops.codigoLibre(nombre)
            val id = ops.nuevoId()
            val hogar = HogarDoc(
                nombre = nombre,
                icono = peticion.icono,
                color = peticion.color,
                codigo = codigo,
                codigoVence = hoy.plusDays(DIAS_DE_CODIGO).toString(),
                miembrosPuedenEditar = peticion.miembrosPuedenEditar,
                creadorId = identidad.uid,
                miembrosIds = listOf(identidad.uid),
                creadoEn = dependencias.reloj.millis(),
            )
            ops.guardar("hogares/$id", hogar.aMapa())
            ops.guardar(
                "hogares/$id/miembros/${identidad.uid}",
                MiembroDoc(usuario.nombre, usuario.correo, PERMISO_ADMIN, unidoEl = hoy.toString()).aMapa(),
            )
            habitaciones.forEach { habitacion ->
                ops.guardar("hogares/$id/habitaciones/${ops.nuevoId()}", HabitacionDoc(habitacion, iconoSugerido(habitacion)).aMapa())
            }
            ops.guardar("codigos/$codigo", CodigoDoc(id).aMapa())
            id
        }
    }

    companion object {
        const val LARGO_NOMBRE = 40
        const val MAXIMO_HABITACIONES = 20
    }
}

fun Operaciones.codigoLibre(nombreHogar: String): String {
    repeat(INTENTOS_DE_CODIGO) {
        val codigo = nuevoCodigo(nombreHogar)
        if (leer("codigos/$codigo") == null) return codigo
    }
    conflicto("No se pudo generar un código de invitación. Inténtalo de nuevo.", "SIN_CODIGO")
}

private const val INTENTOS_DE_CODIGO = 8
