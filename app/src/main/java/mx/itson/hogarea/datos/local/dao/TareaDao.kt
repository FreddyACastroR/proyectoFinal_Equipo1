package mx.itson.hogarea.datos.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import mx.itson.hogarea.datos.local.entidad.CompletadaEntidad
import mx.itson.hogarea.datos.local.entidad.TareaEntidad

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
