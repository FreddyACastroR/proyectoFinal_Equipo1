package mx.itson.hogarea.ui.acceso

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme

@Composable
fun CargandoRuta(
    onListo: (DestinoAcceso) -> Unit,
    onSesionCerrada: () -> Unit,
    viewModel: CargandoViewModel = viewModel(factory = CargandoViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.destino) {
        estado.destino?.let(onListo)
    }
    CargandoScreen(estado = estado, onCerrarSesion = { viewModel.cerrarSesion(onSesionCerrada) })
}

@Composable
fun CargandoScreen(estado: CargandoUiState, onCerrarSesion: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Text("Cargando tus hogares…", style = MaterialTheme.typography.titleMedium)
        if (estado.tardando) {
            Text(
                "Está tardando más de lo normal. Revisa tu conexión a internet: en cuanto vuelva, la app continúa sola.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            TextButton(onClick = onCerrarSesion, enabled = !estado.saliendo) { Text("Cerrar sesión") }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun CargandoScreenPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea { CargandoScreen(estado = CargandoUiState(tardando = true), onCerrarSesion = {}) }
    }
}
