package mx.itson.hogarea

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import mx.itson.hogarea.datos.Repositorio
import mx.itson.hogarea.datos.Sesion
import mx.itson.hogarea.ui.navegacion.NavGraph
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // El tema guardado en Room; si nunca lo cambiaste, el del celular
            val oscuro = Sesion.temaOscuro ?: isSystemInDarkTheme()
            HogareaTheme(oscuro = oscuro, onCambiarTema = { Sesion.cambiarTema(it) }) {
                FondoHogarea {
                    // Unos milisegundos al abrir, mientras Room lee las tablas por primera vez
                    if (Repositorio.listo) NavGraph()
                }
            }
        }
    }
}