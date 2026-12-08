package mx.itson.hogarea

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mx.itson.hogarea.ui.AppViewModel
import mx.itson.hogarea.ui.componentes.AvisoServidor
import mx.itson.hogarea.ui.componentes.LocalOrdenPersonas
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
            HogareaTheme(oscuro = estado.temaOscuro ?: isSystemInDarkTheme(), onCambiarTema = app::cambiarTema) {
                CompositionLocalProvider(LocalOrdenPersonas provides estado.ordenPersonas) {
                    FondoHogarea {
                        Box(Modifier.fillMaxSize()) {
                            if (estado.listo) NavGraph(estado.conSesion, estado.conHogares)
                            if (estado.despertando) AvisoServidor(Modifier.align(Alignment.TopCenter))
                        }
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
