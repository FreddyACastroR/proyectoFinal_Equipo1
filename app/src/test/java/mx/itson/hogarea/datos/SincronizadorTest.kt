package mx.itson.hogarea.datos

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import mx.itson.hogarea.datos.remoto.firestore.dto.AvisoDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.CanjeDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.CompletadaDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.Documento
import mx.itson.hogarea.datos.remoto.firestore.dto.HabitacionDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.HogarDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.MiembroDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.PerfilDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.PredeterminadaDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.RecompensaDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.TareaDoc
import mx.itson.hogarea.datos.sincronizacion.CacheLocal
import mx.itson.hogarea.datos.sincronizacion.FuenteRemota
import mx.itson.hogarea.datos.sincronizacion.HogaresDelServidor
import mx.itson.hogarea.datos.sincronizacion.Sincronizador
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SincronizadorTest {
    private val fuente = FuenteFalsa()
    private val cache = CacheFalsa()
    private val casa = Documento("casa", HogarDoc(nombre = "Casa Nainari"))
    private val depa = Documento("depa", HogarDoc(nombre = "Depa Obregón"))

    private fun tarea(id: String) = Documento(id, TareaDoc(nombre = id))

    private fun prueba(bloque: suspend TestScope.(Sincronizador) -> Unit) = runTest {
        val alcance = CoroutineScope(UnconfinedTestDispatcher(testScheduler) + SupervisorJob())
        bloque(Sincronizador(fuente, cache, alcance))
        alcance.cancel()
    }

    private suspend fun Sincronizador.cerrarSesion() {
        detenerYEsperar()
        vaciar()
    }

    @Test
    fun alCambiarDeCuentaConLosMismosHogaresSeVuelvenAEscucharSusTareas() = prueba { sincronizador ->
        listOf("angel", "freddy", "angel", "freddy").forEachIndexed { vuelta, uid ->
            sincronizador.iniciar(uid)
            fuente.emitir("hogares/$uid", listOf(casa, depa))
            assertEquals("vuelta $vuelta", 1, fuente.escuchas("tareas/casa"))
            assertEquals("vuelta $vuelta", 1, fuente.escuchas("tareas/depa"))
            assertEquals("vuelta $vuelta", 1, fuente.escuchas("miembros/casa"))
            fuente.emitir("tareas/casa", listOf(tarea("barrer-$vuelta"), tarea("trapear-$vuelta")))
            assertEquals(listOf("barrer-$vuelta", "trapear-$vuelta"), cache.tareas["casa"])
            assertEquals(HogaresDelServidor(uid, 2), sincronizador.hogaresDelServidor.value)

            sincronizador.cerrarSesion()
            assertEquals("vuelta $vuelta", 0, fuente.escuchasActivas())
            assertTrue(cache.tareas.isEmpty())
            assertTrue(cache.hogares.isEmpty())
            assertNull(sincronizador.hogaresDelServidor.value)
            assertFalse(sincronizador.cargado.value)
        }
    }

    @Test
    fun loQueLlegueDeLaSesionAnteriorYaNoSeGuarda() = prueba { sincronizador ->
        sincronizador.iniciar("angel")
        fuente.emitir("hogares/angel", listOf(casa))
        sincronizador.cerrarSesion()
        sincronizador.iniciar("freddy")

        fuente.emitir("hogares/angel", listOf(casa, depa))
        fuente.emitir("perfil/angel", PerfilDoc(nombre = "Ángel"))
        fuente.emitir("tareas/casa", listOf(tarea("vieja")))

        assertTrue(cache.hogares.isEmpty())
        assertNull(cache.perfilDe)
        assertTrue(cache.tareas.isEmpty())
        assertNull(sincronizador.hogaresDelServidor.value)
    }

    @Test
    fun losHogaresDelServidorSonDeLaCuentaActualYDistinguenCeroDeSinRespuesta() = prueba { sincronizador ->
        assertNull(sincronizador.hogaresDelServidor.value)
        sincronizador.iniciar("nueva")
        assertNull(sincronizador.hogaresDelServidor.value)
        fuente.emitir("hogares/nueva", emptyList<Documento<HogarDoc>>())
        assertEquals(HogaresDelServidor("nueva", 0), sincronizador.hogaresDelServidor.value)
        assertTrue(sincronizador.cargado.value)

        sincronizador.cerrarSesion()
        sincronizador.iniciar("angel")
        assertNull(sincronizador.hogaresDelServidor.value)
        fuente.emitir("hogares/angel", listOf(casa))
        assertEquals(HogaresDelServidor("angel", 1), sincronizador.hogaresDelServidor.value)
        assertFalse(sincronizador.cargado.value)
    }

    @Test
    fun unListenerQueFallaSeVuelveAConectarSolo() = prueba { sincronizador ->
        fuente.fallarUnaVez("hogares/angel")
        fuente.fallarUnaVez("tareas/casa")
        sincronizador.iniciar("angel")
        assertEquals(0, fuente.escuchas("hogares/angel"))
        advanceTimeBy(600)
        assertEquals(1, fuente.escuchas("hogares/angel"))
        fuente.emitir("hogares/angel", listOf(casa))
        assertEquals(0, fuente.escuchas("tareas/casa"))
        advanceTimeBy(600)
        fuente.emitir("tareas/casa", listOf(tarea("barrer")))
        assertEquals(listOf("barrer"), cache.tareas["casa"])
    }

    @Test
    fun siMeQuitanDeUnHogarDejaDeEscucharloYBorraSusDatos() = prueba { sincronizador ->
        sincronizador.iniciar("freddy")
        fuente.emitir("hogares/freddy", listOf(casa, depa))
        fuente.emitir("tareas/depa", listOf(tarea("regar")))
        fuente.emitir("hogares/freddy", listOf(casa))
        assertEquals(0, fuente.escuchas("tareas/depa"))
        assertEquals(1, fuente.escuchas("tareas/casa"))
        assertNull(cache.tareas["depa"])
        assertEquals(listOf("depa"), cache.borrados)
        assertEquals(HogaresDelServidor("freddy", 1), sincronizador.hogaresDelServidor.value)
    }
}

