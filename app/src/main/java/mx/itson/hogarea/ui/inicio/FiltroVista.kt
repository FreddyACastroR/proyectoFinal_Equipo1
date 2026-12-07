package mx.itson.hogarea.ui.inicio

import mx.itson.hogarea.datos.Repositorio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.ui.theme.HogareaTheme

object FiltroTareas {
    var hogarId: String
        get() = Repositorio.filtroHogarId
        set(value) = Repositorio.contenedor.vistaTareas.elegirHogar(value)

    var todoElHogar: Boolean
        get() = Repositorio.filtroTodoElHogar
        set(value) = Repositorio.contenedor.vistaTareas.verTodoElHogar(value)

    fun verHogar(id: String) = Repositorio.contenedor.vistaTareas.verHogar(id)

    fun reiniciar() = Repositorio.contenedor.vistaTareas.reiniciar()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorVista(todoElHogar: Boolean, onCambiar: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        listOf("Mías", "Todo el hogar").forEachIndexed { i, texto ->
            SegmentedButton(
                selected = todoElHogar == (i == 1),
                onClick = { onCambiar(i == 1) },
                shape = SegmentedButtonDefaults.itemShape(index = i, count = 2),
            ) { Text(texto) }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun SelectorVistaPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        SelectorVista(todoElHogar = false, onCambiar = {}, modifier = Modifier.padding(16.dp))
    }
}
