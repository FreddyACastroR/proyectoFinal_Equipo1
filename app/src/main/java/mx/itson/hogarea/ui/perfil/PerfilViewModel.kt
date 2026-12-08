package mx.itson.hogarea.ui.perfil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mx.itson.hogarea.datos.huella.AlmacenHuella
import mx.itson.hogarea.datos.huella.BovedaHuella
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.reglas.EDAD_MAXIMA
import mx.itson.hogarea.dominio.reglas.completadasDe
import mx.itson.hogarea.dominio.reglas.esAdmin
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.problemaDeNacimiento
import mx.itson.hogarea.dominio.repositorio.RepositorioHogares
import mx.itson.hogarea.dominio.repositorio.RepositorioPerfil
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.RepositorioTareas
import mx.itson.hogarea.dominio.repositorio.CODIGO_CREDENCIALES
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.dominio.repositorio.mensaje
import mx.itson.hogarea.ui.contenedor
import mx.itson.hogarea.ui.inicio.VistaTareas
import java.time.LocalDate
import java.time.YearMonth
import javax.crypto.Cipher

data class HogarDePerfil(
    val id: String,
    val nombre: String,
    val icono: Int,
    val color: Int,
    val parentesco: String,
    val soyAdmin: Boolean,
)

fun hogaresDePerfil(hogares: List<Hogar>, usuarioId: String): List<HogarDePerfil> = hogares.map { hogar ->
    HogarDePerfil(
        id = hogar.id,
        nombre = hogar.nombre,
        icono = hogar.icono,
        color = hogar.color,
        parentesco = hogar.miembro(usuarioId)?.parentesco?.ifBlank { null } ?: "Sin parentesco",
        soyAdmin = esAdmin(hogar, usuarioId),
    )
}

sealed interface PasoHuella {
    data class Reemplazar(val nombre: String) : PasoHuella

    data class Contrasena(val error: String? = null, val verificando: Boolean = false) : PasoHuella

    data class Sensor(val cifrador: Cipher) : PasoHuella
}

data class PerfilUiState(
    val yo: Persona = Persona.NADIE,
    val hogares: List<HogarDePerfil> = emptyList(),
    val puntos: Int = 0,
    val completadas: Int = 0,
    val recordatorios: Boolean = true,
    val huellaDisponible: Boolean = false,
    val huellaEncendida: Boolean = false,
    val pasoHuella: PasoHuella? = null,
    val saliendo: Boolean = false,
    val mensaje: String? = null,
)

private data class PerfilLocal(
    val huellaDisponible: Boolean = false,
    val huellaDe: String? = null,
    val pasoHuella: PasoHuella? = null,
    val saliendo: Boolean = false,
    val mensaje: String? = null,
)

