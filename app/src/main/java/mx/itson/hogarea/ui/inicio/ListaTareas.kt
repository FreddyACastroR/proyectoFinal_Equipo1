package mx.itson.hogarea.ui.inicio

import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.datos.Repositorio
import mx.itson.hogarea.datos.Sesion
import mx.itson.hogarea.dominio.modelo.Turno
import mx.itson.hogarea.ui.componentes.TarjetaTarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import java.time.LocalDate

@Composable
fun ListaTareas(
    turnos: List<Turno>,
    yo: Persona,
    onAbrir: (Turno) -> Unit,
    modifier: Modifier = Modifier,
    vacio: String = "No hay tareas para este día.",
    encabezado: LazyListScope.() -> Unit = {},
) {
    LazyColumn(
        modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
    ) {
        encabezado()
        if (turnos.isEmpty()) {
            item(key = "vacio") {
                Text(
                    vacio,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                )
            }
        }
        items(turnos, key = { it.tarea.id }) { turno ->
            TarjetaTarea(turno, yo, onClick = { onAbrir(turno) })
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ListaTareasPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        ListaTareas(Repositorio.turnosDel(fechaDeHoy()), Sesion.usuario, onAbrir = {})
    }
}
