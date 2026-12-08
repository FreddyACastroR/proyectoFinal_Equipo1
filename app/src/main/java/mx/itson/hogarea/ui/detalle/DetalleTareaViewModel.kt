package mx.itson.hogarea.ui.detalle

import androidx.lifecycle.SavedStateHandle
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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Turno
import mx.itson.hogarea.dominio.reglas.Ventana
import mx.itson.hogarea.dominio.reglas.atrasadaHasta
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.fechaParaAbrir
import mx.itson.hogarea.dominio.reglas.motivoDe
import mx.itson.hogarea.dominio.reglas.puedeAdministrarTareas
import mx.itson.hogarea.dominio.reglas.puedeCompletar
import mx.itson.hogarea.dominio.reglas.puedeDesmarcar
import mx.itson.hogarea.dominio.reglas.puedeEditarTareas
import mx.itson.hogarea.dominio.reglas.textoAtrasada
import mx.itson.hogarea.dominio.reglas.tocaEn
import mx.itson.hogarea.dominio.reglas.turnoDe
import mx.itson.hogarea.dominio.reglas.ventana
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.RepositorioTareas
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.dominio.repositorio.mensaje
import mx.itson.hogarea.ui.contenedor
import java.time.LocalDate

const val MOTIVO_NO_TE_TOCA = "Solo la completa a quien le toca o un administrador del hogar."

enum class AccionDetalle { COMPLETAR, DESMARCAR, PAUSAR, REANUDAR, ELIMINAR }

data class DetalleTareaUiState(
    val cargando: Boolean = true,
    val turno: Turno? = null,
    val hoy: LocalDate = fechaDeHoy(),
    val enPausa: Boolean = false,
    val puedeEditar: Boolean = false,
    val puedeAdministrar: Boolean = false,
    val administradores: List<String> = emptyList(),
    val puedeCompletar: Boolean = false,
    val motivoCompletar: String = "",
    val atrasada: String = "",
    val completadaPor: String = "",
    val muestraDesmarcar: Boolean = false,
    val puedeDesmarcar: Boolean = false,
    val motivoDesmarcar: String = "",
    val enCurso: AccionDetalle? = null,
    val mensaje: String? = null,
) {
    val enviando: Boolean get() = enCurso != null
}

