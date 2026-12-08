package mx.itson.hogarea.ui.configuracion

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import mx.itson.hogarea.ui.navegacion.Rutas
import mx.itson.hogarea.ui.navegacion.irAPestana

private const val ARGUMENTO_TAREA = "tarea"

fun NavGraphBuilder.configuracion(nav: NavController) {
    composable(Rutas.CONFIG_HOGAR) {
        ConfiguracionHogarRuta(
            onIrPestana = nav::irAPestana,
            onMiembros = { nav.navigate(Rutas.MIEMBROS) },
            onMiembro = { id -> nav.navigate(Rutas.miembro(id)) },
            onHabitaciones = { nav.navigate(Rutas.HABITACIONES) },
            onSalir = { quedaOtroHogar ->
                if (quedaOtroHogar) {
                    nav.irAPestana(Rutas.MIS_TAREAS)
                } else {
                    nav.navigate(Rutas.BIENVENIDA) { popUpTo(nav.graph.id) { inclusive = true } }
                }
            },
        )
    }
    composable(Rutas.HABITACIONES) {
        HabitacionesRuta(
            onAtras = { nav.popBackStack() },
            onEditar = { id, agregarTarea -> nav.navigate(Rutas.editarHabitacion(id) + "?$ARGUMENTO_TAREA=$agregarTarea") },
            onAgregar = { nav.navigate(Rutas.AGREGAR_HABITACION) },
        )
    }
    composable(Rutas.MIEMBROS) {
        MiembrosRuta(
            onAtras = { nav.popBackStack() },
            onMiembro = { id -> nav.navigate(Rutas.miembro(id)) },
        )
    }
    composable(Rutas.MIEMBRO, arguments = listOf(navArgument(ARGUMENTO_ID) { type = NavType.StringType })) {
        MiembroRuta(onAtras = { nav.popBackStack() })
    }
    composable(
        Rutas.EDITAR_HABITACION + "?$ARGUMENTO_TAREA={$ARGUMENTO_TAREA}",
        arguments = listOf(
            navArgument(ARGUMENTO_ID) { type = NavType.StringType },
            navArgument(ARGUMENTO_TAREA) { type = NavType.BoolType; defaultValue = false },
        ),
    ) { entrada ->
        HabitacionFormRuta(
            agregarTarea = entrada.arguments?.getBoolean(ARGUMENTO_TAREA) ?: false,
            onAtras = { nav.popBackStack() },
        )
    }
    composable(Rutas.AGREGAR_HABITACION) {
        HabitacionFormRuta(agregarTarea = false, onAtras = { nav.popBackStack() })
    }
}
