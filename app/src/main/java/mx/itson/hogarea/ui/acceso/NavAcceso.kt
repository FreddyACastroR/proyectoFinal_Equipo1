package mx.itson.hogarea.ui.acceso

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import mx.itson.hogarea.ui.navegacion.Rutas

fun NavGraphBuilder.acceso(nav: NavController) {
    composable(Rutas.LOGIN) {
        LoginRuta(
            onEntrar = { destino -> nav.navigate(rutaDe(destino)) { popUpTo(Rutas.LOGIN) { inclusive = true } } },
            onOlvide = { nav.navigate(Rutas.RECUPERAR) },
            onRegistro = { nav.navigate(Rutas.REGISTRO) },
        )
    }
    composable(Rutas.CARGANDO) {
        CargandoRuta(
            onListo = { destino -> nav.navigate(rutaDe(destino)) { popUpTo(nav.graph.id) { inclusive = true } } },
            onSesionCerrada = { nav.navigate(Rutas.LOGIN) { popUpTo(nav.graph.id) { inclusive = true } } },
        )
    }
    composable(Rutas.RECUPERAR) { RecuperarRuta(onAtras = { nav.popBackStack() }) }
    composable(Rutas.REGISTRO) {
        RegistroRuta(
            onAtras = { nav.popBackStack() },
            onCuentaCreada = { nav.navigate(Rutas.BIENVENIDA) { popUpTo(Rutas.LOGIN) { inclusive = true } } },
        )
    }
}

private fun rutaDe(destino: DestinoAcceso): String = when (destino) {
    DestinoAcceso.BIENVENIDA -> Rutas.BIENVENIDA
    DestinoAcceso.MIS_TAREAS -> Rutas.MIS_TAREAS
    DestinoAcceso.CARGANDO -> Rutas.CARGANDO
}
