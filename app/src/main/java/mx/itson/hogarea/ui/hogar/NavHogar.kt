package mx.itson.hogarea.ui.hogar

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import mx.itson.hogarea.datos.Sesion
import mx.itson.hogarea.ui.inicio.FiltroTareas
import mx.itson.hogarea.ui.navegacion.Rutas

fun NavGraphBuilder.hogar(nav: NavController) {
    composable(Rutas.BIENVENIDA) {
        BienvenidaScreen(
            onCrear = { nav.navigate(Rutas.CREAR_HOGAR) },
            onUnirse = { nav.navigate(Rutas.UNIRSE) },
        )
    }
    composable(Rutas.UNIRSE) {
        UnirseScreen(
            onAtras = { nav.popBackStack() },
            onUnirme = { puedeEditar ->
                if (!puedeEditar) FiltroTareas.verHogar(Sesion.hogarActivo.id)
                nav.navigate(Rutas.MIS_TAREAS) { popUpTo(nav.graph.id) { inclusive = true } }
            },
        )
    }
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