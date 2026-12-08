package mx.itson.hogarea.api.firestore

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.longOrNull

typealias Mapa = Map<String, Any?>

interface Operaciones {
    fun leer(ruta: String): Mapa?
    fun listar(coleccion: String): List<Pair<String, Mapa>>
    fun listarDonde(coleccion: String, campoLista: String, contiene: String): List<Pair<String, Mapa>>
    fun guardar(ruta: String, datos: Mapa)
    fun cambiar(ruta: String, cambios: Mapa)
    fun borrar(ruta: String)
    fun nuevoId(): String
}

interface Almacen {
    fun <T> transaccion(bloque: (Operaciones) -> T): T
}

val jsonDocumentos = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

inline fun <reified T> Mapa.aDocumento(): T = jsonDocumentos.decodeFromJsonElement(aJson())

inline fun <reified T> T.aMapa(): Mapa = (jsonDocumentos.encodeToJsonElement(this) as JsonObject).aValor()

fun Any?.aJson(): JsonElement = when (this) {
    null -> JsonNull
    is Map<*, *> -> JsonObject(entries.associate { it.key.toString() to it.value.aJson() })
    is Iterable<*> -> JsonArray(map { it.aJson() })
    is Boolean -> JsonPrimitive(this)
    is Number -> JsonPrimitive(this)
    is String -> JsonPrimitive(this)
    else -> JsonPrimitive(toString())
}

fun JsonObject.aValor(): Mapa = entries.associate { it.key to it.value.aValor() }

fun JsonElement.aValor(): Any? = when (this) {
    JsonNull -> null
    is JsonObject -> aValor()
    is JsonArray -> map { it.aValor() }
    is JsonPrimitive -> if (isString) content else booleanOrNull ?: longOrNull ?: doubleOrNull ?: content
}
