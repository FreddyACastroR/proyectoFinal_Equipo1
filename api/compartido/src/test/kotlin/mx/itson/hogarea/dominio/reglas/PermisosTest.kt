package mx.itson.hogarea.dominio.reglas

import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Miembro
import mx.itson.hogarea.dominio.modelo.Permiso
import mx.itson.hogarea.dominio.modelo.Persona
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PermisosTest {
    private val angel = Persona("angel", "Ángel", "angel@correo.com")
    private val ruben = Persona("ruben", "Rubén", "ruben@correo.com")
    private val andre = Persona("andre", "André", "andre@correo.com")

    private fun casa(puedenEditar: Boolean, admins: Set<String> = setOf("angel")) = Hogar(
        id = "casa", nombre = "Casa Nainari", creadorId = "angel", miembrosPuedenEditar = puedenEditar,
        miembros = listOf(angel, ruben).map { Miembro(it, if (it.id in admins) Permiso.ADMIN else Permiso.MIEMBRO) },
    )

    @Test
    fun soloElAdminConfiguraYDaPermisos() {
        val hogar = casa(puedenEditar = true)
        assertTrue(puedeConfigurar(hogar, "angel"))
        assertFalse(puedeConfigurar(hogar, "ruben"))
        assertTrue(puedeCambiarPermiso(hogar, "angel"))
        assertFalse(puedeCambiarPermiso(hogar, "ruben"))
        assertFalse(puedeCambiarPermiso(hogar, "andre"))
        assertTrue(puedeAgregarRecompensas(hogar, "angel"))
        assertFalse(puedeAgregarRecompensas(hogar, "ruben"))
    }

    @Test
    fun elMiembroEditaTareasSoloSiElHogarLoPermite() {
        assertTrue(puedeEditarTareas(casa(puedenEditar = true), "ruben"))
        assertFalse(puedeEditarTareas(casa(puedenEditar = false), "ruben"))
        assertTrue(puedeEditarTareas(casa(puedenEditar = false), "angel"))
        assertFalse(puedeEditarTareas(casa(puedenEditar = true), "andre"))
    }

    @Test
    fun pausarYEliminarTareasEsSoloDeAdministradorAunqueLosMiembrosPuedanEditar() {
        val abierto = casa(puedenEditar = true)
        assertTrue(puedeEditarTareas(abierto, "ruben"))
        assertFalse(puedeAdministrarTareas(abierto, "ruben"))
        assertTrue(puedeAdministrarTareas(abierto, "angel"))
        assertTrue(puedeAdministrarTareas(casa(puedenEditar = false), "angel"))
        assertFalse(puedeAdministrarTareas(abierto, "andre"))
    }

    @Test
    fun completaAQuienLeTocaOUnAdmin() {
        val hogar = casa(puedenEditar = false)
        assertTrue(puedeCompletar(hogar, "ruben", listOf("ruben")))
        assertFalse(puedeCompletar(hogar, "ruben", listOf("angel")))
        assertTrue(puedeCompletar(hogar, "angel", listOf("ruben")))
        assertFalse(puedeCompletar(hogar, "andre", listOf("andre")))
    }

    @Test
    fun soloDesmarcaQuienCompleto() {
        val hecha = Completada("Barrer", "Sala", listOf(ruben), 10, LocalDate.of(2026, 12, 7), completadaPor = "angel")
        assertTrue(puedeDesmarcar(hecha, "angel"))
        assertFalse(puedeDesmarcar(hecha, "ruben"))
        assertFalse(puedeDesmarcar(hecha.copy(completadaPor = ""), ""))
    }

    @Test
    fun cadaQuienCambiaSuParentescoYElAdminElDeTodos() {
        val hogar = casa(puedenEditar = false)
        assertTrue(puedeCambiarParentesco(hogar, "ruben", "ruben"))
        assertFalse(puedeCambiarParentesco(hogar, "ruben", "angel"))
        assertTrue(puedeCambiarParentesco(hogar, "angel", "ruben"))
        assertFalse(puedeCambiarParentesco(hogar, "angel", "andre"))
    }

    @Test
    fun elUltimoAdminNoSaleNiPierdeElPermisoHastaNombrarOtro() {
        val uno = casa(puedenEditar = true)
        assertTrue(esUltimoAdmin(uno, "angel"))
        assertFalse(puedeSalir(uno, "angel"))
        assertFalse(puedeQuitarAdmin(uno, "angel"))
        assertTrue(puedeSalir(uno, "ruben"))

        val dos = casa(puedenEditar = true, admins = setOf("angel", "ruben"))
        assertFalse(esUltimoAdmin(dos, "angel"))
        assertTrue(puedeSalir(dos, "angel"))
        assertTrue(puedeQuitarAdmin(dos, "angel"))
        assertEquals(listOf(angel, ruben), dos.administradores)
    }

    @Test
    fun soloElAdminSacaAOtros() {
        val hogar = casa(puedenEditar = true)
        assertTrue(puedeSacar(hogar, "angel", "ruben"))
        assertFalse(puedeSacar(hogar, "ruben", "angel"))
        assertFalse(puedeSacar(hogar, "angel", "angel"))
        assertFalse(puedeSacar(hogar, "angel", "andre"))
    }
}
