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

val MIGRACION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        tablasVersion2.forEach { db.execSQL("DROP TABLE IF EXISTS `$it`") }
        sentenciasVersion3.forEach { db.execSQL(it) }
    }
}

internal val tablasVersion2 = listOf(
    "notificaciones",
    "historial",
    "canjes",
    "recompensas",
    "puntos",
    "asignaciones",
    "tareas",
    "habitaciones",
    "miembros",
    "hogares",
    "usuarios",
    "sesion",
)

internal val sentenciasVersion3 = listOf(
    "CREATE TABLE IF NOT EXISTS `perfil` (`id` TEXT NOT NULL, `nombre` TEXT NOT NULL, `correo` TEXT NOT NULL, `genero` TEXT NOT NULL, `nacimiento` TEXT, `recordatorios` INTEGER NOT NULL, `temaOscuro` INTEGER, `hogarActivoId` TEXT, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `hogares` (`id` TEXT NOT NULL, `nombre` TEXT NOT NULL, `creadorId` TEXT NOT NULL, `codigo` TEXT NOT NULL, `codigoVence` TEXT, `miembrosPuedenEditar` INTEGER NOT NULL, `icono` INTEGER NOT NULL, `color` INTEGER NOT NULL, `recordatorios` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE TABLE IF NOT EXISTS `miembros` (`hogarId` TEXT NOT NULL, `usuarioId` TEXT NOT NULL, `nombre` TEXT NOT NULL, `correo` TEXT NOT NULL, `permiso` TEXT NOT NULL, `parentesco` TEXT NOT NULL, `unidoEl` TEXT, `puntos` INTEGER NOT NULL, PRIMARY KEY(`hogarId`, `usuarioId`))",
    "CREATE TABLE IF NOT EXISTS `habitaciones` (`id` TEXT NOT NULL, `hogarId` TEXT NOT NULL, `nombre` TEXT NOT NULL, `icono` INTEGER NOT NULL, `color` INTEGER NOT NULL, `predeterminadas` TEXT NOT NULL, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_habitaciones_hogarId` ON `habitaciones` (`hogarId`)",
    "CREATE TABLE IF NOT EXISTS `predeterminadas` (`id` TEXT NOT NULL, `hogarId` TEXT NOT NULL, `nombre` TEXT NOT NULL, `icono` TEXT NOT NULL, `habitacion` TEXT NOT NULL, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_predeterminadas_hogarId` ON `predeterminadas` (`hogarId`)",
    "CREATE TABLE IF NOT EXISTS `tareas` (`id` TEXT NOT NULL, `hogarId` TEXT NOT NULL, `nombre` TEXT NOT NULL, `icono` TEXT NOT NULL, `habitacion` TEXT NOT NULL, `descripcion` TEXT NOT NULL, `recurrencia` TEXT NOT NULL, `reparto` TEXT NOT NULL, `predeterminada` INTEGER NOT NULL, `dias` TEXT NOT NULL, `fecha` TEXT, `fechaInicio` TEXT, `pausadaDesde` TEXT, `pausadaHasta` TEXT, `asignados` TEXT NOT NULL, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_tareas_hogarId` ON `tareas` (`hogarId`)",
    "CREATE TABLE IF NOT EXISTS `historial` (`id` TEXT NOT NULL, `hogarId` TEXT NOT NULL, `tareaId` TEXT, `tarea` TEXT NOT NULL, `icono` TEXT NOT NULL, `detalle` TEXT NOT NULL, `ocurrencia` TEXT, `fecha` TEXT NOT NULL, `quienes` TEXT NOT NULL, `puntos` INTEGER NOT NULL, `completadaPor` TEXT NOT NULL, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_historial_hogarId` ON `historial` (`hogarId`)",
    "CREATE TABLE IF NOT EXISTS `recompensas` (`id` TEXT NOT NULL, `hogarId` TEXT NOT NULL, `nombre` TEXT NOT NULL, `costo` INTEGER NOT NULL, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_recompensas_hogarId` ON `recompensas` (`hogarId`)",
    "CREATE TABLE IF NOT EXISTS `canjes` (`id` TEXT NOT NULL, `hogarId` TEXT NOT NULL, `usuarioId` TEXT NOT NULL, `recompensa` TEXT NOT NULL, `costo` INTEGER NOT NULL, `fecha` TEXT, PRIMARY KEY(`id`))",
    "CREATE INDEX IF NOT EXISTS `index_canjes_hogarId` ON `canjes` (`hogarId`)",
    "CREATE TABLE IF NOT EXISTS `avisos` (`id` TEXT NOT NULL, `tipo` TEXT NOT NULL, `titulo` TEXT NOT NULL, `detalle` TEXT NOT NULL, `icono` TEXT NOT NULL, `hogarId` TEXT NOT NULL, `creadoEn` INTEGER NOT NULL, PRIMARY KEY(`id`))",
)
