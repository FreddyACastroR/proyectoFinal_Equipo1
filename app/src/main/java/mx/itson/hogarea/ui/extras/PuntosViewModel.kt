package mx.itson.hogarea.ui.extras

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.itson.hogarea.dominio.modelo.Canje
import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Reconocimiento
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.podioDelMes
import mx.itson.hogarea.dominio.reglas.puedeAgregarRecompensas
import mx.itson.hogarea.dominio.reglas.puntosDe
import mx.itson.hogarea.dominio.reglas.reconocimientosDelMes
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioPuntos
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.RepositorioTareas
import mx.itson.hogarea.dominio.repositorio.hogarActivoDe
import mx.itson.hogarea.dominio.repositorio.mensaje
import mx.itson.hogarea.ui.contenedor
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

data class RecompensaDePuntos(val id: String, val nombre: String, val costo: Int, val faltan: Int) {
    val alcanza: Boolean get() = faltan == 0
}

data class PuntosUiState(
    val yo: Persona = Persona.NADIE,
    val hogarId: String = "",
    val hogar: String = "",
    val mes: String = "",
    val disponibles: Int = 0,
    val ganados: Int = 0,
    val podio: List<Pair<Persona, Int>> = emptyList(),
    val reconocimientos: List<Reconocimiento> = emptyList(),
    val recompensas: List<RecompensaDePuntos> = emptyList(),
    val canjes: List<Canje> = emptyList(),
    val puedeAgregar: Boolean = false,
    val porCanjear: RecompensaDePuntos? = null,
    val canjeando: Boolean = false,
    val nuevaAbierta: Boolean = false,
    val guardando: Boolean = false,
    val mensaje: String? = null,
) {
    val siguiente: RecompensaDePuntos? get() = recompensas.filter { !it.alcanza }.minByOrNull { it.costo }
}

private data class PuntosBase(val yo: Persona, val hogar: Hogar?, val historial: List<Completada>)

private data class PuntosLocal(
    val porCanjear: String? = null,
    val canjeando: Boolean = false,
    val nuevaAbierta: Boolean = false,
    val guardando: Boolean = false,
    val mensaje: String? = null,
)

class PuntosViewModel(
    sesion: RepositorioSesion,
    perfil: RepositorioPerfil,
    hogares: RepositorioHogares,
    tareas: RepositorioTareas,
    private val puntos: RepositorioPuntos,
) : ViewModel() {
    private val local = MutableStateFlow(PuntosLocal())

    private val base = combine(
        sesion.usuarioId,
        perfil.perfil,
        perfil.hogarActivoId,
        hogares.hogares,
        tareas.historial,
    ) { uid, persona, activoId, lista, historial ->
        PuntosBase(persona ?: Persona(uid.orEmpty(), "", sesion.correo), hogarActivoDe(lista, activoId), historial)
    }

    val estado: StateFlow<PuntosUiState> = combine(base, puntos.recompensas, puntos.canjes, local) { base, recompensas, canjes, local ->
        val hogar = base.hogar ?: return@combine PuntosUiState(yo = base.yo, mensaje = local.mensaje)
        val mes = YearMonth.from(fechaDeHoy())
        val disponibles = hogar.miembro(base.yo.id)?.puntos ?: 0
        val delHogar = recompensas.filter { it.hogarId == hogar.id }
            .map { RecompensaDePuntos(it.id, it.nombre, it.costo, (it.costo - disponibles).coerceAtLeast(0)) }
        PuntosUiState(
            yo = base.yo,
            hogarId = hogar.id,
            hogar = hogar.nombre,
            mes = mes.format(formatoMes),
            disponibles = disponibles,
            ganados = puntosDe(base.historial, base.yo, mes, hogar.id),
            podio = podioDelMes(base.historial, hogar, mes),
            reconocimientos = reconocimientosDelMes(base.historial, hogar, mes),
            recompensas = delHogar,
            canjes = canjes.filter { it.hogarId == hogar.id && it.persona.id == base.yo.id },
            puedeAgregar = puedeAgregarRecompensas(hogar, base.yo.id),
            porCanjear = delHogar.firstOrNull { it.id == local.porCanjear },
            canjeando = local.canjeando,
            nuevaAbierta = local.nuevaAbierta,
            guardando = local.guardando,
            mensaje = local.mensaje,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PuntosUiState())

    fun mensajeVisto() = local.update { it.copy(mensaje = null) }

    fun pedirCanje(recompensaId: String) {
        val recompensa = estado.value.recompensas.firstOrNull { it.id == recompensaId } ?: return
        if (recompensa.alcanza) local.update { it.copy(porCanjear = recompensaId) }
    }

    fun cancelarCanje() {
        if (!local.value.canjeando) local.update { it.copy(porCanjear = null) }
    }

    fun confirmarCanje() {
        val actual = estado.value
        val recompensa = actual.porCanjear ?: return
        if (local.value.canjeando || !recompensa.alcanza) return
        local.update { it.copy(canjeando = true) }
        viewModelScope.launch {
            val error = puntos.canjear(actual.hogarId, recompensa.id).mensaje
            local.update { it.copy(canjeando = false, porCanjear = null, mensaje = error) }
        }
    }

    fun abrirNueva() {
        if (estado.value.puedeAgregar) local.update { it.copy(nuevaAbierta = true) }
    }

    fun cerrarNueva() {
        if (!local.value.guardando) local.update { it.copy(nuevaAbierta = false) }
    }

    fun agregarRecompensa(nombre: String, costo: Int) {
        val actual = estado.value
        if (local.value.guardando || !actual.puedeAgregar || nombre.isBlank() || costo <= 0) return
        local.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val error = puntos.agregarRecompensa(actual.hogarId, nombre.trim(), costo).mensaje
            local.update { it.copy(guardando = false, nuevaAbierta = false, mensaje = error) }
        }
    }

    companion object {
        private val formatoMes = DateTimeFormatter.ofPattern("MMMM", Locale.forLanguageTag("es-MX"))

        val Fabrica = viewModelFactory {
            initializer { contenedor().let { PuntosViewModel(it.sesion, it.perfil, it.hogares, it.tareas, it.puntos) } }
        }
    }
}
