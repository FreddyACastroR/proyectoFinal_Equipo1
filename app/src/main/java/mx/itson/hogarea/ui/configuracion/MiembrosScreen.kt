package mx.itson.hogarea.ui.configuracion

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.dominio.modelo.Miembro
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.ui.componentes.Avatar
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.InsigniaAdmin
import mx.itson.hogarea.ui.componentes.compartirCodigo
import mx.itson.hogarea.ui.componentes.copiarCodigo
import mx.itson.hogarea.ui.componentes.rememberMensajes
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme

internal const val SIN_PARENTESCO = "Sin parentesco"

internal fun textoParentesco(parentesco: String): String = parentesco.ifBlank { SIN_PARENTESCO }

@Composable
fun MiembrosRuta(
    onAtras: () -> Unit,
    onMiembro: (String) -> Unit,
    viewModel: MiembrosViewModel = viewModel(factory = MiembrosViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    MiembrosScreen(
        estado = estado,
        onAtras = onAtras,
        onMiembro = onMiembro,
        onGenerarCodigo = viewModel::generarCodigo,
        onMensajeVisto = viewModel::mensajeVisto,
    )
}

@Composable
fun MiembrosScreen(
    estado: MiembrosUiState,
    onAtras: () -> Unit,
    onMiembro: (String) -> Unit,
    onGenerarCodigo: () -> Unit,
    onMensajeVisto: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val contexto = LocalContext.current
    val mensajes = rememberMensajes(estado.mensaje, onMensajeVisto)
    val hogar = estado.hogar
    var copiado by remember(hogar?.codigo) { mutableStateOf(false) }
    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BarraSuperior(if (hogar == null) "Miembros" else "Miembros de ${hogar.nombre}", onAtras = onAtras) },
        snackbarHost = { SnackbarHost(mensajes) },
    ) { padding ->
        if (hogar == null) return@Scaffold
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                if (hogar.miembros.size == 1) "1 integrante" else "${hogar.miembros.size} integrantes",
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurfaceVariant,
            )
            Card(colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                hogar.miembros.forEach { miembro ->
                    FilaMiembro(
                        miembro = miembro,
                        soyYo = miembro.persona.id == estado.miUid,
                        grande = true,
                        modifier = Modifier.clickable { onMiembro(miembro.persona.id) },
                    )
                }
            }
            if (estado.puedeConfigurar) {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = cs.primaryContainer, contentColor = cs.onPrimaryContainer),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Código de invitación", style = MaterialTheme.typography.titleSmall)
                        Text(
                            hogar.codigo,
                            style = MaterialTheme.typography.displaySmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                        )
                        TextButton(onClick = {
                            copiarCodigo(contexto, hogar.codigo)
                            copiado = true
                        }) {
                            Icon(
                                if (copiado) Icons.Filled.Check else Icons.Filled.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(if (copiado) "Copiado" else "Copiar código")
                        }
                        Text("${estado.textoVence}.", style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = onGenerarCodigo, enabled = !estado.generando) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generar otro código")
                        }
                    }
                }
                Button(
                    onClick = { compartirCodigo(contexto, hogar.nombre, hogar.codigo) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Compartir código de invitación")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(16.dp), tint = cs.onSurfaceVariant)
                Text(
                    if (estado.puedeConfigurar) {
                        "Toca a un miembro para cambiar su permiso o su parentesco. Los permisos de edición se cambian en Configuración del hogar."
                    } else {
                        "Solo un administrador puede invitar, dar permisos y quitar miembros. Toca tu nombre para cambiar tu parentesco."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FilaMiembro(
    miembro: Miembro,
    soyYo: Boolean,
    modifier: Modifier = Modifier,
    grande: Boolean = false,
    nombreCorto: Boolean = false,
) {
    val nombre = if (nombreCorto) miembro.persona.corto else miembro.persona.nombre
    ListItem(
        headlineContent = {
            Text(
                if (soyYo) "$nombre (tú)" else nombre,
                style = if (grande) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            )
        },
        supportingContent = {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    textoParentesco(miembro.parentesco),
                    style = if (grande) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                )
                if (miembro.permiso == Permiso.ADMIN) InsigniaAdmin()
            }
        },
        leadingContent = { Avatar(miembro.persona, tamano = if (grande) 48.dp else 40.dp) },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = modifier,
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun MiembrosPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            MiembrosScreen(
                estado = MiembrosUiState(
                    hogar = hogarDeEjemplo(),
                    miUid = "angel",
                    puedeConfigurar = true,
                    textoVence = "Vence el 14 de diciembre",
                ),
                onAtras = {},
                onMiembro = {},
                onGenerarCodigo = {},
                onMensajeVisto = {},
            )
        }
    }
}
