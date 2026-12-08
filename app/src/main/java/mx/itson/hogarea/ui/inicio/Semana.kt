package mx.itson.hogarea.ui.inicio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.fechaLarga
import mx.itson.hogarea.dominio.reglas.letrasDia
import mx.itson.hogarea.dominio.reglas.lunesDe
import mx.itson.hogarea.dominio.reglas.nombreMes
import mx.itson.hogarea.dominio.reglas.tituloDia
import mx.itson.hogarea.ui.theme.HogareaTheme
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

private const val SEMANA_DE_HOY = 520

@Composable
fun rememberSemanas(): PagerState = rememberPagerState(initialPage = SEMANA_DE_HOY) { SEMANA_DE_HOY * 2 + 1 }

fun semanaDePagina(pagina: Int): Int = pagina - SEMANA_DE_HOY

fun fechaDeSemana(pagina: Int, diaDeSemana: Int, hoy: LocalDate): LocalDate =
    lunesDe(hoy).plusWeeks(semanaDePagina(pagina).toLong()).plusDays(diaDeSemana.toLong())

@Composable
fun Semana(
    semanas: PagerState,
    diaDeSemana: Int,
    onElegirDia: (Int) -> Unit,
    diasConTareas: Set<LocalDate>,
    modifier: Modifier = Modifier,
    hoy: LocalDate = fechaDeHoy(),
) {
    val alcance = rememberCoroutineScope()
    val seleccionado = fechaDeSemana(semanas.settledPage, diaDeSemana, hoy)

    Column(modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                nombreMes(YearMonth.from(seleccionado)),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            if (seleccionado != hoy) {
                TextButton(onClick = {
                    onElegirDia(hoy.dayOfWeek.value - 1)
                    alcance.launch { semanas.animateScrollToPage(SEMANA_DE_HOY) }
                }) { Text("Hoy") }
            }
            IconButton(onClick = { alcance.launch { semanas.animateScrollToPage(semanas.currentPage - 1) } }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Semana anterior")
            }
            IconButton(onClick = { alcance.launch { semanas.animateScrollToPage(semanas.currentPage + 1) } }) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Semana siguiente")
            }
        }
        HorizontalPager(state = semanas, modifier = Modifier.fillMaxWidth()) { pagina ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                letrasDia.forEachIndexed { i, letra ->
                    val fecha = fechaDeSemana(pagina, i, hoy)
                    DiaDeSemana(
                        letra = letra,
                        fecha = fecha,
                        elegido = i == diaDeSemana,
                        esHoy = fecha == hoy,
                        conTareas = fecha in diasConTareas,
                        onClick = {
                            onElegirDia(i)
                            if (pagina != semanas.currentPage) alcance.launch { semanas.animateScrollToPage(pagina) }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DiaDeSemana(
    letra: String,
    fecha: LocalDate,
    elegido: Boolean,
    esHoy: Boolean,
    conTareas: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = "Ver ${fechaLarga(fecha)}", onClick = onClick)
            .widthIn(min = 44.dp)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(letra, style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
        Box(
            Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (elegido) cs.primary else Color.Transparent)
                .border(1.5.dp, if (esHoy && !elegido) cs.primary else Color.Transparent, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "${fecha.dayOfMonth}",
                style = MaterialTheme.typography.titleMedium,
                color = when {
                    elegido -> cs.onPrimary
                    esHoy -> cs.primary
                    else -> cs.onSurface
                },
            )
        }
        Box(Modifier.size(5.dp).clip(CircleShape).background(if (conTareas) cs.primary else Color.Transparent))
    }
}

@Composable
fun ProgresoDelDia(titulo: String, completadas: Int, total: Int, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val avance = if (total == 0) 0f else completadas.toFloat() / total
    Card(modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(titulo, style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (total == 0) "Sin tareas este día" else "$completadas de $total tareas completadas",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                    )
                }
                Text("${(avance * 100).roundToInt()}%", style = MaterialTheme.typography.headlineSmall, color = cs.primary)
            }
            LinearProgressIndicator(progress = { avance }, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun SemanaPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        val hoy = fechaDeHoy()
        val semanas = rememberSemanas()
        var dia by remember { mutableIntStateOf(hoy.dayOfWeek.value - 1) }
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Semana(
                semanas = semanas,
                diaDeSemana = dia,
                onElegirDia = { dia = it },
                diasConTareas = setOf(lunesDe(hoy), lunesDe(hoy).plusDays(2), lunesDe(hoy).plusDays(5)),
                hoy = hoy,
            )
            ProgresoDelDia(tituloDia(fechaDeSemana(semanas.settledPage, dia, hoy), hoy), completadas = 3, total = 5)
        }
    }
}
