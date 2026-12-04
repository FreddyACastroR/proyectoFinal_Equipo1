package mx.itson.hogarea.datos.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRACION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        sentenciasMigracion1a2.forEach { db.execSQL(it) }
    }
}

internal val sentenciasMigracion1a2 = listOf(
    "ALTER TABLE usuarios ADD COLUMN recordatorios INTEGER NOT NULL DEFAULT 1",
    "ALTER TABLE usuarios ADD COLUMN huella INTEGER NOT NULL DEFAULT 0",
    "ALTER TABLE hogares ADD COLUMN recordatorios INTEGER NOT NULL DEFAULT 1",
    "ALTER TABLE tareas ADD COLUMN fechaInicio TEXT",
    "ALTER TABLE tareas ADD COLUMN pausadaDesde TEXT",
    "ALTER TABLE historial ADD COLUMN tareaId INTEGER REFERENCES tareas(id) ON UPDATE NO ACTION ON DELETE SET NULL",
    "ALTER TABLE historial ADD COLUMN ocurrencia TEXT",
    "CREATE UNIQUE INDEX IF NOT EXISTS index_historial_tareaId_ocurrencia ON historial (tareaId, ocurrencia)",
    "DROP TABLE IF EXISTS reconocimientos",
    "UPDATE tareas SET fecha = date('now', 'localtime') WHERE fecha IS NULL AND dias = '' AND dia LIKE 'Hoy%'",
    "UPDATE tareas SET fecha = date('now', 'localtime', '+1 day') WHERE fecha IS NULL AND dias = ''",
    "UPDATE tareas SET fechaInicio = date('now', 'localtime') WHERE dias <> ''",
    """UPDATE historial SET
         tareaId = (SELECT t.id FROM tareas t WHERE t.estado = 'COMPLETADA' AND t.hogarId = historial.hogarId
                    AND t.nombre = historial.tarea ORDER BY t.id LIMIT 1),
         ocurrencia = COALESCE((SELECT t.fecha FROM tareas t WHERE t.estado = 'COMPLETADA' AND t.hogarId = historial.hogarId
                    AND t.nombre = historial.tarea ORDER BY t.id LIMIT 1), fecha)
       WHERE id IN (SELECT MAX(h.id) FROM historial h JOIN tareas t ON t.hogarId = h.hogarId AND t.nombre = h.tarea
                    WHERE t.estado = 'COMPLETADA' GROUP BY t.id)""",
    """INSERT INTO historial (hogarId, tarea, detalle, quienes, puntos, fecha, tareaId, ocurrencia)
       SELECT t.hogarId, t.nombre, t.habitacion,
              COALESCE((SELECT group_concat(a.usuarioId) FROM asignaciones a WHERE a.tareaId = t.id), ''),
              0, date('now', 'localtime'), t.id, COALESCE(t.fecha, date('now', 'localtime'))
       FROM tareas t
       WHERE t.estado = 'COMPLETADA' AND NOT EXISTS (SELECT 1 FROM historial h WHERE h.tareaId = t.id)""",
    "UPDATE tareas SET pausadaDesde = date('now', 'localtime') WHERE estado = 'PAUSADA' AND pausadaHasta IS NOT NULL",
    "UPDATE tareas SET estado = 'PENDIENTE', subtitulo = '', dia = ''",
)
