package mx.itson.hogarea.ui.configuracion

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import mx.itson.hogarea.datos.Repositorio
import mx.itson.hogarea.datos.Sesion
import mx.itson.hogarea.datos.esAdmin
import mx.itson.hogarea.ui.navegacion.Rutas
import mx.itson.hogarea.ui.navegacion.irAPestana

fun NavGraphBuilder.configuracion(nav: NavController) {
    composable(Rutas.CONFIG_HOGAR) {
        if (esAdmin(Sesion.hogarActivo)) {
            ConfiguracionHogarScreen(
                onIrPestana = nav::irAPestana,
                onMiembros = { nav.navigate(Rutas.MIEMBROS) },
                onMiembro = { persona -> nav.navigate(Rutas.miembro(persona.id)) },
                onHabitaciones = { nav.navigate(Rutas.HABITACIONES) },
            )
        } else {
            HogarMiembroScreen(
                onIrPestana = nav::irAPestana,
                onSalir = {
                    if (Repositorio.hogares.size <= 1) {
                        nav.navigate(Rutas.BIENVENIDA) { popUpTo(nav.graph.id) { inclusive = true } }
                    } else {
                        nav.irAPestana(Rutas.MIS_TAREAS)
                    }
                },
            )
        }
    }
    composable(Rutas.HABITACIONES) {
        HabitacionesScreen(
            onAtras = { nav.popBackStack() },
            onEditar = { id, agregarTarea -> nav.navigate(Rutas.editarHabitacion(id) + "?tarea=$agregarTarea") },
            onAgregar = { nav.navigate(Rutas.AGREGAR_HABITACION) },
        )
    }
    composable(Rutas.MIEMBROS) {
        MiembrosScreen(
            onAtras = { nav.popBackStack() },
            onMiembro = { persona -> nav.navigate(Rutas.miembro(persona.id)) },
        )
    }
    composable(Rutas.MIEMBRO, arguments = listOf(navArgument("id") { type = NavType.StringType })) { entrada ->
        val persona = Repositorio.usuario(entrada.arguments?.getString("id").orEmpty()) ?: return@composable
        MiembroScreen(persona = persona, onAtras = { nav.popBackStack() })
    }
    composable(
        Rutas.EDITAR_HABITACION + "?tarea={tarea}",
        arguments = listOf(
            navArgument("id") { type = NavType.StringType },
            navArgument("tarea") { type = NavType.BoolType; defaultValue = false },
        ),
    ) { entrada ->
        HabitacionFormScreen(
            id = entrada.arguments?.getString("id"),
            agregarTarea = entrada.arguments?.getBoolean("tarea") ?: false,
            onAtras = { nav.popBackStack() },
        )
    }
    composable(Rutas.AGREGAR_HABITACION) {
        HabitacionFormScreen(id = null, agregarTarea = false, onAtras = { nav.popBackStack() })
    }
}