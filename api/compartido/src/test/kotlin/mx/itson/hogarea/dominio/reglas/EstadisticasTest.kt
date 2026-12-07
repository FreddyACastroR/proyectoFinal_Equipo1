package mx.itson.hogarea.dominio.reglas

import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Estado
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Miembro
import mx.itson.hogarea.dominio.modelo.Persona
import mx.itson.hogarea.dominio.modelo.Reconocimiento
import mx.itson.hogarea.dominio.modelo.Tarea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class EstadisticasTest {
    private val angel = Persona("3", "Ángel", "angel@correo.com")
    private val ruben = Persona("2", "Rubén", "ruben@correo.com")
    private val andre = Persona("4", "André", "andre@correo.com")
    private val casa = Hogar("1", "Casa Nainari", "3", listOf(angel, ruben, andre).map { Miembro(it) })

    private val hoy = LocalDate.of(2026, 12, 18)
    private val diciembre = periodoDelMes(YearMonth.of(2026, 12))
    private val primerLunes = LocalDate.of(2026, 12, 7)

    private val barrer = Tarea(
        id = "1", nombre = "Barrer la sala", hogar = "Casa Nainari", habitacion = "Sala", asignados = listOf(angel, ruben),
        reparto = DIVIDIR_MANUAL, predeterminada = true, dias = setOf(0, 2), fechaInicio = primerLunes, hogarId = "1",
    )

    private fun hecha(
        dia: LocalDate,
        quienes: List<Persona>,
        completadaEl: LocalDate = dia,
        tareaId: String? = "1",
        hogarId: String = "1",
    ) = Completada("Barrer la sala", "Sala", quienes, PUNTOS_POR_TAREA, completadaEl, hogarId, tareaId, if (tareaId == null) null else dia)

    private val historial = listOf(
        hecha(LocalDate.of(2026, 12, 7), listOf(angel)),
        hecha(LocalDate.of(2026, 12, 9), listOf(ruben), completadaEl = LocalDate.of(2026, 12, 10)),
        hecha(LocalDate.of(2026, 12, 14), listOf(angel)),
        hecha(LocalDate.of(2026, 12, 2), listOf(andre), tareaId = null),
        hecha(LocalDate.of(2026, 11, 30), listOf(angel), tareaId = null),
        hecha(LocalDate.of(2026, 12, 8), listOf(ruben), tareaId = "9", hogarId = "2"),
    )

    @Test
    fun completadasDelPeriodoYDelHogar() {
        assertEquals(4, completadasEn(historial, diciembre, setOf("1")).size)
        assertEquals(5, completadasEn(historial, diciembre, setOf("1", "2")).size)
        assertEquals(1, completadasEn(historial, periodoDelMes(YearMonth.of(2026, 11)), setOf("1")).size)
    }

    @Test
    fun noRealizadasSonFechasPasadasSinCompletar() {
        val faltantes = faltantesEn(listOf(barrer), historial, diciembre, setOf("1"), hoy)
        assertEquals(listOf(LocalDate.of(2026, 12, 16)), faltantes.map { it.fecha })
        assertEquals(listOf(ruben), faltantes.single().quienes)
    }

    @Test
    fun noRealizadasNoCuentaHoyNiElFuturoNiLasPausas() {
        val miercoles = LocalDate.of(2026, 12, 16)
        assertEquals(0, faltantesEn(listOf(barrer), historial, diciembre, setOf("1"), miercoles).size)
        val pausada = barrer.copy(pausadaDesde = miercoles, pausadaHasta = miercoles.plusDays(3))
        assertEquals(0, faltantesEn(listOf(pausada), historial, diciembre, setOf("1"), hoy).size)
        assertEquals(0, faltantesEn(listOf(barrer), historial, diciembre, setOf("2"), hoy).size)
    }

    @Test
    fun cumplimientoEnPorcentaje() {
        assertEquals(80, cumplimiento(4, 1))
        assertEquals(100, cumplimiento(3, 0))
        assertEquals(0, cumplimiento(0, 0))
        assertEquals(67, cumplimiento(2, 1))
    }

    @Test
    fun porMiembroOrdenaDeMasAMenos() {
        val conteo = porMiembro(completadasEn(historial, diciembre, setOf("1")), casa.personas)
        assertEquals(listOf(angel to 2, ruben to 1, andre to 1), conteo)
    }

    @Test
    fun laNotaDeEquipoSoloSaleSiLasBarrasSumanMasQueLasCompletadas() {
        val solas = completadasEn(historial, diciembre, setOf("1"))
        assertFalse(cuentanTareasEnEquipo(porMiembro(solas, casa.personas), solas.size))
        val conEquipo = solas + hecha(LocalDate.of(2026, 12, 11), listOf(angel, ruben), tareaId = "4")
        val barras = porMiembro(conEquipo, casa.personas)
        assertEquals(6, barras.sumOf { it.second })
        assertEquals(5, conEquipo.size)
        assertTrue(cuentanTareasEnEquipo(barras, conEquipo.size))
        assertFalse(cuentanTareasEnEquipo(emptyList(), 0))
    }

    @Test
    fun porSemanaParteElMesEnBloquesDeSieteDias() {
        val semanas = porSemana(completadasEn(historial, diciembre, setOf("1")), diciembre)
        assertEquals(listOf("1–7" to 2, "8–14" to 2, "15–21" to 0, "22–28" to 0, "29–31" to 0), semanas)
    }

    @Test
    fun periodosSalenDeLosDatos() {
        assertEquals(listOf("Diciembre 2026", "Noviembre 2026"), periodos(1, historial, hoy).map { it.etiqueta })
        assertEquals(listOf("2026"), periodos(2, historial, hoy).map { it.etiqueta })
        val dias = periodos(0, historial, hoy)
        assertEquals(7, dias.size)
        assertEquals(listOf("Hoy", "Ayer"), dias.take(2).map { it.etiqueta })
        assertEquals(hoy.minusDays(6), dias.last().desde)
    }

    @Test
    fun tareasYPuntosDelMesPorPersona() {
        val mes = YearMonth.of(2026, 12)
        assertEquals(2, completadasDe(historial, angel, mes))
        assertEquals(2, completadasDe(historial, ruben, mes))
        assertEquals(1, completadasDe(historial, ruben, mes, hogarId = "1"))
        assertEquals(20, puntosDe(historial, angel, mes, hogarId = "1"))
        assertEquals(1, completadasDe(historial, angel, YearMonth.of(2026, 11)))
    }

    @Test
    fun podioDelMesPorHogar() {
        assertEquals(listOf(angel to 20, ruben to 10, andre to 10), podioDelMes(historial, casa, YearMonth.of(2026, 12)))
    }

    @Test
    fun rachaCuentaDiasSeguidos() {
        val base = LocalDate.of(2026, 12, 1)
        assertEquals(0, rachaMasLarga(emptyList()))
        assertEquals(1, rachaMasLarga(listOf(base)))
        assertEquals(3, rachaMasLarga(listOf(base, base.plusDays(1), base.plusDays(1), base.plusDays(2), base.plusDays(5))))
        assertEquals(2, rachaMasLarga(listOf(base.plusDays(9), base, base.plusDays(8))))
    }

    @Test
    fun reconocimientosSalenDelHistorial() {
        val mes = YearMonth.of(2026, 12)
        val seguidas = historial + hecha(LocalDate.of(2026, 12, 15), listOf(angel), tareaId = "3")
        val lista = reconocimientosDelMes(seguidas, casa, mes)
        assertEquals(
            listOf(
                Reconocimiento("Más tareas completadas", angel, "3 tareas"),
                Reconocimiento("Más puntual", angel, "3 de 3 tareas a tiempo"),
                Reconocimiento("Racha más larga", angel, "2 días seguidos"),
            ),
            lista,
        )
        assertEquals(emptyList<Reconocimiento>(), reconocimientosDelMes(emptyList(), casa, mes))
    }
}
