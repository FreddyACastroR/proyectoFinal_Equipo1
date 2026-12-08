package mx.itson.hogarea.ui.configuracion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.reglas.parentescos
import mx.itson.hogarea.ui.componentes.Avatar
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.InsigniaAdmin
import mx.itson.hogarea.ui.componentes.rememberMensajes
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme

@Composable
fun MiembroRuta(
    onAtras: () -> Unit,
    viewModel: MiembrosViewModel = viewModel(factory = MiembrosViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    MiembroScreen(
        estado = estado,
        onAtras = onAtras,
        onCambiarPermiso = viewModel::cambiarPermiso,
        onCambiarParentesco = viewModel::cambiarParentesco,
        onQuitar = { viewModel.sacar(onAtras) },
        onMensajeVisto = viewModel::mensajeVisto,
    )
}

@Composable
fun MiembroScreen(
    estado: MiembrosUiState,
    onAtras: () -> Unit,
    onCambiarPermiso: (Permiso) -> Unit,
    onCambiarParentesco: (String) -> Unit,
    onQuitar: () -> Unit,
    onMensajeVisto: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val mensajes = rememberMensajes(estado.mensaje, onMensajeVisto)
    val hogar = estado.hogar
    val detalle = estado.detalle
    var confirmarPermiso by remember { mutableStateOf(false) }
    var cambiarParentesco by remember { mutableStateOf(false) }
    var confirmarQuitar by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BarraSuperior("Detalle de miembro", onAtras = onAtras) },
        snackbarHost = { SnackbarHost(mensajes) },
        bottomBar = {
            if (detalle != null && detalle.puedeSacar) {
                Button(
                    onClick = { confirmarQuitar = true },
                    enabled = !estado.guardando,
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error, contentColor = cs.onError),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .height(48.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Quitar del hogar")
                }
            }
        },
    ) { padding ->
        if (hogar == null || detalle == null) return@Scaffold
        val persona = detalle.miembro.persona
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(persona, tamano = 96.dp)
            Text(if (detalle.soyYo) "${persona.nombre} (tú)" else persona.nombre, style = MaterialTheme.typography.headlineSmall)
            Text(
                "${textoParentesco(detalle.miembro.parentesco)} · ${hogar.nombre}",
                style = MaterialTheme.typography.bodyLarge,
                color = cs.onSurfaceVariant,
            )
            if (detalle.esAdmin) InsigniaAdmin()
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                Dato(Icons.Filled.Email, "Correo", persona.correo)
                Dato(Icons.Filled.Shield, "Permiso", if (detalle.esAdmin) "Administrador" else "Miembro")
                if (detalle.puedeCambiarPermiso) {
                    val bloqueado = detalle.esAdmin && !detalle.puedeQuitarAdmin
                    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalAlignment = Alignment.End) {
                        TextButton(onClick = { confirmarPermiso = true }, enabled = !bloqueado && !estado.guardando) {
                            Text(if (detalle.esAdmin) "Quitar administrador" else "Hacer administrador")
                        }
                        if (bloqueado) {
                            Text(
                                "No se puede dejar al hogar sin administrador. Antes dale el permiso a otro miembro.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Dato(Icons.Filled.Person, "Parentesco", textoParentesco(detalle.miembro.parentesco), Modifier.weight(1f))
                    if (detalle.puedeCambiarParentesco) {
                        TextButton(
                            onClick = { cambiarParentesco = true },
                            enabled = !estado.guardando,
                            modifier = Modifier.padding(end = 8.dp),
                        ) { Text("Cambiar") }
                    }
                }
                Dato(Icons.Filled.Event, "Se unió", detalle.unidoEl)
                Dato(
                    Icons.Filled.CheckCircle,
                    "Este mes",
                    if (detalle.completadasDelMes == 1) "1 tarea completada" else "${detalle.completadasDelMes} tareas completadas",
                )
            }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = cs.onSurfaceVariant)
                    Text(
                        if (detalle.esAdmin) {
                            "Como administrador puede configurar el hogar, dar permisos, quitar miembros y editar todas las tareas."
                        } else if (hogar.miembrosPuedenEditar) {
                            "Puede ver, crear y editar tareas, y completar las que le asignen."
                        } else {
                            "Puede ver las tareas y completar las que le asignen."
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (hogar == null || detalle == null) return
    val nombre = detalle.miembro.persona.corto

    if (confirmarPermiso) {
        val quitar = detalle.esAdmin
        AlertDialog(
            onDismissRequest = { confirmarPermiso = false },
            title = { Text(if (quitar) "Quitar administrador" else "Hacer administrador") },
            text = {
                Text(
                    if (quitar) {
                        "¿Quitar el permiso de administrador a $nombre?"
                    } else {
                        "¿Hacer administrador a $nombre? Podrá configurar el hogar, dar permisos y quitar miembros."
                    },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmarPermiso = false
                    onCambiarPermiso(if (quitar) Permiso.MIEMBRO else Permiso.ADMIN)
                }) { Text(if (quitar) "Quitar" else "Hacer administrador", color = if (quitar) cs.error else Color.Unspecified) }
            },
            dismissButton = { TextButton(onClick = { confirmarPermiso = false }) { Text("Cancelar") } },
        )
    }

    if (cambiarParentesco) {
        var elegido by remember { mutableStateOf(textoParentesco(detalle.miembro.parentesco)) }
        AlertDialog(
            onDismissRequest = { cambiarParentesco = false },
            title = { Text("Parentesco de $nombre") },
            text = {
                Column {
                    (parentescos + SIN_PARENTESCO).forEach { opcion ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .selectable(selected = elegido == opcion, role = Role.RadioButton) { elegido = opcion }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = elegido == opcion, onClick = null)
                            Spacer(Modifier.width(12.dp))
                            Text(opcion, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    cambiarParentesco = false
                    onCambiarParentesco(if (elegido == SIN_PARENTESCO) "" else elegido)
                }) { Text("Guardar") }
            },
            dismissButton = { TextButton(onClick = { cambiarParentesco = false }) { Text("Cancelar") } },
        )
    }

    if (confirmarQuitar) {
        AlertDialog(
            onDismissRequest = { confirmarQuitar = false },
            title = { Text("¿Quitar a $nombre?") },
            text = { Text("Dejará de ver ${hogar.nombre} y las tareas que tenía quedarán sin asignar. Podrá volver a unirse con el código de invitación.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarQuitar = false
                    onQuitar()
                }) { Text("Quitar", color = cs.error) }
            },
            dismissButton = { TextButton(onClick = { confirmarQuitar = false }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun Dato(icono: ImageVector, etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(16.dp))
        Text(etiqueta, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun MiembroPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            MiembroScreen(
                estado = MiembrosUiState(
                    hogar = hogarDeEjemplo(),
                    miUid = "angel",
                    puedeConfigurar = true,
                    detalle = DetalleMiembro(
                        miembro = hogarDeEjemplo().miembros[1],
                        unidoEl = "4 nov 2026",
                        completadasDelMes = 7,
                        puedeCambiarPermiso = true,
                        puedeCambiarParentesco = true,
                        puedeSacar = true,
                    ),
                ),
                onAtras = {},
                onCambiarPermiso = {},
                onCambiarParentesco = {},
                onQuitar = {},
                onMensajeVisto = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun MiembroOscuroPreview() {
    HogareaTheme(oscuro = true, onCambiarTema = {}) {
        FondoHogarea {
            MiembroScreen(
                estado = MiembrosUiState(
                    hogar = hogarDeEjemplo(),
                    miUid = "angel",
                    puedeConfigurar = true,
                    detalle = DetalleMiembro(
                        miembro = hogarDeEjemplo().miembros[0],
                        soyYo = true,
                        unidoEl = "1 nov 2026",
                        completadasDelMes = 1,
                        puedeCambiarPermiso = true,
                        puedeCambiarParentesco = true,
                    ),
                ),
                onAtras = {},
                onCambiarPermiso = {},
                onCambiarParentesco = {},
                onQuitar = {},
                onMensajeVisto = {},
            )
        }
    }
}
