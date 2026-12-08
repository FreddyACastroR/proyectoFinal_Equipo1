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
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import java.time.LocalDate

data class AppUiState(
    val listo: Boolean = false,
    val conSesion: Boolean = false,
    val conHogares: Boolean = false,
    val temaOscuro: Boolean? = null,
    val despertando: Boolean = false,
    val ordenPersonas: Map<String, Int> = emptyMap(),
)

fun CreationExtras.contenedor(): Contenedor = (checkNotNull(this[APPLICATION_KEY]) as HogareaApp).contenedor

class AppViewModel(
    private val perfil: RepositorioPerfil,
    sesion: RepositorioSesion,
    hogares: RepositorioHogares,
) : ViewModel() {
    private val temaElegido = MutableStateFlow<Boolean?>(null)

    val estado: StateFlow<AppUiState> =
        combine(perfil.temaOscuro, temaElegido, sesion.despertando, sesion.usuarioId, hogares.hogares) { guardado, elegido, despertando, uid, lista ->
            AppUiState(
                listo = true,
                conSesion = uid != null,
                conHogares = lista.isNotEmpty(),
                temaOscuro = elegido ?: guardado,
                despertando = despertando,
                ordenPersonas = ordenDe(lista),
            )
        }.stateIn(viewModelScope, SharingStarted.Eagerly, AppUiState())

    init {
        viewModelScope.launch { sesion.usuarioId.collect { temaElegido.value = null } }
    }

    private fun ordenDe(hogares: List<Hogar>): Map<String, Int> =
        hogares.flatMap { it.miembros }
            .sortedWith(compareBy({ it.unidoEl ?: LocalDate.MAX }, { it.persona.id }))
            .map { it.persona.id }
            .distinct()
            .withIndex()
            .associate { (posicion, id) -> id to posicion }

    fun cambiarTema(oscuro: Boolean) {
        temaElegido.value = oscuro
        perfil.cambiarTema(oscuro)
    }

    companion object {
        val Fabrica = viewModelFactory {
            initializer { contenedor().let { AppViewModel(it.perfil, it.sesion, it.hogares) } }
        }
    }
}
