package mx.itson.hogarea.ui.configuracion

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.dominio.modelo.Habitacion
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.ConfirmacionConHuella
import mx.itson.hogarea.ui.componentes.iconosHabitacion
import mx.itson.hogarea.ui.componentes.rememberMensajes
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import mx.itson.hogarea.ui.theme.LocalTema
import mx.itson.hogarea.ui.theme.coloresEtiqueta

@Composable
fun HabitacionesRuta(
    onAtras: () -> Unit,
    onEditar: (id: String, agregarTarea: Boolean) -> Unit,
    onAgregar: () -> Unit,
    viewModel: HabitacionesViewModel = viewModel(factory = HabitacionesViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    HabitacionesScreen(
        estado = estado,
        onAtras = onAtras,
        onEditar = onEditar,
        onAgregar = onAgregar,
        onEliminar = viewModel::eliminar,
        onMensajeVisto = viewModel::mensajeVisto,
    )
}

@Composable
fun HabitacionesScreen(
    estado: HabitacionesUiState,
    onAtras: () -> Unit,
    onEditar: (id: String, agregarTarea: Boolean) -> Unit,
    onAgregar: () -> Unit,
    onEliminar: (id: String) -> Unit,
    onMensajeVisto: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val mensajes = rememberMensajes(estado.mensaje, onMensajeVisto)
    var aEliminar by remember { mutableStateOf<Habitacion?>(null) }
    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BarraSuperior("Habitaciones", onAtras = onAtras) },
        snackbarHost = { SnackbarHost(mensajes) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAgregar,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Habitación") },
                containerColor = cs.primary,
                contentColor = cs.onPrimary,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    "Define las habitaciones y sus tareas predeterminadas. Al crear una tarea podrás elegirlas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }
            items(estado.habitaciones, key = { it.id }) { habitacion ->
                TarjetaHabitacion(
                    habitacion,
                    eliminable = !estado.guardando,
                    onEditar = { onEditar(habitacion.id, false) },
                    onAgregarTarea = { onEditar(habitacion.id, true) },
                    onEliminar = { aEliminar = habitacion },
                )
            }
        }
    }

    aEliminar?.let { h ->
        ConfirmacionConHuella(
            titulo = "Eliminar “${h.nombre}”",
            texto = when (h.predeterminadas.size) {
                0 -> "No tiene tareas predeterminadas."
                1 -> "También se eliminará su tarea predeterminada."
                else -> "También se eliminarán sus ${h.predeterminadas.size} tareas predeterminadas."
            },
            onCancelar = { aEliminar = null },
            onConfirmar = {
                aEliminar = null
                onEliminar(h.id)
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaHabitacion(
    habitacion: Habitacion,
    eliminable: Boolean,
    onEditar: () -> Unit,
    onAgregarTarea: () -> Unit,
    onEliminar: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val etiqueta = coloresEtiqueta.getOrElse(habitacion.color) { coloresEtiqueta.first() }
    val oscuro = LocalTema.current.oscuro
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(CircleShape).background(if (oscuro) etiqueta.oscuro else etiqueta.claro),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        iconosHabitacion.getOrElse(habitacion.icono) { Icons.Filled.MeetingRoom },
                        contentDescription = null,
                        tint = if (oscuro) etiqueta.enOscuro else etiqueta.enClaro,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(habitacion.nombre, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (habitacion.predeterminadas.size == 1) "1 tarea" else "${habitacion.predeterminadas.size} tareas",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onEditar) {
                    Icon(Icons.Filled.Edit, contentDescription = "Editar ${habitacion.nombre}")
                }
                IconButton(onClick = onEliminar, enabled = eliminable) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Eliminar ${habitacion.nombre}",
                        tint = if (eliminable) cs.error else cs.onSurfaceVariant,
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                habitacion.predeterminadas.forEach { tarea ->
                    SuggestionChip(onClick = onEditar, label = { Text(tarea) })
                }
                TextButton(onClick = onAgregarTarea) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Tarea")
                }
            }
        }
    }
}
@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun HabitacionesPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            HabitacionesScreen(
                estado = HabitacionesUiState(
                    habitaciones = listOf(
                        Habitacion("Cocina", listOf("Lavar los trastes", "Limpiar la estufa"), icono = 0, color = 0, id = "cocina"),
                        Habitacion("Sala", listOf("Barrer la sala"), icono = 1, color = 1, id = "sala"),
                        Habitacion("Patio", icono = 4, color = 2, id = "patio"),
                    ),
                ),
                onAtras = {},
                onEditar = { _, _ -> },
                onAgregar = {},
                onEliminar = {},
                onMensajeVisto = {},
            )
        }
    }
}
