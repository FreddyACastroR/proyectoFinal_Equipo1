package mx.itson.hogarea.ui.configuracion

import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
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
import mx.itson.hogarea.dominio.modelo.Miembro
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.reglas.completadasDe
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.puedeCambiarParentesco
import mx.itson.hogarea.dominio.reglas.puedeCambiarPermiso
import mx.itson.hogarea.dominio.reglas.puedeConfigurar
import mx.itson.hogarea.dominio.reglas.puedeQuitarAdmin
import mx.itson.hogarea.dominio.reglas.puedeSacar
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.RepositorioTareas
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.dominio.repositorio.hogarActivoDe
import mx.itson.hogarea.dominio.repositorio.mensaje
import mx.itson.hogarea.ui.contenedor
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

internal const val ARGUMENTO_ID = "id"

private val mexico: Locale = Locale.forLanguageTag("es-MX")
private val formatoVence = DateTimeFormatter.ofPattern("d 'de' MMMM", mexico)
private val formatoUnion = DateTimeFormatter.ofPattern("d MMM yyyy", mexico)

internal fun textoVence(vence: LocalDate?, hoy: LocalDate): String = when {
    vence == null -> "Sin fecha de vencimiento"
    vence.isBefore(hoy) -> "Venció el ${vence.format(formatoVence)}"
    vence == hoy -> "Vence hoy"
    vence == hoy.plusDays(1) -> "Vence mañana"
    else -> "Vence el ${vence.format(formatoVence)}"
}

internal fun textoUnion(unidoEl: LocalDate?): String = unidoEl?.format(formatoUnion)?.replace(".", "") ?: "Sin fecha"

data class DetalleMiembro(
    val miembro: Miembro,
    val soyYo: Boolean = false,
    val unidoEl: String = "",
    val completadasDelMes: Int = 0,
    val puedeCambiarPermiso: Boolean = false,
    val puedeQuitarAdmin: Boolean = false,
    val puedeCambiarParentesco: Boolean = false,
    val puedeSacar: Boolean = false,
) {
    val esAdmin: Boolean get() = miembro.permiso == Permiso.ADMIN
}

data class MiembrosUiState(
    val hogar: Hogar? = null,
    val miUid: String = "",
    val puedeConfigurar: Boolean = false,
    val textoVence: String = "",
    val detalle: DetalleMiembro? = null,
    val generando: Boolean = false,
    val guardando: Boolean = false,
    val mensaje: String? = null,
)

class MiembrosViewModel(
    private val sesion: RepositorioSesion,
    private val perfil: RepositorioPerfil,
    private val hogares: RepositorioHogares,
    tareas: RepositorioTareas,
    private val miembroId: String? = null,
    private val hoy: () -> LocalDate = { fechaDeHoy() },
) : ViewModel() {
    private data class Accion(val generando: Boolean = false, val guardando: Boolean = false, val mensaje: String? = null)

    private val accion = MutableStateFlow(Accion())

    val estado: StateFlow<MiembrosUiState> = combine(
        hogares.hogares,
        perfil.hogarActivoId,
        sesion.usuarioId,
        tareas.historial,
        accion,
    ) { lista, activoId, uid, historial, accion ->
        val miUid = uid.orEmpty()
        val hogar = hogarActivoDe(lista, activoId)
        val fecha = hoy()
        val miembro = miembroId?.let { hogar?.miembro(it) }
        MiembrosUiState(
            hogar = hogar,
            miUid = miUid,
            puedeConfigurar = hogar != null && puedeConfigurar(hogar, miUid),
            textoVence = textoVence(hogar?.codigoVence, fecha),
            detalle = if (hogar == null || miembro == null) {
                null
            } else {
                val suId = miembro.persona.id
                DetalleMiembro(
                    miembro = miembro,
                    soyYo = suId == miUid,
                    unidoEl = textoUnion(miembro.unidoEl),
                    completadasDelMes = completadasDe(historial, miembro.persona, YearMonth.from(fecha), hogar.id),
                    puedeCambiarPermiso = puedeCambiarPermiso(hogar, miUid),
                    puedeQuitarAdmin = puedeQuitarAdmin(hogar, suId),
                    puedeCambiarParentesco = puedeCambiarParentesco(hogar, miUid, suId),
                    puedeSacar = puedeSacar(hogar, miUid, suId),
                )
            },
            generando = accion.generando,
            guardando = accion.guardando,
            mensaje = accion.mensaje,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MiembrosUiState())

    fun generarCodigo() {
        if (accion.value.generando) return
        accion.update { it.copy(generando = true) }
        viewModelScope.launch {
            val hogar = hogarActivo()
            val error = if (hogar != null && puedeConfigurar(hogar, miUid())) hogares.generarCodigo(hogar.id).mensaje else null
            accion.update { it.copy(generando = false, mensaje = error ?: it.mensaje) }
        }
    }

    fun cambiarPermiso(permiso: Permiso) = guardar { hogar, miUid, suId ->
        val permitido = puedeCambiarPermiso(hogar, miUid) && (permiso == Permiso.ADMIN || puedeQuitarAdmin(hogar, suId))
        if (permitido) hogares.cambiarPermiso(hogar.id, suId, permiso) else null
    }

    fun cambiarParentesco(parentesco: String) = guardar { hogar, miUid, suId ->
        if (puedeCambiarParentesco(hogar, miUid, suId)) hogares.cambiarParentesco(hogar.id, suId, parentesco.trim()) else null
    }

    fun sacar(alSacar: () -> Unit) = guardar(alSacar) { hogar, miUid, suId ->
        if (puedeSacar(hogar, miUid, suId)) hogares.sacar(hogar.id, suId) else null
    }

    fun mensajeVisto() = accion.update { it.copy(mensaje = null) }

    private fun guardar(
        alTerminar: () -> Unit = {},
        cambio: suspend (hogar: Hogar, miUid: String, suId: String) -> Resultado<Unit>?,
    ) {
        val suId = miembroId ?: return
        if (accion.value.guardando) return
        accion.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val resultado = hogarActivo()?.let { cambio(it, miUid(), suId) }
            accion.update { it.copy(guardando = false, mensaje = resultado?.mensaje ?: it.mensaje) }
            if (resultado is Resultado.Exito) alTerminar()
        }
    }

    private fun miUid(): String = sesion.usuarioId.value.orEmpty()

    private suspend fun hogarActivo(): Hogar? = hogarActivoDe(hogares.hogares.first(), perfil.hogarActivoId.first())

    companion object {
        val Fabrica = viewModelFactory {
            initializer {
                val miembroId = createSavedStateHandle().get<String>(ARGUMENTO_ID)
                contenedor().let { MiembrosViewModel(it.sesion, it.perfil, it.hogares, it.tareas, miembroId) }
            }
        }
    }
}
