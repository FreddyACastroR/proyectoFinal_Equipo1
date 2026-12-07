package mx.itson.hogarea.ui.hogar

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import mx.itson.hogarea.ui.navegacion.Rutas

fun NavGraphBuilder.crearHogar(nav: NavController) {
    composable(Rutas.CREAR_HOGAR) {
        CrearHogarScreen(
            onAtras = { nav.popBackStack() },
            onCrear = { nav.navigate(Rutas.HOGAR_CREADO) { popUpTo(Rutas.CREAR_HOGAR) { inclusive = true } } },
        )
    }
    composable(Rutas.HOGAR_CREADO) {
        HogarCreadoScreen(
            onIrATareas = { nav.navigate(Rutas.MIS_TAREAS) { popUpTo(nav.graph.id) { inclusive = true } } },
        )
    }
}
