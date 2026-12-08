package mx.itson.hogarea.datos.remoto.firestore.mapeo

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
import mx.itson.hogarea.datos.remoto.firestore.dto.AvisoDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.CanjeDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.CompletadaDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.Documento
import mx.itson.hogarea.datos.remoto.firestore.dto.HabitacionDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.HogarDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.MiembroDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.PerfilDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.PredeterminadaDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.RecompensaDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.TareaDoc
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import java.time.LocalDate
import java.time.format.DateTimeParseException

const val ORIGEN_PREDETERMINADA = "PREDETERMINADA"

internal fun fechaDe(texto: String?): LocalDate? = try {
    texto?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) }
} catch (e: DateTimeParseException) {
    null
}

fun PerfilDoc.aEntidad(id: String) =
    PerfilEntidad(id, nombre, correo, genero, fechaDe(nacimiento), recordatorios, temaOscuro, hogarActivoId)

fun Documento<HogarDoc>.aEntidad() = HogarEntidad(
    id = id,
    nombre = datos.nombre,
    creadorId = datos.creadorId,
    codigo = datos.codigo,
    codigoVence = fechaDe(datos.codigoVence),
    miembrosPuedenEditar = datos.miembrosPuedenEditar,
    icono = datos.icono,
    color = datos.color,
    recordatorios = datos.recordatorios,
)

fun Documento<MiembroDoc>.aEntidad(hogarId: String) = MiembroEntidad(
    hogarId = hogarId,
    usuarioId = id,
    nombre = datos.nombre,
    correo = datos.correo,
    permiso = datos.permiso,
    parentesco = datos.parentesco,
    unidoEl = fechaDe(datos.unidoEl),
    puntos = datos.puntos,
)

fun Documento<HabitacionDoc>.aEntidad(hogarId: String) =
    HabitacionEntidad(id, hogarId, datos.nombre, datos.icono, datos.color, datos.predeterminadas)

fun Documento<PredeterminadaDoc>.aEntidad(hogarId: String) =
    PredeterminadaEntidad(id, hogarId, datos.nombre, datos.icono, datos.habitacion)

fun Documento<TareaDoc>.aEntidad(hogarId: String) = TareaEntidad(
    id = id,
    hogarId = hogarId,
    nombre = datos.nombre,
    icono = datos.icono,
    habitacion = datos.habitacion,
    descripcion = datos.descripcion,
    recurrencia = datos.recurrencia,
    reparto = datos.reparto,
    predeterminada = datos.origen == ORIGEN_PREDETERMINADA,
    dias = datos.dias.toSet(),
    fecha = fechaDe(datos.fecha),
    fechaInicio = fechaDe(datos.fechaInicio),
    pausadaDesde = fechaDe(datos.pausadaDesde),
    pausadaHasta = fechaDe(datos.pausadaHasta),
    asignados = datos.asignados,
)

fun Documento<CompletadaDoc>.aEntidad(hogarId: String) = CompletadaEntidad(
    id = id,
    hogarId = hogarId,
    tareaId = datos.tareaId,
    tarea = datos.tarea,
    icono = datos.icono,
    detalle = datos.detalle,
    ocurrencia = fechaDe(datos.ocurrencia),
    fecha = fechaDe(datos.fecha) ?: fechaDe(datos.ocurrencia) ?: fechaDeHoy(),
    quienes = datos.quienes,
    puntos = datos.puntos,
    completadaPor = datos.completadaPor,
)

fun Documento<RecompensaDoc>.aEntidad(hogarId: String) = RecompensaEntidad(id, hogarId, datos.nombre, datos.costo)

fun Documento<CanjeDoc>.aEntidad(hogarId: String) =
    CanjeEntidad(id, hogarId, datos.usuarioId, datos.recompensa, datos.costo, fechaDe(datos.fecha))

fun Documento<AvisoDoc>.aEntidad() = AvisoEntidad(
    id = id,
    tipo = datos.tipo,
    titulo = datos.titulo,
    detalle = datos.detalle,
    icono = datos.icono,
    hogarId = datos.hogarId,
    creadoEn = datos.creadoEn,
)
