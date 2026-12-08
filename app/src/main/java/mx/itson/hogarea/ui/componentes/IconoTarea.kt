package mx.itson.hogarea.ui.componentes

import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Countertops
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Dry
import androidx.compose.material.icons.filled.DryCleaning
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Iron
import androidx.compose.material.icons.filled.KingBed
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalCarWash
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.OutdoorGrill
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Window
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import mx.itson.hogarea.dominio.reglas.iconosTarea

private val imagenes: Map<String, ImageVector> = mapOf(
    "tarea" to Icons.Filled.TaskAlt,
    "escoba" to Icons.Filled.CleaningServices,
    "trastes" to Icons.Filled.Countertops,
    "estufa" to Icons.Filled.OutdoorGrill,
    "trapeador" to Icons.Filled.WaterDrop,
    "refri" to Icons.Filled.Kitchen,
    "comida" to Icons.Filled.Restaurant,
    "sacudir" to Icons.Filled.AutoAwesome,
    "ventana" to Icons.Filled.Window,
    "aspiradora" to Icons.Filled.Air,
    "bano" to Icons.Filled.Bathtub,
    "toalla" to Icons.Filled.DryCleaning,
    "espejo" to Icons.Filled.AutoFixHigh,
    "cama" to Icons.Filled.Bed,
    "sabanas" to Icons.Filled.KingBed,
    "ropero" to Icons.Filled.Checkroom,
    "basura" to Icons.Filled.Delete,
    "tendedero" to Icons.Filled.Dry,
    "plantas" to Icons.Filled.LocalFlorist,
    "pasto" to Icons.Filled.Grass,
    "mascota" to Icons.Filled.Pets,
    "lavadora" to Icons.Filled.LocalLaundryService,
    "doblar" to Icons.Filled.Layers,
    "plancha" to Icons.Filled.Iron,
    "carro" to Icons.Filled.LocalCarWash,
    "despensa" to Icons.Filled.ShoppingCart,
)

fun imagenDeTarea(icono: String): ImageVector = imagenes[icono] ?: Icons.Filled.TaskAlt

@Composable
fun IconoTarea(icono: String, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Icon(imagenDeTarea(icono), contentDescription = null, modifier = modifier, tint = tint)
}

@Preview(showBackground = true)
@Composable
private fun IconoTareaPreview() {
    MaterialTheme {
        Row { iconosTarea.take(8).forEach { IconoTarea(it) } }
    }
}
