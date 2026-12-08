package mx.itson.hogarea.ui.componentes

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember

@Composable
fun rememberMensajes(mensaje: String?, onVisto: () -> Unit): SnackbarHostState {
    val anfitrion = remember { SnackbarHostState() }
    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            anfitrion.showSnackbar(mensaje)
            onVisto()
        }
    }
    return anfitrion
}
