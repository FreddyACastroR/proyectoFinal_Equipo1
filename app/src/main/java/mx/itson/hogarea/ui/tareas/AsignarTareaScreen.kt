package mx.itson.hogarea.ui.tareas

import mx.itson.hogarea.dominio.reglas.ICONO_TAREA
import mx.itson.hogarea.dominio.reglas.iconoDePredeterminada
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.dominio.reglas.DIVIDIR_AL_AZAR
import mx.itson.hogarea.dominio.reglas.DIVIDIR_MANUAL
import mx.itson.hogarea.dominio.reglas.EN_EQUIPO
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.datos.Repositorio
import mx.itson.hogarea.dominio.reglas.SOLO_UNA_PERSONA
import mx.itson.hogarea.datos.Sesion
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.reglas.aQuienLeToca
import mx.itson.hogarea.dominio.reglas.fechaCorta
import mx.itson.hogarea.dominio.reglas.porTurnos
import mx.itson.hogarea.dominio.reglas.proximas
import mx.itson.hogarea.ui.componentes.Avatar
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsignarTareaScreen(id: String?, onAtras: () -> Unit, onGuardar: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val original = remember(id) { id?.let { Repositorio.tarea(it) } }
    val editar = original != null
    val borrador = BorradorTarea
    val hogar = Repositorio.hogar(original?.hogarId ?: borrador.hogarId).takeIf { it.id.isNotEmpty() } ?: Sesion.hogarActivo
    val hoy = fechaDeHoy()
    val recurrente = borrador.dias.isNotEmpty()
    val elegidos = remember { mutableStateListOf<Persona>().apply { addAll(original?.asignados ?: listOf(Sesion.usuario)) } }
    var porTurnos by rememberSaveable { mutableStateOf(original?.reparto?.startsWith(EN_EQUIPO) != true) }
    var alAzar by rememberSaveable { mutableStateOf(original?.reparto == DIVIDIR_AL_AZAR) }

    val reparto = when {
        elegidos.size <= 1 -> SOLO_UNA_PERSONA
        recurrente && porTurnos -> if (alAzar) DIVIDIR_AL_AZAR else DIVIDIR_MANUAL
        else -> EN_EQUIPO
    }
    val nueva = Tarea(
        id = original?.id.orEmpty(),
        nombre = borrador.nombre,
        hogar = hogar.nombre,
        habitacion = borrador.habitacion,
        asignados = elegidos.toList(),
        descripcion = borrador.descripcion,
        recurrencia = borrador.recurrencia,
        reparto = reparto,
        predeterminada = borrador.predeterminada,
        icono = if (borrador.predeterminada) iconoDePredeterminada(borrador.nombre) else original?.icono ?: ICONO_TAREA,
        dias = borrador.dias,
        fecha = borrador.fecha,
        fechaInicio = hoy,
        pausadaDesde = original?.pausadaDesde,
        pausadaHasta = original?.pausadaHasta,
        hogarId = hogar.id,
    )
    val mismosTurnos = original != null && original.dias == nueva.dias && original.fecha == nueva.fecha &&
        original.recurrencia == nueva.recurrencia && original.reparto == nueva.reparto &&
        original.asignados.map { it.id } == nueva.asignados.map { it.id }
    val tarea = if (mismosTurnos) nueva.copy(fechaInicio = original?.fechaInicio ?: hoy) else nueva
    val proximos = if (tarea.porTurnos) proximas(tarea, hoy, 4) else emptyList()

    fun revolver() {
        val antes = elegidos.toList()
        var despues = antes.shuffled()
        var intentos = 0
        while (despues == antes && antes.size > 1 && intentos < 10) {
            despues = antes.shuffled()
            intentos++
        }
        elegidos.clear()
        elegidos.addAll(despues)
    }

    fun mover(posicion: Int, pasos: Int) {
        val destino = posicion + pasos
        if (destino !in elegidos.indices) return
        val persona = elegidos.removeAt(posicion)
        elegidos.add(destino, persona)
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column {
                BarraSuperior(if (editar) "Editar tarea" else "Nueva tarea", onAtras = onAtras)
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
                textoDer = if (editar) "Guardar cambios" else "Guardar tarea",
                onDer = {
                    Repositorio.guardarTarea(tarea)
                    onGuardar()
                },
                derHabilitado = elegidos.isNotEmpty() && borrador.nombre.isNotBlank(),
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
            hogar.personas.chunked(2).forEach { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fila.forEach { persona ->
                        val marcado = elegidos.any { it.id == persona.id }
                        val alternar = {
                            if (marcado) elegidos.removeAll { it.id == persona.id } else elegidos.add(persona)
                            Unit
                        }
                        Card(
                            onClick = alternar,
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(
                                containerColor = if (marcado) cs.secondaryContainer else cs.surfaceContainerLow,
                            ),
                        ) {
                            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Avatar(persona)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(persona.corto, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (persona.id == hogar.creador.id) "Administrador" else Repositorio.rolDe(hogar, persona),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant,
                                    )
                                }
                                Checkbox(checked = marcado, onCheckedChange = { alternar() })
                            }
                        }
                    }
                    if (fila.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            if (elegidos.size > 1 && !recurrente) {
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
            if (elegidos.size > 1 && recurrente) {
                Text("¿Cómo se reparten?", style = MaterialTheme.typography.titleSmall)
                OpcionReparto("En equipo", "Todos la hacen juntos el mismo día.", !porTurnos) { porTurnos = false }
                OpcionReparto("Dividir días (turnos)", "Se turnan: cada vez le toca a uno.", porTurnos) { porTurnos = true }
            }
            if (tarea.porTurnos) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Orden de los turnos", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    if (alAzar) {
                        TextButton(onClick = { revolver() }) {
                            Icon(Icons.Filled.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Sortear de nuevo")
                        }
                    }
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("Manual", "Al azar").forEachIndexed { i, texto ->
                        SegmentedButton(
                            selected = alAzar == (i == 1),
                            onClick = {
                                if (i == 1 && !alAzar) revolver()
                                alAzar = i == 1
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = i, count = 2),
                        ) { Text(texto) }
                    }
                }
                Text(
                    if (alAzar) "El orden se sorteó. Puedes sortear de nuevo." else "Va en el orden en que marcaste a cada persona. Usa las flechas para cambiarlo.",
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
                            if (!alAzar) {
                                IconButton(onClick = { mover(i, -1) }, enabled = i > 0) {
                                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "Subir a ${persona.corto}")
                                }
                                IconButton(onClick = { mover(i, 1) }, enabled = i < elegidos.lastIndex) {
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
                    proximos.forEach { dia ->
                        val persona = aQuienLeToca(tarea, dia).firstOrNull() ?: return@forEach
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                if (dia == hoy) "Hoy" else fechaCorta(dia),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.width(104.dp),
                            )
                            Avatar(persona)
                            Spacer(Modifier.width(12.dp))
                            Text(persona.corto, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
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

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun AsignarTareaPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea { AsignarTareaScreen(id = null, onAtras = {}, onGuardar = {}) }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun AsignarTareaOscuroPreview() {
    HogareaTheme(oscuro = true, onCambiarTema = {}) {
        FondoHogarea { AsignarTareaScreen(id = null, onAtras = {}, onGuardar = {}) }
    }
}
