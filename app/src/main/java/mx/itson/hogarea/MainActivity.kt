package mx.itson.hogarea

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.datos.Repositorio
import mx.itson.hogarea.ui.AppViewModel
import mx.itson.hogarea.ui.componentes.AvisoServidor
import mx.itson.hogarea.ui.navegacion.NavGraph
import mx.itson.hogarea.ui.theme.FondoHogarea
import mx.itson.hogarea.ui.theme.HogareaTheme

class MainActivity : FragmentActivity() {
    private val permisoRedLocal = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pedirRedLocalEnDepuracion()
        setContent {
            val app: AppViewModel = viewModel(factory = AppViewModel.Fabrica)
            val estado by app.estado.collectAsStateWithLifecycle()
            val contexto = LocalContext.current
            val mensaje = Repositorio.mensaje
            LaunchedEffect(mensaje) {
                if (mensaje != null) {
                    Toast.makeText(contexto, mensaje, Toast.LENGTH_LONG).show()
                    Repositorio.mensaje = null
                }
            }
            HogareaTheme(oscuro = estado.temaOscuro ?: isSystemInDarkTheme(), onCambiarTema = app::cambiarTema) {
                FondoHogarea {
                    Box(Modifier.fillMaxSize()) {
                        if (Repositorio.listo) NavGraph()
                        if (estado.despertando) AvisoServidor(Modifier.align(Alignment.TopCenter))
                    }
                }
            }
        }
    }

    private fun pedirRedLocalEnDepuracion() {
        val hayQuePedirlo = BuildConfig.DEBUG && Build.VERSION.SDK_INT >= ANDROID_17
        if (hayQuePedirlo && checkSelfPermission(RED_LOCAL) != PackageManager.PERMISSION_GRANTED) {
            permisoRedLocal.launch(RED_LOCAL)
        }
    }

    private companion object {
        const val RED_LOCAL = "android.permission.ACCESS_LOCAL_NETWORK"
        const val ANDROID_17 = 37
    }
}