class DetalleTareaViewModel(
    estadoGuardado: SavedStateHandle,
    sesion: RepositorioSesion,
    hogares: RepositorioHogares,
    private val tareas: RepositorioTareas,
    private val fechaActual: () -> LocalDate = { fechaDeHoy() },
) : ViewModel() {
    private val tareaId: String = estadoGuardado.get<String>(ARGUMENTO_ID).orEmpty()
    private val fechaPedida: LocalDate? =
        estadoGuardado.get<Long>(ARGUMENTO_FECHA)?.takeIf { it >= 0 }?.let { LocalDate.ofEpochDay(it) }

    private val enCurso = MutableStateFlow<AccionDetalle?>(null)
    private val mensaje = MutableStateFlow<String?>(null)
    private val envio = combine(enCurso, mensaje) { accion, texto -> accion to texto }

    val estado: StateFlow<DetalleTareaUiState> =
        combine(sesion.usuarioId, hogares.hogares, tareas.tareas, tareas.historial, envio) { uid, hogares, lista, historial, envio ->
            val hoy = fechaActual()
            val tarea = lista.firstOrNull { it.id == tareaId }
                ?: return@combine DetalleTareaUiState(cargando = false, hoy = hoy, enCurso = envio.first, mensaje = envio.second)
            val miUid = uid.orEmpty()
            val hogar = hogares.firstOrNull { it.id == tarea.hogarId } ?: Hogar.VACIO
            val hechas = historial.filter { it.tareaId == tareaId }.mapNotNull { hecha -> hecha.ocurrencia?.let { it to hecha } }.toMap()
            val dia = fechaPedida?.takeIf { tocaEn(tarea, it) || it in hechas } ?: fechaParaAbrir(tarea, hoy)
            val turno = turnoDe(tarea, dia, hechas[dia])
            val hecha = turno.hecha
            val plazo = ventana(tarea, dia, hoy)
            val abierta = plazo == Ventana.Abierta
            val conPermiso = puedeCompletar(hogar, miUid, turno.quienes.map { it.id })
            val esMia = hecha != null && puedeDesmarcar(hecha, miUid)
            val pausadaHasta = tarea.pausadaHasta
            DetalleTareaUiState(
                cargando = false,
                turno = turno,
                hoy = hoy,
                enPausa = pausadaHasta != null && pausadaHasta >= hoy,
                puedeEditar = puedeEditarTareas(hogar, miUid),
                puedeAdministrar = puedeAdministrarTareas(hogar, miUid),
                administradores = hogar.administradores.map { it.corto },
                puedeCompletar = turno.estado == Estado.PENDIENTE && abierta && conPermiso,
                motivoCompletar = when {
                    hecha != null -> ""
                    !abierta -> motivoDe(plazo)
                    !conPermiso -> MOTIVO_NO_TE_TOCA
                    else -> ""
                },
                atrasada = if (turno.estado == Estado.PENDIENTE) atrasadaHasta(tarea, dia, hoy)?.let(::textoAtrasada).orEmpty() else "",
                completadaPor = hecha?.let { hogar.miembro(it.completadaPor)?.persona?.corto }.orEmpty(),
                muestraDesmarcar = esMia,
                puedeDesmarcar = esMia && abierta,
                motivoDesmarcar = if (esMia && !abierta) {
                    "Ya no se puede desmarcar: ${motivoDe(plazo).replaceFirstChar { it.lowercase() }}"
                } else {
                    ""
                },
                enCurso = envio.first,
                mensaje = envio.second,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetalleTareaUiState(hoy = fechaActual()))

    fun completar(alTerminar: () -> Unit) {
        val turno = estado.value.turno ?: return
        if (!estado.value.puedeCompletar) return
        enviar(AccionDetalle.COMPLETAR, alTerminar) { tareas.completar(turno.tarea.hogarId, turno.tarea.id, turno.fecha) }
    }

    fun desmarcar() {
        val turno = estado.value.turno ?: return
        if (!estado.value.puedeDesmarcar) return
        enviar(AccionDetalle.DESMARCAR, reflejado = { it.turno?.estado != Estado.COMPLETADA }) {
            tareas.desmarcar(turno.tarea.hogarId, turno.tarea.id, turno.fecha)
        }
    }

    fun pausar(desde: LocalDate, hasta: LocalDate) {
        val tarea = estado.value.turno?.tarea ?: return
        if (!estado.value.puedeAdministrar) return
        enviar(AccionDetalle.PAUSAR, reflejado = { it.enPausa }) { tareas.pausar(tarea.hogarId, tarea.id, desde, hasta) }
    }

    fun reanudar() {
        val tarea = estado.value.turno?.tarea ?: return
        if (!estado.value.puedeAdministrar) return
        enviar(AccionDetalle.REANUDAR, reflejado = { !it.enPausa }) { tareas.reanudar(tarea.hogarId, tarea.id) }
    }

    fun eliminar(alTerminar: () -> Unit) {
        val tarea = estado.value.turno?.tarea ?: return
        if (!estado.value.puedeAdministrar) return
        enviar(AccionDetalle.ELIMINAR, alTerminar) { tareas.eliminar(tarea.hogarId, tarea.id) }
    }

    fun mensajeVisto() {
        mensaje.value = null
    }

    private fun enviar(
        accion: AccionDetalle,
        alTerminar: (() -> Unit)? = null,
        reflejado: (DetalleTareaUiState) -> Boolean = { true },
        llamada: suspend () -> Resultado<Unit>,
    ) {
        if (!enCurso.compareAndSet(null, accion)) return
        viewModelScope.launch {
            val error = llamada().mensaje
            when {
                error != null -> {
                    mensaje.value = error
                    enCurso.value = null
                }
                alTerminar != null -> alTerminar()
                else -> {
                    withTimeoutOrNull(ESPERA_DEL_CAMBIO) { estado.first { reflejado(it) } }
                    enCurso.value = null
                }
            }
        }
    }

    companion object {
        const val ARGUMENTO_ID = "id"
        const val ARGUMENTO_FECHA = "fecha"
        private const val ESPERA_DEL_CAMBIO = 5_000L

        val Fabrica = viewModelFactory {
            initializer {
                contenedor().let { DetalleTareaViewModel(createSavedStateHandle(), it.sesion, it.hogares, it.tareas) }
            }
        }
    }
}
