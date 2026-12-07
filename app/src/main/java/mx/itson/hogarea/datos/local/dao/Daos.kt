package mx.itson.hogarea.datos.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import mx.itson.hogarea.datos.local.entidad.AvisoEntidad
import mx.itson.hogarea.datos.local.entidad.CanjeEntidad
import mx.itson.hogarea.datos.local.entidad.CompletadaEntidad
import mx.itson.hogarea.datos.local.entidad.HabitacionEntidad
import mx.itson.hogarea.datos.local.entidad.HogarEntidad
import mx.itson.hogarea.datos.local.entidad.MiembroEntidad
import mx.itson.hogarea.datos.local.entidad.PerfilEntidad
import mx.itson.hogarea.datos.local.entidad.PredeterminadaEntidad
import mx.itson.hogarea.datos.local.entidad.RecompensaEntidad
import mx.itson.hogarea.datos.local.entidad.TareaEntidad

@Dao
interface PerfilDao {
    @Query("SELECT * FROM perfil LIMIT 1")
    fun observar(): Flow<PerfilEntidad?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertar(perfil: PerfilEntidad)

    @Query("DELETE FROM perfil")
    suspend fun borrar()

    @Transaction
    suspend fun guardar(perfil: PerfilEntidad) {
        borrar()
        insertar(perfil)
    }

    @Query("SELECT * FROM avisos ORDER BY creadoEn DESC")
    fun avisos(): Flow<List<AvisoEntidad>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarAvisos(filas: List<AvisoEntidad>)

    @Query("DELETE FROM avisos")
    suspend fun borrarAvisos()

    @Transaction
    suspend fun reemplazarAvisos(filas: List<AvisoEntidad>) {
        borrarAvisos()
        insertarAvisos(filas)
    }
}

@Dao
interface HogarDao {
    @Query("SELECT * FROM hogares ORDER BY nombre")
    fun hogares(): Flow<List<HogarEntidad>>

    @Query("SELECT * FROM miembros ORDER BY unidoEl, nombre")
    fun miembros(): Flow<List<MiembroEntidad>>

    @Query("SELECT * FROM habitaciones ORDER BY nombre")
    fun habitaciones(): Flow<List<HabitacionEntidad>>

    @Query("SELECT * FROM predeterminadas ORDER BY habitacion, nombre")
    fun predeterminadas(): Flow<List<PredeterminadaEntidad>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarHogares(filas: List<HogarEntidad>)

    @Query("DELETE FROM hogares")
    suspend fun borrarHogares()

    @Transaction
    suspend fun reemplazarHogares(filas: List<HogarEntidad>) {
        borrarHogares()
        insertarHogares(filas)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarMiembros(filas: List<MiembroEntidad>)

    @Query("DELETE FROM miembros WHERE hogarId = :hogarId")
    suspend fun borrarMiembros(hogarId: String)

    @Transaction
    suspend fun reemplazarMiembros(hogarId: String, filas: List<MiembroEntidad>) {
        borrarMiembros(hogarId)
        insertarMiembros(filas)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarHabitaciones(filas: List<HabitacionEntidad>)

    @Query("DELETE FROM habitaciones WHERE hogarId = :hogarId")
    suspend fun borrarHabitaciones(hogarId: String)

    @Transaction
    suspend fun reemplazarHabitaciones(hogarId: String, filas: List<HabitacionEntidad>) {
        borrarHabitaciones(hogarId)
        insertarHabitaciones(filas)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarPredeterminadas(filas: List<PredeterminadaEntidad>)

    @Query("DELETE FROM predeterminadas WHERE hogarId = :hogarId")
    suspend fun borrarPredeterminadas(hogarId: String)

    @Transaction
    suspend fun reemplazarPredeterminadas(hogarId: String, filas: List<PredeterminadaEntidad>) {
        borrarPredeterminadas(hogarId)
        insertarPredeterminadas(filas)
    }
}

@Dao
interface TareaDao {
    @Query("SELECT * FROM tareas ORDER BY nombre")
    fun tareas(): Flow<List<TareaEntidad>>

    @Query("SELECT * FROM historial ORDER BY fecha DESC, id DESC")
    fun historial(): Flow<List<CompletadaEntidad>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarTareas(filas: List<TareaEntidad>)

    @Query("DELETE FROM tareas WHERE hogarId = :hogarId")
    suspend fun borrarTareas(hogarId: String)

    @Transaction
    suspend fun reemplazarTareas(hogarId: String, filas: List<TareaEntidad>) {
        borrarTareas(hogarId)
        insertarTareas(filas)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarHistorial(filas: List<CompletadaEntidad>)

    @Query("DELETE FROM historial WHERE hogarId = :hogarId")
    suspend fun borrarHistorial(hogarId: String)

    @Transaction
    suspend fun reemplazarHistorial(hogarId: String, filas: List<CompletadaEntidad>) {
        borrarHistorial(hogarId)
        insertarHistorial(filas)
    }
}

@Dao
interface PuntosDao {
    @Query("SELECT * FROM recompensas ORDER BY costo, nombre")
    fun recompensas(): Flow<List<RecompensaEntidad>>

    @Query("SELECT * FROM canjes ORDER BY fecha DESC, id DESC")
    fun canjes(): Flow<List<CanjeEntidad>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarRecompensas(filas: List<RecompensaEntidad>)

    @Query("DELETE FROM recompensas WHERE hogarId = :hogarId")
    suspend fun borrarRecompensas(hogarId: String)

    @Transaction
    suspend fun reemplazarRecompensas(hogarId: String, filas: List<RecompensaEntidad>) {
        borrarRecompensas(hogarId)
        insertarRecompensas(filas)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertarCanjes(filas: List<CanjeEntidad>)

    @Query("DELETE FROM canjes WHERE hogarId = :hogarId")
    suspend fun borrarCanjes(hogarId: String)

    @Transaction
    suspend fun reemplazarCanjes(hogarId: String, filas: List<CanjeEntidad>) {
        borrarCanjes(hogarId)
        insertarCanjes(filas)
    }
}