private class FuenteFalsa : FuenteRemota {
    private val canales = mutableMapOf<String, MutableSharedFlow<Any?>>()
    private val activas = mutableMapOf<String, Int>()
    private val porFallar = mutableSetOf<String>()

    private fun canal(clave: String) = canales.getOrPut(clave) { MutableSharedFlow(extraBufferCapacity = 16) }

    @Suppress("UNCHECKED_CAST")
    private fun <T> flujo(clave: String): Flow<T> = flow {
        if (porFallar.remove(clave)) throw IllegalStateException("PERMISSION_DENIED")
        emitAll(canal(clave))
    }.onStart { activas[clave] = escuchas(clave) + 1 }.onCompletion { activas[clave] = escuchas(clave) - 1 } as Flow<T>

    suspend fun emitir(clave: String, valor: Any?) = canal(clave).emit(valor)

    fun escuchas(clave: String): Int = activas[clave] ?: 0

    fun escuchasActivas(): Int = activas.values.sum()

    fun fallarUnaVez(clave: String) {
        porFallar += clave
    }

    override fun perfil(uid: String): Flow<PerfilDoc?> = flujo("perfil/$uid")
    override fun avisos(uid: String): Flow<List<Documento<AvisoDoc>>> = flujo("avisos/$uid")
    override fun hogares(uid: String): Flow<List<Documento<HogarDoc>>> = flujo("hogares/$uid")
    override fun miembros(hogarId: String): Flow<List<Documento<MiembroDoc>>> = flujo("miembros/$hogarId")
    override fun habitaciones(hogarId: String): Flow<List<Documento<HabitacionDoc>>> = flujo("habitaciones/$hogarId")
    override fun predeterminadas(hogarId: String): Flow<List<Documento<PredeterminadaDoc>>> = flujo("predeterminadas/$hogarId")
    override fun tareas(hogarId: String): Flow<List<Documento<TareaDoc>>> = flujo("tareas/$hogarId")
    override fun historial(hogarId: String): Flow<List<Documento<CompletadaDoc>>> = flujo("historial/$hogarId")
    override fun recompensas(hogarId: String): Flow<List<Documento<RecompensaDoc>>> = flujo("recompensas/$hogarId")
    override fun canjes(hogarId: String): Flow<List<Documento<CanjeDoc>>> = flujo("canjes/$hogarId")
}

private class CacheFalsa : CacheLocal {
    var perfilDe: String? = null
    var hogares = emptyList<String>()
    val tareas = mutableMapOf<String, List<String>>()
    val borrados = mutableListOf<String>()

    override suspend fun guardarPerfil(uid: String, perfil: PerfilDoc) {
        perfilDe = uid
    }

    override suspend fun reemplazarAvisos(avisos: List<Documento<AvisoDoc>>) = Unit

    override suspend fun reemplazarHogares(hogares: List<Documento<HogarDoc>>) {
        this.hogares = hogares.map { it.id }
    }

    override suspend fun reemplazarMiembros(hogarId: String, miembros: List<Documento<MiembroDoc>>) = Unit

    override suspend fun reemplazarHabitaciones(hogarId: String, habitaciones: List<Documento<HabitacionDoc>>) = Unit

    override suspend fun reemplazarPredeterminadas(hogarId: String, predeterminadas: List<Documento<PredeterminadaDoc>>) = Unit

    override suspend fun reemplazarTareas(hogarId: String, tareas: List<Documento<TareaDoc>>) {
        this.tareas[hogarId] = tareas.map { it.id }
    }

    override suspend fun reemplazarHistorial(hogarId: String, historial: List<Documento<CompletadaDoc>>) = Unit

    override suspend fun reemplazarRecompensas(hogarId: String, recompensas: List<Documento<RecompensaDoc>>) = Unit

    override suspend fun reemplazarCanjes(hogarId: String, canjes: List<Documento<CanjeDoc>>) = Unit

    override suspend fun borrarHogar(hogarId: String) {
        borrados += hogarId
        tareas.remove(hogarId)
    }

    override suspend fun vaciar() {
        perfilDe = null
        hogares = emptyList()
        tareas.clear()
    }
}
