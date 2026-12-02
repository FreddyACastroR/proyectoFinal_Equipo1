package mx.itson.hogarea.ui.detalle

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import mx.itson.hogarea.datos.Estado
import mx.itson.hogarea.datos.Repositorio
import mx.itson.hogarea.datos.Sesion
import mx.itson.hogarea.datos.completarTarea
import mx.itson.hogarea.datos.esAdmin
import mx.itson.hogarea.datos.puedeEditarTareas
import mx.itson.hogarea.ui.componentes.HojaHuella
import java.time.format.DateTimeFormatter
import java.util.Locale

private val formatoPausa = DateTimeFormatter.ofPattern("EEE d MMM", Locale("es", "MX"))

// 07c · Junta el detalle con sus dos hojas (pausar y eliminar con huella)
// y guarda el cambio en Room. La lista de 05 se actualiza sola.
@Composable
fun DetalleTarea(id: Int, puedeEditar: Boolean, onAtras: () -> Unit, onEditar: () -> Unit) {
    var hoja by remember { mutableStateOf<String?>(null) } // "pausar", "eliminar" o null
    val tarea = Repositorio.tarea(id) ?: return
    val hogar = Repositorio.hogar(tarea.hogarId)
    val editable = puedeEditar && puedeEditarTareas(hogar)
    val puedeCompletar = esAdmin(hogar) || Sesion.usuario in tarea.asignados

    DetalleTareaScreen(
        id = id,
        puedeEditar = editable,
        puedeCompletar = puedeCompletar,
        onAtras = onAtras,
        onEditar = onEditar,
        onPausar = { hoja = "pausar" },
        onEliminar = { hoja = "eliminar" },
        onCompletar = {
            completarTarea(tarea) // estado, puntos e historial en una sola transacción
            onAtras()
        },
    )

    when (hoja) {
        "pausar" -> HojaPausar(
            tarea = tarea,
            onCancelar = { hoja = null },
            onPausar = { hasta ->
                Repositorio.guardarTarea(
                    tarea.copy(
                        estado = Estado.PAUSADA,
                        pausadaHasta = hasta,
                        subtitulo = "Pausada hasta el ${hasta.format(formatoPausa)}",
                    ),
                )
                hoja = null
                onAtras()
            },
        )
        "eliminar" -> HojaHuella(
            titulo = "Confirma para eliminar",
            texto = "“${tarea.nombre}” se eliminará para todos los miembros del hogar. Usa tu huella para confirmar.",
            onCancelar = { hoja = null },
            onSensor = {
                hoja = null
                onAtras()
                Repositorio.eliminarTarea(id)
            },
        )
    }
}