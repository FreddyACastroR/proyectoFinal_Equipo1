package mx.itson.hogarea.ui.componentes

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

private const val HUELLA = BIOMETRIC_STRONG or BIOMETRIC_WEAK

fun hayHuella(actividad: FragmentActivity?): Boolean =
    actividad != null && BiometricManager.from(actividad).canAuthenticate(HUELLA) == BiometricManager.BIOMETRIC_SUCCESS

@Composable
fun ConfirmacionConHuella(
    titulo: String,
    texto: String,
    onCancelar: () -> Unit,
    onConfirmar: () -> Unit,
    textoConfirmar: String = "Eliminar",
) {
    val actividad = LocalContext.current as? FragmentActivity
    val conHuella = remember(actividad) { hayHuella(actividad) }
    val alConfirmar by rememberUpdatedState(onConfirmar)
    val alCancelar by rememberUpdatedState(onCancelar)

    if (conHuella && actividad != null) {
        LaunchedEffect(Unit) {
            val respuesta = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = alConfirmar()

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) = alCancelar()
            }
            val datos = BiometricPrompt.PromptInfo.Builder()
                .setTitle(titulo)
                .setSubtitle(texto)
                .setNegativeButtonText("Cancelar")
                .setAllowedAuthenticators(HUELLA)
                .build()
            BiometricPrompt(actividad, ContextCompat.getMainExecutor(actividad), respuesta).authenticate(datos)
        }
    } else {
        AlertDialog(
            onDismissRequest = onCancelar,
            title = { Text(titulo) },
            text = { Text(texto) },
            confirmButton = { TextButton(onClick = onConfirmar) { Text(textoConfirmar, color = MaterialTheme.colorScheme.error) } },
            dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
        )
    }
}
