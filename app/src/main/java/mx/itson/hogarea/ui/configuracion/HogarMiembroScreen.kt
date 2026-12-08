package mx.itson.hogarea.ui.configuracion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.reglas.enumerar
import mx.itson.hogarea.ui.componentes.BarraInferior
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.iconosHogar
import mx.itson.hogarea.ui.componentes.rememberMensajes
import mx.itson.hogarea.ui.navegacion.Rutas
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme

@Composable
fun HogarMiembroScreen(
    estado: ConfiguracionHogarUiState,
    onIrPestana: (String) -> Unit,
    onElegirHogar: (String) -> Unit,
    onMiembro: (String) -> Unit,
    onSalir: () -> Unit,
    onMensajeVisto: () -> Unit,
) {
    val hogar = estado.hogar ?: return
    val cs = MaterialTheme.colorScheme
    val mensajes = rememberMensajes(estado.mensaje, onMensajeVisto)
    val sinFondo = ListItemDefaults.colors(containerColor = Color.Transparent)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BarraSuperior("Hogar") },
        bottomBar = { BarraInferior(Rutas.CONFIG_HOGAR, onIrPestana) },
        snackbarHost = { SnackbarHost(mensajes) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SelectorDeHogar(hogar, estado.hogares, onElegirHogar)
            Card(
                colors = CardDefaults.cardColors(containerColor = cs.tertiaryContainer, contentColor = cs.onTertiaryContainer),
            ) {
                Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Filled.Lock, contentDescription = null)
                    Text("Eres miembro de este hogar. ${quienAdministra(hogar)}", style = MaterialTheme.typography.bodyLarge)
                }
            }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                ListItem(
                    headlineContent = { Text(hogar.nombre) },
                    supportingContent = {
                        val cuantos = if (hogar.miembros.size == 1) "1 miembro" else "${hogar.miembros.size} miembros"
                        Text(if (hogar.creador.nombre.isEmpty()) cuantos else "Creado por ${hogar.creador.nombre} · $cuantos")
                    },
                    leadingContent = { Icon(iconoDeHogar(hogar), contentDescription = null) },
                    colors = sinFondo,
                )
                ListItem(
                    headlineContent = { Text("Tu permiso: Miembro") },
                    supportingContent = {
                        Text(
                            if (hogar.miembrosPuedenEditar) "Ver, crear y editar tareas, y completar las que te tocan"
                            else "Ver tareas y completar las que te tocan",
                        )
                    },
                    leadingContent = { Icon(Icons.Filled.Person, contentDescription = null) },
                    colors = sinFondo,
                )
            }
            Text("Habitantes (${hogar.miembros.size})", style = MaterialTheme.typography.titleSmall, color = cs.primary)
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                hogar.miembros.forEach { miembro ->
                    FilaMiembro(
                        miembro = miembro,
                        soyYo = miembro.persona.id == estado.miUid,
                        nombreCorto = true,
                        modifier = Modifier.clickable { onMiembro(miembro.persona.id) },
                    )
                }
            }
            SalirDelHogar(hogar.nombre, estado.puedeSalir, estado.guardando, onSalir)
            Spacer(Modifier.height(8.dp))
        }
    }
}

internal fun iconoDeHogar(hogar: Hogar): ImageVector = iconosHogar.getOrElse(hogar.icono) { iconosHogar.first() }

internal fun quienAdministra(hogar: Hogar): String {
    val nombres = hogar.administradores.map { it.corto }
    val quien = when (nombres.size) {
        0 -> "Solo un administrador puede"
        1 -> "Solo ${nombres.first()}, que lo administra, puede"
        else -> "Solo sus administradores (${enumerar(nombres)}) pueden"
    }
    return "$quien cambiar la configuración y los permisos."
}

@Composable
internal fun SelectorDeHogar(hogar: Hogar, hogares: List<Hogar>, onElegir: (String) -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    var abierto by remember { mutableStateOf(false) }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Hogar:", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        Box {
            AssistChip(
                onClick = { abierto = true },
                label = { Text(hogar.nombre) },
                leadingIcon = {
                    Icon(iconoDeHogar(hogar), contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize))
                },
                trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
                colors = AssistChipDefaults.assistChipColors(containerColor = cs.secondaryContainer),
                border = null,
            )
            DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                hogares.forEach { opcion ->
                    DropdownMenuItem(
                        text = { Text(opcion.nombre) },
                        onClick = {
                            abierto = false
                            onElegir(opcion.id)
                        },
                    )
                }
            }
        }
    }
}

@Composable
internal fun SalirDelHogar(
    nombreHogar: String,
    puedeSalir: Boolean,
    ocupado: Boolean,
    onSalir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val activo = puedeSalir && !ocupado
    var confirmar by remember { mutableStateOf(false) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = { confirmar = true },
            enabled = activo,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = cs.error),
            border = BorderStroke(1.dp, if (activo) cs.error else cs.outlineVariant),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Salir del hogar")
        }
        if (!puedeSalir) {
            Text(
                "Eres el único administrador. Antes dale el permiso a otro miembro.",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
        }
    }

    if (confirmar) {
        AlertDialog(
            onDismissRequest = { confirmar = false },
            title = { Text("¿Salir de $nombreHogar?") },
            text = { Text("Dejarás de ver sus tareas y las que tenías quedarán sin asignar. Podrás volver a unirte con el código de invitación.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmar = false
                    onSalir()
                }) { Text("Salir", color = cs.error) }
            },
            dismissButton = { TextButton(onClick = { confirmar = false }) { Text("Cancelar") } },
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun HogarMiembroPreview() {
    val hogar = hogarDeEjemplo()
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            HogarMiembroScreen(
                estado = ConfiguracionHogarUiState(
                    hogar = hogar.copy(miembros = hogar.miembros.map { if (it.persona.id == "ruben") it.copy(permiso = Permiso.ADMIN) else it }),
                    miUid = "andre",
                    hogares = listOf(hogar),
                    puedeSalir = true,
                ),
                onIrPestana = {},
                onElegirHogar = {},
                onMiembro = {},
                onSalir = {},
                onMensajeVisto = {},
            )
        }
    }
}
