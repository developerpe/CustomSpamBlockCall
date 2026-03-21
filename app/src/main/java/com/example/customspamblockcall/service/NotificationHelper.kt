package com.example.customspamblockcall.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.example.customspamblockcall.MainActivity
import com.example.customspamblockcall.R

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "blocked_calls_channel"
        const val CHANNEL_NAME = "Llamadas bloqueadas"
        private var notificationId = 1000
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notificaciones de llamadas bloqueadas"
            enableVibration(false)
            setShowBadge(true)
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    fun showBlockedCallNotification(phoneNumber: String, reason: String) {
        val reasonText = when (reason) {
            "unregistered" -> "Contacto no registrado"
            "all_blocked" -> "Bloqueo total activado"
            "prefix_match" -> "Prefijo bloqueado"
            "blocklist" -> "Número en lista negra"
            else -> "Bloqueada"
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("Llamada bloqueada")
            .setContentText("$phoneNumber · $reasonText")
            .setSubText(reasonText)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .build()

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.notify(notificationId++, notification)
    }
}
