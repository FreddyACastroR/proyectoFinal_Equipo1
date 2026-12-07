package mx.itson.hogarea.ui.tareas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Miembro
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Predeterminada
import mx.itson.hogarea.dominio.reglas.NO_APLICA
import mx.itson.hogarea.dominio.reglas.TODA_LA_CASA
import mx.itson.hogarea.dominio.reglas.letrasDia
import mx.itson.hogarea.dominio.reglas.nombresDia
import mx.itson.hogarea.dominio.reglas.recurrencias
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.CampoFecha
import mx.itson.hogarea.ui.componentes.CampoSelector
import mx.itson.hogarea.ui.componentes.IconoTarea
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import java.time.LocalDate

@Composable
fun NuevaTareaRuta(onCancelar: () -> Unit, onSiguiente: () -> Unit, viewModel: FormularioTareaViewModel) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    NuevaTareaScreen(
        estado = estado,
        onCancelar = onCancelar,
        onSiguiente = onSiguiente,
        onHogar = viewModel::elegirHogar,
        onTipo = viewModel::cambiarTipo,
        onNombre = viewModel::cambiarNombre,
        onIcono = viewModel::cambiarIcono,
        onDescripcion = viewModel::cambiarDescripcion,
        onHabitacion = viewModel::cambiarHabitacion,
        onFecha = viewModel::cambiarFecha,
        onDia = viewModel::alternarDia,
        onRecurrencia = viewModel::cambiarRecurrencia,
        onPredeterminada = viewModel::elegirPredeterminada,
        onAgregarPredeterminada = viewModel::agregarPredeterminada,
        onErrorPredeterminadaVisto = viewModel::errorPredeterminadaVisto,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuevaTareaScreen(
    estado: FormularioTareaUiState,
    onCancelar: () -> Unit,
    onSiguiente: () -> Unit,
    onHogar: (String) -> Unit,
    onTipo: (Boolean) -> Unit,
    onNombre: (String) -> Unit,
    onIcono: (String) -> Unit,
    onDescripcion: (String) -> Unit,
    onHabitacion: (String) -> Unit,
    onFecha: (LocalDate) -> Unit,
    onDia: (Int) -> Unit,
    onRecurrencia: (String) -> Unit,
    onPredeterminada: (Predeterminada) -> Unit,
    onAgregarPredeterminada: (nombre: String, icono: String, habitacion: String, alTerminar: () -> Unit) -> Unit,
    onErrorPredeterminadaVisto: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    var hojaAbierta by rememberSaveable { mutableStateOf(false) }
    var dialogoAbierto by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Column {
                BarraSuperior(if (estado.editar) "Editar tarea" else "Nueva tarea", onAtras = onCancelar)
                Text(
                    "Paso 1 de 2 · Datos de la tarea",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                LinearProgressIndicator(
                    progress = { 0.5f },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        },
        bottomBar = {
            BotonesPaso(
                textoIzq = "Cancelar",
                onIzq = onCancelar,
                textoDer = "Siguiente",
                onDer = onSiguiente,
                derHabilitado = estado.datosCompletos,
            )
        },
    ) { padding ->
        if (estado.cargando) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        if (estado.hogar.id.isEmpty()) {
            Text(
                "No tienes un hogar donde puedas crear tareas. Pídele permiso a quien lo administra.",
                style = MaterialTheme.typography.bodyLarge,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(padding).padding(16.dp),
            )
            return@Scaffold
        }
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!estado.editar && estado.hogares.size > 1) {
                CampoSelector(
                    etiqueta = "Hogar",
                    valor = estado.hogar.nombre,
                    opciones = estado.hogares.map { it.nombre },
                    onElegir = { elegido -> estado.hogares.firstOrNull { it.nombre == elegido }?.let { onHogar(it.id) } },
                    icono = Icons.Filled.Home,
                )
            }
            Etiqueta("Tipo de tarea")
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Predeterminada", "Propia").forEachIndexed { i, texto ->
                    SegmentedButton(
                        selected = estado.predeterminada == (i == 0),
                        onClick = { onTipo(i == 0) },
                        shape = SegmentedButtonDefaults.itemShape(index = i, count = 2),
                    ) { Text(texto) }
                }
            }
            if (estado.predeterminada) {
                Text(
                    "Una tarea predeterminada se repite los días que elijas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
                CampoPredeterminada(estado.nombre, estado.icono, onClick = { hojaAbierta = true })
            } else {
                Text(
                    "Una tarea propia se hace una sola vez, en la fecha que elijas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = estado.nombre,
                    onValueChange = onNombre,
                    label = { Text("Nombre de la tarea") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            OutlinedTextField(
                value = estado.descripcion,
                onValueChange = onDescripcion,
                label = { Text("Descripción breve") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (!estado.predeterminada) {
                Etiqueta("Ícono")
                SelectorIconoTarea(estado.icono, onIcono)
            }
            CampoSelector(
                etiqueta = "Habitación",
                valor = estado.habitacion,
                opciones = estado.habitaciones,
                onElegir = onHabitacion,
                icono = Icons.Filled.Weekend,
            )
            if (!estado.predeterminada) {
                CampoFecha("Fecha", estado.fecha, onFecha, Modifier.fillMaxWidth(), minimo = estado.hoy)
            } else {
                Etiqueta("Días de la semana")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    letrasDia.forEachIndexed { i, letra ->
                        val marcado = i in estado.dias
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (marcado) cs.primary else Color.Transparent)
                                .border(1.dp, if (marcado) cs.primary else cs.outline, CircleShape)
                                .clickable(onClickLabel = nombresDia[i]) { onDia(i) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(letra, color = if (marcado) cs.onPrimary else cs.onSurface)
                        }
                    }
                }
                Etiqueta("Recurrencia")
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    recurrencias.forEachIndexed { i, texto ->
                        SegmentedButton(
                            selected = estado.recurrencia == texto,
                            onClick = { onRecurrencia(texto) },
                            shape = SegmentedButtonDefaults.itemShape(index = i, count = recurrencias.size),
                        ) { Text(texto) }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (hojaAbierta) {
        HojaPredeterminadas(
            catalogo = estado.catalogo,
            delHogar = estado.delHogar,
            elegida = if (estado.predeterminada) estado.nombre else "",
            onElegir = {
                onPredeterminada(it)
                hojaAbierta = false
            },
            onAgregar = {
                hojaAbierta = false
                dialogoAbierto = true
            },
            onCerrar = { hojaAbierta = false },
        )
    }
    if (dialogoAbierto) {
        DialogoPredeterminada(
            habitaciones = estado.habitaciones,
            habitacionInicial = estado.habitacion,
            agregando = estado.agregando,
            error = estado.errorPredeterminada,
            onAgregar = { nombre, icono, habitacion -> onAgregarPredeterminada(nombre, icono, habitacion) { dialogoAbierto = false } },
            onCancelar = {
                onErrorPredeterminadaVisto()
                dialogoAbierto = false
                hojaAbierta = true
            },
        )
    }
}

@Composable
private fun CampoPredeterminada(nombre: String, icono: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val elegida = nombre.isNotEmpty()
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = if (elegida) cs.secondaryContainer else cs.surfaceContainerLow),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            IconoTarea(icono, tint = if (elegida) cs.onSecondaryContainer else cs.onSurfaceVariant)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(if (elegida) nombre else "Elegir una predeterminada", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (elegida) "Toca para cambiarla" else "Del catálogo, de tu hogar o agrega otra",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (elegida) cs.onSecondaryContainer else cs.onSurfaceVariant,
                )
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    }
}

@Composable
private fun Etiqueta(texto: String) {
    Text(texto, style = MaterialTheme.typography.titleSmall)
}

@Composable
internal fun BotonesPaso(
    textoIzq: String,
    onIzq: () -> Unit,
    textoDer: String,
    onDer: () -> Unit,
    derHabilitado: Boolean = true,
) {
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        OutlinedButton(onClick = onIzq, modifier = Modifier.weight(1f).height(48.dp)) { Text(textoIzq) }
        Button(onClick = onDer, enabled = derHabilitado, modifier = Modifier.weight(1f).height(48.dp)) { Text(textoDer) }
    }
}

private val angel = Persona("angel", "Ángel López", "angel@correo.com")
private val ruben = Persona("ruben", "Rubén Soto", "ruben@correo.com")
private val casa = Hogar(
    id = "casa",
    nombre = "Casa Nainari",
    creadorId = "angel",
    miembros = listOf(Miembro(angel, Permiso.ADMIN, "Papá"), Miembro(ruben, Permiso.MIEMBRO, "Hijo o hija")),
    miembrosPuedenEditar = true,
)
private val estadoPropia = FormularioTareaUiState(
    cargando = false,
    hogares = listOf(casa, casa.copy(id = "depa", nombre = "Depa Obregón")),
    hogar = casa,
    nombre = "Pintar la reja",
    icono = "plantas",
    habitacion = "Patio",
    habitaciones = listOf("Cocina", "Sala", "Patio", TODA_LA_CASA, NO_APLICA),
    fecha = LocalDate.of(2026, 12, 12),
    asignados = listOf(angel),
)
private val estadoPredeterminada = estadoPropia.copy(
    predeterminada = true,
    nombre = "Lavar los trastes",
    icono = "trastes",
    habitacion = "Cocina",
    dias = setOf(0, 2, 4),
    fecha = null,
)

@Composable
private fun NuevaTareaEjemplo(estado: FormularioTareaUiState) {
    NuevaTareaScreen(
        estado = estado,
        onCancelar = {},
        onSiguiente = {},
        onHogar = {},
        onTipo = {},
        onNombre = {},
        onIcono = {},
        onDescripcion = {},
        onHabitacion = {},
        onFecha = {},
        onDia = {},
        onRecurrencia = {},
        onPredeterminada = {},
        onAgregarPredeterminada = { _, _, _, _ -> },
        onErrorPredeterminadaVisto = {},
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun NuevaTareaPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea { NuevaTareaEjemplo(estadoPropia) }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun NuevaTareaOscuroPreview() {
    HogareaTheme(oscuro = true, onCambiarTema = {}) {
        FondoHogarea { NuevaTareaEjemplo(estadoPredeterminada) }
    }
}
