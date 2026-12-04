package mx.itson.hogarea.ui.detalle

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import mx.itson.hogarea.datos.Repositorio
import mx.itson.hogarea.datos.fechaParaAbrir
import mx.itson.hogarea.datos.puedeEditarTareas
import mx.itson.hogarea.datos.tocaEn
import mx.itson.hogarea.ui.componentes.HojaHuella
import java.time.LocalDate

@Composable
fun DetalleTarea(id: Int, fecha: LocalDate?, onAtras: () -> Unit, onEditar: () -> Unit) {
    var hoja by remember { mutableStateOf<String?>(null) }
    val tarea = Repositorio.tarea(id) ?: return
    val hogar = Repositorio.hogar(tarea.hogarId)
    val hoy = LocalDate.now()
    val dia = fecha?.takeIf { tocaEn(tarea, it) || Repositorio.completada(id, it) != null } ?: fechaParaAbrir(tarea, hoy)
    val turno = Repositorio.turno(tarea, dia)

    DetalleTareaScreen(
        turno = turno,
        puedeEditar = puedeEditarTareas(hogar),
        puedeCompletar = Repositorio.puedeCompletar(turno, hoy),
        onAtras = onAtras,
        onEditar = onEditar,
        onPausar = { hoja = "pausar" },
        onReanudar = { Repositorio.reanudar(tarea) },
        onEliminar = { hoja = "eliminar" },
        onCompletar = {
            Repositorio.completar(tarea, dia)
            onAtras()
        },
        hoy = hoy,
    )

    when (hoja) {
        "pausar" -> HojaPausar(
            tarea = tarea,
            onCancelar = { hoja = null },
            onPausar = { desde, hasta ->
                Repositorio.pausar(tarea, desde, hasta)
                hoja = null
            },
        )
        "eliminar" -> HojaHuella(
            titulo = "Confirma para eliminar",
            texto = "“${tarea.nombre}” se eliminará para todos los miembros del hogar. Usa tu huella para confirmar.",
            onCancelar = { hoja = null },
            onSensor = {
                hoja = null
                onAtras()
                Repositorio.eliminarTarea(id)
            },
        )
    }
}
