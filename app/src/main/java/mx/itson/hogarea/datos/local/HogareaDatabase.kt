package mx.itson.hogarea.datos.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import mx.itson.hogarea.datos.local.dao.HogarDao
import mx.itson.hogarea.datos.local.dao.PerfilDao
import mx.itson.hogarea.datos.local.dao.PuntosDao
import mx.itson.hogarea.datos.local.dao.TareaDao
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

@Database(
    entities = [
        PerfilEntidad::class,
        HogarEntidad::class,
        MiembroEntidad::class,
        HabitacionEntidad::class,
        PredeterminadaEntidad::class,
        TareaEntidad::class,
        CompletadaEntidad::class,
        RecompensaEntidad::class,
        CanjeEntidad::class,
        AvisoEntidad::class,
    ],
    version = 3,
    exportSchema = false,
)
@TypeConverters(Convertidores::class)
abstract class HogareaDatabase : RoomDatabase() {
    abstract fun perfilDao(): PerfilDao
    abstract fun hogarDao(): HogarDao
    abstract fun tareaDao(): TareaDao
    abstract fun puntosDao(): PuntosDao

    companion object {
        @Volatile
        private var instancia: HogareaDatabase? = null

        fun obtener(context: Context): HogareaDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(context.applicationContext, HogareaDatabase::class.java, "hogarea.db")
                .addMigrations(MIGRACION_1_2, MIGRACION_2_3)
                .build()
                .also { instancia = it }
        }
    }
}
