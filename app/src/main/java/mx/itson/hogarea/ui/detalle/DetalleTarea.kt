package mx.itson.hogarea.ui.detalle

import mx.itson.hogarea.dominio.reglas.fechaDeHoy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import mx.itson.hogarea.datos.Repositorio
import mx.itson.hogarea.dominio.reglas.fechaParaAbrir
import mx.itson.hogarea.datos.puedeEditarTareas
import mx.itson.hogarea.dominio.reglas.tocaEn
import mx.itson.hogarea.ui.componentes.ConfirmacionConHuella
import java.time.LocalDate

@Composable
fun DetalleTarea(id: String, fecha: LocalDate?, onAtras: () -> Unit, onEditar: () -> Unit) {
    var hoja by remember { mutableStateOf<String?>(null) }
    val tarea = Repositorio.tarea(id) ?: return
    val hogar = Repositorio.hogar(tarea.hogarId)
    val hoy = fechaDeHoy()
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
        "eliminar" -> ConfirmacionConHuella(
            titulo = "Eliminar “${tarea.nombre}”",
            texto = "Se eliminará para todos los miembros del hogar.",
            onCancelar = { hoja = null },
            onConfirmar = {
                hoja = null
                onAtras()
                Repositorio.eliminarTarea(id)
            },
        )
    }
}
