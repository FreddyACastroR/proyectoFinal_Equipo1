package mx.itson.hogarea.ui.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.lunesDe
import mx.itson.hogarea.dominio.reglas.tituloDia
import mx.itson.hogarea.ui.componentes.BarraInferior
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.navegacion.Rutas
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import java.time.LocalDate

@Composable
fun MisTareasRuta(
    onIrPestana: (String) -> Unit,
    onNotificaciones: () -> Unit,
    onNuevaTarea: () -> Unit,
    onAbrirTarea: (String, LocalDate) -> Unit,
    viewModel: MisTareasViewModel = viewModel(factory = MisTareasViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    MisTareasScreen(
        estado = estado,
        onIrPestana = onIrPestana,
        onNotificaciones = onNotificaciones,
        onNuevaTarea = onNuevaTarea,
        onAbrirTarea = onAbrirTarea,
        onElegirHogar = viewModel::elegirHogar,
        onCambiarVista = viewModel::verTodoElHogar,
        onElegirDia = viewModel::elegirDia,
        onCambiarSemana = viewModel::cambiarSemana,
    )
}

@Composable
fun MisTareasScreen(
    estado: MisTareasUiState,
    onIrPestana: (String) -> Unit,
    onNotificaciones: () -> Unit,
    onNuevaTarea: () -> Unit,
    onAbrirTarea: (String, LocalDate) -> Unit,
    onElegirHogar: (String) -> Unit,
    onCambiarVista: (Boolean) -> Unit,
    onElegirDia: (Int) -> Unit,
    onCambiarSemana: (Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val semanas = rememberSemanas()
    LaunchedEffect(semanas.settledPage) { onCambiarSemana(semanaDePagina(semanas.settledPage)) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            BarraSuperior("Mis tareas") {
                IconButton(onClick = onNotificaciones) {
                    Icon(Icons.Filled.Notifications, contentDescription = "Notificaciones")
                }
            }
        },
        bottomBar = { BarraInferior(Rutas.MIS_TAREAS, onIrPestana) },
        floatingActionButton = {
            if (estado.puedeCrear) {
                ExtendedFloatingActionButton(
                    onClick = onNuevaTarea,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Nueva tarea") },
                    containerColor = cs.primary,
                    contentColor = cs.onPrimary,
                )
            }
        },
    ) { padding ->
        ListaTareas(
            turnos = estado.turnos,
            yo = estado.yo,
            onAbrir = { onAbrirTarea(it.tarea.id, it.fecha) },
            modifier = Modifier.padding(padding).fillMaxSize(),
            vacio = when {
                estado.cargando -> ""
                estado.todoElHogar -> "No hay tareas para este día."
                else -> "No te toca ninguna tarea este día."
            },
        ) {
            item(key = "hogar") {
                SelectorHogar(hogares = estado.hogares, elegidoId = estado.hogarId, onElegir = onElegirHogar)
            }
            item(key = "vista") {
                SelectorVista(estado.todoElHogar, onCambiar = onCambiarVista)
            }
            if (estado.soloLectura) {
                item(key = "lectura") {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = cs.tertiaryContainer, contentColor = cs.onTertiaryContainer),
                    ) {
                        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Filled.Visibility, contentDescription = null)
                            Text(
                                "Solo puedes ver las tareas de este hogar. Puedes completar únicamente las que te tocan.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
            item(key = "semana") {
                Semana(
                    semanas = semanas,
                    diaDeSemana = estado.diaDeSemana,
                    onElegirDia = onElegirDia,
                    diasConTareas = estado.diasConTareas,
                    hoy = estado.hoy,
                )
            }
            item(key = "progreso") {
                ProgresoDelDia(tituloDia(estado.dia, estado.hoy), estado.completadas, estado.total)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun MisTareasPreview() {
    val hoy = fechaDeHoy()
    val turnos = turnosDeEjemplo(hoy)
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            MisTareasScreen(
                estado = MisTareasUiState(
                    cargando = false,
                    yo = personasDeEjemplo.first(),
                    hogares = listOf(Hogar(id = "h1", nombre = "Casa Nainari"), Hogar(id = "h2", nombre = "Depa Obregón")),
                    todoElHogar = true,
                    hoy = hoy,
                    turnos = turnos,
                    completadas = turnos.count { it.estado == Estado.COMPLETADA },
                    total = turnos.count { it.estado != Estado.PAUSADA },
                    diasConTareas = setOf(lunesDe(hoy), hoy, lunesDe(hoy).plusDays(5)),
                    puedeCrear = true,
                ),
                onIrPestana = {},
                onNotificaciones = {},
                onNuevaTarea = {},
                onAbrirTarea = { _, _ -> },
                onElegirHogar = {},
                onCambiarVista = {},
                onElegirDia = {},
                onCambiarSemana = {},
            )
        }
    }
}
