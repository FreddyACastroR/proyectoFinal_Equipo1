package mx.itson.hogarea.ui.extras

import mx.itson.hogarea.dominio.reglas.fechaDeHoy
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.datos.Notificacion
import mx.itson.hogarea.datos.Repositorio
import mx.itson.hogarea.datos.Sesion
import mx.itson.hogarea.dominio.reglas.esDe
import mx.itson.hogarea.dominio.reglas.nombresDia
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.theme.EnExitoContenedor
import mx.itson.hogarea.ui.theme.ExitoContenedor
import mx.itson.hogarea.ui.theme.ExitoContenedorOscuro
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import mx.itson.hogarea.ui.theme.LocalTema
import java.time.LocalDate

@Composable
fun NotificacionesScreen(onAtras: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val grupos = Repositorio.notificaciones.groupBy { it.cuando }
    val yo = Sesion.usuario
    val hoy = fechaDeHoy()
    val pendiente = Repositorio.turnosDel(hoy).firstOrNull { it.estado == Estado.PENDIENTE && esDe(it, yo) }
    val titulo = pendiente?.let { "Te toca: ${it.tarea.nombre}" } ?: "No tienes tareas pendientes hoy"
    val texto = pendiente?.let { "${it.tarea.hogar} · hoy ${nombresDia[hoy.dayOfWeek.value - 1].lowercase()}" } ?: "Hogarea"

    val contexto = LocalContext.current
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (concedido) mostrarRecordatorio(contexto, titulo, texto)
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BarraSuperior("Notificaciones", onAtras = onAtras) },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            if (grupos.isEmpty()) {
                item {
                    Text(
                        "No tienes notificaciones.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            grupos.forEach { (cuando, lista) ->
                item {
                    Text(
                        cuando,
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.primary,
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                    )
                }
                items(lista) { notificacion -> FilaNotificacion(notificacion) }
            }
            item {
                Text(
                    if (yo.recordatorios) "Puedes apagar los recordatorios en tu Perfil."
                    else "Tienes los recordatorios apagados: no recibes avisos nuevos. Enciéndelos en tu Perfil.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
            if (yo.recordatorios) {
                item {
                    FilledTonalButton(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                pedirPermiso.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                mostrarRecordatorio(contexto, titulo, texto)
                            }
                        },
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

@Composable
private fun FilaNotificacion(n: Notificacion) {
    val cs = MaterialTheme.colorScheme
    val oscuro = LocalTema.current.oscuro
    val (icono: ImageVector, fondo: Color, color: Color) = when {
        n.titulo.startsWith("Te toca") || n.titulo.startsWith("Te asignaron") -> Triple(Icons.Filled.Checklist, cs.primaryContainer, cs.onPrimaryContainer)
        n.titulo.startsWith("Recordatorio") -> Triple(Icons.Filled.Alarm, cs.tertiaryContainer, cs.onTertiaryContainer)
        "completó" in n.titulo -> Triple(
            Icons.Filled.Check,
            if (oscuro) ExitoContenedorOscuro else ExitoContenedor,
            if (oscuro) ExitoContenedor else EnExitoContenedor,
        )
        "pausó" in n.titulo -> Triple(Icons.Filled.Pause, cs.secondaryContainer, cs.onSecondaryContainer)
        "reanudó" in n.titulo -> Triple(Icons.Filled.PlayArrow, cs.secondaryContainer, cs.onSecondaryContainer)
        "salió" in n.titulo || "a no " in n.titulo -> Triple(Icons.AutoMirrored.Filled.Logout, cs.secondaryContainer, cs.onSecondaryContainer)
        n.titulo.startsWith("Ganaste") -> Triple(Icons.Filled.Star, cs.tertiaryContainer, cs.onTertiaryContainer)
        else -> Triple(Icons.Filled.PersonAdd, cs.secondaryContainer, cs.onSecondaryContainer)
    }
    ListItem(
        headlineContent = { Text(n.titulo) },
        supportingContent = { Text(n.detalle) },
        leadingContent = {
            Box(Modifier.size(40.dp).clip(CircleShape).background(fondo), contentAlignment = Alignment.Center) {
                Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
            }
        },
        trailingContent = { Text(n.hora, style = MaterialTheme.typography.labelMedium) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun NotificacionesPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea { NotificacionesScreen(onAtras = {}) }
    }
}