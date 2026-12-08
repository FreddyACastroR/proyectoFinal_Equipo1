package mx.itson.hogarea.ui.configuracion

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Miembro
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.ui.componentes.BarraInferior
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.rememberMensajes
import mx.itson.hogarea.ui.navegacion.Rutas
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme

@Composable
fun ConfiguracionHogarRuta(
    onIrPestana: (String) -> Unit,
    onMiembros: () -> Unit,
    onMiembro: (String) -> Unit,
    onHabitaciones: () -> Unit,
    onSalir: (quedaOtroHogar: Boolean) -> Unit,
    viewModel: ConfiguracionHogarViewModel = viewModel(factory = ConfiguracionHogarViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    when {
        estado.hogar == null -> Scaffold(
            containerColor = Color.Transparent,
            topBar = { BarraSuperior("") },
            bottomBar = { BarraInferior(Rutas.CONFIG_HOGAR, onIrPestana) },
        ) {}
        estado.puedeConfigurar -> ConfiguracionHogarScreen(
            estado = estado,
            onIrPestana = onIrPestana,
            onElegirHogar = viewModel::elegirHogar,
            onMiembros = onMiembros,
            onMiembro = onMiembro,
            onHabitaciones = onHabitaciones,
            onCambiarNombre = viewModel::cambiarNombre,
            onCambiarEdicion = viewModel::cambiarEdicion,
            onCambiarRecordatorios = viewModel::cambiarRecordatorios,
            onSalir = { viewModel.salir(onSalir) },
            onMensajeVisto = viewModel::mensajeVisto,
        )
        else -> HogarMiembroScreen(
            estado = estado,
            onIrPestana = onIrPestana,
            onElegirHogar = viewModel::elegirHogar,
            onMiembro = onMiembro,
            onSalir = { viewModel.salir(onSalir) },
            onMensajeVisto = viewModel::mensajeVisto,
        )
    }
}

@Composable
fun ConfiguracionHogarScreen(
    estado: ConfiguracionHogarUiState,
    onIrPestana: (String) -> Unit,
    onElegirHogar: (String) -> Unit,
    onMiembros: () -> Unit,
    onMiembro: (String) -> Unit,
    onHabitaciones: () -> Unit,
    onCambiarNombre: (String) -> Unit,
    onCambiarEdicion: (Boolean) -> Unit,
    onCambiarRecordatorios: (Boolean) -> Unit,
    onSalir: () -> Unit,
    onMensajeVisto: () -> Unit,
) {
    val hogar = estado.hogar ?: return
    val cs = MaterialTheme.colorScheme
    val mensajes = rememberMensajes(estado.mensaje, onMensajeVisto)
    var mostrarDialogo by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { BarraSuperior("Configuración del hogar") },
        bottomBar = { BarraInferior(Rutas.CONFIG_HOGAR, onIrPestana) },
        snackbarHost = { SnackbarHost(mensajes) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            SelectorDeHogar(hogar, estado.hogares, onElegirHogar, Modifier.padding(horizontal = 16.dp))

            Seccion("General")
            Fila(Icons.Filled.Edit, "Nombre del hogar", hogar.nombre) { mostrarDialogo = true }
            Fila(Icons.Filled.Key, "Código de invitación", "${hogar.codigo} · ${estado.textoVence.lowercase()}", onMiembros)

            Seccion("Habitantes (${hogar.miembros.size})")
            hogar.miembros.forEach { miembro ->
                FilaMiembro(
                    miembro = miembro,
                    soyYo = miembro.persona.id == estado.miUid,
                    modifier = Modifier.clickable { onMiembro(miembro.persona.id) },
                )
            }
            Fila(Icons.Filled.Group, "Invitar con el código", "Ver y compartir el código de invitación", onMiembros)

            Seccion("Tareas")
            Fila(
                Icons.Filled.MeetingRoom,
                "Habitaciones y tareas",
                "${estado.habitaciones} habitaciones · ${estado.predeterminadas} predeterminadas",
                onHabitaciones,
            )

            Seccion("Permisos y notificaciones")
            FilaInterruptor(
                Icons.Filled.Edit,
                "Los miembros pueden editar",
                if (hogar.miembrosPuedenEditar) {
                    "Los miembros pueden crear y editar tareas. Pausar y eliminar es solo de administradores."
                } else {
                    "Los miembros solo ven las tareas y completan las suyas. Crear, editar, pausar y eliminar es solo de administradores."
                },
                hogar.miembrosPuedenEditar,
                !estado.guardando,
                onCambiarEdicion,
            )
            FilaInterruptor(
                Icons.Filled.Notifications,
                "Recordatorios para todos",
                if (hogar.recordatorios) "Los miembros reciben avisos de este hogar" else "Este hogar no envía avisos",
                hogar.recordatorios,
                !estado.guardando,
                onCambiarRecordatorios,
            )

            Seccion("Salir")
            SalirDelHogar(hogar.nombre, estado.puedeSalir, estado.guardando, onSalir, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))

            Row(
                Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp), tint = cs.onSurfaceVariant)
                Text(
                    "Solo los administradores del hogar pueden ver esta pantalla.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }

    if (mostrarDialogo) {
        DialogoNombreHogar(
            nombreActual = hogar.nombre,
            onCancelar = { mostrarDialogo = false },
            onGuardar = { nuevo ->
                mostrarDialogo = false
                onCambiarNombre(nuevo)
            },
        )
    }
}

@Composable
private fun Seccion(titulo: String) {
    Text(
        titulo,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 20.dp, bottom = 4.dp),
    )
}

