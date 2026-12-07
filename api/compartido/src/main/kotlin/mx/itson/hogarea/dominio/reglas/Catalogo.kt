package mx.itson.hogarea.dominio.reglas

import mx.itson.hogarea.dominio.modelo.Predeterminada

const val ICONO_TAREA = "tarea"
const val TODA_LA_CASA = "Toda la casa"
const val NO_APLICA = "No aplica"

val parentescos = listOf("Mamá", "Papá", "Hijo o hija", "Roomie", "Otro")

val habitacionesSugeridas = listOf("Cocina", "Sala", "Baño", "Recámara principal", "Patio", "Lavandería", "Cochera")

val iconosTarea = listOf(
    ICONO_TAREA, "escoba", "trastes", "estufa", "trapeador", "refri", "comida", "sacudir", "ventana", "aspiradora",
    "bano", "toalla", "espejo", "cama", "sabanas", "ropero", "basura", "tendedero", "plantas", "pasto", "mascota",
    "lavadora", "doblar", "plancha", "carro", "despensa",
)

val catalogoPredeterminadas = listOf(
    Predeterminada("Lavar los trastes", "trastes", "Cocina"),
    Predeterminada("Limpiar la estufa", "estufa", "Cocina"),
    Predeterminada("Trapear la cocina", "trapeador", "Cocina"),
    Predeterminada("Limpiar el refri", "refri", "Cocina"),
    Predeterminada("Preparar la comida", "comida", "Cocina"),
    Predeterminada("Barrer la sala", "escoba", "Sala"),
    Predeterminada("Sacudir muebles", "sacudir", "Sala"),
    Predeterminada("Limpiar ventanas", "ventana", "Sala"),
    Predeterminada("Aspirar la alfombra", "aspiradora", "Sala"),
    Predeterminada("Limpiar el baño", "bano", "Baño"),
    Predeterminada("Cambiar toallas", "toalla", "Baño"),
    Predeterminada("Limpiar el espejo", "espejo", "Baño"),
    Predeterminada("Tender la cama", "cama", "Recámara principal"),
    Predeterminada("Cambiar sábanas", "sabanas", "Recámara principal"),
    Predeterminada("Ordenar el ropero", "ropero", "Recámara principal"),
    Predeterminada("Sacar la basura", "basura", "Patio"),
    Predeterminada("Tender la ropa", "tendedero", "Patio"),
    Predeterminada("Regar las plantas", "plantas", "Patio"),
    Predeterminada("Barrer el patio", "escoba", "Patio"),
    Predeterminada("Cortar el pasto", "pasto", "Patio"),
    Predeterminada("Alimentar a la mascota", "mascota", "Patio"),
    Predeterminada("Lavar la ropa", "lavadora", "Lavandería"),
    Predeterminada("Doblar la ropa", "doblar", "Lavandería"),
    Predeterminada("Planchar", "plancha", "Lavandería"),
    Predeterminada("Barrer la cochera", "escoba", "Cochera"),
    Predeterminada("Lavar el carro", "carro", "Cochera"),
)

fun iconoDePredeterminada(nombre: String, delHogar: List<Predeterminada> = emptyList()): String =
    (delHogar + catalogoPredeterminadas).firstOrNull { it.nombre.equals(nombre.trim(), ignoreCase = true) }?.icono ?: ICONO_TAREA

fun iconoSugerido(habitacion: String): Int = when (habitacion) {
    "Cocina" -> 0
    "Sala" -> 1
    "Baño" -> 2
    "Recámara principal" -> 3
    "Patio" -> 4
    "Lavandería" -> 5
    "Cochera" -> 6
    else -> 14
}
