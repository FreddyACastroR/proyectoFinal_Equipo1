package mx.itson.hogarea.ui.tareas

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
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.itson.hogarea.dominio.modelo.Habitacion
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Predeterminada
import mx.itson.hogarea.dominio.modelo.Tarea
import mx.itson.hogarea.dominio.reglas.DIVIDIR_AL_AZAR
import mx.itson.hogarea.dominio.reglas.DIVIDIR_MANUAL
import mx.itson.hogarea.dominio.reglas.EN_EQUIPO
import mx.itson.hogarea.dominio.reglas.ICONO_TAREA
import mx.itson.hogarea.dominio.reglas.NO_APLICA
import mx.itson.hogarea.dominio.reglas.SOLO_UNA_PERSONA
import mx.itson.hogarea.dominio.reglas.TODA_LA_CASA
import mx.itson.hogarea.dominio.reglas.UNA_VEZ
import mx.itson.hogarea.dominio.reglas.aQuienLeToca
import mx.itson.hogarea.dominio.reglas.catalogoPredeterminadas
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.iconoDePredeterminada
import mx.itson.hogarea.dominio.reglas.iconosTarea
import mx.itson.hogarea.dominio.reglas.porTurnos
import mx.itson.hogarea.dominio.reglas.proximas
import mx.itson.hogarea.dominio.reglas.puedeEditarTareas
import mx.itson.hogarea.dominio.reglas.recurrencias
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.RepositorioTareas
import mx.itson.hogarea.dominio.repositorio.hogarActivoDe
import mx.itson.hogarea.dominio.repositorio.mensaje
import mx.itson.hogarea.ui.contenedor
import java.time.LocalDate

data class GrupoPredeterminadas(val habitacion: String, val tareas: List<Predeterminada>)

data class ProximoTurno(val fecha: LocalDate, val persona: Persona)

data class FormularioTareaUiState(
    val editar: Boolean = false,
    val cargando: Boolean = true,
    val hoy: LocalDate = fechaDeHoy(),
    val hogares: List<Hogar> = emptyList(),
    val hogar: Hogar = Hogar.VACIO,
    val predeterminada: Boolean = true,
    val nombre: String = "",
    val icono: String = ICONO_TAREA,
    val descripcion: String = "",
    val habitacion: String = TODA_LA_CASA,
    val habitaciones: List<String> = listOf(TODA_LA_CASA, NO_APLICA),
    val dias: Set<Int> = emptySet(),
    val recurrencia: String = recurrencias.first(),
    val fecha: LocalDate? = null,
    val catalogo: List<GrupoPredeterminadas> = emptyList(),
    val delHogar: List<Predeterminada> = emptyList(),
    val agregando: Boolean = false,
    val errorPredeterminada: String? = null,
    val asignados: List<Persona> = emptyList(),
    val dividir: Boolean = true,
    val alAzar: Boolean = false,
    val reparto: String = SOLO_UNA_PERSONA,
    val proximos: List<ProximoTurno> = emptyList(),
    val guardando: Boolean = false,
    val mensaje: String? = null,
) {
    val recurrente: Boolean get() = predeterminada && dias.isNotEmpty()

    val porTurnos: Boolean get() = recurrente && asignados.size > 1 && dividir

    val datosCompletos: Boolean
        get() = !cargando && hogar.id.isNotEmpty() && nombre.isNotBlank() && if (predeterminada) dias.isNotEmpty() else fecha != null

    val puedeGuardar: Boolean get() = datosCompletos && asignados.isNotEmpty() && !guardando
}

private data class DatosFormulario(
    val usuarioId: String,
    val hogares: List<Hogar>,
    val hogarActivoId: String?,
    val habitaciones: List<Habitacion>,
    val predeterminadas: List<Predeterminada>,
)

private data class Formulario(
    val original: Tarea? = null,
    val hogarId: String? = null,
    val predeterminada: Boolean = true,
    val elegida: Predeterminada? = null,
    val nombre: String = "",
    val icono: String = ICONO_TAREA,
    val descripcion: String = "",
    val habitacion: String? = null,
    val dias: Set<Int> = emptySet(),
    val recurrencia: String = recurrencias.first(),
    val fecha: LocalDate? = null,
    val asignados: List<Persona>? = null,
    val dividir: Boolean = true,
    val alAzar: Boolean = false,
    val agregando: Boolean = false,
    val errorPredeterminada: String? = null,
    val guardando: Boolean = false,
    val mensaje: String? = null,
)

