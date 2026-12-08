package mx.itson.hogarea.ui.estadisticas

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.reglas.Faltante
import mx.itson.hogarea.ui.componentes.BarraInferior
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.navegacion.Rutas
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import java.time.LocalDate

@Composable
fun EstadisticasRuta(
    onIrPestana: (String) -> Unit,
    viewModel: EstadisticasViewModel = viewModel(
        viewModelStoreOwner = LocalContext.current as ComponentActivity,
        factory = EstadisticasViewModel.Fabrica,
    ),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    EstadisticasScreen(
        estado = estado,
        onIrPestana = onIrPestana,
        onPestana = viewModel::elegirPestana,
        onHogar = viewModel::elegirHogar,
        onGranularidad = viewModel::elegirGranularidad,
        onPeriodo = viewModel::elegirPeriodo,
        onVerTodas = viewModel::alternarVerTodas,
        onHogarDeTodos = viewModel::elegirHogarDeTodos,
        onMesDeTodos = viewModel::elegirMesDeTodos,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EstadisticasScreen(
    estado: EstadisticasUiState,
    onIrPestana: (String) -> Unit,
    onPestana: (Int) -> Unit,
    onHogar: (String) -> Unit,
    onGranularidad: (Int) -> Unit,
    onPeriodo: (Int) -> Unit,
    onVerTodas: () -> Unit,
    onHogarDeTodos: (String) -> Unit,
    onMesDeTodos: (Int) -> Unit,
) {
    val estados = rememberSaveableStateHolder()
    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column {
                BarraSuperior("Estadísticas")
                PrimaryTabRow(selectedTabIndex = estado.pestana, containerColor = Color.Transparent) {
                    listOf("Por hogar", "Todos mis hogares").forEachIndexed { i, texto ->
                        Tab(selected = estado.pestana == i, onClick = { onPestana(i) }, text = { Text(texto) })
                    }
                }
            }
        },
        bottomBar = { BarraInferior(Rutas.ESTADISTICAS, onIrPestana) },
    ) { padding ->
        val contenido = Modifier.padding(padding).padding(top = 12.dp).fillMaxSize()
        estados.SaveableStateProvider(estado.pestana) {
            if (estado.pestana == 0) {
                PorHogar(estado.porHogar, onHogar, onGranularidad, onPeriodo, onVerTodas, contenido)
            } else {
                TodosMisHogares(estado.todos, onHogarDeTodos, onMesDeTodos, contenido)
            }
        }
    }
}

private val angel = Persona("1", "Ángel Ruiz", "angel@correo.com")
private val ruben = Persona("2", "Rubén Soto", "ruben@correo.com")
private val andre = Persona("3", "André Luna", "andre@correo.com")
private val casas = listOf(OpcionHogar("a", "Casa Nainari"), OpcionHogar("b", "Depa Obregón"))

internal val porHogarDeEjemplo = PorHogarUi(
    hogares = casas,
    hogar = "Casa Nainari",
    periodos = listOf("Diciembre 2026", "Noviembre 2026"),
    periodo = "Diciembre 2026",
    granularidad = GRANULARIDAD_MES,
    completadas = 18,
    faltantes = listOf(
        Faltante(Tarea("t1", "Barrer la sala", "Casa Nainari", "Sala", listOf(ruben), icono = "escoba"), LocalDate.of(2026, 12, 4), listOf(ruben)),
        Faltante(Tarea("t2", "Lavar los trastes", "Casa Nainari", "Cocina", listOf(andre), icono = "trastes"), LocalDate.of(2026, 12, 3), listOf(andre)),
        Faltante(Tarea("t3", "Sacar la basura", "Casa Nainari", "Patio", listOf(angel), icono = "basura"), LocalDate.of(2026, 12, 2), listOf(angel)),
    ),
    cumplimiento = 86,
    porMiembro = listOf(angel to 9, ruben to 6, andre to 3),
    cuentanEnEquipo = false,
    verTodas = false,
)

internal val todosDeEjemplo = TodosMisHogaresUi(
    hogares = casas,
    hogar = null,
    meses = listOf("Diciembre 2026", "Noviembre 2026"),
    mes = "Diciembre 2026",
    participas = 2,
    completadas = 27,
    noCompletadas = 12,
    porSemana = listOf("1–7" to 12, "8–14" to 9, "15–21" to 6, "22–28" to 0, "29–31" to 0),
    cumplimientos = listOf(
        CumplimientoDeHogar("Casa Nainari", "18 completadas · 86%", 0.86f),
        CumplimientoDeHogar("Depa Obregón", "9 completadas · 90%", 0.9f),
    ),
)

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun EstadisticasPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            EstadisticasScreen(
                estado = EstadisticasUiState(porHogar = porHogarDeEjemplo, todos = todosDeEjemplo),
                onIrPestana = {},
                onPestana = {},
                onHogar = {},
                onGranularidad = {},
                onPeriodo = {},
                onVerTodas = {},
                onHogarDeTodos = {},
                onMesDeTodos = {},
            )
        }
    }
}
