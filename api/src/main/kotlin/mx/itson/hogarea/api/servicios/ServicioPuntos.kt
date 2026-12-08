package mx.itson.hogarea.api.servicios

import mx.itson.hogarea.api.Dependencias
import mx.itson.hogarea.api.Identidad
import mx.itson.hogarea.api.conflicto
import mx.itson.hogarea.api.dto.PerfilPeticion
import mx.itson.hogarea.api.dto.RecompensaPeticion
import mx.itson.hogarea.api.firestore.CanjeDoc
import mx.itson.hogarea.api.firestore.RecompensaDoc
import mx.itson.hogarea.api.firestore.aDocumento
import mx.itson.hogarea.api.firestore.aMapa
import mx.itson.hogarea.api.invalido
import mx.itson.hogarea.api.noEncontrado
import mx.itson.hogarea.api.prohibido
import mx.itson.hogarea.api.transaccion
import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import mx.itson.hogarea.dominio.reglas.problemaDeNacimiento
import mx.itson.hogarea.dominio.reglas.puedeAgregarRecompensas

class ServicioPuntos(private val dependencias: Dependencias) {
    suspend fun actualizarPerfil(identidad: Identidad, peticion: PerfilPeticion) {
        val nombre = peticion.nombre.trim()
        if (nombre.isEmpty() || nombre.length > LARGO_NOMBRE) invalido("Escribe tu nombre (hasta $LARGO_NOMBRE caracteres).")
        val nacimiento = peticion.nacimiento?.takeIf { it.isNotBlank() }
        val hoy = fechaDeHoy(dependencias.reloj)
        if (nacimiento != null) {
            val fecha = fechaDe(nacimiento) ?: invalido("La fecha de nacimiento no es válida.")
            problemaDeNacimiento(fecha, hoy)?.let { invalido(it) }
        }
        dependencias.transaccion { ops ->
            val actual = ops.usuario(identidad.uid, identidad.correo)
            val hogares = ops.listarDonde("hogares", "miembrosIds", identidad.uid).map { it.first }
            ops.guardar(
                "usuarios/${identidad.uid}",
                actual.copy(nombre = nombre, genero = peticion.genero.trim(), nacimiento = nacimiento).aMapa(),
            )
            hogares.forEach { hogarId -> ops.cambiar("hogares/$hogarId/miembros/${identidad.uid}", mapOf("nombre" to nombre)) }
        }
    }

    suspend fun agregarRecompensa(identidad: Identidad, hogarId: String, peticion: RecompensaPeticion): String {
        val nombre = peticion.nombre.trim()
        if (nombre.isEmpty() || nombre.length > LARGO_NOMBRE) invalido("Escribe el nombre de la recompensa (hasta $LARGO_NOMBRE caracteres).")
        if (peticion.costo !in 1..COSTO_MAXIMO) invalido("El costo va de 1 a $COSTO_MAXIMO puntos.")
        return dependencias.transaccion { ops ->
            val hogar = ops.hogarDe(hogarId, identidad.uid)
            if (!puedeAgregarRecompensas(hogar.dominio, identidad.uid)) {
                prohibido("Solo un administrador del hogar agrega recompensas.", "SOLO_ADMIN")
            }
            val id = ops.nuevoId()
            ops.guardar("hogares/$hogarId/recompensas/$id", RecompensaDoc(nombre, peticion.costo).aMapa())
            id
        }
    }

    suspend fun canjear(identidad: Identidad, hogarId: String, recompensaId: String): String {
        val hoy = fechaDeHoy(dependencias.reloj)
        return dependencias.transaccion { ops ->
            val hogar = ops.hogarDe(hogarId, identidad.uid)
            val recompensa = ops.leer("hogares/$hogarId/recompensas/$recompensaId")?.aDocumento<RecompensaDoc>()
                ?: noEncontrado("Esa recompensa ya no existe.", "RECOMPENSA_NO_EXISTE")
            val puntos = hogar.miembros.getValue(identidad.uid).puntos
            if (puntos < recompensa.costo) {
                conflicto("Te faltan ${recompensa.costo - puntos} puntos para canjear «${recompensa.nombre}».", "PUNTOS_INSUFICIENTES")
            }
            val id = ops.nuevoId()
            ops.sumarPuntos(hogar, identidad.uid, -recompensa.costo)
            ops.guardar(
                "hogares/$hogarId/canjes/$id",
                CanjeDoc(identidad.uid, recompensa.nombre, recompensa.costo, hoy.toString()).aMapa(),
            )
            id
        }
    }

    companion object {
        const val LARGO_NOMBRE = 60
        const val COSTO_MAXIMO = 100_000
    }
}
