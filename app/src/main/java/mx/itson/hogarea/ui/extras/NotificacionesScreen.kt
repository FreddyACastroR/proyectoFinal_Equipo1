package mx.itson.hogarea.ui.extras

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.dominio.modelo.TipoAviso
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.IconoTarea
import mx.itson.hogarea.ui.theme.EnExitoContenedor
import mx.itson.hogarea.ui.theme.ExitoContenedor
import mx.itson.hogarea.ui.theme.ExitoContenedorOscuro
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import mx.itson.hogarea.ui.theme.LocalTema

@Composable
fun NotificacionesRuta(
    onAtras: () -> Unit,
    viewModel: NotificacionesViewModel = viewModel(factory = NotificacionesViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) mostrarRecordatorio(contexto, estado.tituloRecordatorio, estado.textoRecordatorio)
    }
    NotificacionesScreen(
        estado = estado,
        onAtras = onAtras,
        onProbarRecordatorio = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                mostrarRecordatorio(contexto, estado.tituloRecordatorio, estado.textoRecordatorio)
            }
        },
    )
}

@Composable
fun NotificacionesScreen(estado: NotificacionesUiState, onAtras: () -> Unit, onProbarRecordatorio: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BarraSuperior("Notificaciones", onAtras = onAtras) },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            if (estado.grupos.isEmpty()) {
                item {
                    Text(
                        "No tienes notificaciones.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            estado.grupos.forEach { grupo ->
                item {
                    Text(
                        grupo.dia,
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.primary,
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                    )
                }
                items(grupo.avisos) { aviso -> FilaAviso(aviso) }
            }
            item {
                Text(
                    if (estado.recordatorios) {
                        "Puedes apagar los recordatorios en tu Perfil."
                    } else {
                        "Tienes los recordatorios apagados: no recibes avisos nuevos. Enciéndelos en tu Perfil."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
            if (estado.recordatorios) {
                item {
                    FilledTonalButton(
                        onClick = onProbarRecordatorio,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("Probar recordatorio en el teléfono", modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
    }
}

private fun imagenDeAviso(tipo: TipoAviso): ImageVector = when (tipo) {
    TipoAviso.ASIGNADA -> Icons.Filled.Checklist
    TipoAviso.COMPLETADA -> Icons.Filled.Check
    TipoAviso.PUNTOS -> Icons.Filled.Star
    TipoAviso.DESMARCADA -> Icons.AutoMirrored.Filled.Undo
    TipoAviso.PAUSA -> Icons.Filled.Pause
    TipoAviso.REANUDA -> Icons.Filled.PlayArrow
    TipoAviso.UNION -> Icons.Filled.PersonAdd
    TipoAviso.SALIDA -> Icons.AutoMirrored.Filled.Logout
    TipoAviso.PERMISO -> Icons.Filled.Shield
}

@Composable
private fun FilaAviso(aviso: AvisoUi) {
    val cs = MaterialTheme.colorScheme
    val oscuro = LocalTema.current.oscuro
    val (fondo, color) = when (aviso.tipo) {
        TipoAviso.ASIGNADA -> cs.primaryContainer to cs.onPrimaryContainer
        TipoAviso.COMPLETADA ->
            (if (oscuro) ExitoContenedorOscuro else ExitoContenedor) to (if (oscuro) ExitoContenedor else EnExitoContenedor)
        TipoAviso.PUNTOS -> cs.tertiaryContainer to cs.onTertiaryContainer
        else -> cs.secondaryContainer to cs.onSecondaryContainer
    }
    ListItem(
        headlineContent = { Text(aviso.titulo) },
        supportingContent = { Text(aviso.detalle) },
        leadingContent = {
            Box(Modifier.size(40.dp).clip(CircleShape).background(fondo), contentAlignment = Alignment.Center) {
                if (aviso.icono.isNotEmpty()) {
                    IconoTarea(aviso.icono, Modifier.size(20.dp), tint = color)
                } else {
                    Icon(imagenDeAviso(aviso.tipo), contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                }
            }
        },
        trailingContent = { Text(aviso.hora, style = MaterialTheme.typography.labelMedium) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

private val estadoEjemplo = NotificacionesUiState(
    grupos = listOf(
        GrupoAvisos(
            "Hoy",
            listOf(
                AvisoUi("1", TipoAviso.ASIGNADA, "Te asignaron: Lavar los trastes", "Casa Nainari · Cocina", "9:15", "trastes"),
                AvisoUi("2", TipoAviso.COMPLETADA, "Rubén completó: Barrer la sala", "Casa Nainari · Sala", "8:40", "escoba"),
                AvisoUi("3", TipoAviso.PUNTOS, "Ganaste 10 puntos", "Casa Nainari", "8:40"),
            ),
        ),
        GrupoAvisos(
            "Ayer",
            listOf(
                AvisoUi("4", TipoAviso.UNION, "André se unió a Casa Nainari", "Ya puede recibir tareas", "18:02"),
                AvisoUi("5", TipoAviso.PERMISO, "Ahora eres administrador", "Depa Obregón", "12:30"),
                AvisoUi("6", TipoAviso.PAUSA, "Ángel pausó: Regar las plantas", "Casa Nainari · Patio", "10:05", "plantas"),
            ),
        ),
    ),
    tituloRecordatorio = "Te toca: Lavar los trastes",
    textoRecordatorio = "Casa Nainari · hoy lunes",
)

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun NotificacionesPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea { NotificacionesScreen(estado = estadoEjemplo, onAtras = {}, onProbarRecordatorio = {}) }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun NotificacionesOscuroPreview() {
    HogareaTheme(oscuro = true, onCambiarTema = {}) {
        FondoHogarea { NotificacionesScreen(estado = estadoEjemplo.copy(recordatorios = false), onAtras = {}, onProbarRecordatorio = {}) }
    }
}
