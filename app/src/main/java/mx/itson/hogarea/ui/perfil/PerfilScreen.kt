package mx.itson.hogarea.ui.perfil

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.ui.componentes.Avatar
import mx.itson.hogarea.ui.componentes.BarraInferior
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.HuellaConLlave
import mx.itson.hogarea.ui.componentes.InsigniaAdmin
import mx.itson.hogarea.ui.componentes.iconosHogar
import mx.itson.hogarea.ui.componentes.rememberMensajes
import mx.itson.hogarea.ui.navegacion.Rutas
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import mx.itson.hogarea.ui.theme.LocalTema
import mx.itson.hogarea.ui.theme.coloresEtiqueta

@Composable
fun PerfilRuta(
    onIrPestana: (String) -> Unit,
    onVerHogar: () -> Unit,
    onEditar: () -> Unit,
    onSesionCerrada: () -> Unit,
    onPuntos: () -> Unit,
    onCrearHogar: () -> Unit,
    onUnirse: () -> Unit,
    viewModel: PerfilViewModel = viewModel(factory = PerfilViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LifecycleResumeEffect(viewModel) {
        viewModel.revisarHuella()
        onPauseOrDispose { }
    }
    PerfilScreen(
        estado = estado,
        onIrPestana = onIrPestana,
        onEditar = onEditar,
        onSalir = { viewModel.cerrarSesion(onSesionCerrada) },
        onPuntos = onPuntos,
        onHogar = { id ->
            viewModel.elegirHogar(id)
            onVerHogar()
        },
        onCrearHogar = onCrearHogar,
        onUnirse = onUnirse,
        onRecordatorios = viewModel::cambiarRecordatorios,
        onHuella = viewModel::cambiarHuella,
        onMensajeVisto = viewModel::mensajeVisto,
    )
    when (val paso = estado.pasoHuella) {
        is PasoHuella.Reemplazar -> DialogoReemplazar(paso.nombre, viewModel::confirmarReemplazo) { viewModel.cancelarHuella() }
        is PasoHuella.Contrasena -> DialogoContrasena(paso, viewModel::verificarContrasena) { viewModel.cancelarHuella() }
        is PasoHuella.Sensor -> HuellaConLlave(
            cifrador = paso.cifrador,
            titulo = "Entrar con huella",
            texto = "Confirma con tu huella para encenderla",
            onListo = viewModel::huellaConfirmada,
            onCancelar = viewModel::cancelarHuella,
        )
        null -> Unit
    }
}

@Composable
fun PerfilScreen(
    estado: PerfilUiState,
    onIrPestana: (String) -> Unit,
    onEditar: () -> Unit,
    onSalir: () -> Unit,
    onPuntos: () -> Unit,
    onHogar: (String) -> Unit,
    onCrearHogar: () -> Unit,
    onUnirse: () -> Unit,
    onRecordatorios: (Boolean) -> Unit,
    onHuella: (Boolean) -> Unit,
    onMensajeVisto: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val tema = LocalTema.current
    val mensajes = rememberMensajes(estado.mensaje, onMensajeVisto)

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            BarraSuperior("Perfil") {
                IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, contentDescription = "Editar perfil") }
                IconButton(onClick = onSalir, enabled = !estado.saliendo) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Cerrar sesión")
                }
            }
        },
        bottomBar = { BarraInferior(Rutas.PERFIL, onIrPestana) },
        snackbarHost = { SnackbarHost(mensajes) },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Avatar(estado.yo, tamano = 96.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(estado.yo.nombre, style = MaterialTheme.typography.headlineSmall)
                Text(estado.yo.correo, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
            AssistChip(
                onClick = onPuntos,
                label = {
                    Text(
                        "${estado.puntos} puntos · " +
                            "${if (estado.completadas == 1) "1 tarea" else "${estado.completadas} tareas"} este mes",
                    )
                },
                leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(AssistChipDefaults.IconSize)) },
                colors = AssistChipDefaults.assistChipColors(
                    containerColor = cs.tertiaryContainer,
                    labelColor = cs.onTertiaryContainer,
                    leadingIconContentColor = cs.onTertiaryContainer,
                ),
                border = null,
            )

            Titulo("Mis hogares")
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                estado.hogares.forEach { hogar ->
                    val etiqueta = coloresEtiqueta[hogar.color]
                    ListItem(
                        headlineContent = { Text(hogar.nombre) },
                        supportingContent = {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(hogar.parentesco)
                                if (hogar.soyAdmin) InsigniaAdmin()
                            }
                        },
                        leadingContent = {
                            Box(
                                Modifier.size(40.dp).clip(CircleShape).background(if (tema.oscuro) etiqueta.oscuro else etiqueta.claro),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    iconosHogar[hogar.icono],
                                    contentDescription = null,
                                    tint = if (tema.oscuro) etiqueta.enOscuro else etiqueta.enClaro,
                                )
                            }
                        },
                        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { onHogar(hogar.id) },
                    )
                }
                FilaAccion(Icons.Filled.Add, "Crear otro hogar", "Lo administras tú", onCrearHogar)
                FilaAccion(Icons.Filled.Key, "Unirme con un código", "A un hogar que ya existe", onUnirse)
            }

            Titulo("Preferencias")
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow)) {
                FilaInterruptor(Icons.Filled.DarkMode, "Tema oscuro", "Colores oscuros en toda la app", tema.oscuro, tema.cambiar)
                FilaInterruptor(
                    Icons.Filled.Notifications,
                    "Recordatorios",
                    "Recibir los avisos de mis hogares",
                    estado.recordatorios,
                    onRecordatorios,
                )
                FilaInterruptor(
                    Icons.Filled.Fingerprint,
                    "Entrar con huella",
                    if (estado.huellaDisponible) "Sin escribir la contraseña" else "Registra una huella en los ajustes del teléfono",
                    estado.huellaEncendida,
                    onHuella,
                    habilitado = estado.huellaDisponible || estado.huellaEncendida,
                )
            }
        }
    }
}

