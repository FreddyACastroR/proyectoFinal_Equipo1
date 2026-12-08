package mx.itson.hogarea.ui.extras

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import mx.itson.hogarea.MainActivity

private const val CANAL = "recordatorios"

fun mostrarRecordatorio(contexto: Context, titulo: String, texto: String) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(contexto, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        return
    }

    val canal = NotificationChannel(CANAL, "Recordatorios de tareas", NotificationManager.IMPORTANCE_DEFAULT)
    contexto.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)

    val abrirApp = Intent(contexto, MainActivity::class.java)
    val alTocar = PendingIntent.getActivity(contexto, 0, abrirApp, PendingIntent.FLAG_IMMUTABLE)

    val notificacion = NotificationCompat.Builder(contexto, CANAL)
        .setSmallIcon(android.R.drawable.ic_popup_reminder)
        .setContentTitle(titulo)
        .setContentText(texto)
        .setContentIntent(alTocar)
        .setAutoCancel(true)
        .build()
    NotificationManagerCompat.from(contexto).notify(1, notificacion)
}