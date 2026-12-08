package mx.itson.hogarea.datos.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import mx.itson.hogarea.datos.local.entidad.CanjeEntidad
import mx.itson.hogarea.datos.local.entidad.RecompensaEntidad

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
