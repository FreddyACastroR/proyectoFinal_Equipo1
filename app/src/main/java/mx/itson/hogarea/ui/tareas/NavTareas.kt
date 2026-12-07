package mx.itson.hogarea.ui.tareas

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import mx.itson.hogarea.ui.navegacion.Rutas


fun NavGraphBuilder.tareas(nav: NavController) {
    val conId = listOf(navArgument("id") { type = NavType.StringType })
    composable(Rutas.NUEVA_TAREA) {
        NuevaTareaScreen(
            id = null,
            onCancelar = { nav.popBackStack() },
            onSiguiente = { nav.navigate(Rutas.ASIGNAR_TAREA) },
        )
    }
    composable(Rutas.ASIGNAR_TAREA) {
        AsignarTareaScreen(
            id = null,
            onAtras = { nav.popBackStack() },
            onGuardar = { nav.popBackStack(Rutas.MIS_TAREAS, inclusive = false) },
        )
    }
    composable(Rutas.EDITAR_TAREA, arguments = conId) { entrada ->
        val id = entrada.arguments?.getString("id").orEmpty()
        NuevaTareaScreen(
            id = id,
            onCancelar = { nav.popBackStack() },
            onSiguiente = { nav.navigate(Rutas.editarAsignacion(id)) },
        )
    }
    composable(Rutas.EDITAR_ASIGNACION, arguments = conId) { entrada ->
        AsignarTareaScreen(
            id = entrada.arguments?.getString("id").orEmpty(),
            onAtras = { nav.popBackStack() },
            onGuardar = { nav.popBackStack(Rutas.DETALLE, inclusive = false) },
        )
    }
}