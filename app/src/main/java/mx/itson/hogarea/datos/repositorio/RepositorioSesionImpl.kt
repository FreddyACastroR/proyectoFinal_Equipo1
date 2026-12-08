package mx.itson.hogarea.datos.repositorio

import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import mx.itson.hogarea.datos.remoto.api.HogareaApi
import mx.itson.hogarea.datos.remoto.api.mapeo.Llamador
import mx.itson.hogarea.datos.remoto.auth.FuenteAuth
import mx.itson.hogarea.datos.remoto.firestore.FuenteFirestore
import mx.itson.hogarea.datos.remoto.firestore.dto.PerfilDoc
import mx.itson.hogarea.datos.sincronizacion.Sincronizador
import mx.itson.hogarea.dominio.repositorio.RepositorioSesion
import mx.itson.hogarea.dominio.repositorio.Resultado
import mx.itson.hogarea.dominio.repositorio.transformar
import java.time.LocalDate

class RepositorioSesionImpl(
    private val auth: FuenteAuth,
    private val firestore: FuenteFirestore,
    private val sincronizador: Sincronizador,
    private val api: HogareaApi,
    private val llamador: Llamador,
) : RepositorioSesion {
    override val usuarioId: StateFlow<String?> = auth.usuarioId
    override val correo: String get() = auth.correo
    override val cargado: StateFlow<Boolean> = sincronizador.cargado
    override val despertando: StateFlow<Boolean> = llamador.despertando
    override val hogaresEnServidor: Flow<Int?> =
        combine(auth.usuarioId, sincronizador.hogaresDelServidor) { uid, hogares -> hogares?.takeIf { it.usuarioId == uid }?.cuantos }

    override suspend fun iniciar(correo: String, contrasena: String): Resultado<Unit> {
        val resultado = auth.iniciar(correo, contrasena)
        if (resultado is Resultado.Exito) {
            asegurarPerfil(resultado.valor)
            entrar(resultado.valor)
        }
        return resultado.transformar { }
    }

    private suspend fun asegurarPerfil(uid: String) {
        try {
            withTimeout(ESPERA_PERFIL) {
                if (!firestore.existePerfil(uid)) {
                    firestore.crearPerfil(uid, PerfilDoc(nombre = auth.correo.substringBefore("@"), correo = auth.correo))
                }
            }
        } catch (e: Exception) {
            return
        }
    }

    override suspend fun registrar(
        nombre: String,
        genero: String,
        nacimiento: LocalDate?,
        correo: String,
        contrasena: String,
    ): Resultado<Unit> {
        val resultado = auth.registrar(correo, contrasena)
        if (resultado !is Resultado.Exito) return resultado.transformar { }
        val perfil = PerfilDoc(nombre.trim(), correo.trim().lowercase(), genero, nacimiento?.toString())
        try {
            withTimeout(ESPERA_PERFIL) { firestore.crearPerfil(resultado.valor, perfil) }
        } catch (e: TimeoutCancellationException) {
            return Resultado.SinConexion
        } catch (e: Exception) {
            return Resultado.Error("La cuenta se creó, pero no se pudo guardar tu perfil. Inicia sesión para terminar.")
        }
        entrar(resultado.valor)
        return Resultado.Exito(Unit)
    }

    override suspend fun recuperar(correo: String): Resultado<Unit> = auth.enviarRecuperacion(correo)

    override suspend fun verificarContrasena(contrasena: String): Resultado<Unit> = auth.verificarContrasena(contrasena)

    override suspend fun cerrar() {
        sincronizador.detenerYEsperar()
        auth.salir()
        sincronizador.vaciar()
    }

    private suspend fun entrar(uid: String) {
        sincronizador.iniciar(uid)
        withTimeoutOrNull(ESPERA_PRIMERA_CARGA) { sincronizador.hogaresDelServidor.first { it?.usuarioId == uid } }
        llamador.llamar { api.salud() }
    }

    private companion object {
        const val ESPERA_PERFIL = 15_000L
        const val ESPERA_PRIMERA_CARGA = 10_000L
    }
}
