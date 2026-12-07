package mx.itson.hogarea.datos.remoto.api.mapeo

import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import mx.itson.hogarea.datos.remoto.api.dto.ErrorDto
import mx.itson.hogarea.datos.remoto.api.jsonApi
import mx.itson.hogarea.dominio.repositorio.Resultado
import retrofit2.HttpException
import java.io.IOException
import java.net.UnknownHostException

class Llamador {
    private val _despertando = MutableStateFlow(false)
    val despertando: StateFlow<Boolean> = _despertando

    suspend fun <T> llamar(bloque: suspend () -> T): Resultado<T> = coroutineScope {
        val aviso = launch {
            delay(ESPERA_ANTES_DE_AVISAR)
            _despertando.value = true
        }
        try {
            Resultado.Exito(bloque())
        } catch (e: HttpException) {
            e.aResultado()
        } catch (e: UnknownHostException) {
            Resultado.SinConexion
        } catch (e: IOException) {
            Resultado.Error("No se pudo conectar con el servidor. Inténtalo de nuevo en un momento.")
        } catch (e: SerializationException) {
            Resultado.Error("El servidor respondió algo inesperado.")
        } finally {
            aviso.cancel()
            _despertando.value = false
        }
    }

    private fun HttpException.aResultado(): Resultado.Error {
        val error = try {
            response()?.errorBody()?.string()?.let { jsonApi.decodeFromString<ErrorDto>(it) }
        } catch (e: Exception) {
            null
        }
        val mensaje = error?.mensaje?.takeIf { it.isNotBlank() } ?: when (code()) {
            401 -> "Tu sesión venció. Vuelve a iniciar sesión."
            403 -> "No tienes permiso para hacer esto."
            404 -> "No se encontró lo que buscabas."
            409 -> "No se puede hacer en este momento."
            else -> "El servidor no pudo completar la operación."
        }
        return Resultado.Error(mensaje, error?.codigo.orEmpty(), code())
    }

    private companion object {
        const val ESPERA_ANTES_DE_AVISAR = 4_000L
    }
}
