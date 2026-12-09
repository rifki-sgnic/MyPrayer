package com.rfksgn.myprayer.core.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.setWidgetPreviews
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

object PrayerWidgetUpdater {

    private const val WIDGET_REFRESH_REQUEST_CODE = 211

    suspend fun refresh(context: Context) {
        val appCtx = context.applicationContext
        val glanceManager = GlanceAppWidgetManager(appCtx)
        val ids = glanceManager.getGlanceIds(PrayerScheduleWidget::class.java)
        if (ids.isEmpty()) {
            cancelRollover(appCtx)
            return
        }

        PrayerScheduleWidget().updateAll(appCtx)
        scheduleNextRollover(appCtx)
    }

    fun refreshAsync(context: Context) {
        val appCtx = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { refresh(appCtx) }
        }
    }

    suspend fun scheduleNextRollover(context: Context) {
        val appCtx = context.applicationContext
        val glanceManager = GlanceAppWidgetManager(appCtx)
        if (glanceManager.getGlanceIds(PrayerScheduleWidget::class.java).isEmpty()) {
            cancelRollover(appCtx)
            return
        }

        val state = runCatching {
            PrayerWidgetStateLoader(appCtx).load(isPreview = false)
        }.getOrNull() ?: return

        val nextMidnightMillis = LocalDate.now()
            .plusDays(1)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli() + 1_000L

        val triggerAtMillis = minOf(state.nextPrayerTimeMillis + 1_000L, nextMidnightMillis)
        if (triggerAtMillis <= System.currentTimeMillis()) return

        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = rolloverPendingIntent(appCtx)

        try {
            val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                alarmManager.canScheduleExactAlarms()
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelRollover(context: Context) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(rolloverPendingIntent(appCtx))
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    suspend fun publishPreviewsIfNeeded(context: Context) {
        val appCtx = context.applicationContext
        val appWidgetManager = AppWidgetManager.getInstance(appCtx)
        val providerComponent = ComponentName(appCtx, PrayerScheduleWidgetReceiver::class.java)
        val providerInfo = appWidgetManager.installedProviders.firstOrNull {
            it.provider == providerComponent
        } ?: return

        if (providerInfo.generatedPreviewCategories != 0) return

        val glanceManager = GlanceAppWidgetManager(appCtx)
        glanceManager.setWidgetPreviews<PrayerScheduleWidgetReceiver>()
    }

    private fun rolloverPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WidgetRefreshReceiver::class.java).apply {
            action = WidgetRefreshReceiver.ACTION_REFRESH_WIDGET
        }
        return PendingIntent.getBroadcast(
            context,
            WIDGET_REFRESH_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
