package mx.itson.hogarea.ui.extras

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import mx.itson.hogarea.ui.navegacion.Rutas

fun NavGraphBuilder.notificaciones(nav: NavController) {
    composable(Rutas.NOTIFICACIONES) { NotificacionesScreen(onAtras = { nav.popBackStack() }) }
}
