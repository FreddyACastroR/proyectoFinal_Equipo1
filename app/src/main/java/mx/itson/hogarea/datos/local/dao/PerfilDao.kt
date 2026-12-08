package mx.itson.hogarea.datos.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow
import mx.itson.hogarea.datos.local.entidad.AvisoEntidad
import mx.itson.hogarea.datos.local.entidad.PerfilEntidad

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
