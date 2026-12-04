package mx.itson.hogarea.datos.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        UsuarioEntidad::class,
        HogarEntidad::class,
        MiembroEntidad::class,
        HabitacionEntidad::class,
        TareaEntidad::class,
        AsignacionEntidad::class,
        PuntosEntidad::class,
        RecompensaEntidad::class,
        CanjeEntidad::class,
        CompletadaEntidad::class,
        NotificacionEntidad::class,
        SesionEntidad::class,
    ],
    version = 2,
    exportSchema = false,
)
@TypeConverters(Convertidores::class)
abstract class HogareaDatabase : RoomDatabase() {
    abstract fun usuarioDao(): UsuarioDao
    abstract fun hogarDao(): HogarDao
    abstract fun habitacionDao(): HabitacionDao
    abstract fun tareaDao(): TareaDao
    abstract fun puntosDao(): PuntosDao
    abstract fun historialDao(): HistorialDao
    abstract fun semillaDao(): SemillaDao
    abstract fun sesionDao(): SesionDao

    companion object {
        @Volatile
        private var instancia: HogareaDatabase? = null

        fun obtener(context: Context): HogareaDatabase = instancia ?: synchronized(this) {
            instancia ?: Room.databaseBuilder(context.applicationContext, HogareaDatabase::class.java, "hogarea.db")
                .addMigrations(MIGRACION_1_2)
                .build()
                .also { instancia = it }
        }
    }
}
