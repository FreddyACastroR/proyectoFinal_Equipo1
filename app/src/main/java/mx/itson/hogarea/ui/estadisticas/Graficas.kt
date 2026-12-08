package mx.itson.hogarea.ui.estadisticas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.ui.componentes.Avatar
import mx.itson.hogarea.ui.componentes.ordenDe
import mx.itson.hogarea.ui.theme.HogareaTheme
import mx.itson.hogarea.ui.theme.LocalTema
import mx.itson.hogarea.ui.theme.coloresGrafica
import mx.itson.hogarea.ui.theme.coloresGraficaOscuro
import kotlin.math.roundToInt

private val datosDeEjemplo = listOf(
    Persona("1", "Ángel Ruiz", "angel@correo.com") to 12,
    Persona("2", "Rubén Soto", "ruben@correo.com") to 9,
    Persona("3", "André Luna", "andre@correo.com") to 6,
    Persona("4", "Freddy Castro", "freddy@correo.com") to 3,
)

private fun cuantas(cantidad: Int): String = if (cantidad == 1) "1 completada" else "$cantidad completadas"

@Composable
internal fun colorDe(persona: Persona): Color {
    val paleta = if (LocalTema.current.oscuro) coloresGraficaOscuro else coloresGrafica
    return paleta[ordenDe(persona).mod(paleta.size)]
}

@Composable
internal fun TarjetaGrafica(titulo: String, subtitulo: String?, nota: String? = null, contenido: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                Text(titulo, style = MaterialTheme.typography.titleSmall)
                if (subtitulo != null) {
                    Text(subtitulo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (nota != null) {
                    Text(nota, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            contenido()
        }
    }
}

@Composable
internal fun SinDatos(texto: String = "Aún no hay tareas completadas en este periodo.") {
    Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
internal fun BarrasPorMiembro(datos: List<Pair<Persona, Int>>) {
    val cs = MaterialTheme.colorScheme
    val maximo = datos.maxOfOrNull { it.second } ?: 0
    if (maximo == 0) {
        SinDatos()
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        datos.forEach { (persona, cantidad) ->
            Row(
                Modifier.clearAndSetSemantics { contentDescription = "${persona.corto}: ${cuantas(cantidad)}" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(persona, tamano = 28.dp)
                Spacer(Modifier.width(8.dp))
                Text(
                    persona.corto,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(64.dp),
                )
                Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(cs.surfaceContainerHigh)) {
                    if (cantidad > 0) {
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(cantidad / maximo.toFloat())
                                .clip(RoundedCornerShape(4.dp))
                                .background(colorDe(persona)),
                        )
                    }
                }
                Text(
                    "$cantidad",
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(36.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BarraReparto(datos: List<Pair<Persona, Int>>) {
    val cs = MaterialTheme.colorScheme
    val total = datos.sumOf { it.second }
    if (total == 0) {
        SinDatos()
        return
    }
    val conTareas = datos.filter { it.second > 0 }
    val principales = conTareas.take(4)
    val otros = conTareas.drop(4).sumOf { it.second }
    val partes = principales.map { (persona, cantidad) -> Triple(persona.corto, cantidad, colorDe(persona)) } +
        if (otros > 0) listOf(Triple("Otros", otros, cs.outline)) else emptyList()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            Modifier.fillMaxWidth().height(18.dp).clip(RoundedCornerShape(4.dp)),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            partes.forEach { (_, cantidad, color) ->
                Box(Modifier.weight(cantidad.toFloat()).fillMaxHeight().background(color))
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            partes.forEach { (nombre, cantidad, color) ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                    Text(
                        "$nombre ${(cantidad * 100f / total).roundToInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
internal fun BarrasPorSemana(datos: List<Pair<String, Int>>) {
    val cs = MaterialTheme.colorScheme
    val maximo = datos.maxOfOrNull { it.second } ?: 0
    if (maximo == 0) {
        SinDatos()
        return
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        datos.forEach { (etiqueta, cantidad) ->
            Column(
                Modifier.weight(1f).clearAndSetSemantics { contentDescription = "Del $etiqueta: ${cuantas(cantidad)}" },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("$cantidad", style = MaterialTheme.typography.labelLarge)
                Box(Modifier.height(112.dp).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    Box(
                        Modifier
                            .fillMaxWidth(0.6f)
                            .fillMaxHeight((cantidad / maximo.toFloat()).coerceAtLeast(0.02f))
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(cs.primary),
                    )
                }
                Text(etiqueta, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun GraficasPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        val datos = datosDeEjemplo
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaGrafica("Tareas completadas por miembro", "Diciembre 2026") { BarrasPorMiembro(datos) }
            TarjetaGrafica("Reparto de tareas en el hogar", null) { BarraReparto(datos) }
            TarjetaGrafica("Completadas por semana", null) { BarrasPorSemana(listOf("1–7" to 12, "8–14" to 9, "15–21" to 14, "22–28" to 4)) }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, backgroundColor = 0xFF12131C)
@Composable
private fun GraficasOscuroPreview() {
    HogareaTheme(oscuro = true, onCambiarTema = {}) {
        val datos = datosDeEjemplo
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TarjetaGrafica("Tareas completadas por miembro", "Diciembre 2026") { BarrasPorMiembro(datos) }
            TarjetaGrafica("Reparto de tareas en el hogar", null) { BarraReparto(datos) }
        }
    }
}
