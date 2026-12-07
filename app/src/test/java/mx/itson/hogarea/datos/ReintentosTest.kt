package mx.itson.hogarea.datos

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import mx.itson.hogarea.datos.sincronizacion.esperaDeReintento
import mx.itson.hogarea.datos.sincronizacion.reintentando
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReintentosTest {
    @Test
    fun unListenerQueFallaSeVuelveAConectarHastaRecibirDatos() = runTest {
        var intentos = 0
        val listener = flow {
            intentos++
            if (intentos < 3) throw IllegalStateException("PERMISSION_DENIED")
            emit(listOf("Casa Nainari", "Depa Obregón"))
        }
        assertEquals(listOf("Casa Nainari", "Depa Obregón"), listener.reintentando().first())
        assertEquals(3, intentos)
        assertEquals(1_500L, currentTime)
    }

    @Test
    fun loQueYaLlegoNoSePierdeAlReintentar() = runTest {
        var intentos = 0
        val listener = flow {
            intentos++
            emit(intentos)
            if (intentos == 1) throw IllegalStateException("se cayó la conexión")
        }
        assertEquals(listOf(1, 2), listener.reintentando().toList())
    }

    @Test
    fun laEsperaCreceYTieneTope() {
        assertEquals(listOf(500L, 1_000L, 2_000L, 4_000L), (0L..3L).map(::esperaDeReintento))
        assertEquals(30_000L, esperaDeReintento(6))
        assertEquals(30_000L, esperaDeReintento(500))
    }
}
