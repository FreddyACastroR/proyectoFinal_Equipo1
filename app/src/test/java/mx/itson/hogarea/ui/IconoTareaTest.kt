package mx.itson.hogarea.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.TaskAlt
import mx.itson.hogarea.dominio.reglas.catalogoPredeterminadas
import mx.itson.hogarea.dominio.reglas.iconosTarea
import mx.itson.hogarea.ui.componentes.imagenDeTarea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Test

class IconoTareaTest {
    @Test
    fun cadaClaveDelCatalogoTieneSuImagenPropia() {
        iconosTarea.filter { it != "tarea" }.forEach { assertNotEquals(it, Icons.Filled.TaskAlt, imagenDeTarea(it)) }
        assertEquals(iconosTarea.size, iconosTarea.map { imagenDeTarea(it) }.distinct().size)
    }

    @Test
    fun barrerSiempreEsLaMismaEscoba() {
        catalogoPredeterminadas.filter { it.nombre.startsWith("Barrer") }
            .forEach { assertSame(Icons.Filled.CleaningServices, imagenDeTarea(it.icono)) }
        assertSame(Icons.Filled.TaskAlt, imagenDeTarea("desconocido"))
    }
}
