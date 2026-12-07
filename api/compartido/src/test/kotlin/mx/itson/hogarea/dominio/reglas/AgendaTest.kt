package mx.itson.hogarea.dominio.reglas

import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Miembro
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Tarea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AgendaTest {
    private val angel = Persona("3", "Ángel", "angel@correo.com")
    private val freddy = Persona("1", "Freddy Castro", "freddy@correo.com")
    private val ruben = Persona("2", "Rubén", "ruben@correo.com")

    private val lunes = LocalDate.of(2026, 11, 30)
    private val miercoles = lunes.plusDays(2)
    private val viernes = lunes.plusDays(4)

    private fun fija(
        dias: Set<Int>,
        quienes: List<Persona> = listOf(angel),
        reparto: String = SOLO_UNA_PERSONA,
        recurrencia: String = "Semanal",
        inicio: LocalDate = lunes,
    ) = Tarea(
        id = "1", nombre = "Barrer la sala", hogar = "Casa Nainari", habitacion = "Sala", asignados = quienes,
        recurrencia = recurrencia, reparto = reparto, predeterminada = true, dias = dias, fechaInicio = inicio, hogarId = "1",
    )

    private fun unica(fecha: LocalDate, quienes: List<Persona> = listOf(angel)) = Tarea(
        id = "2", nombre = "Lavar las cortinas", hogar = "Casa Nainari", habitacion = "Sala", asignados = quienes,
        recurrencia = UNA_VEZ, reparto = if (quienes.size > 1) EN_EQUIPO else SOLO_UNA_PERSONA, fecha = fecha, hogarId = "1",
    )

    @Test
    fun manualSoloSaleEnSuFecha() {
        val tarea = unica(viernes)
        assertTrue(tocaEn(tarea, viernes))
        assertFalse(tocaEn(tarea, viernes.plusDays(1)))
        assertFalse(tocaEn(tarea, viernes.plusWeeks(1)))
    }

    @Test
    fun semanalSaleEnSusDiasDesdeElInicio() {
        val tarea = fija(setOf(0, 4), inicio = miercoles)
        assertFalse(tocaEn(tarea, lunes))
        assertFalse(tocaEn(tarea, miercoles))
        assertTrue(tocaEn(tarea, viernes))
        assertTrue(tocaEn(tarea, lunes.plusWeeks(1)))
        assertFalse(tocaEn(tarea, lunes.minusWeeks(1)))
    }

    @Test
    fun cadaQuinceDiasSaltaUnaSemana() {
        val tarea = fija(setOf(2), recurrencia = "Cada 15 días")
        assertTrue(tocaEn(tarea, miercoles))
        assertFalse(tocaEn(tarea, miercoles.plusWeeks(1)))
        assertTrue(tocaEn(tarea, miercoles.plusWeeks(2)))
        assertFalse(tocaEn(tarea, miercoles.plusWeeks(3)))
    }

    @Test
    fun mensualVuelveCadaCuatroSemanas() {
        val tarea = fija(setOf(4), recurrencia = "Mensual")
        assertEquals(
            listOf(viernes, viernes.plusWeeks(4), viernes.plusWeeks(8)),
            ocurrencias(tarea, lunes, lunes.plusWeeks(9)),
        )
    }

    @Test
    fun proximasEmpiezaEnLaFechaPedida() {
        val tarea = fija(setOf(0, 2, 4))
        assertEquals(listOf(miercoles, viernes, lunes.plusWeeks(1)), proximas(tarea, lunes.plusDays(1), 3))
        assertEquals(listOf(viernes), proximas(unica(viernes), lunes, 3))
        assertEquals(emptyList<LocalDate>(), proximas(unica(viernes), viernes.plusDays(1), 3))
    }

    @Test
    fun pausaCubreDesdeYHasta() {
        val tarea = fija(setOf(0, 2, 4)).copy(pausadaDesde = miercoles, pausadaHasta = viernes)
        assertFalse(pausadaEn(tarea, lunes))
        assertTrue(pausadaEn(tarea, miercoles))
        assertTrue(pausadaEn(tarea, viernes))
        assertFalse(pausadaEn(tarea, viernes.plusDays(1)))
        assertFalse(pausadaEn(fija(setOf(0)), lunes))
    }

    @Test
    fun numeroDeTurnoCoincideConContarOcurrencias() {
        val casos = listOf(
            fija(setOf(0, 2, 4)),
            fija(setOf(1, 6), inicio = miercoles),
            fija(setOf(0, 3), recurrencia = "Cada 15 días", inicio = viernes),
            fija(setOf(2, 5), recurrencia = "Mensual", inicio = lunes.plusDays(5)),
            fija(setOf(0, 1, 2, 3, 4, 5, 6), inicio = miercoles),
        )
        casos.forEach { tarea ->
            val inicio = tarea.fechaInicio!!
            (0L..120L).map { inicio.plusDays(it) }.forEach { dia ->
                val esperado = if (dia == inicio) 0 else ocurrencias(tarea, inicio, dia.minusDays(1)).size
                assertEquals("${tarea.dias} ${tarea.recurrencia} $dia", esperado, numeroDeTurno(tarea, dia))
            }
        }
    }

    @Test
    fun dividirDiasRotaEnElOrdenGuardado() {
        val tarea = fija(setOf(0, 2, 4), listOf(angel, freddy, ruben), DIVIDIR_MANUAL)
        val quienes = ocurrencias(tarea, lunes, lunes.plusWeeks(1).plusDays(2)).map { aQuienLeToca(tarea, it).single() }
        assertEquals(listOf(angel, freddy, ruben, angel, freddy), quienes)
    }

    @Test
    fun enEquipoLeTocaATodos() {
        val tarea = fija(setOf(0), listOf(angel, ruben), EN_EQUIPO)
        assertEquals(listOf(angel, ruben), aQuienLeToca(tarea, lunes))
        assertEquals(listOf(angel, ruben), aQuienLeToca(unica(viernes, listOf(angel, ruben)), viernes))
    }

    @Test
    fun sinAsignadosNoLeTocaANadie() {
        assertEquals(emptyList<Persona>(), aQuienLeToca(fija(setOf(0), emptyList()), lunes))
    }

    @Test
    fun turnosDelDiaTraenEstadoYOrden() {
        val pendiente = fija(setOf(0))
        val hecha = fija(setOf(0)).copy(id = "5", nombre = "Sacar la basura")
        val pausada = fija(setOf(0)).copy(id = "6", nombre = "Limpiar ventanas", pausadaDesde = lunes, pausadaHasta = viernes)
        val otroDia = fija(setOf(2)).copy(id = "7")
        val registro = Completada("Sacar la basura", "Patio", listOf(ruben), PUNTOS_POR_TAREA, lunes, "1", "5", lunes)
        val turnos = turnosEn(lunes, listOf(pausada, hecha, otroDia, pendiente), mapOf(("5" to lunes) to registro))
        assertEquals(listOf(Estado.PENDIENTE, Estado.COMPLETADA, Estado.PAUSADA), turnos.map { it.estado })
        assertEquals(listOf("1", "5", "6"), turnos.map { it.tarea.id })
        assertEquals(listOf(ruben), turnos[1].quienes)
    }

    @Test
    fun completarUnaFechaNoCompletaLaSiguiente() {
        val tarea = fija(setOf(0))
        val registro = Completada("Barrer la sala", "Sala", listOf(angel), PUNTOS_POR_TAREA, lunes, "1", "1", lunes)
        val hechas = mapOf(("1" to lunes) to registro)
        assertEquals(Estado.COMPLETADA, turnosEn(lunes, listOf(tarea), hechas).single().estado)
        assertEquals(Estado.PENDIENTE, turnosEn(lunes.plusWeeks(1), listOf(tarea), hechas).single().estado)
    }

    @Test
    fun cadaQuienVeSoloSusTurnos() {
        val porTurnos = fija(setOf(0, 2), listOf(angel, freddy), DIVIDIR_AL_AZAR)
        val delDepa = fija(setOf(0), listOf(ruben)).copy(id = "9", hogarId = "2")
        val delLunes = turnosEn(lunes, listOf(porTurnos, delDepa), emptyMap())
        val delMiercoles = turnosEn(miercoles, listOf(porTurnos, delDepa), emptyMap())
        assertEquals(listOf("1"), turnosVisibles(delLunes, "", false, angel).map { it.tarea.id })
        assertEquals(emptyList<String>(), turnosVisibles(delLunes, "", false, freddy).map { it.tarea.id })
        assertEquals(listOf("1"), turnosVisibles(delMiercoles, "", false, freddy).map { it.tarea.id })
        assertEquals(listOf("1", "9"), turnosVisibles(delLunes, "", true, freddy).map { it.tarea.id })
        assertEquals(listOf("9"), turnosVisibles(delLunes, "2", true, freddy).map { it.tarea.id })
    }

    @Test
    fun textoDelTurnoDiceAQuienLeToca() {
        val mio = turnoDe(fija(setOf(0)), lunes, null)
        val ajeno = turnoDe(fija(setOf(0), listOf(ruben)), lunes, null)
        val equipo = turnoDe(fija(setOf(0), listOf(ruben, freddy), EN_EQUIPO), lunes, null)
        val vacio = turnoDe(fija(setOf(0), emptyList()), lunes, null)
        assertEquals("tu turno", textoTurno(mio, angel))
        assertEquals("le toca a Rubén", textoTurno(ajeno, angel))
        assertEquals("en equipo: Rubén y Freddy", textoTurno(equipo, angel))
        assertEquals("en equipo", textoTurno(equipo, freddy))
        assertEquals("sin asignar", textoTurno(vacio, angel))
    }

    @Test
    fun fechaParaAbrirEsLaProximaOcurrencia() {
        assertEquals(viernes, fechaParaAbrir(fija(setOf(4)), miercoles))
        assertEquals(viernes, fechaParaAbrir(unica(viernes), viernes.plusDays(3)))
    }
}
