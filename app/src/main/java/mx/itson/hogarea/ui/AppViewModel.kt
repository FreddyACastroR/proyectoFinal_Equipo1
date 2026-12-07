package mx.itson.hogarea.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.itson.hogarea.Contenedor
import mx.itson.hogarea.HogareaApp
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion

data class AppUiState(
    val temaOscuro: Boolean? = null,
    val despertando: Boolean = false,
)

fun CreationExtras.contenedor(): Contenedor = (checkNotNull(this[APPLICATION_KEY]) as HogareaApp).contenedor

class AppViewModel(
    private val perfil: RepositorioPerfil,
    sesion: RepositorioSesion,
) : ViewModel() {
    private val temaElegido = MutableStateFlow<Boolean?>(null)

    val estado: StateFlow<AppUiState> =
        combine(perfil.temaOscuro, temaElegido, sesion.despertando) { guardado, elegido, despertando ->
            AppUiState(temaOscuro = elegido ?: guardado, despertando = despertando)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState())

    init {
        viewModelScope.launch { sesion.usuarioId.collect { temaElegido.value = null } }
    }

    fun cambiarTema(oscuro: Boolean) {
        temaElegido.value = oscuro
        perfil.cambiarTema(oscuro)
    }

    companion object {
        val Fabrica = viewModelFactory {
            initializer { contenedor().let { AppViewModel(it.perfil, it.sesion) } }
        }
    }
}
