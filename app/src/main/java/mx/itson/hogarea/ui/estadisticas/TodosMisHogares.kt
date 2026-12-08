package mx.itson.hogarea.ui.estadisticas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.ui.theme.Exito
import mx.itson.hogarea.ui.theme.ExitoOscuro
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import mx.itson.hogarea.ui.theme.LocalTema

private const val TODOS = "Todos"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodosMisHogares(
    datos: TodosMisHogaresUi?,
    onHogar: (String) -> Unit,
    onMes: (Int) -> Unit,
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
            Filtro(Icons.Filled.Home, datos.hogar ?: TODOS, listOf(TODOS) + datos.hogares.map { it.nombre }) {
                onHogar(datos.hogares.getOrNull(it - 1)?.id.orEmpty())
            }
            Filtro(Icons.Filled.CalendarMonth, datos.mes, datos.meses, onMes)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Indicador("${datos.participas}", "Hogares donde participas", cs.primary, Modifier.weight(1f))
            Indicador("${datos.completadas}", "Completadas en total", verde, Modifier.weight(1f))
            Indicador(datos.noCompletadas?.let { "$it%" } ?: "—", "No completadas", cs.error, Modifier.weight(1f))
        }
        TarjetaGrafica(
            "Completadas por semana",
            "${datos.mes} · ${datos.hogar ?: "todos tus hogares"}",
        ) { BarrasPorSemana(datos.porSemana) }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Cumplimiento por hogar", style = MaterialTheme.typography.titleSmall)
                datos.cumplimientos.forEach { Cumplimiento(it.hogar, it.detalle, it.avance) }
            }
        }
    }
}

@Composable
private fun Cumplimiento(hogar: String, detalle: String, avance: Float) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row {
            Text(hogar, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Text(detalle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        LinearProgressIndicator(progress = { avance }, modifier = Modifier.fillMaxWidth())
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun TodosMisHogaresPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea { TodosMisHogares(todosDeEjemplo, onHogar = {}, onMes = {}, modifier = Modifier.fillMaxSize()) }
    }
}