@Composable
private fun Fila(icono: ImageVector, titulo: String, detalle: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(titulo) },
        supportingContent = { Text(detalle) },
        leadingContent = { Icon(icono, contentDescription = null) },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick),
    )
}

@Composable
private fun FilaInterruptor(
    icono: ImageVector,
    titulo: String,
    detalle: String,
    encendido: Boolean,
    habilitado: Boolean,
    onCambio: (Boolean) -> Unit,
) {
    ListItem(
        headlineContent = { Text(titulo) },
        supportingContent = { Text(detalle) },
        leadingContent = { Icon(icono, contentDescription = null) },
        trailingContent = {
            Switch(
                checked = encendido,
                onCheckedChange = onCambio,
                enabled = habilitado,
                thumbContent = if (encendido) {
                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(SwitchDefaults.IconSize)) }
                } else {
                    null
                },
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}

internal fun hogarDeEjemplo(): Hogar = Hogar(
    id = "nainari",
    nombre = "Casa Nainari",
    creadorId = "angel",
    miembros = listOf(
        Miembro(Persona("angel", "Ángel Castro", "angel@correo.com"), Permiso.ADMIN, "Papá"),
        Miembro(Persona("ruben", "Rubén Soto", "ruben@correo.com"), Permiso.MIEMBRO, "Hijo o hija"),
        Miembro(Persona("andre", "Andre Luna", "andre@correo.com")),
    ),
    codigo = "CASA-7K2M",
    miembrosPuedenEditar = true,
)

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun ConfiguracionHogarPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            ConfiguracionHogarScreen(
                estado = ConfiguracionHogarUiState(
                    hogar = hogarDeEjemplo(),
                    miUid = "angel",
                    hogares = listOf(hogarDeEjemplo()),
                    puedeConfigurar = true,
                    textoVence = "Vence el 14 de diciembre",
                    habitaciones = 5,
                    predeterminadas = 18,
                ),
                onIrPestana = {},
                onElegirHogar = {},
                onMiembros = {},
                onMiembro = {},
                onHabitaciones = {},
                onCambiarNombre = {},
                onCambiarEdicion = {},
                onCambiarRecordatorios = {},
                onSalir = {},
                onMensajeVisto = {},
            )
        }
    }
}
