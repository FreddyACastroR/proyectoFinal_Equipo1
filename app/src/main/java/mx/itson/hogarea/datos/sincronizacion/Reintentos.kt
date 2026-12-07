package mx.itson.hogarea.datos.sincronizacion

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retryWhen

private const val ESPERA_INICIAL = 500L
private const val ESPERA_MAXIMA = 30_000L
private const val DUPLICACIONES = 6L

fun esperaDeReintento(intento: Long): Long = minOf(ESPERA_MAXIMA, ESPERA_INICIAL shl intento.coerceIn(0, DUPLICACIONES).toInt())

fun <T> Flow<T>.reintentando(espera: (Long) -> Long = ::esperaDeReintento): Flow<T> = retryWhen { _, intento ->
    delay(espera(intento))
    true
}
