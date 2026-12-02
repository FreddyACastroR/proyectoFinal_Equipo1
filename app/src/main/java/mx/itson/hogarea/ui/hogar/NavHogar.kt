package mx.itson.hogarea.ui.hogar

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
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
            // Al unirse se limpia la pila: "atrás" ya no regresa al registro.
            // Si los miembros solo ven, se abre la vista de solo lectura de ese hogar.
            onUnirme = { puedeEditar ->
                val destino = if (puedeEditar) Rutas.MIS_TAREAS else Rutas.TAREAS_HOGAR
                nav.navigate(destino) { popUpTo(nav.graph.id) { inclusive = true } }
            },
        )
    }
    composable(Rutas.CREAR_HOGAR) {
        CrearHogarScreen(
            onAtras = { nav.popBackStack() },
            onCrear = { nav.navigate(Rutas.HOGAR_CREADO) },
        )
    }
    composable(Rutas.HOGAR_CREADO) {
        HogarCreadoScreen(
            onIrATareas = { nav.navigate(Rutas.MIS_TAREAS) { popUpTo(nav.graph.id) { inclusive = true } } },
        )
    }
}