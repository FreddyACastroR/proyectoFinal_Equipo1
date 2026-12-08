package mx.itson.hogarea.datos.local

import androidx.room.TypeConverter
import java.time.LocalDate

class Convertidores {
    @TypeConverter
    fun fechaATexto(fecha: LocalDate?): String? = fecha?.toString()

    @TypeConverter
    fun textoAFecha(texto: String?): LocalDate? = texto?.let { LocalDate.parse(it) }

    @TypeConverter
    fun diasATexto(dias: Set<Int>): String = dias.sorted().joinToString(",")

    @TypeConverter
    fun textoADias(texto: String): Set<Int> = if (texto.isBlank()) emptySet() else texto.split(",").map { it.toInt() }.toSet()

    @TypeConverter
    fun textosATexto(textos: List<String>): String = textos.joinToString("\n")

    @TypeConverter
    fun textoATextos(texto: String): List<String> = if (texto.isEmpty()) emptyList() else texto.split("\n")
}
