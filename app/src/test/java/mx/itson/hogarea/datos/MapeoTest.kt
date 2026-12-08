package mx.itson.hogarea.datos

import mx.itson.hogarea.datos.local.entidad.CompletadaEntidad
import mx.itson.hogarea.datos.local.mapeo.aCanje
import mx.itson.hogarea.datos.local.mapeo.aCompletada
import mx.itson.hogarea.datos.local.mapeo.aHogar
import mx.itson.hogarea.datos.local.mapeo.aPersona
import mx.itson.hogarea.datos.local.mapeo.aTarea
import mx.itson.hogarea.datos.remoto.api.mapeo.aInvitacion
import mx.itson.hogarea.datos.remoto.api.mapeo.aPeticion
import mx.itson.hogarea.datos.remoto.api.dto.InvitacionDto
import mx.itson.hogarea.datos.remoto.api.dto.MiembroResumenDto
import mx.itson.hogarea.datos.remoto.firestore.dto.CanjeDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.CompletadaDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.Documento
import mx.itson.hogarea.datos.remoto.firestore.dto.HogarDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.MiembroDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.PerfilDoc
import mx.itson.hogarea.datos.remoto.firestore.dto.TareaDoc
import mx.itson.hogarea.datos.remoto.firestore.mapeo.aEntidad
import mx.itson.hogarea.dominio.modelo.Permiso
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class MapeoTest {
    private val hogarDoc = Documento(
        "casa",
        HogarDoc(nombre = "Casa Nainari", codigo = "CASA-7Q29", codigoVence = "2026-12-14", creadorId = "angel", miembrosIds = listOf("angel", "ruben")),
    )
    private val miembros = listOf(
        Documento("angel", MiembroDoc("Ángel", "angel@correo.com", "ADMIN", "", "2026-11-01", 120)),
        Documento("ruben", MiembroDoc("Rubén", "ruben@correo.com", "MIEMBRO", "Roomie", "2026-11-04", 40)),
    )
    private val hogar = hogarDoc.aEntidad().aHogar(miembros.map { it.aEntidad("casa") })

    @Test
    fun elHogarSeparaPermisoYParentesco() {
        assertEquals("Casa Nainari", hogar.nombre)
        assertEquals(LocalDate.of(2026, 12, 14), hogar.codigoVence)
        assertEquals(Permiso.ADMIN, hogar.miembro("angel")?.permiso)
        assertEquals("", hogar.miembro("angel")?.parentesco)
        assertEquals(Permiso.MIEMBRO, hogar.miembro("ruben")?.permiso)
        assertEquals("Roomie", hogar.miembro("ruben")?.parentesco)
        assertEquals(40, hogar.miembro("ruben")?.puntos)
        assertEquals("Ángel", hogar.creador.nombre)
    }

    @Test
    fun laTareaConservaIconoOrdenDeTurnosYOrigen() {
        val doc = TareaDoc(
            nombre = "Barrer la sala", icono = "escoba", habitacion = "Sala", origen = "PREDETERMINADA", recurrencia = "Semanal",
            reparto = "Dividir días · manual", dias = listOf(4, 0), fechaInicio = "2026-11-30", asignados = listOf("ruben", "angel", "fantasma"),
        )
        val tarea = Documento("t1", doc).aEntidad("casa").aTarea(hogar)
        assertEquals("escoba", tarea.icono)
        assertTrue(tarea.predeterminada)
        assertEquals(setOf(0, 4), tarea.dias)
        assertEquals(listOf("ruben", "angel"), tarea.asignados.map { it.id })
        assertEquals("Casa Nainari", tarea.hogar)
        assertEquals(LocalDate.of(2026, 11, 30), tarea.fechaInicio)
        assertEquals(listOf(0, 4), tarea.aPeticion().dias)
        assertEquals(listOf("ruben", "angel"), tarea.aPeticion().asignados)
    }

    @Test
    fun elHistorialGuardaQuienCompleto() {
        val doc = CompletadaDoc("t1", "Barrer la sala", "escoba", "Sala · 9:10", "2026-12-07", "2026-12-08", listOf("ruben"), 10, "angel")
        val entidad: CompletadaEntidad = Documento("t1_2026-12-07", doc).aEntidad("casa")
        val hecha = entidad.aCompletada(hogar)
        assertEquals("angel", hecha.completadaPor)
        assertEquals(listOf("ruben"), hecha.quienes.map { it.id })
        assertEquals(LocalDate.of(2026, 12, 7), hecha.dia)
        assertEquals(LocalDate.of(2026, 12, 8), hecha.fecha)
        assertEquals("escoba", hecha.icono)
    }

    @Test
    fun lasFechasMalEscritasNoRompenLaCache() {
        val perfil = PerfilDoc("Ángel", "angel@correo.com", "Masculino", "12/03/2004").aEntidad("angel")
        assertNull(perfil.nacimiento)
        assertEquals("Ángel", perfil.aPersona().nombre)
    }

    @Test
    fun unCanjeDeAlguienQueYaSalioNoSeMuestra() {
        assertEquals("Rubén", Documento("c1", CanjeDoc("ruben", "Elegir la película", 150, "2026-12-01")).aEntidad("casa").aCanje(hogar)?.persona?.nombre)
        assertNull(Documento("c2", CanjeDoc("fantasma", "Elegir la película", 150, null)).aEntidad("casa").aCanje(hogar))
    }

    @Test
    fun laInvitacionLlegaComoDominio() {
        val dto = InvitacionDto("casa", "Casa Nainari", "Ángel", listOf(MiembroResumenDto("angel", "Ángel")), true, 2, 3)
        val invitacion = dto.aInvitacion("CASA-7Q29")
        assertEquals("CASA-7Q29", invitacion.codigo)
        assertEquals(listOf("Ángel"), invitacion.miembros.map { it.nombre })
        assertTrue(invitacion.miembrosPuedenEditar)
    }
}
