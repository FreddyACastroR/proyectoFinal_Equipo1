package mx.itson.hogarea.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.modelo.Turno
import mx.itson.hogarea.dominio.reglas.atrasadaHasta
import mx.itson.hogarea.dominio.reglas.fechaCorta
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.lugarDe
import mx.itson.hogarea.dominio.reglas.textoAtrasada
import mx.itson.hogarea.dominio.reglas.textoTurno
import mx.itson.hogarea.ui.theme.HogareaTheme
import java.time.LocalDate

@Composable
fun TarjetaTarea(
    turno: Turno,
    yo: Persona,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hoy: LocalDate = fechaDeHoy(),
) {
    val cs = MaterialTheme.colorScheme
    val tarea = turno.tarea
    val hasta = tarea.pausadaHasta
    val detalle = if (turno.estado == Estado.PAUSADA && hasta != null) {
        "Pausada hasta el ${fechaCorta(hasta)}"
    } else {
        "${lugarDe(tarea)} · ${textoTurno(turno, yo)}"
    }
    val atrasada = if (turno.estado == Estado.PENDIENTE) atrasadaHasta(tarea, turno.fecha, hoy)?.let(::textoAtrasada) else null
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(cs.secondaryContainer), contentAlignment = Alignment.Center) {
                IconoTarea(tarea.icono, Modifier.size(22.dp), tint = cs.onSecondaryContainer)
            }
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
                if (atrasada != null) {
                    Text(atrasada, style = MaterialTheme.typography.bodySmall, color = cs.tertiary)
                }
            }
            Spacer(Modifier.width(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                turno.quienes.take(3).forEach { Avatar(it) }
            }
            when (turno.estado) {
                Estado.COMPLETADA -> Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = "Completada",
                    tint = cs.primary,
                    modifier = Modifier.padding(start = 8.dp).size(20.dp),
                )
                Estado.PAUSADA -> Icon(
                    Icons.Filled.Pause,
                    contentDescription = "Pausada",
                    tint = cs.tertiary,
                    modifier = Modifier.padding(start = 8.dp).size(20.dp),
                )
                Estado.PENDIENTE -> Unit
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun TarjetaTareaPreview() {
    val angel = Persona("angel", "Ángel López", "angel@correo.com")
    val dia = LocalDate.of(2026, 12, 7)
    val tarea = Tarea(
        id = "t1",
        nombre = "Lavar los trastes",
        hogar = "Casa Nainari",
        habitacion = "Cocina",
        asignados = listOf(angel),
        dias = setOf(0),
        pausadaHasta = dia.plusDays(3),
        icono = "trastes",
    )
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Estado.entries.forEach { estado -> TarjetaTarea(Turno(tarea, dia, listOf(angel), estado), angel, onClick = {}) }
        }
    }
}