@Composable
private fun DialogoReemplazar(nombre: String, onReemplazar: () -> Unit, onCancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("¿Reemplazar la huella?") },
        text = { Text("Este teléfono ya entra con huella a la cuenta de $nombre. ¿Reemplazarla por la tuya?") },
        confirmButton = { TextButton(onClick = onReemplazar) { Text("Reemplazar") } },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    )
}

@Composable
private fun DialogoContrasena(paso: PasoHuella.Contrasena, onVerificar: (String) -> Unit, onCancelar: () -> Unit) {
    var contrasena by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Confirma tu contraseña") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Escríbela para encender la entrada con huella en este teléfono.")
                OutlinedTextField(
                    value = contrasena,
                    onValueChange = { contrasena = it },
                    label = { Text("Contraseña") },
                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                    isError = paso.error != null,
                    supportingText = paso.error?.let { error -> { Text(error) } },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onVerificar(contrasena) }, enabled = !paso.verificando && contrasena.isNotEmpty()) {
                Text(if (paso.verificando) "Verificando…" else "Continuar")
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    )
}

@Composable
private fun Titulo(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
    )
}

@Composable
private fun FilaAccion(icono: ImageVector, titulo: String, detalle: String, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(titulo) },
        supportingContent = { Text(detalle) },
        leadingContent = {
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) { Icon(icono, contentDescription = null) }
        },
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
    onCambio: (Boolean) -> Unit,
    habilitado: Boolean = true,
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

private val estadoDeEjemplo = PerfilUiState(
    yo = Persona("1", "Ángel Ruiz", "angel@correo.com"),
    hogares = listOf(
        HogarDePerfil("a", "Casa Nainari", icono = 0, color = 0, parentesco = "Hijo", soyAdmin = true),
        HogarDePerfil("b", "Depa Obregón", icono = 1, color = 2, parentesco = "Sin parentesco", soyAdmin = false),
    ),
    puntos = 120,
    completadas = 8,
    huellaDisponible = true,
    huellaEncendida = true,
)

@Composable
private fun PerfilDeEjemplo(estado: PerfilUiState) {
    PerfilScreen(
        estado = estado,
        onIrPestana = {},
        onEditar = {},
        onSalir = {},
        onPuntos = {},
        onHogar = {},
        onCrearHogar = {},
        onUnirse = {},
        onRecordatorios = {},
        onHuella = {},
        onMensajeVisto = {},
    )
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun PerfilPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea { PerfilDeEjemplo(estadoDeEjemplo) }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun PerfilSinHuellaPreview() {
    HogareaTheme(oscuro = true, onCambiarTema = {}) {
        FondoHogarea { PerfilDeEjemplo(estadoDeEjemplo.copy(huellaDisponible = false, huellaEncendida = false)) }
    }
}
