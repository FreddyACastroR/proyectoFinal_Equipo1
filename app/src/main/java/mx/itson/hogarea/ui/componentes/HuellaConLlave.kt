package mx.itson.hogarea.ui.componentes

import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import javax.crypto.Cipher

private val cancelaciones = setOf(
    BiometricPrompt.ERROR_USER_CANCELED,
    BiometricPrompt.ERROR_NEGATIVE_BUTTON,
    BiometricPrompt.ERROR_CANCELED,
)

@Composable
fun HuellaConLlave(
    cifrador: Cipher,
    titulo: String,
    texto: String,
    onListo: (Cipher) -> Unit,
    onCancelar: (String?) -> Unit,
) {
    val actividad = LocalContext.current as? FragmentActivity
    val alListo by rememberUpdatedState(onListo)
    val alCancelar by rememberUpdatedState(onCancelar)

    LaunchedEffect(cifrador) {
        if (actividad == null) {
            alCancelar(null)
            return@LaunchedEffect
        }
        val respuesta = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                val listo = result.cryptoObject?.cipher
                if (listo == null) alCancelar(null) else alListo(listo)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) =
                alCancelar(if (errorCode in cancelaciones) null else errString.toString())
        }
        val datos = BiometricPrompt.PromptInfo.Builder()
            .setTitle(titulo)
            .setSubtitle(texto)
            .setNegativeButtonText("Cancelar")
            .setAllowedAuthenticators(BIOMETRIC_STRONG)
            .build()
        BiometricPrompt(actividad, ContextCompat.getMainExecutor(actividad), respuesta)
            .authenticate(datos, BiometricPrompt.CryptoObject(cifrador))
    }
}
