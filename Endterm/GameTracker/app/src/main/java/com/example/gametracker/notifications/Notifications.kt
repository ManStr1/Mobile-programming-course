package com.example.gametracker.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object Notifications {
    const val CHANNEL_CATALOG = "catalog_updates"
    private const val ID_CATALOG = 1001

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_CATALOG,
                "Обновления каталога",
                NotificationManager.IMPORTANCE_DEFAULT,
            )
            channel.description = "Сообщения о новых играх в каталоге"
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun showCatalogUpdate(context: Context, newGames: Int) {
        if (!hasPermission(context)) return
        val notification = NotificationCompat.Builder(context, CHANNEL_CATALOG)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Каталог обновлён")
            .setContentText("Новых игр: $newGames")
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(ID_CATALOG, notification)
    }
}
