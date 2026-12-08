package mx.itson.hogarea.ui.detalle

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.ui.componentes.ConfirmacionConHuella

private enum class Hoja { PAUSAR, ELIMINAR }

@Composable
fun DetalleTareaRuta(
    onAtras: () -> Unit,
    onEditar: () -> Unit,
    viewModel: DetalleTareaViewModel = viewModel(factory = DetalleTareaViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    var hoja by remember { mutableStateOf<Hoja?>(null) }

    DetalleTareaScreen(
        estado = estado,
        onAtras = onAtras,
        onEditar = onEditar,
        onPausar = { hoja = Hoja.PAUSAR },
        onReanudar = viewModel::reanudar,
        onEliminar = { hoja = Hoja.ELIMINAR },
        onCompletar = { viewModel.completar(onAtras) },
        onDesmarcar = viewModel::desmarcar,
        onMensajeVisto = viewModel::mensajeVisto,
    )

    val tarea = estado.turno?.tarea ?: return
    when (hoja) {
        Hoja.PAUSAR -> HojaPausar(
            tarea = tarea,
            onCancelar = { hoja = null },
            onPausar = { desde, hasta ->
                hoja = null
                viewModel.pausar(desde, hasta)
            },
            hoy = estado.hoy,
        )
        Hoja.ELIMINAR -> ConfirmacionConHuella(
            titulo = "Eliminar “${tarea.nombre}”",
            texto = "Se eliminará para todos los miembros del hogar.",
            onCancelar = { hoja = null },
            onConfirmar = {
                hoja = null
                viewModel.eliminar(onAtras)
            },
        )
        null -> Unit
    }
}
