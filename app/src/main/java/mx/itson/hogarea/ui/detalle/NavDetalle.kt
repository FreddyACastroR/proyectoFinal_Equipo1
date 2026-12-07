package mx.itson.hogarea.ui.detalle

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import mx.itson.hogarea.ui.navegacion.Rutas
import java.time.LocalDate

fun NavGraphBuilder.detalle(nav: NavController) {
    composable(
        Rutas.DETALLE,
        arguments = listOf(
            navArgument("id") { type = NavType.StringType },
            navArgument("fecha") { type = NavType.LongType; defaultValue = -1L },
        ),
    ) { entrada ->
        val id = entrada.arguments?.getString("id").orEmpty()
        val dia = entrada.arguments?.getLong("fecha")?.takeIf { it >= 0 }?.let { LocalDate.ofEpochDay(it) }
        DetalleTarea(
            id = id,
            fecha = dia,
            onAtras = { nav.popBackStack() },
            onEditar = { nav.navigate(Rutas.editarTarea(id)) },
        )
    }
}
