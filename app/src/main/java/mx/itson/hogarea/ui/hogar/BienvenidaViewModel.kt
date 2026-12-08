package mx.itson.hogarea.ui.hogar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.ui.contenedor
import mx.itson.hogarea.ui.inicio.VistaTareas

data class BienvenidaUiState(
    val nombre: String = "",
    val correo: String = "",
    val saliendo: Boolean = false,
    val conHogares: Boolean = false,
)

class BienvenidaViewModel(
    private val sesion: RepositorioSesion,
    perfil: RepositorioPerfil,
    hogares: RepositorioHogares,
    private val vistaTareas: VistaTareas,
) : ViewModel() {
    private val saliendo = MutableStateFlow(false)

    private val llegaronHogares = hogares.hogares.map { it.isNotEmpty() }.dropWhile { it }

    val estado: StateFlow<BienvenidaUiState> = combine(perfil.perfil, saliendo, llegaronHogares) { persona, saliendo, conHogares ->
        BienvenidaUiState(
            nombre = persona?.corto.orEmpty(),
            correo = persona?.correo ?: sesion.correo,
            saliendo = saliendo,
            conHogares = conHogares,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BienvenidaUiState(correo = sesion.correo))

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
        val Fabrica = viewModelFactory {
            initializer { contenedor().let { BienvenidaViewModel(it.sesion, it.perfil, it.hogares, it.vistaTareas) } }
        }
    }
}
