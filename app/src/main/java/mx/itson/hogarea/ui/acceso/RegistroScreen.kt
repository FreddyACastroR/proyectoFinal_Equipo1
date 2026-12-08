package mx.itson.hogarea.ui.acceso

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.CampoFecha
import mx.itson.hogarea.ui.componentes.CampoSelector
import mx.itson.hogarea.ui.componentes.rememberMensajes
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import java.time.LocalDate

@Composable
fun RegistroRuta(
    onAtras: () -> Unit,
    onCuentaCreada: () -> Unit,
    viewModel: RegistroViewModel = viewModel(factory = RegistroViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    RegistroScreen(
        estado = estado,
        onAtras = onAtras,
        onNombre = viewModel::cambiarNombre,
        onGenero = viewModel::cambiarGenero,
        onNacimiento = viewModel::cambiarNacimiento,
        onCorreo = viewModel::cambiarCorreo,
        onContrasena = viewModel::cambiarContrasena,
        onConfirmar = viewModel::cambiarConfirmar,
        onTerminos = viewModel::cambiarTerminos,
        onCrearCuenta = { viewModel.crearCuenta(onCuentaCreada) },
        onMensajeVisto = viewModel::mensajeVisto,
    )
}

@Composable
fun RegistroScreen(
    estado: RegistroUiState,
    onAtras: () -> Unit,
    onNombre: (String) -> Unit,
    onGenero: (String) -> Unit,
    onNacimiento: (LocalDate?) -> Unit,
    onCorreo: (String) -> Unit,
    onContrasena: (String) -> Unit,
    onConfirmar: (String) -> Unit,
    onTerminos: (Boolean) -> Unit,
    onCrearCuenta: () -> Unit,
    onMensajeVisto: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val mensajes = rememberMensajes(estado.mensaje, onMensajeVisto)
    val correoMal = estado.correo.isNotEmpty() && !estado.correoBien

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BarraSuperior("Crear cuenta", onAtras = onAtras) },
        snackbarHost = { SnackbarHost(mensajes) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Crea tu cuenta para organizar las tareas de tu hogar.",
                style = MaterialTheme.typography.bodyLarge,
                color = cs.onSurfaceVariant,
            )
            OutlinedTextField(
                value = estado.nombre,
                onValueChange = onNombre,
                label = { Text("Nombre completo") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            CampoSelector(
                etiqueta = "Género",
                valor = estado.genero,
                opciones = listOf("Femenino", "Masculino", "Otro", "Prefiero no decir"),
                onElegir = onGenero,
                modifier = Modifier.fillMaxWidth(),
            )
            CampoFecha(
                etiqueta = "Nacimiento",
                fecha = estado.nacimiento,
                onElegir = onNacimiento,
                modifier = Modifier.fillMaxWidth(),
                minimo = estado.nacimientoMasAntiguo,
                maximo = estado.hoy,
                error = estado.errorNacimiento,
            )
            OutlinedTextField(
                value = estado.correo,
                onValueChange = onCorreo,
                isError = correoMal || estado.errorCorreo != null,
                supportingText = when {
                    estado.errorCorreo != null -> {
                        { Text(estado.errorCorreo) }
                    }
                    correoMal -> {
                        { Text("Escribe un correo válido, como nombre@correo.com") }
                    }
                    else -> null
                },
                label = { Text("Correo electrónico") },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.contrasena,
                onValueChange = onContrasena,
                label = { Text("Contraseña") },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                isError = estado.contrasena.isNotEmpty() && !estado.contrasenaBien,
                supportingText = { Text("Mínimo 8 caracteres e incluye un número") },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.confirmar,
                onValueChange = onConfirmar,
                label = { Text("Confirmar contraseña") },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                isError = !estado.coinciden,
                supportingText = if (!estado.coinciden) {
                    { Text("Las contraseñas no coinciden") }
                } else {
                    null
                },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                Modifier.fillMaxWidth().clickable { onTerminos(!estado.terminos) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(checked = estado.terminos, onCheckedChange = onTerminos)
                Text("Acepto los términos y el aviso de privacidad", style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = onCrearCuenta,
                enabled = estado.puedeCrear,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) { Text(if (estado.guardando) "Creando cuenta…" else "Crear cuenta") }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("¿Ya tienes cuenta?", color = cs.onSurfaceVariant)
                TextButton(onClick = onAtras) { Text("Inicia sesión") }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun RegistroPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            RegistroScreen(
                estado = RegistroUiState(
                    nombre = "Ángel Ruiz",
                    nacimiento = LocalDate.of(2004, 5, 12),
                    correo = "angel@correo.com",
                    errorCorreo = "Ya hay una cuenta con ese correo. Inicia sesión o usa otro.",
                ),
                onAtras = {},
                onNombre = {},
                onGenero = {},
                onNacimiento = {},
                onCorreo = {},
                onContrasena = {},
                onConfirmar = {},
                onTerminos = {},
                onCrearCuenta = {},
                onMensajeVisto = {},
            )
        }
    }
}
