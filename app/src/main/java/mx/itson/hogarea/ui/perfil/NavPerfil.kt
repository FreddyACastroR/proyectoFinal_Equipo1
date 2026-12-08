package mx.itson.hogarea.ui.perfil

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import mx.itson.hogarea.ui.navegacion.Rutas
import mx.itson.hogarea.ui.navegacion.irAPestana

fun NavGraphBuilder.perfil(nav: NavController) {
    composable(Rutas.PERFIL) {
        PerfilRuta(
            onIrPestana = nav::irAPestana,
            onVerHogar = { nav.navigate(Rutas.CONFIG_HOGAR) { launchSingleTop = true } },
            onEditar = { nav.navigate(Rutas.EDITAR_PERFIL) },
            onSesionCerrada = { nav.navigate(Rutas.LOGIN) { popUpTo(nav.graph.id) { inclusive = true } } },
            onPuntos = { nav.navigate(Rutas.PUNTOS) },
            onCrearHogar = { nav.navigate(Rutas.CREAR_HOGAR) },
            onUnirse = { nav.navigate(Rutas.UNIRSE) },
        )
    }
    composable(Rutas.EDITAR_PERFIL) { EditarPerfilRuta(onAtras = { nav.popBackStack() }) }
}
