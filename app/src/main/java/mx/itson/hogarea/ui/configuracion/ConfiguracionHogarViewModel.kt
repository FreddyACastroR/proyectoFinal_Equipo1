package mx.itson.hogarea.ui.configuracion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.puedeConfigurar
import mx.itson.hogarea.dominio.reglas.puedeSalir
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.dominio.repositorio.hogarActivoDe
import mx.itson.hogarea.dominio.repositorio.mensaje
import mx.itson.hogarea.ui.contenedor
import java.time.LocalDate

data class ConfiguracionHogarUiState(
    val hogar: Hogar? = null,
    val miUid: String = "",
    val hogares: List<Hogar> = emptyList(),
    val puedeConfigurar: Boolean = false,
    val puedeSalir: Boolean = false,
    val textoVence: String = "",
    val habitaciones: Int = 0,
    val predeterminadas: Int = 0,
    val guardando: Boolean = false,
    val mensaje: String? = null,
)

class ConfiguracionHogarViewModel(
    private val sesion: RepositorioSesion,
    private val perfil: RepositorioPerfil,
    private val hogares: RepositorioHogares,
    private val hoy: () -> LocalDate = { fechaDeHoy() },
) : ViewModel() {
    private data class Accion(val guardando: Boolean = false, val mensaje: String? = null)

    private val accion = MutableStateFlow(Accion())

    val estado: StateFlow<ConfiguracionHogarUiState> = combine(
        hogares.hogares,
        perfil.hogarActivoId,
        sesion.usuarioId,
        hogares.habitaciones,
        accion,
    ) { lista, activoId, uid, habitaciones, accion ->
        val miUid = uid.orEmpty()
        val hogar = hogarActivoDe(lista, activoId)
        val suyas = habitaciones.filter { it.hogarId == hogar?.id }
        ConfiguracionHogarUiState(
            hogar = hogar,
            miUid = miUid,
            hogares = lista,
            puedeConfigurar = hogar != null && puedeConfigurar(hogar, miUid),
            puedeSalir = hogar != null && puedeSalir(hogar, miUid),
            textoVence = textoVence(hogar?.codigoVence, hoy()),
            habitaciones = suyas.size,
            predeterminadas = suyas.sumOf { it.predeterminadas.size },
            guardando = accion.guardando,
            mensaje = accion.mensaje,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ConfiguracionHogarUiState())

    fun elegirHogar(hogarId: String) = perfil.elegirHogar(hogarId)

    fun cambiarNombre(nombre: String) = configurar { hogares.actualizar(it.id, nombre = nombre.trim()) }

    fun cambiarEdicion(puedenEditar: Boolean) = configurar { hogares.actualizar(it.id, miembrosPuedenEditar = puedenEditar) }

    fun cambiarRecordatorios(encendidos: Boolean) = configurar { hogares.actualizar(it.id, recordatorios = encendidos) }

    fun salir(alSalir: (quedaOtroHogar: Boolean) -> Unit) {
        if (accion.value.guardando) return
        accion.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val miUid = miUid()
            val hogar = hogarActivo()
            val resultado = if (hogar != null && puedeSalir(hogar, miUid)) hogares.sacar(hogar.id, miUid) else null
            if (hogar != null && resultado is Resultado.Exito) {
                val otro = hogares.hogares.first().firstOrNull { it.id != hogar.id }
                if (otro != null) perfil.elegirHogar(otro.id)
                accion.update { it.copy(guardando = false) }
                alSalir(otro != null)
            } else {
                accion.update { it.copy(guardando = false, mensaje = resultado?.mensaje ?: it.mensaje) }
            }
        }
    }

    fun mensajeVisto() = accion.update { it.copy(mensaje = null) }

    private fun configurar(cambio: suspend (Hogar) -> Resultado<Unit>) {
        if (accion.value.guardando) return
        accion.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val hogar = hogarActivo()
            val error = if (hogar != null && puedeConfigurar(hogar, miUid())) cambio(hogar).mensaje else null
            accion.update { it.copy(guardando = false, mensaje = error ?: it.mensaje) }
        }
    }

    private fun miUid(): String = sesion.usuarioId.value.orEmpty()

    private suspend fun hogarActivo(): Hogar? = hogarActivoDe(hogares.hogares.first(), perfil.hogarActivoId.first())

    companion object {
        val Fabrica = viewModelFactory {
            initializer { contenedor().let { ConfiguracionHogarViewModel(it.sesion, it.perfil, it.hogares) } }
        }
    }
}
