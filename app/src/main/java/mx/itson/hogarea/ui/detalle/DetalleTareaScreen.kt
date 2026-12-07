package mx.itson.hogarea.ui.detalle

import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.datos.Repositorio
import mx.itson.hogarea.dominio.modelo.Turno
import mx.itson.hogarea.dominio.reglas.aQuienLeToca
import mx.itson.hogarea.dominio.reglas.enumerar
import mx.itson.hogarea.dominio.reglas.esDe
import mx.itson.hogarea.dominio.reglas.esRecurrente
import mx.itson.hogarea.dominio.reglas.fechaCorta
import mx.itson.hogarea.dominio.reglas.fechaLarga
import mx.itson.hogarea.dominio.reglas.porTurnos
import mx.itson.hogarea.dominio.reglas.proximas
import mx.itson.hogarea.dominio.reglas.textoDias
import mx.itson.hogarea.ui.componentes.Avatar
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetalleTareaScreen(
    turno: Turno,
    puedeEditar: Boolean,
    puedeCompletar: Boolean,
    onAtras: () -> Unit,
    onEditar: () -> Unit,
    onPausar: () -> Unit,
    onReanudar: () -> Unit,
    onEliminar: () -> Unit,
    onCompletar: () -> Unit,
    hoy: LocalDate = fechaDeHoy(),
) {
    val tarea = turno.tarea
    val hogar = Repositorio.hogar(tarea.hogarId)
    val cs = MaterialTheme.colorScheme
    val hasta = tarea.pausadaHasta
    val enPausa = hasta != null && hasta >= hoy
    val siguientes = if (tarea.porTurnos) proximas(tarea, turno.fecha.plusDays(1), tarea.asignados.size * 3) else emptyList()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            BarraSuperior("Detalle de la tarea", onAtras = onAtras) {
                if (puedeEditar) {
                    IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, contentDescription = "Editar tarea") }
                }
            }
        },
        bottomBar = {
            if (puedeCompletar) {
                Button(
                    onClick = onCompletar,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                        .height(48.dp),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Marcar como completada")
                }
            }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (turno.estado) {
                    Estado.PENDIENTE -> Etiqueta(Icons.Filled.Schedule, "Pendiente", cs.tertiaryContainer, cs.onTertiaryContainer)
                    Estado.PAUSADA -> Etiqueta(Icons.Filled.Pause, "Pausada", cs.surfaceContainerHighest, cs.onSurfaceVariant)
                    Estado.COMPLETADA -> Etiqueta(Icons.Filled.Check, "Completada", cs.primaryContainer, cs.onPrimaryContainer)
                }
                Etiqueta(Icons.Filled.Weekend, tarea.habitacion, cs.surfaceContainerHigh, cs.onSurface)
                Etiqueta(Icons.Filled.Home, tarea.hogar, cs.surfaceContainerHigh, cs.onSurface)
            }
            Text(tarea.nombre, style = MaterialTheme.typography.headlineMedium)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Descripción", style = MaterialTheme.typography.titleSmall)
                Text(
                    tarea.descripcion.ifEmpty { "Sin descripción" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = cs.onSurfaceVariant,
                )
            }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                Dato(Icons.Filled.CalendarToday, "Fecha", fechaLarga(turno.fecha))
                if (tarea.esRecurrente) Dato(Icons.Filled.DateRange, "Días", textoDias(tarea.dias))
                Dato(Icons.Filled.Repeat, "Recurrencia", tarea.recurrencia)
                Dato(Icons.Filled.Shuffle, "Reparto", tarea.reparto)
                Dato(Icons.Filled.Checklist, "Tipo", if (tarea.predeterminada) "Predeterminada" else "Propia")
            }
            when {
                turno.estado == Estado.COMPLETADA -> Aviso(
                    Icons.Filled.CheckCircle,
                    listOfNotNull(
                        turno.hecha?.let { "Se completó el ${fechaLarga(it.fecha).lowercase()}." },
                        turno.hecha?.takeIf { it.puntos > 0 && it.quienes.isNotEmpty() }?.let {
                            "+${it.puntos} puntos para ${enumerar(it.quienes.map { p -> p.corto })}."
                        },
                    ).joinToString(" "),
                )
                turno.estado == Estado.PAUSADA && hasta != null -> Aviso(
                    Icons.Filled.Pause,
                    "Está pausada hasta el ${fechaLarga(hasta).lowercase()}. Mientras tanto no cuenta como pendiente.",
                )
                turno.fecha > hoy -> Aviso(
                    Icons.Filled.Info,
                    "Se podrá completar a partir del ${fechaLarga(turno.fecha).lowercase()}.",
                )
            }
            Text("Asignados", style = MaterialTheme.typography.titleSmall)
            if (tarea.asignados.isEmpty()) {
                Text(
                    "Nadie la tiene asignada. Edita la tarea para elegir quién la hace.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = cs.onSurfaceVariant,
                )
            }
            tarea.asignados.forEach { persona ->
                val leToca = esDe(turno, persona)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(persona, tamano = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(persona.corto, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            textoAsignado(turno, persona, leToca, siguientes, hoy),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (leToca && tarea.porTurnos) cs.primary else cs.onSurfaceVariant,
                        )
                    }
                }
            }
            if (puedeEditar) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledTonalButton(
                        onClick = if (enPausa) onReanudar else onPausar,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(
                            if (enPausa) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(if (enPausa) "Reanudar" else "Pausar")
                    }
                    OutlinedButton(onClick = onEliminar, modifier = Modifier.weight(1f).height(48.dp)) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Eliminar")
                    }
                }
                Text(
                    "Solo quien administra el hogar o a quien le toca puede completar esta tarea. Eliminar pide tu huella.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            } else {
                Card(
                    colors = CardDefaults.cardColors(containerColor = cs.tertiaryContainer, contentColor = cs.onTertiaryContainer),
                ) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Filled.Visibility, contentDescription = null)
                        Text(
                            "En este hogar solo puedes ver las tareas y completar las que te tocan. Editar, pausar y eliminar le toca a ${hogar.creador.corto}, quien lo administra.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

private fun textoAsignado(turno: Turno, persona: Persona, leToca: Boolean, siguientes: List<LocalDate>, hoy: LocalDate): String {
    val tarea = turno.tarea
    return when {
        tarea.asignados.size == 1 -> "Asignada"
        !tarea.porTurnos -> "En equipo"
        leToca && turno.fecha == hoy -> "Turno de hoy"
        leToca -> "Turno del ${fechaCorta(turno.fecha)}"
        else -> siguientes.firstOrNull { dia -> aQuienLeToca(tarea, dia).any { it.id == persona.id } }
            ?.let { "Siguiente turno: ${fechaCorta(it)}" }
            ?: "Sin turno próximo"
    }
}

@Composable
private fun Aviso(icono: ImageVector, texto: String) {
    val cs = MaterialTheme.colorScheme
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icono, contentDescription = null, tint = cs.onSurfaceVariant)
            Text(texto, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        }
    }
}

@Composable
private fun Etiqueta(icono: ImageVector, texto: String, fondo: Color, color: Color) {
    Row(
        Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(fondo)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(texto, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

@Composable
private fun Dato(icono: ImageVector, etiqueta: String, valor: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(16.dp))
        Text(etiqueta, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(valor, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun DetalleTareaPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            DetalleTareaScreen(
                turno = Repositorio.turno(Repositorio.tareas.first(), fechaDeHoy()),
                puedeEditar = true,
                puedeCompletar = true,
                onAtras = {},
                onEditar = {},
                onPausar = {},
                onReanudar = {},
                onEliminar = {},
                onCompletar = {},
            )
        }
    }
}
