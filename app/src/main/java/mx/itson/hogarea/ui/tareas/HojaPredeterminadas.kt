package mx.itson.hogarea.ui.tareas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.dominio.modelo.Predeterminada
import mx.itson.hogarea.dominio.reglas.ICONO_TAREA
import mx.itson.hogarea.dominio.reglas.NO_APLICA
import mx.itson.hogarea.dominio.reglas.TODA_LA_CASA
import mx.itson.hogarea.dominio.reglas.iconosTarea
import mx.itson.hogarea.ui.componentes.CampoSelector
import mx.itson.hogarea.ui.componentes.IconoTarea
import mx.itson.hogarea.ui.theme.HogareaTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HojaPredeterminadas(
    catalogo: List<GrupoPredeterminadas>,
    delHogar: List<Predeterminada>,
    elegida: String,
    onElegir: (Predeterminada) -> Unit,
    onAgregar: () -> Unit,
    onCerrar: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onCerrar) {
        ContenidoPredeterminadas(catalogo, delHogar, elegida, onElegir, onAgregar)
    }
}

@Composable
private fun ContenidoPredeterminadas(
    catalogo: List<GrupoPredeterminadas>,
    delHogar: List<Predeterminada>,
    elegida: String,
    onElegir: (Predeterminada) -> Unit,
    onAgregar: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Text(
            "Elige una tarea predeterminada",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        LazyColumn(Modifier.weight(1f, fill = false)) {
            catalogo.forEach { grupo ->
                item { TituloSeccion(grupo.habitacion) }
                items(grupo.tareas) { tarea -> FilaPredeterminada(tarea, elegida, onElegir) }
            }
            item { TituloSeccion("Las de este hogar") }
            if (delHogar.isEmpty()) {
                item {
                    Text(
                        "Este hogar todavía no tiene las suyas. Agrega una con el botón de abajo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            }
            items(delHogar) { tarea -> FilaPredeterminada(tarea, elegida, onElegir, detalle = tarea.habitacion) }
        }
        OutlinedButton(onClick = onAgregar, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Agregar otra")
        }
    }
}

@Composable
private fun TituloSeccion(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun FilaPredeterminada(
    tarea: Predeterminada,
    elegida: String,
    onElegir: (Predeterminada) -> Unit,
    detalle: String? = null,
) {
    val cs = MaterialTheme.colorScheme
    val marcada = elegida.isNotEmpty() && tarea.nombre.equals(elegida, ignoreCase = true)
    ListItem(
        headlineContent = { Text(tarea.nombre) },
        supportingContent = detalle?.let { { Text(it) } },
        leadingContent = { IconoTarea(tarea.icono, tint = cs.primary) },
        trailingContent = if (marcada) {
            { Icon(Icons.Filled.Check, contentDescription = "Elegida", tint = cs.primary) }
        } else {
            null
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClickLabel = "Elegir ${tarea.nombre}") { onElegir(tarea) },
    )
}

@Composable
internal fun DialogoPredeterminada(
    habitaciones: List<String>,
    habitacionInicial: String,
    agregando: Boolean,
    error: String?,
    onAgregar: (nombre: String, icono: String, habitacion: String) -> Unit,
    onCancelar: () -> Unit,
) {
    val opciones = habitaciones.filter { it != NO_APLICA }
    var nombre by rememberSaveable { mutableStateOf("") }
    var icono by rememberSaveable { mutableStateOf(ICONO_TAREA) }
    var habitacion by rememberSaveable { mutableStateOf(habitacionInicial.takeIf { it in opciones } ?: TODA_LA_CASA) }
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Agregar otra predeterminada") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Queda guardada en este hogar para usarla después.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre de la tarea") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                )
                CampoSelector(
                    etiqueta = "Habitación",
                    valor = habitacion,
                    opciones = opciones,
                    onElegir = { habitacion = it },
                    icono = Icons.Filled.Weekend,
                )
                Text("Ícono", style = MaterialTheme.typography.titleSmall)
                SelectorIconoTarea(icono, onElegir = { icono = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onAgregar(nombre, icono, habitacion) }, enabled = nombre.isNotBlank() && !agregando) {
                Text(if (agregando) "Agregando…" else "Agregar")
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SelectorIconoTarea(icono: String, onElegir: (String) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        iconosTarea.forEach { clave ->
            FilledIconToggleButton(
                checked = icono == clave,
                onCheckedChange = { onElegir(clave) },
                modifier = Modifier.semantics { contentDescription = "Ícono $clave" },
            ) {
                IconoTarea(clave)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ContenidoPredeterminadasPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        ContenidoPredeterminadas(
            catalogo = listOf(
                GrupoPredeterminadas(
                    "Cocina",
                    listOf(Predeterminada("Lavar los trastes", "trastes", "Cocina"), Predeterminada("Limpiar la estufa", "estufa", "Cocina")),
                ),
                GrupoPredeterminadas("Sala", listOf(Predeterminada("Barrer la sala", "escoba", "Sala"))),
            ),
            delHogar = listOf(Predeterminada("Bañar a Firulais", "mascota", "Patio")),
            elegida = "Barrer la sala",
            onElegir = {},
            onAgregar = {},
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun SelectorIconoTareaPreview() {
    HogareaTheme(oscuro = true, onCambiarTema = {}) {
        SelectorIconoTarea("escoba", onElegir = {}, modifier = Modifier.padding(16.dp))
    }
}
