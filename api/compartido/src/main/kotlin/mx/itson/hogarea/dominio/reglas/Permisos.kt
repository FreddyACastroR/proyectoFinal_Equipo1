package mx.itson.hogarea.dominio.reglas

import mx.itson.hogarea.dominio.modelo.Completada
import mx.itson.hogarea.dominio.modelo.Hogar
import mx.itson.hogarea.dominio.modelo.Permiso

fun esMiembro(hogar: Hogar, usuarioId: String): Boolean = hogar.miembro(usuarioId) != null

fun esAdmin(hogar: Hogar, usuarioId: String): Boolean = hogar.miembro(usuarioId)?.permiso == Permiso.ADMIN

fun puedeEditarTareas(hogar: Hogar, usuarioId: String): Boolean =
    esAdmin(hogar, usuarioId) || (esMiembro(hogar, usuarioId) && hogar.miembrosPuedenEditar)

fun puedeAdministrarTareas(hogar: Hogar, usuarioId: String): Boolean = esAdmin(hogar, usuarioId)

fun puedeCompletar(hogar: Hogar, usuarioId: String, leTocaA: List<String>): Boolean =
    esAdmin(hogar, usuarioId) || (esMiembro(hogar, usuarioId) && usuarioId in leTocaA)

fun puedeDesmarcar(hecha: Completada, usuarioId: String): Boolean =
    usuarioId.isNotEmpty() && hecha.completadaPor == usuarioId

fun puedeConfigurar(hogar: Hogar, usuarioId: String): Boolean = esAdmin(hogar, usuarioId)

fun puedeCambiarPermiso(hogar: Hogar, usuarioId: String): Boolean = esAdmin(hogar, usuarioId)

fun puedeCambiarParentesco(hogar: Hogar, usuarioId: String, deQuien: String): Boolean =
    esMiembro(hogar, deQuien) && (esAdmin(hogar, usuarioId) || (usuarioId == deQuien))

fun esUltimoAdmin(hogar: Hogar, usuarioId: String): Boolean =
    esAdmin(hogar, usuarioId) && hogar.miembros.count { it.permiso == Permiso.ADMIN } == 1

fun puedeQuitarAdmin(hogar: Hogar, aQuien: String): Boolean = esAdmin(hogar, aQuien) && !esUltimoAdmin(hogar, aQuien)

fun puedeSacar(hogar: Hogar, usuarioId: String, aQuien: String): Boolean =
    usuarioId != aQuien && esAdmin(hogar, usuarioId) && esMiembro(hogar, aQuien) && !esUltimoAdmin(hogar, aQuien)

fun puedeSalir(hogar: Hogar, usuarioId: String): Boolean = esMiembro(hogar, usuarioId) && !esUltimoAdmin(hogar, usuarioId)

fun puedeAgregarRecompensas(hogar: Hogar, usuarioId: String): Boolean = esAdmin(hogar, usuarioId)
