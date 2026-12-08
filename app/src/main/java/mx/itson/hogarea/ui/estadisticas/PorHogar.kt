package mx.itson.hogarea.ui.estadisticas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.unit.sp
import mx.itson.hogarea.dominio.reglas.enumerar
import mx.itson.hogarea.dominio.reglas.fechaCorta
import mx.itson.hogarea.ui.componentes.IconoTarea
import mx.itson.hogarea.ui.theme.Exito
import mx.itson.hogarea.ui.theme.ExitoOscuro
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import mx.itson.hogarea.ui.theme.LocalTema

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PorHogar(
    datos: PorHogarUi?,
    onHogar: (String) -> Unit,
    onGranularidad: (Int) -> Unit,
    onPeriodo: (Int) -> Unit,
    onVerTodas: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val verde = if (LocalTema.current.oscuro) ExitoOscuro else Exito
    if (datos == null) {
        SinHogar(modifier)
        return
    }

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Filtro(Icons.Filled.Home, datos.hogar, datos.hogares.map { it.nombre }) { onHogar(datos.hogares[it].id) }
            Filtro(Icons.Filled.CalendarMonth, datos.periodo, datos.periodos, onPeriodo)
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("Día", "Mes", "Año").forEachIndexed { i, texto ->
                SegmentedButton(
                    selected = datos.granularidad == i,
                    onClick = { onGranularidad(i) },
                    shape = SegmentedButtonDefaults.itemShape(index = i, count = 3),
                ) { Text(texto) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Indicador("${datos.completadas}", "Completadas", cs.primary, Modifier.weight(1f))
            Indicador("${datos.faltantes.size}", "No realizadas", cs.error, Modifier.weight(1f))
            Indicador(datos.cumplimiento?.let { "$it%" } ?: "—", "Cumplimiento", verde, Modifier.weight(1f))
        }
        TarjetaGrafica(
            "Tareas completadas por miembro",
            "${datos.periodo} · ${datos.hogar}",
            nota = if (datos.cuentanEnEquipo) "Una tarea en equipo cuenta para cada quien que la hizo." else null,
        ) { BarrasPorMiembro(datos.porMiembro) }
        TarjetaGrafica("Reparto de tareas en el hogar", null) { BarraReparto(datos.porMiembro) }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
            Row(
                Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Tareas no realizadas", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(vertical = 12.dp))
                if (datos.faltantes.size > 2) {
                    TextButton(onClick = onVerTodas) { Text(if (datos.verTodas) "Ver menos" else "Ver las ${datos.faltantes.size}") }
                }
            }
            if (datos.faltantes.isEmpty()) {
                Text(
                    "No quedó ninguna tarea sin hacer en este periodo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                )
            }
            (if (datos.verTodas) datos.faltantes else datos.faltantes.take(2)).forEach { faltante ->
                ListItem(
                    headlineContent = { Text(faltante.tarea.nombre) },
                    supportingContent = {
                        Text("${enumerar(faltante.quienes.map { it.corto }).ifEmpty { "Sin asignar" }} · ${fechaCorta(faltante.fecha)}")
                    },
                    leadingContent = { IconoTarea(faltante.tarea.icono, tint = cs.onSurfaceVariant) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                )
            }
        }
    }
}

@Composable
internal fun SinHogar(modifier: Modifier = Modifier) {
    Box(modifier.padding(24.dp), contentAlignment = Alignment.Center) {
        Text(
            "Cuando pertenezcas a un hogar, aquí verás sus estadísticas.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun Filtro(icono: ImageVector, valor: String, opciones: List<String>, onElegir: (Int) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { abierto = true }, contentPadding = PaddingValues(horizontal = 12.dp)) {
            Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(valor)
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEachIndexed { i, opcion ->
                DropdownMenuItem(
                    text = { Text(opcion) },
                    onClick = {
                        onElegir(i)
                        abierto = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun Indicador(valor: String, texto: String, color: Color, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 16.dp)) {
            Text(valor, style = MaterialTheme.typography.headlineSmall, color = color)
            Text(
                texto,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun PorHogarPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            PorHogar(porHogarDeEjemplo, onHogar = {}, onGranularidad = {}, onPeriodo = {}, onVerTodas = {}, modifier = Modifier.fillMaxSize())
        }
    }
}
