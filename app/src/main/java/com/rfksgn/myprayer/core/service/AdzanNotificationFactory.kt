package com.rfksgn.myprayer.core.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.rfksgn.myprayer.MainActivity

/** SRP: Responsible solely for creating the notification channel and building foreground notifications. */
class AdzanNotificationFactory(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "adzan_playback_channel_v3"
    }

    fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Panggilan Adzan & Pengingat Sholat",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Menampilkan kontrol aktif saat adzan atau getar waktu sholat berjalan"
            setSound(null, null)
            enableVibration(true)
        }
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    fun build(title: String, subtitle: String): Notification {
        ensureChannel()

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(context, AdzanForegroundService::class.java).apply {
            action = AdzanForegroundService.ACTION_STOP_ADZAN
        }
        val stopPendingIntent = PendingIntent.getService(
            context,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(false)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent)
            .setDeleteIntent(stopPendingIntent)
            .addAction(
                android.R.drawable.ic_media_pause,
                "Hentikan",
                stopPendingIntent
            )
            .build()
    }
}
