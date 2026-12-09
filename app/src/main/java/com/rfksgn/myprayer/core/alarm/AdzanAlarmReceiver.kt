package com.rfksgn.myprayer.core.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.rfksgn.myprayer.core.service.AdzanForegroundService
import com.rfksgn.myprayer.core.widget.PrayerWidgetUpdater
import com.rfksgn.myprayer.data.local.AdzanPreferences
import com.rfksgn.myprayer.data.local.LocationPreferences
import com.rfksgn.myprayer.data.local.RamadanPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * SRP: Handles Android broadcast lifecycle and delegates alarm rescheduling to [AlarmRescheduler].
 */
class AdzanAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_PRAYER_NAME = "EXTRA_PRAYER_NAME"
        const val EXTRA_MINUTES_BEFORE = "EXTRA_MINUTES_BEFORE"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action

        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        ) {
            triggerRescheduleAsync(context)
            return
        }

        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Sholat"
        val minutesBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 0)

        val serviceIntent = Intent(context, AdzanForegroundService::class.java).apply {
            this.action = AdzanForegroundService.ACTION_START_ADZAN
            putExtra(AdzanForegroundService.EXTRA_PRAYER_NAME, prayerName)
            putExtra(AdzanForegroundService.EXTRA_MINUTES_BEFORE, minutesBefore)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        triggerRescheduleAsync(context)
    }

    private fun triggerRescheduleAsync(context: Context) {
        val appCtx = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AlarmRescheduler(
                    locationStore = LocationPreferences(appCtx),
                    adzanStore = AdzanPreferences(appCtx),
                    ramadanStore = RamadanPreferences(appCtx),
                    alarmScheduler = AdzanAlarmScheduler(appCtx)
                ).rescheduleAll()
                runCatching { PrayerWidgetUpdater.refresh(appCtx) }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
