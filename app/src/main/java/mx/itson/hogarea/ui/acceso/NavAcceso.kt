package mx.itson.hogarea.ui.acceso

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import mx.itson.hogarea.datos.Repositorio
import mx.itson.hogarea.ui.navegacion.Rutas

fun NavGraphBuilder.acceso(nav: NavController) {
    composable(Rutas.LOGIN) {
        LoginScreen(
            onEntrar = {
                // Una cuenta que todavía no crea ni se une a un hogar empieza en la bienvenida
                val destino = if (Repositorio.hogares.isEmpty()) Rutas.BIENVENIDA else Rutas.MIS_TAREAS
                nav.navigate(destino) { popUpTo(Rutas.LOGIN) { inclusive = true } }
            },
            onOlvide = { nav.navigate(Rutas.RECUPERAR) },
            onRegistro = { nav.navigate(Rutas.REGISTRO) },
        )
    }
    composable(Rutas.RECUPERAR) { RecuperarScreen(onAtras = { nav.popBackStack() }) }
    composable(Rutas.REGISTRO) {
        RegistroScreen(
            onAtras = { nav.popBackStack() },
            onCrearCuenta = { nav.navigate(Rutas.BIENVENIDA) { popUpTo(Rutas.LOGIN) { inclusive = true } } },
        )
    }
}