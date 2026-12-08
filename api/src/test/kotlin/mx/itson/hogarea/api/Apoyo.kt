package mx.itson.hogarea.api

import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.header
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import mx.itson.hogarea.api.firestore.Almacen
import mx.itson.hogarea.api.firestore.Mapa
import mx.itson.hogarea.api.firestore.Operaciones
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class AlmacenMemoria : Almacen {
    val documentos = sortedMapOf<String, Mapa>()
    private var siguiente = 0

    @Synchronized
    override fun <T> transaccion(bloque: (Operaciones) -> T): T {
        val copia = sortedMapOf<String, Mapa>().apply { putAll(documentos) }
        val resultado = bloque(EnMemoria(copia))
        documentos.clear()
        documentos.putAll(copia)
        return resultado
    }

    fun poner(ruta: String, datos: Mapa) {
        documentos[ruta] = datos
    }

    fun coleccion(ruta: String): List<Pair<String, Mapa>> = hijos(documentos, ruta)

    private fun hijos(origen: Map<String, Mapa>, ruta: String): List<Pair<String, Mapa>> = origen
        .filterKeys { it.startsWith("$ruta/") && !it.removePrefix("$ruta/").contains("/") }
        .map { it.key.substringAfterLast("/") to it.value }

    private inner class EnMemoria(private val datos: MutableMap<String, Mapa>) : Operaciones {
        override fun leer(ruta: String): Mapa? = datos[ruta]

        override fun listar(coleccion: String): List<Pair<String, Mapa>> = hijos(datos, coleccion)

        override fun listarDonde(coleccion: String, campoLista: String, contiene: String): List<Pair<String, Mapa>> =
            listar(coleccion).filter { (_, doc) -> (doc[campoLista] as? List<*>)?.contains(contiene) == true }

        override fun guardar(ruta: String, datos: Mapa) {
            this.datos[ruta] = datos
        }

        override fun cambiar(ruta: String, cambios: Mapa) {
            this.datos[ruta] = checkNotNull(this.datos[ruta]) { "No existe $ruta" } + cambios
        }

        override fun borrar(ruta: String) {
            datos.remove(ruta)
        }

        override fun nuevoId(): String = "id-${++siguiente}"
    }
}

val relojDePrueba: Clock = Clock.fixed(Instant.parse("2026-12-07T18:00:00Z"), ZoneOffset.UTC)

private val verificadorDePrueba = Verificador { token ->
    token.removePrefix("token-").takeIf { token.startsWith("token-") && it.isNotBlank() }?.let { Identidad(it, "$it@correo.com") }
}

fun prueba(
    almacen: AlmacenMemoria = AlmacenMemoria(),
    reloj: Clock = relojDePrueba,
    bloque: suspend ApplicationTestBuilder.(AlmacenMemoria) -> Unit,
) = testApplication {
    application { modulo(Dependencias(almacen, verificadorDePrueba, reloj)) }
    bloque(almacen)
}

fun HttpRequestBuilder.como(usuario: String) {
    header(HttpHeaders.Authorization, "Bearer token-$usuario")
}

fun HttpRequestBuilder.json(cuerpo: String) {
    contentType(ContentType.Application.Json)
    setBody(cuerpo)
}
