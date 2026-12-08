package mx.itson.hogarea.ui.acceso

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.ui.contenedor
import mx.itson.hogarea.ui.inicio.VistaTareas

data class CargandoUiState(
    val destino: DestinoAcceso? = null,
    val tardando: Boolean = false,
    val saliendo: Boolean = false,
)

class CargandoViewModel(
    private val sesion: RepositorioSesion,
    hogares: RepositorioHogares,
    private val vistaTareas: VistaTareas,
    esperaAntesDeAvisar: Long = ESPERA_ANTES_DE_AVISAR,
) : ViewModel() {
    private val tardando = MutableStateFlow(false)
    private val saliendo = MutableStateFlow(false)

    val estado: StateFlow<CargandoUiState> =
        combine(sesion.hogaresEnServidor, hogares.hogares, tardando, saliendo) { enServidor, lista, tardando, saliendo ->
            CargandoUiState(
                destino = destinoCon(enServidor, lista.isNotEmpty()).takeIf { it != DestinoAcceso.CARGANDO && !saliendo },
                tardando = tardando,
                saliendo = saliendo,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CargandoUiState())

    init {
        viewModelScope.launch {
            delay(esperaAntesDeAvisar)
            tardando.value = true
        }
    }

    fun cerrarSesion(alTerminar: () -> Unit) {
        if (saliendo.value) return
        saliendo.value = true
        viewModelScope.launch {
            vistaTareas.reiniciar()
            sesion.cerrar()
            alTerminar()
        }
    }

    companion object {
        const val ESPERA_ANTES_DE_AVISAR = 8_000L

        val Fabrica = viewModelFactory {
            initializer { contenedor().let { CargandoViewModel(it.sesion, it.hogares, it.vistaTareas) } }
        }
    }
}
