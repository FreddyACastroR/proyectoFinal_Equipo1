package mx.itson.hogarea.ui.estadisticas

import androidx.compose.runtime.mutableStateOf
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.datos.Repositorio
import mx.itson.hogarea.dominio.reglas.completadasEn
import mx.itson.hogarea.dominio.reglas.cumplimiento
import mx.itson.hogarea.dominio.reglas.faltantesEn
import mx.itson.hogarea.dominio.reglas.periodos
import mx.itson.hogarea.dominio.reglas.porSemana
import mx.itson.hogarea.ui.theme.Exito
import mx.itson.hogarea.ui.theme.ExitoOscuro
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import mx.itson.hogarea.ui.theme.LocalTema
import java.time.LocalDate

private const val TODOS = "Todos"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodosMisHogares(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val verde = if (LocalTema.current.oscuro) ExitoOscuro else Exito
    val hogares = Repositorio.hogares
    var hogarId by rememberSaveable { mutableStateOf("") }
    var elegido by rememberSaveable { mutableIntStateOf(0) }
    if (hogares.isEmpty()) {
        SinHogar(modifier)
        return
    }

    val unico = hogares.firstOrNull { it.id == hogarId }
    val vistos = if (unico != null) listOf(unico) else hogares
    val ids = vistos.map { it.id }.toSet()
    val hoy = fechaDeHoy()
    val historial = Repositorio.historial
    val meses = periodos(1, historial, hoy)
    val mes = meses.getOrElse(elegido) { meses.first() }
    val completadas = completadasEn(historial, mes, ids)
    val faltantes = faltantesEn(Repositorio.tareas, historial, mes, ids, hoy)
    val hayDatos = completadas.isNotEmpty() || faltantes.isNotEmpty()

    Column(
        modifier
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Filtro(Icons.Filled.Home, unico?.nombre ?: TODOS, listOf(TODOS) + hogares.map { it.nombre }) {
                hogarId = hogares.getOrNull(it - 1)?.id.orEmpty()
            }
            Filtro(Icons.Filled.CalendarMonth, mes.etiqueta, meses.map { it.etiqueta }) { elegido = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Indicador("${hogares.size}", "Hogares donde participas", cs.primary, Modifier.weight(1f))
            Indicador("${completadas.size}", "Completadas en total", verde, Modifier.weight(1f))
            Indicador(
                if (hayDatos) "${100 - cumplimiento(completadas.size, faltantes.size)}%" else "—",
                "No completadas",
                cs.error,
                Modifier.weight(1f),
            )
        }
        TarjetaGrafica(
            "Completadas por semana",
            "${mes.etiqueta} · ${unico?.nombre ?: "todos tus hogares"}",
        ) { BarrasPorSemana(porSemana(completadas, mes)) }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Cumplimiento por hogar", style = MaterialTheme.typography.titleSmall)
                vistos.forEach { hogar ->
                    val hechas = completadas.count { it.hogarId == hogar.id }
                    val sinHacer = faltantes.count { it.tarea.hogarId == hogar.id }
                    val porcentaje = cumplimiento(hechas, sinHacer)
                    Cumplimiento(
                        hogar.nombre,
                        if (hechas + sinHacer == 0) "Sin tareas este mes" else "$hechas completadas · $porcentaje%",
                        porcentaje / 100f,
                    )
                }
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
        FondoHogarea { TodosMisHogares(Modifier.fillMaxSize()) }
    }
}
