package mx.itson.hogarea.ui.perfil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.ui.componentes.Avatar
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.CampoFecha
import mx.itson.hogarea.ui.componentes.CampoSelector
import mx.itson.hogarea.ui.componentes.iconosHogar
import mx.itson.hogarea.ui.componentes.rememberMensajes
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import java.time.LocalDate

@Composable
fun EditarPerfilRuta(
    onAtras: () -> Unit,
    viewModel: EditarPerfilViewModel = viewModel(factory = EditarPerfilViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    EditarPerfilScreen(
        estado = estado,
        onAtras = onAtras,
        onNombre = viewModel::cambiarNombre,
        onGenero = viewModel::cambiarGenero,
        onNacimiento = viewModel::cambiarNacimiento,
        onGuardar = { viewModel.guardar(onAtras) },
        onMensajeVisto = viewModel::mensajeVisto,
    )
}

@Composable
fun EditarPerfilScreen(
    estado: EditarPerfilUiState,
    onAtras: () -> Unit,
    onNombre: (String) -> Unit,
    onGenero: (String) -> Unit,
    onNacimiento: (LocalDate?) -> Unit,
    onGuardar: () -> Unit,
    onMensajeVisto: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val mensajes = rememberMensajes(estado.mensaje, onMensajeVisto)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BarraSuperior("Editar perfil", onAtras = onAtras) },
        snackbarHost = { SnackbarHost(mensajes) },
        bottomBar = {
            Row(
                Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(onClick = onAtras, modifier = Modifier.weight(1f).height(48.dp)) { Text("Cancelar") }
                Button(
                    onClick = onGuardar,
                    enabled = estado.puedeGuardar,
                    modifier = Modifier.weight(1f).height(48.dp),
                ) { Text(if (estado.guardando) "Guardando…" else "Guardar cambios") }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Avatar(estado.yo, tamano = 96.dp)
            }
            OutlinedTextField(
                value = estado.nombre,
                onValueChange = onNombre,
                label = { Text("Nombre completo") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = estado.yo.correo,
                onValueChange = {},
                enabled = false,
                label = { Text("Correo electrónico") },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                supportingText = { Text("El correo no se puede cambiar.") },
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
            Text(
                "Mi parentesco en cada hogar",
                style = MaterialTheme.typography.titleSmall,
                color = cs.primary,
                modifier = Modifier.padding(top = 8.dp),
            )
            estado.hogares.forEach { hogar ->
                OutlinedTextField(
                    value = hogar.parentesco,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(hogar.nombre) },
                    leadingIcon = { Icon(iconosHogar[hogar.icono], contentDescription = null) },
                    trailingIcon = { Icon(Icons.Filled.Lock, contentDescription = "No se puede editar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                "Tu parentesco se cambia en cada hogar, desde el detalle de miembro.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun EditarPerfilPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            EditarPerfilScreen(
                estado = EditarPerfilUiState(
                    yo = Persona("1", "Ángel Ruiz", "angel@correo.com"),
                    nombre = "Ángel Ruiz",
                    genero = "Masculino",
                    nacimiento = LocalDate.of(2004, 5, 12),
                    hogares = listOf(
                        HogarDePerfil("a", "Casa Nainari", icono = 0, color = 0, parentesco = "Hijo", soyAdmin = true),
                        HogarDePerfil("b", "Depa Obregón", icono = 1, color = 2, parentesco = "Sin parentesco", soyAdmin = false),
                    ),
                ),
                onAtras = {},
                onNombre = {},
                onGenero = {},
                onNacimiento = {},
                onGuardar = {},
                onMensajeVisto = {},
            )
        }
    }
}
