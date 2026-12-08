package mx.itson.hogarea.ui.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mx.itson.hogarea.ui.theme.HogareaTheme

@Composable
fun InsigniaAdmin(modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier.clip(RoundedCornerShape(8.dp)).background(cs.primaryContainer).padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Icons.Filled.Shield, contentDescription = null, tint = cs.onPrimaryContainer, modifier = Modifier.size(14.dp))
        Text("Administrador", style = MaterialTheme.typography.labelMedium, color = cs.onPrimaryContainer)
    }
}

@Preview(showBackground = true)
@Composable
private fun InsigniaAdminPreview() {
    HogareaTheme(oscuro = false, onCambiarTema = {}) { InsigniaAdmin(Modifier.padding(16.dp)) }
}
