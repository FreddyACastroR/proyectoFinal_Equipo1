package mx.itson.hogarea.ui.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Turno
import mx.itson.hogarea.dominio.reglas.fechaCorta
import mx.itson.hogarea.dominio.reglas.lugarDe
import mx.itson.hogarea.dominio.reglas.textoTurno

@Composable
fun TarjetaTarea(turno: Turno, yo: Persona, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val tarea = turno.tarea
    val (icono, color) = when (turno.estado) {
        Estado.COMPLETADA -> Icons.Filled.CheckCircle to cs.primary
        Estado.PAUSADA -> Icons.Filled.Pause to cs.tertiary
        Estado.PENDIENTE -> Icons.Outlined.RadioButtonUnchecked to cs.onSurfaceVariant
    }
    val hasta = tarea.pausadaHasta
    val detalle = if (turno.estado == Estado.PAUSADA && hasta != null) {
        "Pausada hasta el ${fechaCorta(hasta)}"
    } else {
        "${lugarDe(tarea)} · ${textoTurno(turno, yo)}"
    }
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icono, contentDescription = null, tint = color)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    tarea.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (turno.estado == Estado.COMPLETADA) TextDecoration.LineThrough else null,
                )
                Text(
                    detalle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (turno.estado == Estado.PAUSADA) cs.tertiary else cs.onSurfaceVariant,
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                turno.quienes.take(3).forEach { Avatar(it) }
            }
        }
    }
}
