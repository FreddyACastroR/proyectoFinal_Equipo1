package mx.itson.hogarea.ui.tareas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Miembro
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.reglas.DIVIDIR_MANUAL
import mx.itson.hogarea.dominio.reglas.fechaCorta
import mx.itson.hogarea.ui.componentes.Avatar
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.InsigniaAdmin
import mx.itson.hogarea.ui.componentes.rememberMensajes
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import java.time.LocalDate

@Composable
fun AsignarTareaRuta(onAtras: () -> Unit, onGuardada: () -> Unit, viewModel: FormularioTareaViewModel) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    AsignarTareaScreen(
        estado = estado,
        onAtras = onAtras,
        onAlternar = viewModel::alternarAsignado,
        onDividir = viewModel::cambiarDividir,
        onAlAzar = viewModel::cambiarAlAzar,
        onRevolver = viewModel::revolver,
        onMover = viewModel::mover,
        onGuardar = { viewModel.guardar(onGuardada) },
        onMensajeVisto = viewModel::mensajeVisto,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsignarTareaScreen(
    estado: FormularioTareaUiState,
    onAtras: () -> Unit,
    onAlternar: (Persona) -> Unit,
    onDividir: (Boolean) -> Unit,
    onAlAzar: (Boolean) -> Unit,
    onRevolver: () -> Unit,
    onMover: (posicion: Int, pasos: Int) -> Unit,
    onGuardar: () -> Unit,
    onMensajeVisto: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val mensajes = rememberMensajes(estado.mensaje, onMensajeVisto)
    val elegidos = estado.asignados

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(mensajes) },
        topBar = {
            Column {
                BarraSuperior(if (estado.editar) "Editar tarea" else "Nueva tarea", onAtras = onAtras)
                Text(
                    "Paso 2 de 2 · ¿Quién la hace?",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LinearProgressIndicator(
                    progress = { 1f },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        },
        bottomBar = {
            BotonesPaso(
                textoIzq = "Atrás",
                onIzq = onAtras,
                textoDer = when {
                    estado.guardando -> "Guardando…"
                    estado.editar -> "Guardar cambios"
                    else -> "Guardar tarea"
                },
                onDer = onGuardar,
                derHabilitado = estado.puedeGuardar,
            )
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Miembros asignados (uno o varios)", style = MaterialTheme.typography.titleSmall)
            estado.hogar.miembros.forEach { miembro ->
                FilaMiembro(
                    miembro = miembro,
                    marcado = elegidos.any { it.id == miembro.persona.id },
                    onAlternar = { onAlternar(miembro.persona) },
                )
            }
            if (elegidos.size > 1 && !estado.recurrente) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = cs.onSurfaceVariant)
                        Text(
                            "Una tarea de una sola fecha no se divide en turnos: la hacen en equipo ese día.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
            }
            if (elegidos.size > 1 && estado.recurrente) {
                Text("¿Cómo se reparten?", style = MaterialTheme.typography.titleSmall)
                OpcionReparto("En equipo", "Todos la hacen juntos el mismo día.", !estado.dividir) { onDividir(false) }
                OpcionReparto("Dividir días (turnos)", "Se turnan: cada vez le toca a uno.", estado.dividir) { onDividir(true) }
            }
            if (estado.porTurnos) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Orden de los turnos", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    if (estado.alAzar) {
                        TextButton(onClick = onRevolver) {
                            Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sortear de nuevo")
                        }
                    }
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("Manual", "Al azar").forEachIndexed { i, texto ->
                        SegmentedButton(
                            selected = estado.alAzar == (i == 1),
                            onClick = { onAlAzar(i == 1) },
                            shape = SegmentedButtonDefaults.itemShape(index = i, count = 2),
                        ) { Text(texto) }
                    }
                }
                Text(
                    if (estado.alAzar) {
                        "El orden se sorteó. Puedes sortear de nuevo."
                    } else {
                        "Va en el orden en que marcaste a cada persona. Usa las flechas para cambiarlo."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                    elegidos.forEachIndexed { i, persona ->
                        Row(
                            Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("${i + 1}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(28.dp))
                            Avatar(persona)
                            Spacer(Modifier.width(12.dp))
                            Text(persona.corto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            if (!estado.alAzar) {
                                IconButton(onClick = { onMover(i, -1) }, enabled = i > 0) {
                                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Subir a ${persona.corto}")
                                }
                                IconButton(onClick = { onMover(i, 1) }, enabled = i < elegidos.lastIndex) {
                                    Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Bajar a ${persona.corto}")
                                }
                            } else {
                                Spacer(Modifier.size(48.dp))
                            }
                        }
                    }
                }
                Text("Próximos turnos", style = MaterialTheme.typography.titleSmall)
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                    estado.proximos.forEach { turno ->
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (turno.fecha == estado.hoy) "Hoy" else fechaCorta(turno.fecha),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.width(104.dp),
                            )
                            Avatar(turno.persona)
                            Spacer(Modifier.width(12.dp))
                            Text(turno.persona.corto, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaMiembro(miembro: Miembro, marcado: Boolean, onAlternar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(
        onClick = onAlternar,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = if (marcado) cs.secondaryContainer else cs.surfaceContainerLow),
    ) {
        Row(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(miembro.persona)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(miembro.persona.corto, style = MaterialTheme.typography.titleSmall)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        miembro.parentesco.ifBlank { "Sin parentesco" },
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (miembro.permiso == Permiso.ADMIN) InsigniaAdmin()
                }
            }
            Checkbox(checked = marcado, onCheckedChange = { onAlternar() })
        }
    }
}

@Composable
private fun OpcionReparto(titulo: String, texto: String, seleccionada: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (seleccionada) cs.secondaryContainer else cs.surfaceContainerLow,
        ),
        border = if (seleccionada) BorderStroke(1.dp, cs.primary) else null,
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = seleccionada, onClick = onClick)
            Column {
                Text(titulo, style = MaterialTheme.typography.bodyLarge)
                Text(texto, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
}

private val angel = Persona("angel", "Ángel López", "angel@correo.com")
private val ruben = Persona("ruben", "Rubén Soto", "ruben@correo.com")
private val andre = Persona("andre", "André Ruiz", "andre@correo.com")
private val hoyEjemplo = LocalDate.of(2026, 12, 7)
private val estadoEjemplo = FormularioTareaUiState(
    cargando = false,
    hoy = hoyEjemplo,
    hogar = Hogar(
        id = "casa",
        nombre = "Casa Nainari",
        creadorId = "angel",
        miembros = listOf(
            Miembro(angel, Permiso.ADMIN, "Papá"),
            Miembro(ruben, Permiso.MIEMBRO, "Hijo o hija"),
            Miembro(andre, Permiso.MIEMBRO),
        ),
        miembrosPuedenEditar = true,
    ),
    predeterminada = true,
    nombre = "Lavar los trastes",
    icono = "trastes",
    habitacion = "Cocina",
    dias = setOf(0, 2, 4),
    asignados = listOf(angel, ruben),
    reparto = DIVIDIR_MANUAL,
    proximos = listOf(
        ProximoTurno(hoyEjemplo, angel),
        ProximoTurno(hoyEjemplo.plusDays(2), ruben),
        ProximoTurno(hoyEjemplo.plusDays(4), angel),
        ProximoTurno(hoyEjemplo.plusDays(7), ruben),
    ),
)

@Composable
private fun AsignarTareaEjemplo() {
    AsignarTareaScreen(
        estado = estadoEjemplo,
        onAtras = {},
        onAlternar = {},
        onDividir = {},
        onAlAzar = {},
        onRevolver = {},
        onMover = { _, _ -> },
        onGuardar = {},
        onMensajeVisto = {},
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun AsignarTareaPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea { AsignarTareaEjemplo() }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun AsignarTareaOscuroPreview() {
    HogareaTheme(oscuro = true, onCambiarTema = {}) {
        FondoHogarea { AsignarTareaEjemplo() }
    }
}
