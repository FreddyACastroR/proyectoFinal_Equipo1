package mx.itson.hogarea.datos.local

import androidx.room.TypeConverter
import java.time.LocalDate

class Convertidores {
    @TypeConverter
    fun fechaATexto(fecha: LocalDate?): String? = fecha?.toString() // 2026-11-28

    @TypeConverter
    fun textoAFecha(texto: String?): LocalDate? = texto?.let { LocalDate.parse(it) }

    @TypeConverter
    fun diasATexto(dias: Set<Int>): String = dias.sorted().joinToString(",") // "0,3"

    @TypeConverter
    fun textoADias(texto: String): Set<Int> = if (texto.isBlank()) emptySet() else texto.split(",").map { it.toInt() }.toSet()

    @TypeConverter
    fun nombresATexto(nombres: List<String>): String = nombres.joinToString("\n")

    @TypeConverter
    fun textoANombres(texto: String): List<String> = if (texto.isEmpty()) emptyList() else texto.split("\n")

    @TypeConverter
    fun idsATexto(ids: List<Int>): String = ids.joinToString(",")

    @TypeConverter
    fun textoAIds(texto: String): List<Int> = if (texto.isBlank()) emptyList() else texto.split(",").map { it.toInt() }
}