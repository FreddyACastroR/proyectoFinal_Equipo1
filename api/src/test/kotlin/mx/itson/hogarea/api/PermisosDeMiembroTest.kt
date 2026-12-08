package mx.itson.hogarea.api

import io.ktor.client.request.delete
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.ApplicationTestBuilder
import org.junit.Assert.assertEquals
import org.junit.Test

class PermisosDeMiembroTest {
    private val tarea =
        """{"nombre":"Sacudir muebles","icono":"escoba","habitacion":"Sala","descripcion":"","predeterminada":true,
           "recurrencia":"Semanal","reparto":"Solo una persona","dias":[0],"fecha":null,"asignados":["ruben"]}"""
    private val pausa = """{"desde":"2026-12-07","hasta":"2026-12-14"}"""
    private val habitacion = """{"nombre":"Estudio","icono":1,"color":0}"""

    private fun conDatos(puedenEditar: Boolean) = casa(puedenEditar).apply {
        poner(
            "hogares/casa/tareas/barrer",
            mapOf(
                "nombre" to "Barrer la sala", "icono" to "escoba", "habitacion" to "Sala", "origen" to "PREDETERMINADA",
                "recurrencia" to "Semanal", "reparto" to "Solo una persona", "dias" to listOf(0), "fechaInicio" to "2026-11-30",
                "asignados" to listOf("ruben"),
            ),
        )
        poner("hogares/casa/predeterminadas/perro", mapOf("nombre" to "Pasear al perro", "icono" to "mascota", "habitacion" to "Patio"))
        poner("hogares/casa/habitaciones/sala", mapOf("nombre" to "Sala", "icono" to 1, "color" to 0))
        poner("hogares/casa/recompensas/pelicula", mapOf("nombre" to "Elegir la película", "costo" to 10))
    }

    private suspend fun ApplicationTestBuilder.soloDeAdministrador(como: String): Map<String, HttpResponse> = mapOf(
        "eliminar tarea" to client.delete("/hogares/casa/tareas/barrer") { como(como) },
        "pausar tarea" to client.put("/hogares/casa/tareas/barrer/pausa") { como(como); json(pausa) },
        "reanudar tarea" to client.delete("/hogares/casa/tareas/barrer/pausa") { como(como) },
        "eliminar predeterminada" to client.delete("/hogares/casa/predeterminadas/perro") { como(como) },
        "configurar hogar" to client.patch("/hogares/casa") { como(como); json("""{"nombre":"Otra casa","miembrosPuedenEditar":true}""") },
        "generar codigo" to client.post("/hogares/casa/codigo") { como(como) },
        "crear habitacion" to client.post("/hogares/casa/habitaciones") { como(como); json(habitacion) },
        "editar habitacion" to client.put("/hogares/casa/habitaciones/sala") { como(como); json(habitacion) },
        "eliminar habitacion" to client.delete("/hogares/casa/habitaciones/sala") { como(como) },
        "dar permiso de administrador" to client.patch("/hogares/casa/miembros/andre") { como(como); json("""{"permiso":"ADMIN"}""") },
        "darse permiso de administrador" to client.patch("/hogares/casa/miembros/$como") { como(como); json("""{"permiso":"ADMIN"}""") },
        "quitar el permiso al administrador" to client.patch("/hogares/casa/miembros/angel") { como(como); json("""{"permiso":"MIEMBRO"}""") },
        "cambiar el parentesco de otro" to client.patch("/hogares/casa/miembros/andre") { como(como); json("""{"parentesco":"Papá"}""") },
        "quitar a otro miembro" to client.delete("/hogares/casa/miembros/andre") { como(como) },
        "agregar recompensa" to client.post("/hogares/casa/recompensas") { como(como); json("""{"nombre":"Día libre","costo":300}""") },
    )

    private suspend fun ApplicationTestBuilder.deQuienPuedeEditar(como: String): Map<String, HttpResponse> = mapOf(
        "crear tarea" to client.post("/hogares/casa/tareas") { como(como); json(tarea) },
        "editar tarea" to client.put("/hogares/casa/tareas/barrer") { como(como); json(tarea) },
        "agregar predeterminada" to client.post("/hogares/casa/predeterminadas") {
            como(como)
            json("""{"nombre":"Bañar al perro","icono":"mascota","habitacion":"Patio"}""")
        },
    )

    private fun Map<String, HttpResponse>.todas(estado: HttpStatusCode) = forEach { (accion, respuesta) -> assertEquals(accion, estado, respuesta.status) }

    @Test
    fun unMiembroRecibe403EnTodoLoQueEsSoloDeAdministradorAunqueElHogarLoDejeEditar() = prueba(conDatos(puedenEditar = true)) { almacen ->
        val antes = almacen.documentos.toMap()
        soloDeAdministrador("ruben").todas(HttpStatusCode.Forbidden)
        assertEquals(antes, almacen.documentos.toMap())
    }

    @Test
    fun unMiembroDeUnHogarDeSoloLecturaTampocoCreaNiEdita() = prueba(conDatos(puedenEditar = false)) { almacen ->
        val antes = almacen.documentos.toMap()
        soloDeAdministrador("ruben").todas(HttpStatusCode.Forbidden)
        deQuienPuedeEditar("ruben").todas(HttpStatusCode.Forbidden)
        assertEquals(antes, almacen.documentos.toMap())
    }

    @Test
    fun quienNoEsDelHogarRecibe403EnTodo() = prueba(conDatos(puedenEditar = true)) { almacen ->
        val antes = almacen.documentos.toMap()
        soloDeAdministrador("fantasma").todas(HttpStatusCode.Forbidden)
        deQuienPuedeEditar("fantasma").todas(HttpStatusCode.Forbidden)
        assertEquals(HttpStatusCode.Forbidden, client.put("/hogares/casa/tareas/barrer/turnos/2026-12-07/completada") { como("fantasma") }.status)
        assertEquals(HttpStatusCode.Forbidden, client.post("/hogares/casa/recompensas/pelicula/canjes") { como("fantasma") }.status)
        assertEquals(antes, almacen.documentos.toMap())
    }

    @Test
    fun sinTokenTodoResponde401() = prueba(conDatos(puedenEditar = true)) { almacen ->
        val antes = almacen.documentos.toMap()
        assertEquals(HttpStatusCode.Unauthorized, client.delete("/hogares/casa/tareas/barrer").status)
        assertEquals(HttpStatusCode.Unauthorized, client.put("/hogares/casa/tareas/barrer/pausa") { json(pausa) }.status)
        assertEquals(HttpStatusCode.Unauthorized, client.patch("/hogares/casa") { json("""{"nombre":"Otra"}""") }.status)
        assertEquals(antes, almacen.documentos.toMap())
    }

    @Test
    fun conElHogarAbiertoElMiembroSiCreaYEditaYCompletaLoSuyo() = prueba(conDatos(puedenEditar = true)) {
        val respuestas = deQuienPuedeEditar("ruben")
        assertEquals(HttpStatusCode.Created, respuestas.getValue("crear tarea").status)
        assertEquals(HttpStatusCode.OK, respuestas.getValue("editar tarea").status)
        assertEquals(HttpStatusCode.Created, respuestas.getValue("agregar predeterminada").status)
        assertEquals(HttpStatusCode.Created, client.put("/hogares/casa/tareas/barrer/turnos/2026-12-07/completada") { como("ruben") }.status)
        assertEquals(HttpStatusCode.OK, client.patch("/hogares/casa/miembros/ruben") { como("ruben"); json("""{"parentesco":"Papá"}""") }.status)
    }
}
