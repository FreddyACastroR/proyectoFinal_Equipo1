package mx.itson.hogarea.ui.detalle

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import mx.itson.hogarea.ui.navegacion.Rutas

fun NavGraphBuilder.detalle(nav: NavController) {
    composable(
        Rutas.DETALLE,
        arguments = listOf(
            navArgument(DetalleTareaViewModel.ARGUMENTO_ID) { type = NavType.StringType },
            navArgument(DetalleTareaViewModel.ARGUMENTO_FECHA) { type = NavType.LongType; defaultValue = -1L },
        ),
    ) { entrada ->
        val id = entrada.arguments?.getString(DetalleTareaViewModel.ARGUMENTO_ID).orEmpty()
        DetalleTareaRuta(
            onAtras = { nav.popBackStack() },
            onEditar = { nav.navigate(Rutas.editarTarea(id)) },
        )
    }
}