class PerfilViewModel(
    private val sesion: RepositorioSesion,
    private val perfil: RepositorioPerfil,
    hogares: RepositorioHogares,
    tareas: RepositorioTareas,
    private val vistaTareas: VistaTareas,
    private val boveda: AlmacenHuella,
) : ViewModel() {
    private val local = MutableStateFlow(PerfilLocal(boveda.disponible(), boveda.vinculada?.uid))
    private var contrasenaVerificada: String? = null

    val estado: StateFlow<PerfilUiState> =
        combine(sesion.usuarioId, perfil.perfil, hogares.hogares, tareas.historial, local) { uid, persona, lista, historial, local ->
            val yo = persona ?: Persona(uid.orEmpty(), "", sesion.correo)
            PerfilUiState(
                yo = yo,
                hogares = hogaresDePerfil(lista, yo.id),
                puntos = lista.sumOf { it.miembro(yo.id)?.puntos ?: 0 },
                completadas = completadasDe(historial, yo, YearMonth.from(fechaDeHoy())),
                recordatorios = yo.recordatorios,
                huellaDisponible = local.huellaDisponible,
                huellaEncendida = uid != null && local.huellaDe == uid,
                pasoHuella = local.pasoHuella,
                saliendo = local.saliendo,
                mensaje = local.mensaje,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PerfilUiState())

    fun mensajeVisto() = local.update { it.copy(mensaje = null) }

    fun revisarHuella() = local.update { it.copy(huellaDisponible = boveda.disponible(), huellaDe = boveda.vinculada?.uid) }

    fun cambiarRecordatorios(encendidos: Boolean) = perfil.guardarRecordatorios(encendidos)

    fun elegirHogar(id: String) = perfil.elegirHogar(id)

    fun cambiarHuella(encender: Boolean) {
        if (!encender) {
            boveda.borrar()
            contrasenaVerificada = null
            local.update { it.copy(huellaDe = null, pasoHuella = null) }
            return
        }
        if (!boveda.disponible()) {
            local.update { it.copy(huellaDisponible = false) }
            return
        }
        val otra = boveda.vinculada?.takeIf { it.uid != sesion.usuarioId.value }
        local.update {
            it.copy(pasoHuella = if (otra != null) PasoHuella.Reemplazar(otra.nombre.ifBlank { otra.correo }) else PasoHuella.Contrasena())
        }
    }

    fun confirmarReemplazo() = local.update { it.copy(pasoHuella = PasoHuella.Contrasena()) }

    fun verificarContrasena(contrasena: String) {
        val paso = local.value.pasoHuella as? PasoHuella.Contrasena ?: return
        if (paso.verificando || contrasena.isEmpty()) return
        local.update { it.copy(pasoHuella = PasoHuella.Contrasena(verificando = true)) }
        viewModelScope.launch {
            val resultado = sesion.verificarContrasena(contrasena)
            val error = if (resultado is Resultado.Error && resultado.codigo == CODIGO_CREDENCIALES) CONTRASENA_MALA else resultado.mensaje
            if (local.value.pasoHuella !is PasoHuella.Contrasena) return@launch
            if (error != null) {
                local.update { it.copy(pasoHuella = PasoHuella.Contrasena(error = error)) }
                return@launch
            }
            val cifrador = try {
                boveda.cifradorParaGuardar()
            } catch (e: Exception) {
                null
            }
            if (cifrador == null) {
                local.update { it.copy(pasoHuella = null, huellaDe = boveda.vinculada?.uid, mensaje = HUELLA_FALLO) }
            } else {
                contrasenaVerificada = contrasena
                local.update { it.copy(pasoHuella = PasoHuella.Sensor(cifrador), huellaDe = boveda.vinculada?.uid) }
            }
        }
    }

    fun huellaConfirmada(cifrador: Cipher) {
        val contrasena = contrasenaVerificada
        val uid = sesion.usuarioId.value
        contrasenaVerificada = null
        if (contrasena == null || uid == null) {
            local.update { it.copy(pasoHuella = null) }
            return
        }
        val yo = estado.value.yo
        val correo = yo.correo.ifBlank { sesion.correo }
        val guardada = try {
            boveda.guardar(cifrador, uid, yo.corto.ifBlank { correo }, correo, contrasena)
            true
        } catch (e: Exception) {
            false
        }
        local.update {
            it.copy(pasoHuella = null, huellaDe = boveda.vinculada?.uid, mensaje = if (guardada) HUELLA_LISTA else HUELLA_FALLO)
        }
    }

    fun cancelarHuella(motivo: String? = null) {
        contrasenaVerificada = null
        local.update { it.copy(pasoHuella = null, mensaje = motivo) }
    }

    fun cerrarSesion(alTerminar: () -> Unit) {
        if (local.value.saliendo) return
        local.update { it.copy(saliendo = true) }
        viewModelScope.launch {
            vistaTareas.reiniciar()
            sesion.cerrar()
            alTerminar()
        }
    }

    companion object {
        const val HUELLA_LISTA = "Listo. Ya puedes entrar con tu huella en este teléfono."
        const val HUELLA_FALLO = "No se pudo encender la entrada con huella. Inténtalo de nuevo."
        const val CONTRASENA_MALA = "Esa no es tu contraseña. Revisa e inténtalo de nuevo."

        val Fabrica = viewModelFactory {
            initializer {
                val boveda = BovedaHuella(checkNotNull(this[APPLICATION_KEY]))
                contenedor().let { PerfilViewModel(it.sesion, it.perfil, it.hogares, it.tareas, it.vistaTareas, boveda) }
            }
        }
    }
}

data class EditarPerfilUiState(
    val yo: Persona = Persona.NADIE,
    val nombre: String = "",
    val genero: String = "Prefiero no decir",
    val nacimiento: LocalDate? = null,
    val hogares: List<HogarDePerfil> = emptyList(),
    val guardando: Boolean = false,
    val mensaje: String? = null,
    val hoy: LocalDate = fechaDeHoy(),
) {
    val errorNacimiento: String? get() = nacimiento?.let { problemaDeNacimiento(it, hoy) }
    val nacimientoMasAntiguo: LocalDate get() = hoy.minusYears(EDAD_MAXIMA)
    val puedeGuardar: Boolean get() = !guardando && nombre.isNotBlank() && errorNacimiento == null
}

class EditarPerfilViewModel(
    private val perfil: RepositorioPerfil,
    hogares: RepositorioHogares,
    fechaActual: () -> LocalDate = { fechaDeHoy() },
) : ViewModel() {
    private val formulario = MutableStateFlow(EditarPerfilUiState(hoy = fechaActual()))

    val estado: StateFlow<EditarPerfilUiState> = combine(formulario, hogares.hogares) { formulario, lista ->
        formulario.copy(hogares = hogaresDePerfil(lista, formulario.yo.id))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EditarPerfilUiState())

    init {
        viewModelScope.launch {
            val yo = perfil.perfil.filterNotNull().first()
            formulario.update {
                it.copy(yo = yo, nombre = yo.nombre, genero = yo.genero.ifBlank { "Prefiero no decir" }, nacimiento = yo.nacimiento)
            }
        }
    }

    fun cambiarNombre(texto: String) = formulario.update { it.copy(nombre = texto) }

    fun cambiarGenero(genero: String) = formulario.update { it.copy(genero = genero) }

    fun cambiarNacimiento(fecha: LocalDate?) = formulario.update { it.copy(nacimiento = fecha) }

    fun mensajeVisto() = formulario.update { it.copy(mensaje = null) }

    fun guardar(alTerminar: () -> Unit) {
        val actual = formulario.value
        if (!actual.puedeGuardar) return
        formulario.update { it.copy(guardando = true) }
        viewModelScope.launch {
            val error = perfil.actualizar(actual.nombre.trim(), actual.genero, actual.nacimiento).mensaje
            formulario.update { it.copy(guardando = false, mensaje = error) }
            if (error == null) alTerminar()
        }
    }

    companion object {
        val Fabrica = viewModelFactory {
            initializer { contenedor().let { EditarPerfilViewModel(it.perfil, it.hogares) } }
        }
    }
}