class FormularioTareaViewModel(
    sesion: RepositorioSesion,
    perfil: RepositorioPerfil,
    private val hogares: RepositorioHogares,
    private val tareas: RepositorioTareas,
    private val tareaId: String? = null,
    private val hoy: () -> LocalDate = { fechaDeHoy() },
) : ViewModel() {
    private val formulario = MutableStateFlow(Formulario())

    private val datos = combine(
        sesion.usuarioId,
        hogares.hogares,
        perfil.hogarActivoId,
        hogares.habitaciones,
        hogares.predeterminadas,
    ) { usuarioId, lista, hogarActivoId, habitaciones, predeterminadas ->
        DatosFormulario(usuarioId.orEmpty(), lista, hogarActivoId, habitaciones, predeterminadas)
    }

    val estado: StateFlow<FormularioTareaUiState> = combine(datos, formulario) { datos, formulario -> estadoDe(datos, formulario) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FormularioTareaUiState(editar = tareaId != null, hoy = hoy()))

    init {
        if (tareaId != null) {
            viewModelScope.launch {
                val original = tareas.tareas.mapNotNull { lista -> lista.firstOrNull { it.id == tareaId } }.first()
                formulario.update { it.desde(original) }
            }
        }
    }

    fun elegirHogar(hogarId: String) {
        if (tareaId != null || hogarId == estado.value.hogar.id) return
        formulario.update { it.copy(hogarId = hogarId, habitacion = null, elegida = null, asignados = null) }
    }

    fun cambiarTipo(predeterminada: Boolean) = formulario.update { it.copy(predeterminada = predeterminada) }

    fun cambiarNombre(nombre: String) = formulario.update { it.copy(nombre = nombre) }

    fun cambiarIcono(icono: String) {
        if (icono in iconosTarea) formulario.update { it.copy(icono = icono) }
    }

    fun cambiarDescripcion(descripcion: String) = formulario.update { it.copy(descripcion = descripcion) }

    fun cambiarHabitacion(habitacion: String) = formulario.update { it.copy(habitacion = habitacion) }

    fun cambiarFecha(fecha: LocalDate) {
        if (fecha >= hoy()) formulario.update { it.copy(fecha = fecha) }
    }

    fun alternarDia(dia: Int) {
        if (dia in 0..6) formulario.update { it.copy(dias = if (dia in it.dias) it.dias - dia else it.dias + dia) }
    }

    fun cambiarRecurrencia(recurrencia: String) {
        if (recurrencia in recurrencias) formulario.update { it.copy(recurrencia = recurrencia) }
    }

    fun elegirPredeterminada(predeterminada: Predeterminada) {
        val habitacion = habitacionDelHogar(predeterminada.habitacion)
        formulario.update {
            it.copy(
                predeterminada = true,
                elegida = predeterminada.copy(nombre = predeterminada.nombre.trim()),
                habitacion = habitacion,
            )
        }
    }

    fun agregarPredeterminada(nombre: String, icono: String, habitacion: String, alTerminar: () -> Unit) {
        val actual = estado.value
        val limpio = nombre.trim()
        val repetida = (catalogoPredeterminadas + actual.delHogar).any { it.nombre.equals(limpio, ignoreCase = true) }
        val error = when {
            formulario.value.agregando -> return
            actual.hogar.id.isEmpty() -> "Elige primero un hogar."
            limpio.isEmpty() -> "Escribe el nombre de la tarea."
            repetida -> "Ya existe una tarea predeterminada con ese nombre."
            else -> null
        }
        if (error != null) {
            formulario.update { it.copy(errorPredeterminada = error) }
            return
        }
        formulario.update { it.copy(agregando = true, errorPredeterminada = null) }
        viewModelScope.launch {
            val fallo = hogares.agregarPredeterminada(actual.hogar.id, limpio, icono, habitacion).mensaje
            formulario.update { it.copy(agregando = false, errorPredeterminada = fallo) }
            if (fallo == null) {
                elegirPredeterminada(Predeterminada(limpio, icono, habitacion, hogarId = actual.hogar.id))
                alTerminar()
            }
        }
    }

    fun errorPredeterminadaVisto() = formulario.update { it.copy(errorPredeterminada = null) }

    fun alternarAsignado(persona: Persona) {
        val actuales = estado.value.asignados
        val marcado = actuales.any { it.id == persona.id }
        formulario.update { it.copy(asignados = if (marcado) actuales.filterNot { a -> a.id == persona.id } else actuales + persona) }
    }

    fun cambiarDividir(dividir: Boolean) = formulario.update { it.copy(dividir = dividir) }

    fun cambiarAlAzar(alAzar: Boolean) {
        if (alAzar && !formulario.value.alAzar) revolver()
        formulario.update { it.copy(alAzar = alAzar) }
    }

    fun revolver() {
        val antes = estado.value.asignados
        var despues = antes.shuffled()
        var intentos = 0
        while (despues == antes && antes.size > 1 && intentos < 10) {
            despues = antes.shuffled()
            intentos++
        }
        formulario.update { it.copy(asignados = despues) }
    }

    fun mover(posicion: Int, pasos: Int) {
        val orden = estado.value.asignados.toMutableList()
        val destino = posicion + pasos
        if (posicion !in orden.indices || destino !in orden.indices) return
        orden.add(destino, orden.removeAt(posicion))
        formulario.update { it.copy(asignados = orden) }
    }

    fun guardar(alTerminar: () -> Unit) {
        val actual = estado.value
        if (!actual.puedeGuardar || formulario.value.guardando) return
        val tarea = tareaDe(actual, formulario.value.original)
        formulario.update { it.copy(guardando = true, mensaje = null) }
        viewModelScope.launch {
            val error = tareas.guardar(tarea).mensaje
            if (error == null) {
                alTerminar()
            } else {
                formulario.update { it.copy(guardando = false, mensaje = error) }
            }
        }
    }

    fun mensajeVisto() = formulario.update { it.copy(mensaje = null) }

    private fun habitacionDelHogar(nombre: String): String =
        estado.value.habitaciones.firstOrNull { it.equals(nombre.trim(), ignoreCase = true) } ?: TODA_LA_CASA

    private fun estadoDe(datos: DatosFormulario, formulario: Formulario): FormularioTareaUiState {
        val original = formulario.original
        val editables = datos.hogares.filter { puedeEditarTareas(it, datos.usuarioId) }
        val hogar = if (tareaId != null) {
            datos.hogares.firstOrNull { it.id == original?.hogarId }
        } else {
            editables.firstOrNull { it.id == formulario.hogarId }
                ?: hogarActivoDe(datos.hogares, datos.hogarActivoId)?.takeIf { puedeEditarTareas(it, datos.usuarioId) }
                ?: editables.firstOrNull()
        } ?: Hogar.VACIO
        val cuartos = datos.habitaciones.filter { it.hogarId == hogar.id }
        val propias = datos.predeterminadas.filter { it.hogarId == hogar.id }
        val asignados = (formulario.asignados ?: listOfNotNull(hogar.miembro(datos.usuarioId)?.persona))
            .mapNotNull { hogar.miembro(it.id)?.persona }
        val recurrente = formulario.predeterminada && formulario.dias.isNotEmpty()
        val estado = FormularioTareaUiState(
            editar = tareaId != null,
            cargando = tareaId != null && original == null,
            hoy = hoy(),
            hogares = editables,
            hogar = hogar,
            predeterminada = formulario.predeterminada,
            nombre = if (formulario.predeterminada) formulario.elegida?.nombre.orEmpty() else formulario.nombre,
            icono = if (formulario.predeterminada) formulario.elegida?.icono ?: ICONO_TAREA else formulario.icono,
            descripcion = formulario.descripcion,
            habitacion = formulario.habitacion ?: cuartos.firstOrNull()?.nombre ?: TODA_LA_CASA,
            habitaciones = cuartos.map { it.nombre } + listOf(TODA_LA_CASA, NO_APLICA),
            dias = formulario.dias,
            recurrencia = formulario.recurrencia,
            fecha = formulario.fecha,
            catalogo = catalogoPredeterminadas.groupBy { it.habitacion }.map { (habitacion, lista) -> GrupoPredeterminadas(habitacion, lista) },
            delHogar = propias + deLasHabitaciones(cuartos, propias),
            agregando = formulario.agregando,
            errorPredeterminada = formulario.errorPredeterminada,
            asignados = asignados,
            dividir = formulario.dividir,
            alAzar = formulario.alAzar,
            reparto = when {
                asignados.size <= 1 -> SOLO_UNA_PERSONA
                recurrente && formulario.dividir -> if (formulario.alAzar) DIVIDIR_AL_AZAR else DIVIDIR_MANUAL
                else -> EN_EQUIPO
            },
            guardando = formulario.guardando,
            mensaje = formulario.mensaje,
        )
        val tarea = tareaDe(estado, original)
        val proximos = if (tarea.porTurnos) {
            proximas(tarea, estado.hoy, 4).mapNotNull { dia -> aQuienLeToca(tarea, dia).firstOrNull()?.let { ProximoTurno(dia, it) } }
        } else {
            emptyList()
        }
        return estado.copy(proximos = proximos)
    }

    private fun deLasHabitaciones(cuartos: List<Habitacion>, propias: List<Predeterminada>): List<Predeterminada> {
        val conocidas = (catalogoPredeterminadas + propias).map { it.nombre.trim().lowercase() }.toMutableSet()
        return cuartos.flatMap { cuarto ->
            cuarto.predeterminadas.map { nombre ->
                Predeterminada(nombre.trim(), iconoDePredeterminada(nombre, propias), cuarto.nombre, hogarId = cuarto.hogarId)
            }
        }.filter { it.nombre.isNotEmpty() && conocidas.add(it.nombre.lowercase()) }
    }

    private fun tareaDe(estado: FormularioTareaUiState, original: Tarea?): Tarea {
        val nueva = Tarea(
            id = original?.id.orEmpty(),
            nombre = estado.nombre.trim(),
            hogar = estado.hogar.nombre,
            habitacion = estado.habitacion,
            asignados = estado.asignados,
            descripcion = estado.descripcion.trim(),
            recurrencia = if (estado.predeterminada) estado.recurrencia else UNA_VEZ,
            reparto = estado.reparto,
            predeterminada = estado.predeterminada,
            dias = if (estado.predeterminada) estado.dias else emptySet(),
            fecha = if (estado.predeterminada) null else estado.fecha,
            fechaInicio = estado.hoy,
            pausadaDesde = original?.pausadaDesde,
            pausadaHasta = original?.pausadaHasta,
            hogarId = estado.hogar.id,
            icono = estado.icono,
        )
        val mismosTurnos = original != null && original.dias == nueva.dias && original.fecha == nueva.fecha &&
            original.recurrencia == nueva.recurrencia && original.reparto == nueva.reparto &&
            original.asignados.map { it.id } == nueva.asignados.map { it.id }
        return if (mismosTurnos) nueva.copy(fechaInicio = original?.fechaInicio ?: estado.hoy) else nueva
    }

    private fun Formulario.desde(tarea: Tarea): Formulario {
        val icono = tarea.icono.takeIf { it in iconosTarea } ?: ICONO_TAREA
        return copy(
            original = tarea,
            predeterminada = tarea.predeterminada,
            elegida = if (tarea.predeterminada) Predeterminada(tarea.nombre, icono, tarea.habitacion) else null,
            nombre = tarea.nombre,
            icono = icono,
            descripcion = tarea.descripcion,
            habitacion = tarea.habitacion,
            dias = tarea.dias,
            recurrencia = tarea.recurrencia.takeIf { it in recurrencias } ?: recurrencias.first(),
            fecha = tarea.fecha,
            asignados = tarea.asignados,
            dividir = !tarea.reparto.startsWith(EN_EQUIPO),
            alAzar = tarea.reparto == DIVIDIR_AL_AZAR,
        )
    }

    companion object {
        const val ARGUMENTO_ID = "id"

        val Fabrica = viewModelFactory {
            initializer {
                val tareaId = createSavedStateHandle().get<String>(ARGUMENTO_ID)
                contenedor().let { FormularioTareaViewModel(it.sesion, it.perfil, it.hogares, it.tareas, tareaId) }
            }
        }
    }
}
