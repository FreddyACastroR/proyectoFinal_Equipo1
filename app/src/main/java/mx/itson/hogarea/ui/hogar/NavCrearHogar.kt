package mx.itson.hogarea.ui.hogar

import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.navigation
import mx.itson.hogarea.ui.navegacion.Rutas

private const val GRAFO_CREAR_HOGAR = "hogar/nuevo"

fun NavGraphBuilder.crearHogar(nav: NavController) {
    navigation(route = GRAFO_CREAR_HOGAR, startDestination = Rutas.CREAR_HOGAR) {
        composable(Rutas.CREAR_HOGAR) { entrada ->
            val dueno = remember(entrada) { nav.getBackStackEntry(GRAFO_CREAR_HOGAR) }
            val viewModel: CrearHogarViewModel = viewModel(dueno, factory = CrearHogarViewModel.Fabrica)
            CrearHogarRuta(
                onAtras = { nav.popBackStack() },
                onCreado = { nav.navigate(Rutas.HOGAR_CREADO) },
                viewModel = viewModel,
            )
        }
        composable(Rutas.HOGAR_CREADO) { entrada ->
            val dueno = remember(entrada) { nav.getBackStackEntry(GRAFO_CREAR_HOGAR) }
            val viewModel: CrearHogarViewModel = viewModel(dueno, factory = CrearHogarViewModel.Fabrica)
            HogarCreadoRuta(
                onIrATareas = { nav.navigate(Rutas.MIS_TAREAS) { popUpTo(nav.graph.id) { inclusive = true } } },
                viewModel = viewModel,
            )
        }
    }
}
