package mx.itson.hogarea.ui.extras

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.dominio.modelo.Canje
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Reconocimiento
import mx.itson.hogarea.ui.componentes.Avatar
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.rememberMensajes
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme

@Composable
fun PuntosRuta(
    onAtras: () -> Unit,
    onHistorial: () -> Unit,
    viewModel: PuntosViewModel = viewModel(factory = PuntosViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    PuntosScreen(
        estado = estado,
        onAtras = onAtras,
        onHistorial = onHistorial,
        onPedirCanje = viewModel::pedirCanje,
        onConfirmarCanje = viewModel::confirmarCanje,
        onCancelarCanje = viewModel::cancelarCanje,
        onAbrirNueva = viewModel::abrirNueva,
        onCerrarNueva = viewModel::cerrarNueva,
        onAgregar = viewModel::agregarRecompensa,
        onMensajeVisto = viewModel::mensajeVisto,
    )
}

private fun textoFaltan(puntos: Int): String = if (puntos == 1) "Te falta 1 punto" else "Te faltan $puntos puntos"

@Composable
fun PuntosScreen(
    estado: PuntosUiState,
    onAtras: () -> Unit,
    onHistorial: () -> Unit,
    onPedirCanje: (String) -> Unit,
    onConfirmarCanje: () -> Unit,
    onCancelarCanje: () -> Unit,
    onAbrirNueva: () -> Unit,
    onCerrarNueva: () -> Unit,
    onAgregar: (String, Int) -> Unit,
    onMensajeVisto: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val mensajes = rememberMensajes(estado.mensaje, onMensajeVisto)
    val siguiente = estado.siguiente

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BarraSuperior("Puntos y recompensas", onAtras = onAtras) },
        snackbarHost = { SnackbarHost(mensajes) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (estado.hogarId.isEmpty()) {
                Text(
                    "Cuando pertenezcas a un hogar, aquí verás tus puntos y sus recompensas.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp),
                )
                return@Column
            }
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = cs.tertiaryContainer, contentColor = cs.onTertiaryContainer),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${estado.disponibles} puntos", style = MaterialTheme.typography.headlineMedium)
                    }
                    Text(
                        "Disponibles para canjear en ${estado.hogar} · ganaste ${estado.ganados} este mes",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (siguiente != null) {
                        LinearProgressIndicator(
                            progress = { (estado.disponibles / siguiente.costo.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            color = cs.tertiary,
                            trackColor = cs.surfaceContainerLowest,
                        )
                        Text("${textoFaltan(siguiente.faltan)} para «${siguiente.nombre}».", style = MaterialTheme.typography.bodyMedium)
                    } else if (estado.recompensas.isNotEmpty()) {
                        Text("Ya te alcanza para cualquier recompensa.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(18.dp), tint = cs.onSurfaceVariant)
                Text(
                    "Cada tarea completada te da 10 puntos. Los puntos son de cada hogar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }

            Titulo("Podio de ${estado.mes}")
            Podio(estado.podio.take(3))
            if (estado.podio.size > 3) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                    estado.podio.drop(3).forEachIndexed { i, (persona, puntos) ->
                        val soyYo = persona.id == estado.yo.id
                        ListItem(
                            headlineContent = {
                                Text(
                                    if (soyYo) "${persona.nombre} (tú)" else persona.nombre,
                                    fontWeight = if (soyYo) FontWeight.Bold else null,
                                )
                            },
                            leadingContent = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("${i + 4}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(24.dp))
                                    Avatar(persona)
                                }
                            },
                            trailingContent = { Text("$puntos pts", style = MaterialTheme.typography.labelLarge) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                }
            }

            Titulo("Reconocimientos del mes")
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                if (estado.reconocimientos.isEmpty()) {
                    Text(
                        "Aún no hay reconocimientos: nadie ha completado tareas este mes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                estado.reconocimientos.forEach { (titulo, persona, motivo) ->
                    ListItem(
                        headlineContent = { Text(titulo) },
                        supportingContent = { Text("${persona.corto} · $motivo") },
                        leadingContent = { Icon(Icons.Filled.MilitaryTech, contentDescription = null, tint = cs.tertiary) },
                        trailingContent = { Avatar(persona) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Titulo("Recompensas de ${estado.hogar}", Modifier.weight(1f))
                if (estado.puedeAgregar) {
                    TextButton(onClick = onAbrirNueva) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Nueva")
                    }
                }
            }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                if (estado.recompensas.isEmpty()) {
                    Text(
                        "Este hogar todavía no tiene recompensas.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                estado.recompensas.forEach { recompensa ->
                    ListItem(
                        headlineContent = { Text(recompensa.nombre) },
                        supportingContent = {
                            Text(
                                if (recompensa.alcanza) {
                                    "${recompensa.costo} puntos"
                                } else {
                                    "${recompensa.costo} puntos · ${textoFaltan(recompensa.faltan)}"
                                },
                            )
                        },
                        leadingContent = { Icon(Icons.Filled.CardGiftcard, contentDescription = null) },
                        trailingContent = {
                            FilledTonalButton(onClick = { onPedirCanje(recompensa.id) }, enabled = recompensa.alcanza) { Text("Canjear") }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }

            if (estado.canjes.isNotEmpty()) {
                Titulo("Mis canjes")
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                    estado.canjes.forEach { canje ->
                        ListItem(
                            headlineContent = { Text(canje.recompensa) },
                            supportingContent = { Text("Canjeada por ${canje.costo} puntos") },
                            leadingContent = { Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = cs.primary) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        )
                    }
                }
            }

            OutlinedButton(onClick = onHistorial, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Ver historial de tareas")
            }
        }
    }

    estado.porCanjear?.let { recompensa ->
        AlertDialog(
            onDismissRequest = onCancelarCanje,
            title = { Text("¿Canjear «${recompensa.nombre}»?") },
            text = { Text("Se descuentan ${recompensa.costo} puntos. Te quedan ${estado.disponibles - recompensa.costo}.") },
            confirmButton = {
                TextButton(onClick = onConfirmarCanje, enabled = !estado.canjeando) {
                    Text(if (estado.canjeando) "Canjeando…" else "Canjear")
                }
            },
            dismissButton = { TextButton(onClick = onCancelarCanje, enabled = !estado.canjeando) { Text("Cancelar") } },
        )
    }

    if (estado.nuevaAbierta) {
        var nombre by remember { mutableStateOf("") }
        var costo by remember { mutableStateOf("") }
        val puntos = costo.toIntOrNull()
        AlertDialog(
            onDismissRequest = onCerrarNueva,
            title = { Text("Nueva recompensa") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = { Text("Recompensa") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = costo,
                        onValueChange = { costo = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Costo en puntos") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onAgregar(nombre, puntos ?: 0) },
                    enabled = !estado.guardando && nombre.isNotBlank() && puntos != null && puntos > 0,
                ) { Text(if (estado.guardando) "Guardando…" else "Guardar") }
            },
            dismissButton = { TextButton(onClick = onCerrarNueva, enabled = !estado.guardando) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Titulo(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 8.dp),
    )
}

private val angel = Persona("1", "Ángel Ruiz", "angel@correo.com")
private val ruben = Persona("2", "Rubén Soto", "ruben@correo.com")
private val andre = Persona("3", "André Luna", "andre@correo.com")
private val freddy = Persona("4", "Freddy Castro", "freddy@correo.com")

private val estadoDeEjemplo = PuntosUiState(
    yo = freddy,
    hogarId = "a",
    hogar = "Casa Nainari",
    mes = "diciembre",
    disponibles = 60,
    ganados = 40,
    podio = listOf(angel to 90, ruben to 70, andre to 50, freddy to 40),
    reconocimientos = listOf(Reconocimiento("Más tareas completadas", angel, "9 tareas")),
    recompensas = listOf(
        RecompensaDePuntos("r1", "Elegir la película", 50, faltan = 0),
        RecompensaDePuntos("r2", "Día sin trastes", 100, faltan = 40),
    ),
    canjes = listOf(Canje(freddy, "Elegir la película", 50, hogarId = "a")),
    puedeAgregar = true,
)

@Composable
private fun PuntosDeEjemplo() {
    PuntosScreen(
        estado = estadoDeEjemplo,
        onAtras = {},
        onHistorial = {},
        onPedirCanje = {},
        onConfirmarCanje = {},
        onCancelarCanje = {},
        onAbrirNueva = {},
        onCerrarNueva = {},
        onAgregar = { _, _ -> },
        onMensajeVisto = {},
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun PuntosPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea { PuntosDeEjemplo() }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun PuntosOscuroPreview() {
    HogareaTheme(oscuro = true, onCambiarTema = {}) {
        FondoHogarea { PuntosDeEjemplo() }
    }
}
