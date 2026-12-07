package mx.itson.hogarea.ui.inicio

import mx.itson.hogarea.dominio.reglas.fechaDeHoy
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.datos.Repositorio
import mx.itson.hogarea.datos.Sesion
import mx.itson.hogarea.datos.puedeEditarTareas
import mx.itson.hogarea.dominio.reglas.tituloDia
import mx.itson.hogarea.dominio.reglas.turnosVisibles
import mx.itson.hogarea.ui.componentes.BarraInferior
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.navegacion.Rutas
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import java.time.LocalDate

private const val TODOS = "Todos mis hogares"

@Composable
fun MisTareasScreen(
    onIrPestana: (String) -> Unit,
    onNotificaciones: () -> Unit,
    onNuevaTarea: () -> Unit,
    onAbrirTarea: (String, LocalDate) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val hoy = fechaDeHoy()
    val yo = Sesion.usuario
    val hogares = Repositorio.hogares
    val elegido = hogares.firstOrNull { it.id == FiltroTareas.hogarId }
    val hogarId = elegido?.id.orEmpty()
    val todoElHogar = FiltroTareas.todoElHogar
    val semanas = rememberSemanas()
    var diaDeSemana by rememberSaveable { mutableIntStateOf(hoy.dayOfWeek.value - 1) }
    val dia = fechaDeSemana(semanas.settledPage, diaDeSemana, hoy)

    val delDia = turnosVisibles(Repositorio.turnosDel(dia), hogarId, todoElHogar, yo)
    val cuentan = delDia.filter { it.estado != Estado.PAUSADA }
    val soloLectura = elegido != null && !puedeEditarTareas(elegido)
    val puedeCrear = if (elegido != null) puedeEditarTareas(elegido) else hogares.any { puedeEditarTareas(it) }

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
            if (puedeCrear) {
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
            turnos = delDia,
            yo = yo,
            onAbrir = { onAbrirTarea(it.tarea.id, it.fecha) },
            modifier = Modifier.padding(padding).fillMaxSize(),
            vacio = if (todoElHogar) "No hay tareas para este día." else "No te toca ninguna tarea este día.",
        ) {
            item(key = "hogar") {
                SelectorHogar(
                    valor = elegido?.nombre ?: TODOS,
                    opciones = listOf(TODOS) + hogares.map { it.nombre },
                    onElegir = { i ->
                        val hogar = hogares.getOrNull(i - 1)
                        FiltroTareas.hogarId = hogar?.id.orEmpty()
                        if (hogar != null) Sesion.hogarActivo = hogar
                    },
                )
            }
            item(key = "vista") {
                SelectorVista(todoElHogar, onCambiar = { FiltroTareas.todoElHogar = it })
            }
            if (soloLectura) {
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
                    diaDeSemana = diaDeSemana,
                    onElegirDia = { diaDeSemana = it },
                    conTareas = { fecha ->
                        turnosVisibles(Repositorio.turnosDel(fecha), hogarId, todoElHogar, yo).any { it.estado != Estado.PAUSADA }
                    },
                    hoy = hoy,
                )
            }
            item(key = "progreso") {
                ProgresoDelDia(tituloDia(dia, hoy), cuentan.count { it.estado == Estado.COMPLETADA }, cuentan.size)
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun MisTareasPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            MisTareasScreen(
                onIrPestana = {},
                onNotificaciones = {},
                onNuevaTarea = {},
                onAbrirTarea = { _, _ -> },
            )
        }
    }
}
