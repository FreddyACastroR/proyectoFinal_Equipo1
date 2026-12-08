package mx.itson.hogarea.ui.hogar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.SelectorIconoColor
import mx.itson.hogarea.ui.componentes.iconosHogar
import mx.itson.hogarea.ui.componentes.rememberMensajes
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme

@Composable
fun CrearHogarRuta(onAtras: () -> Unit, onCreado: () -> Unit, viewModel: CrearHogarViewModel) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    CrearHogarScreen(
        estado = estado,
        onAtras = onAtras,
        onNombre = viewModel::cambiarNombre,
        onIcono = viewModel::cambiarIcono,
        onColor = viewModel::cambiarColor,
        onAlternarHabitacion = viewModel::alternarHabitacion,
        onAgregarHabitacion = viewModel::agregarHabitacion,
        onCambiarEdicion = viewModel::cambiarEdicion,
        onCrear = { viewModel.crear(onCreado) },
        onMensajeVisto = viewModel::mensajeVisto,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrearHogarScreen(
    estado: CrearHogarUiState,
    onAtras: () -> Unit,
    onNombre: (String) -> Unit,
    onIcono: (Int) -> Unit,
    onColor: (Int) -> Unit,
    onAlternarHabitacion: (String) -> Unit,
    onAgregarHabitacion: (String) -> Unit,
    onCambiarEdicion: (Boolean) -> Unit,
    onCrear: () -> Unit,
    onMensajeVisto: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val mensajes = rememberMensajes(estado.mensaje, onMensajeVisto)
    var otra by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BarraSuperior("Crear hogar", onAtras = onAtras) },
        snackbarHost = { SnackbarHost(mensajes) },
        bottomBar = {
            Button(
                onClick = onCrear,
                enabled = estado.puedeCrear,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .height(48.dp),
            ) { Text(if (estado.creando) "Creando…" else "Crear hogar") }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = estado.nombre,
                onValueChange = onNombre,
                label = { Text("Nombre del hogar") },
                leadingIcon = { Icon(iconosHogar.getOrElse(estado.icono) { Icons.Filled.Home }, contentDescription = null) },
                isError = estado.nombreRepetido,
                supportingText = if (estado.nombreRepetido) {
                    { Text("Ya tienes un hogar con ese nombre.") }
                } else {
                    null
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "Serás su administrador. Tu parentesco lo eliges después, en la pestaña Hogar.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
            SelectorIconoColor(iconosHogar, estado.icono, onIcono, estado.color, onColor)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Habitaciones", style = MaterialTheme.typography.titleSmall, color = cs.primary)
                Text(
                    "Elige las que tiene tu casa. Podrás agregar más después.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                estado.habitaciones.forEach { habitacion ->
                    val marcada = habitacion in estado.elegidas
                    FilterChip(
                        selected = marcada,
                        onClick = { onAlternarHabitacion(habitacion) },
                        label = { Text(habitacion) },
                        leadingIcon = if (marcada) {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
                        } else {
                            null
                        },
                    )
                }
                TextButton(onClick = { otra = "" }) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Otra")
                }
            }
            Text("Permisos de los miembros", style = MaterialTheme.typography.titleSmall, color = cs.primary)
            OpcionPermiso(
                "Solo pueden ver las tareas",
                "Solo los administradores crean, editan, pausan y eliminan tareas.",
                !estado.puedenEditar,
            ) { onCambiarEdicion(false) }
            OpcionPermiso(
                "Pueden ver y editar",
                "Los miembros también pueden crear y editar tareas. Pausar y eliminar es solo de administradores.",
                estado.puedenEditar,
            ) {
                onCambiarEdicion(true)
            }
            Text(
                "Puedes cambiar esto cuando quieras en Configuración del hogar.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
        }
    }

    otra?.let { texto ->
        val nueva = texto.trim()
        AlertDialog(
            onDismissRequest = { otra = null },
            title = { Text("Otra habitación") },
            text = {
                OutlinedTextField(
                    value = texto,
                    onValueChange = { otra = it },
                    label = { Text("Nombre de la habitación") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAgregarHabitacion(nueva)
                        otra = null
                    },
                    enabled = nueva.isNotEmpty() && nueva !in estado.habitaciones,
                ) { Text("Agregar") }
            },
            dismissButton = { TextButton(onClick = { otra = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun OpcionPermiso(titulo: String, texto: String, seleccionada: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (seleccionada) cs.secondaryContainer else cs.surfaceContainerLowest,
        ),
        border = BorderStroke(1.dp, if (seleccionada) cs.primary else cs.outlineVariant),
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = seleccionada, onClick = onClick)
            Column {
                Text(titulo, style = MaterialTheme.typography.bodyLarge)
                Text(texto, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun CrearHogarPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            CrearHogarScreen(
                estado = CrearHogarUiState(nombre = "Casa Nainari"),
                onAtras = {},
                onNombre = {},
                onIcono = {},
                onColor = {},
                onAlternarHabitacion = {},
                onAgregarHabitacion = {},
                onCambiarEdicion = {},
                onCrear = {},
                onMensajeVisto = {},
            )
        }
    }
}
