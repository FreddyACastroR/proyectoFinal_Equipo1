package mx.itson.hogarea.datos.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import mx.itson.hogarea.datos.local.entidad.HabitacionEntidad
import mx.itson.hogarea.datos.local.entidad.HogarEntidad
import mx.itson.hogarea.datos.local.entidad.MiembroEntidad
import mx.itson.hogarea.datos.local.entidad.PredeterminadaEntidad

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
