package mx.itson.hogarea.ui.tareas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navigation
import mx.itson.hogarea.ui.navegacion.Rutas

private const val GRAFO_NUEVA_TAREA = "tarea/flujo/nueva"
private const val GRAFO_EDITAR_TAREA = "tarea/flujo/editar"

fun NavGraphBuilder.tareas(nav: NavController) {
    val conId = listOf(navArgument(FormularioTareaViewModel.ARGUMENTO_ID) { type = NavType.StringType })
    navigation(route = GRAFO_NUEVA_TAREA, startDestination = Rutas.NUEVA_TAREA) {
        composable(Rutas.NUEVA_TAREA) { entrada ->
            NuevaTareaRuta(
                onCancelar = { nav.popBackStack() },
                onSiguiente = { nav.navigate(Rutas.ASIGNAR_TAREA) },
                viewModel = formularioDe(nav, entrada, GRAFO_NUEVA_TAREA),
            )
        }
        composable(Rutas.ASIGNAR_TAREA) { entrada ->
            AsignarTareaRuta(
                onAtras = { nav.popBackStack() },
                onGuardada = { nav.popBackStack(Rutas.MIS_TAREAS, inclusive = false) },
                viewModel = formularioDe(nav, entrada, GRAFO_NUEVA_TAREA),
            )
        }
    }
    navigation(route = GRAFO_EDITAR_TAREA, startDestination = Rutas.EDITAR_TAREA) {
        composable(Rutas.EDITAR_TAREA, arguments = conId) { entrada ->
            val id = entrada.arguments?.getString(FormularioTareaViewModel.ARGUMENTO_ID).orEmpty()
            NuevaTareaRuta(
                onCancelar = { nav.popBackStack() },
                onSiguiente = { nav.navigate(Rutas.editarAsignacion(id)) },
                viewModel = formularioDe(nav, entrada, GRAFO_EDITAR_TAREA),
            )
        }
        composable(Rutas.EDITAR_ASIGNACION, arguments = conId) { entrada ->
            AsignarTareaRuta(
                onAtras = { nav.popBackStack() },
                onGuardada = { nav.popBackStack(Rutas.DETALLE, inclusive = false) },
                viewModel = formularioDe(nav, entrada, GRAFO_EDITAR_TAREA),
            )
        }
    }
}

@Composable
private fun formularioDe(nav: NavController, entrada: NavBackStackEntry, grafo: String): FormularioTareaViewModel {
    val dueno = remember(entrada) { nav.getBackStackEntry(grafo) }
    return viewModel(dueno, factory = FormularioTareaViewModel.Fabrica)
}
