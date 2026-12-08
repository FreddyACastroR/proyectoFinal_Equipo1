package mx.itson.hogarea.ui.hogar

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.dominio.modelo.Invitacion
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.ui.componentes.Avatar
import mx.itson.hogarea.ui.componentes.BarraSuperior
import mx.itson.hogarea.ui.componentes.rememberMensajes
import mx.itson.hogarea.ui.theme.Exito
import mx.itson.hogarea.ui.theme.ExitoOscuro
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme
import mx.itson.hogarea.ui.theme.LocalTema

@Composable
fun UnirseRuta(
    onAtras: () -> Unit,
    onUnido: () -> Unit,
    viewModel: UnirseViewModel = viewModel(factory = UnirseViewModel.Fabrica),
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    UnirseScreen(
        estado = estado,
        onAtras = onAtras,
        onCambiarCodigo = viewModel::cambiarCodigo,
        onUnirme = { viewModel.unirme(onUnido) },
        onMensajeVisto = viewModel::mensajeVisto,
    )
}

@Composable
fun UnirseScreen(
    estado: UnirseUiState,
    onAtras: () -> Unit,
    onCambiarCodigo: (String) -> Unit,
    onUnirme: () -> Unit,
    onMensajeVisto: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val hogar = estado.invitacion
    val error = estado.error
    val mensajes = rememberMensajes(estado.mensaje, onMensajeVisto)

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(mensajes) },
        topBar = { BarraSuperior("Unirme a un hogar", onAtras = onAtras) },
        bottomBar = {
            Button(
                onClick = onUnirme,
                enabled = estado.puedeUnirse,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(16.dp)
                    .height(48.dp),
            ) { Text(if (estado.uniendo) "Uniéndote…" else "Unirme al hogar") }
        },
    ) { padding ->
        Column(
            Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                "Escribe el código de invitación que te compartió un administrador del hogar.",
                style = MaterialTheme.typography.bodyLarge,
                color = cs.onSurfaceVariant,
            )
            OutlinedTextField(
                value = estado.codigo,
                onValueChange = onCambiarCodigo,
                enabled = !estado.uniendo,
                label = { Text("Código de invitación") },
                leadingIcon = { Icon(Icons.Filled.Key, contentDescription = null) },
                isError = error != null,
                supportingText = { Text(error ?: if (estado.buscando) "Buscando el hogar…" else "Ejemplo: CASA-7Q29") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (hogar != null) {
                Text(
                    "Hogar encontrado",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (LocalTema.current.oscuro) ExitoOscuro else Exito,
                )
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLowest)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(40.dp).clip(CircleShape).background(cs.tertiaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = null, tint = cs.onTertiaryContainer)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                val cuantos = "${hogar.miembros.size} ${if (hogar.miembros.size == 1) "miembro" else "miembros"}"
                                Text(hogar.nombre, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (hogar.creador.isBlank()) cuantos else "Creado por ${hogar.creador} · $cuantos",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            hogar.miembros.take(6).forEach { Avatar(it) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp), tint = cs.onSurfaceVariant)
                            Text(
                                if (hogar.miembrosPuedenEditar) {
                                    "En este hogar podrás ver, crear y editar tareas, y completar las tuyas."
                                } else {
                                    "En este hogar podrás ver tus tareas y completarlas, pero no editarlas."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun UnirsePreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) {
        FondoHogarea {
            UnirseScreen(
                estado = UnirseUiState(
                    codigo = "CASA-7Q29",
                    invitacion = Invitacion(
                        codigo = "CASA-7Q29",
                        hogarId = "h1",
                        nombre = "Casa Nainari",
                        creador = "Ángel",
                        miembros = listOf(
                            Persona("angel", "Ángel Soto", "angel@correo.com"),
                            Persona("ruben", "Rubén Díaz", "ruben@correo.com"),
                        ),
                        miembrosPuedenEditar = true,
                    ),
                ),
                onAtras = {},
                onCambiarCodigo = {},
                onUnirme = {},
                onMensajeVisto = {},
            )
        }
    }
}
