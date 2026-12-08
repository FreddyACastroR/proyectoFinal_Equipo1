package mx.itson.hogarea.ui.extras

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.ui.componentes.Avatar
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.IconoTarea
import mx.itson.hogarea.ui.theme.EnExitoContenedor
import mx.itson.hogarea.ui.theme.ExitoContenedor
import mx.itson.hogarea.ui.theme.ExitoContenedorOscuro
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import mx.itson.hogarea.ui.theme.LocalTema
import java.time.LocalDate

@Composable
fun HistorialRuta(
    onAtras: () -> Unit,
    viewModel: HistorialViewModel = viewModel(factory = HistorialViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    HistorialScreen(estado = estado, onAtras = onAtras, onPeriodo = viewModel::elegirPeriodo)
}

@Composable
fun HistorialScreen(estado: HistorialUiState, onAtras: () -> Unit, onPeriodo: (PeriodoHistorial) -> Unit) {
    val cs = MaterialTheme.colorScheme

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BarraSuperior("Historial", onAtras = onAtras) },
    ) { padding ->
        LazyColumn(Modifier.padding(padding).fillMaxSize()) {
            item {
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PeriodoHistorial.entries.forEach { opcion ->
                        FilterChip(
                            selected = estado.periodo == opcion,
                            onClick = { onPeriodo(opcion) },
                            label = { Text(opcion.texto) },
                        )
                    }
                }
            }
            if (estado.dias.isEmpty()) {
                item {
                    Text(
                        "Aún no hay tareas completadas en este periodo.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
            estado.dias.forEach { dia ->
                item {
                    Text(
                        dia.etiqueta,
                        style = MaterialTheme.typography.titleSmall,
                        color = cs.primary,
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
                    )
                }
                items(dia.completadas) { completada -> FilaCompletada(completada) }
            }
        }
    }
}

@Composable
private fun FilaCompletada(c: Completada) {
    val cs = MaterialTheme.colorScheme
    val oscuro = LocalTema.current.oscuro
    ListItem(
        headlineContent = { Text(c.tarea) },
        supportingContent = { Text(c.detalle) },
        leadingContent = {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (oscuro) ExitoContenedorOscuro else ExitoContenedor),
                contentAlignment = Alignment.Center,
            ) {
                IconoTarea(
                    c.icono,
                    modifier = Modifier.size(20.dp),
                    tint = if (oscuro) ExitoContenedor else EnExitoContenedor,
                )
            }
        },
        trailingContent = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("+${c.puntos}", style = MaterialTheme.typography.labelLarge, color = cs.tertiary)
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    c.quienes.forEach { Avatar(it, tamano = 24.dp) }
                }
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

private val angel = Persona("1", "Ángel Ruiz", "angel@correo.com")
private val ruben = Persona("2", "Rubén Soto", "ruben@correo.com")

private val estadoDeEjemplo = HistorialUiState(
    dias = listOf(
        DiaDeHistorial(
            "Hoy · domingo 6",
            listOf(
                Completada("Barrer la sala", "Sala · Casa Nainari", listOf(angel), 10, LocalDate.of(2026, 12, 6), icono = "escoba"),
                Completada("Lavar los trastes", "Cocina · Casa Nainari", listOf(angel, ruben), 10, LocalDate.of(2026, 12, 6), icono = "trastes"),
            ),
        ),
        DiaDeHistorial(
            "Ayer · sábado 5",
            listOf(Completada("Sacar la basura", "Patio · Depa Obregón", listOf(ruben), 10, LocalDate.of(2026, 12, 5), icono = "basura")),
        ),
    ),
)

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun HistorialPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea { HistorialScreen(estado = estadoDeEjemplo, onAtras = {}, onPeriodo = {}) }
    }
}
