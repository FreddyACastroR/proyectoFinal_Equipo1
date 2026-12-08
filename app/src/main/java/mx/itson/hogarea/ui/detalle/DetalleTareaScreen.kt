package mx.itson.hogarea.ui.detalle

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.modelo.Turno
import mx.itson.hogarea.dominio.reglas.aQuienLeToca
import mx.itson.hogarea.dominio.reglas.enumerar
import mx.itson.hogarea.dominio.reglas.esDe
import mx.itson.hogarea.dominio.reglas.esRecurrente
import mx.itson.hogarea.dominio.reglas.fechaCorta
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.fechaLarga
import mx.itson.hogarea.dominio.reglas.porTurnos
import mx.itson.hogarea.dominio.reglas.proximas
import mx.itson.hogarea.dominio.reglas.textoDias
import mx.itson.hogarea.dominio.reglas.turnoDe
import mx.itson.hogarea.ui.componentes.Avatar
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.IconoTarea
import mx.itson.hogarea.ui.componentes.rememberMensajes
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetalleTareaScreen(
    estado: DetalleTareaUiState,
    onAtras: () -> Unit,
    onEditar: () -> Unit,
    onPausar: () -> Unit,
    onReanudar: () -> Unit,
    onEliminar: () -> Unit,
    onCompletar: () -> Unit,
    onDesmarcar: () -> Unit,
    onMensajeVisto: () -> Unit,
) {
    val turno = estado.turno
    if (turno == null) {
        if (!estado.cargando && !estado.enviando) TareaNoDisponible(onAtras)
        return
    }
    val tarea = turno.tarea
    val hoy = estado.hoy
    val puedeEditar = estado.puedeEditar
    val enPausa = estado.enPausa
    val cs = MaterialTheme.colorScheme
    val siguientes = if (tarea.porTurnos) proximas(tarea, turno.fecha.plusDays(1), tarea.asignados.size * 3) else emptyList()
    val mensajes = rememberMensajes(estado.mensaje, onMensajeVisto)

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(mensajes) },
        topBar = {
            BarraSuperior("Detalle de la tarea", onAtras = onAtras) {
                if (puedeEditar) {
                    IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, contentDescription = "Editar tarea") }
                }
            }
        },
        bottomBar = {
            when {
                turno.estado != Estado.COMPLETADA -> BotonConMotivo(
                    texto = "Marcar como completada",
                    icono = Icons.Filled.Check,
                    habilitado = estado.puedeCompletar && !estado.enviando,
                    esperando = estado.enCurso == AccionDetalle.COMPLETAR,
                    motivo = estado.motivoCompletar,
                    onClick = onCompletar,
                )
                estado.muestraDesmarcar -> BotonConMotivo(
                    texto = "Desmarcar",
                    icono = Icons.AutoMirrored.Filled.Undo,
                    habilitado = estado.puedeDesmarcar && !estado.enviando,
                    esperando = estado.enCurso == AccionDetalle.DESMARCAR,
                    motivo = estado.motivoDesmarcar,
                    onClick = onDesmarcar,
                    secundario = true,
                )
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
                    Estado.PENDIENTE -> Etiqueta(
                        Icons.Filled.Schedule,
                        if (estado.atrasada.isEmpty()) "Pendiente" else "Atrasada",
                        cs.tertiaryContainer,
                        cs.onTertiaryContainer,
                    )
                    Estado.PAUSADA -> Etiqueta(Icons.Filled.Pause, "Pausada", cs.surfaceContainerHighest, cs.onSurfaceVariant)
                    Estado.COMPLETADA -> Etiqueta(Icons.Filled.Check, "Completada", cs.primaryContainer, cs.onPrimaryContainer)
                }
                Etiqueta(Icons.Filled.Weekend, tarea.habitacion, cs.surfaceContainerHigh, cs.onSurface)
                Etiqueta(Icons.Filled.Home, tarea.hogar, cs.surfaceContainerHigh, cs.onSurface)
            }
            if (estado.atrasada.isNotEmpty()) {
                Text(estado.atrasada, style = MaterialTheme.typography.bodyMedium, color = cs.tertiary)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(cs.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    IconoTarea(tarea.icono, tint = cs.onPrimaryContainer)
                }
                Text(tarea.nombre, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            }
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
                Dato(Icons.Filled.Checklist, "Tipo", if (tarea.predeterminada) "Predeterminada de ${tarea.habitacion}" else "Propia")
            }
            when (turno.estado) {
                Estado.COMPLETADA -> turno.hecha?.let { Aviso(Icons.Filled.CheckCircle, textoCompletada(it, estado.completadaPor)) }
                Estado.PAUSADA -> Aviso(Icons.Filled.Pause, "Mientras esté pausada no cuenta como pendiente.")
                Estado.PENDIENTE -> Unit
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
            if (estado.puedeAdministrar) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    FilledTonalButton(
                        onClick = if (enPausa) onReanudar else onPausar,
                        enabled = !estado.enviando,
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
                    OutlinedButton(
                        onClick = onEliminar,
                        enabled = !estado.enviando,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Eliminar")
                    }
                }
                Text(
                    "Solo un administrador del hogar o a quien le toca puede completar esta tarea. Eliminar pide tu huella.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            } else {
                val quien = "un administrador del hogar${textoAdministradores(estado.administradores)}"
                Card(
                    colors = CardDefaults.cardColors(containerColor = cs.tertiaryContainer, contentColor = cs.onTertiaryContainer),
                ) {
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Filled.Visibility, contentDescription = null)
                        Text(
                            if (puedeEditar) {
                                "Puedes editar esta tarea y completar las que te tocan. Pausarla o eliminarla le toca a $quien."
                            } else {
                                "En este hogar solo puedes ver las tareas y completar las que te tocan. " +
                                    "Editar, pausar y eliminar le toca a $quien."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}

private fun textoCompletada(hecha: Completada, completadaPor: String): String {
    val fecha = fechaLarga(hecha.fecha).lowercase()
    return listOfNotNull(
        if (completadaPor.isEmpty()) "Se completó el $fecha." else "Lo completó $completadaPor el $fecha.",
        hecha.takeIf { it.puntos > 0 && it.quienes.isNotEmpty() }?.let {
            "+${it.puntos} puntos para ${enumerar(it.quienes.map { p -> p.corto })}."
        },
    ).joinToString(" ")
}

private fun textoAdministradores(nombres: List<String>): String = if (nombres.isEmpty()) "" else ": ${enumerar(nombres)}"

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
private fun BotonConMotivo(
    texto: String,
    icono: ImageVector,
    habilitado: Boolean,
    esperando: Boolean,
    motivo: String,
    onClick: () -> Unit,
    secundario: Boolean = false,
) {
    val contenido: @Composable () -> Unit = {
        if (esperando) {
            CircularProgressIndicator(Modifier.size(18.dp), color = LocalContentColor.current, strokeWidth = 2.dp)
        } else {
            Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(texto)
    }
    Column(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val tamano = Modifier.fillMaxWidth().height(48.dp)
        if (secundario) {
            OutlinedButton(onClick = onClick, enabled = habilitado, modifier = tamano) { contenido() }
        } else {
            Button(onClick = onClick, enabled = habilitado, modifier = tamano) { contenido() }
        }
        if (motivo.isNotEmpty()) {
            Text(
                motivo,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TareaNoDisponible(onAtras: () -> Unit) {
    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BarraSuperior("Detalle de la tarea", onAtras = onAtras) },
    ) { padding ->
        Text(
            "Esta tarea ya no existe.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(padding).fillMaxWidth().padding(24.dp),
        )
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

private fun estadoDeEjemplo(completada: Boolean): DetalleTareaUiState {
    val hoy = fechaDeHoy()
    val angel = Persona("angel", "Ángel Soto", "angel@correo.com")
    val ruben = Persona("ruben", "Rubén Díaz", "ruben@correo.com")
    val tarea = Tarea(
        id = "t1",
        nombre = "Barrer la sala",
        hogar = "Casa Nainari",
        habitacion = "Sala",
        asignados = listOf(angel, ruben),
        descripcion = "Barrer y recoger lo que esté en el piso.",
        reparto = "Dividir días · al azar",
        predeterminada = true,
        dias = setOf(0, 2, 4),
        fechaInicio = hoy.minusWeeks(2),
        hogarId = "h1",
        icono = "escoba",
    )
    val hecha = Completada("Barrer la sala", "Sala · Casa Nainari", listOf(angel), 10, hoy, "h1", "t1", hoy, "escoba", "angel")
    return DetalleTareaUiState(
        cargando = false,
        turno = turnoDe(tarea, hoy, hecha.takeIf { completada }),
        hoy = hoy,
        puedeEditar = !completada,
        puedeAdministrar = !completada,
        administradores = listOf("Ángel"),
        motivoCompletar = if (completada) "" else "Se podrá completar a partir del ${fechaLarga(hoy.plusDays(1)).lowercase()}.",
        completadaPor = if (completada) "Ángel" else "",
        muestraDesmarcar = completada,
        puedeDesmarcar = completada,
    )
}

@Composable
private fun DetalleTareaEjemplo(completada: Boolean) {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            DetalleTareaScreen(
                estado = estadoDeEjemplo(completada),
                onAtras = {},
                onEditar = {},
                onPausar = {},
                onReanudar = {},
                onEliminar = {},
                onCompletar = {},
                onDesmarcar = {},
                onMensajeVisto = {},
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun DetalleTareaPreview() {
    DetalleTareaEjemplo(completada = false)
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun DetalleTareaCompletadaPreview() {
    DetalleTareaEjemplo(completada = true)
}
