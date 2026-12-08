package mx.itson.hogarea.ui.acceso

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme

@Composable
fun RecuperarRuta(
    onAtras: () -> Unit,
    viewModel: RecuperarViewModel = viewModel(factory = RecuperarViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    RecuperarScreen(estado = estado, onAtras = onAtras, onCorreo = viewModel::cambiarCorreo, onEnviar = viewModel::enviar)
}

@Composable
fun RecuperarScreen(estado: RecuperarUiState, onAtras: () -> Unit, onCorreo: (String) -> Unit, onEnviar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BarraSuperior("Recuperar contraseña", onAtras = onAtras) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                Modifier.size(56.dp).clip(CircleShape).background(cs.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Key, contentDescription = null, tint = cs.onPrimaryContainer)
            }
            Text("¿Olvidaste tu contraseña?", style = MaterialTheme.typography.headlineSmall)
            if (estado.enviado) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = cs.primaryContainer,
                        contentColor = cs.onPrimaryContainer,
                    ),
                ) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                        Text(
                            "Si hay una cuenta con ese correo, te llegará un enlace para crear tu contraseña. " +
                                "Revisa también tu carpeta de spam.",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
                Button(onClick = onAtras, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text("Volver a iniciar sesión")
                }
            } else {
                Text(
                    "Escribe el correo con el que te registraste y te enviaremos un enlace para crear una nueva.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = cs.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = estado.correo,
                    onValueChange = onCorreo,
                    isError = estado.errorCorreo || estado.error != null,
                    supportingText = when {
                        estado.errorCorreo -> {
                            { Text("Escribe un correo válido, como nombre@correo.com") }
                        }
                        estado.error != null -> {
                            { Text(estado.error) }
                        }
                        else -> null
                    },
                    label = { Text("Correo electrónico") },
                    leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = onEnviar,
                    enabled = !estado.enviando,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(if (estado.enviando) "Enviando…" else "Enviar enlace")
                }
                Card(colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = cs.onSurfaceVariant)
                        Text(
                            "El enlace llega a tu correo. Ábrelo desde ahí para crear tu nueva contraseña.",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun RecuperarPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            RecuperarScreen(estado = RecuperarUiState(correo = "angel@correo.com"), onAtras = {}, onCorreo = {}, onEnviar = {})
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun RecuperarEnviadoPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            RecuperarScreen(
                estado = RecuperarUiState(correo = "angel@correo.com", enviado = true),
                onAtras = {},
                onCorreo = {},
                onEnviar = {},
            )
        }
    }
}
