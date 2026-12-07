package mx.itson.hogarea.datos.remoto.api

import mx.itson.hogarea.datos.remoto.api.dto.CodigoDto
import mx.itson.hogarea.datos.remoto.api.dto.HabitacionPeticion
import mx.itson.hogarea.datos.remoto.api.dto.HogarCambiosPeticion
import mx.itson.hogarea.datos.remoto.api.dto.HogarNuevoPeticion
import mx.itson.hogarea.datos.remoto.api.dto.IdDto
import mx.itson.hogarea.datos.remoto.api.dto.InvitacionDto
import mx.itson.hogarea.datos.remoto.api.dto.MiembroCambiosPeticion
import mx.itson.hogarea.datos.remoto.api.dto.PausaPeticion
import mx.itson.hogarea.datos.remoto.api.dto.PerfilPeticion
import mx.itson.hogarea.datos.remoto.api.dto.PredeterminadaPeticion
import mx.itson.hogarea.datos.remoto.api.dto.RecompensaPeticion
import mx.itson.hogarea.datos.remoto.api.dto.SaludDto
import mx.itson.hogarea.datos.remoto.api.dto.TareaPeticion
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface HogareaApi {
    @GET("salud")
    suspend fun salud(): SaludDto

    @PUT("yo")
    suspend fun actualizarPerfil(@Body perfil: PerfilPeticion)

    @POST("hogares")
    suspend fun crearHogar(@Body hogar: HogarNuevoPeticion): IdDto

    @GET("invitaciones/{codigo}")
    suspend fun invitacion(@Path("codigo") codigo: String): InvitacionDto

    @POST("invitaciones/{codigo}/miembros")
    suspend fun unirse(@Path("codigo") codigo: String): IdDto

    @PATCH("hogares/{hogar}")
    suspend fun actualizarHogar(@Path("hogar") hogarId: String, @Body cambios: HogarCambiosPeticion)

    @POST("hogares/{hogar}/codigo")
    suspend fun generarCodigo(@Path("hogar") hogarId: String): CodigoDto

    @PATCH("hogares/{hogar}/miembros/{usuario}")
    suspend fun cambiarMiembro(
        @Path("hogar") hogarId: String,
        @Path("usuario") usuarioId: String,
        @Body cambios: MiembroCambiosPeticion,
    )

    @DELETE("hogares/{hogar}/miembros/{usuario}")
    suspend fun sacarMiembro(@Path("hogar") hogarId: String, @Path("usuario") usuarioId: String)

    @POST("hogares/{hogar}/habitaciones")
    suspend fun crearHabitacion(@Path("hogar") hogarId: String, @Body habitacion: HabitacionPeticion): IdDto

    @PUT("hogares/{hogar}/habitaciones/{id}")
    suspend fun editarHabitacion(@Path("hogar") hogarId: String, @Path("id") id: String, @Body habitacion: HabitacionPeticion)

    @DELETE("hogares/{hogar}/habitaciones/{id}")
    suspend fun eliminarHabitacion(@Path("hogar") hogarId: String, @Path("id") id: String)

    @POST("hogares/{hogar}/predeterminadas")
    suspend fun agregarPredeterminada(@Path("hogar") hogarId: String, @Body predeterminada: PredeterminadaPeticion): IdDto

    @DELETE("hogares/{hogar}/predeterminadas/{id}")
    suspend fun eliminarPredeterminada(@Path("hogar") hogarId: String, @Path("id") id: String)

    @POST("hogares/{hogar}/tareas")
    suspend fun crearTarea(@Path("hogar") hogarId: String, @Body tarea: TareaPeticion): IdDto

    @PUT("hogares/{hogar}/tareas/{tarea}")
    suspend fun editarTarea(@Path("hogar") hogarId: String, @Path("tarea") tareaId: String, @Body tarea: TareaPeticion)

    @DELETE("hogares/{hogar}/tareas/{tarea}")
    suspend fun eliminarTarea(@Path("hogar") hogarId: String, @Path("tarea") tareaId: String)

    @PUT("hogares/{hogar}/tareas/{tarea}/pausa")
    suspend fun pausarTarea(@Path("hogar") hogarId: String, @Path("tarea") tareaId: String, @Body pausa: PausaPeticion)

    @DELETE("hogares/{hogar}/tareas/{tarea}/pausa")
    suspend fun reanudarTarea(@Path("hogar") hogarId: String, @Path("tarea") tareaId: String)

    @PUT("hogares/{hogar}/tareas/{tarea}/turnos/{fecha}/completada")
    suspend fun completarTurno(@Path("hogar") hogarId: String, @Path("tarea") tareaId: String, @Path("fecha") fecha: String)

    @DELETE("hogares/{hogar}/tareas/{tarea}/turnos/{fecha}/completada")
    suspend fun desmarcarTurno(@Path("hogar") hogarId: String, @Path("tarea") tareaId: String, @Path("fecha") fecha: String)

    @POST("hogares/{hogar}/recompensas")
    suspend fun agregarRecompensa(@Path("hogar") hogarId: String, @Body recompensa: RecompensaPeticion): IdDto

    @POST("hogares/{hogar}/recompensas/{recompensa}/canjes")
    suspend fun canjear(@Path("hogar") hogarId: String, @Path("recompensa") recompensaId: String): IdDto
}
