package mx.itson.hogarea.datos

import java.security.MessageDigest

fun cifrar(texto: String): String =
    MessageDigest.getInstance("SHA-256").digest(texto.toByteArray()).joinToString("") { "%02x".format(it) }