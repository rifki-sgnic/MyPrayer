package com.rfksgn.myprayer.core.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.rfksgn.myprayer.core.alarm.AdzanAlarmScheduler
import com.rfksgn.myprayer.domain.model.ReminderMode
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** DIP: ViewModels trigger test/stop reminders through this interface rather than Android Context/Intent. */
interface ReminderPlaybackLauncher {
    fun testAdzan(mode: ReminderMode, isFajr: Boolean)
    fun testFridayReminder(minutesBefore: Int)
    fun testRamadanReminder(key: String, minutesBefore: Int)
    fun stopActiveReminder()

    /** Whether a reminder or test is sounding or vibrating right now. */
    val isPlaying: StateFlow<Boolean>
}

class AndroidReminderPlaybackLauncher(
    private val context: Context
) : ReminderPlaybackLauncher {

    override fun testAdzan(mode: ReminderMode, isFajr: Boolean) {
        val label = if (isFajr) "Simulasi Subuh" else "Simulasi Adzan"
        val intent = Intent(context, AdzanForegroundService::class.java).apply {
            action = AdzanForegroundService.ACTION_START_ADZAN
            putExtra(AdzanForegroundService.EXTRA_PRAYER_NAME, label)
            putExtra(AdzanForegroundService.EXTRA_REMINDER_MODE, mode.name)
            putExtra(AdzanForegroundService.EXTRA_IS_TEST, true)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    override fun testFridayReminder(minutesBefore: Int) {
        val intent = Intent(context, AdzanForegroundService::class.java).apply {
            action = AdzanForegroundService.ACTION_START_ADZAN
            putExtra(AdzanForegroundService.EXTRA_PRAYER_NAME, AdzanAlarmScheduler.FRIDAY_PREP_PRAYER_KEY)
            putExtra(AdzanForegroundService.EXTRA_MINUTES_BEFORE, minutesBefore)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    override fun testRamadanReminder(key: String, minutesBefore: Int) {
        val intent = Intent(context, AdzanForegroundService::class.java).apply {
            action = AdzanForegroundService.ACTION_START_ADZAN
            putExtra(AdzanForegroundService.EXTRA_PRAYER_NAME, key)
            putExtra(AdzanForegroundService.EXTRA_MINUTES_BEFORE, minutesBefore)
        }
        ContextCompat.startForegroundService(context, intent)
    }

    override val isPlaying: StateFlow<Boolean> = AdzanForegroundService.isActive.asStateFlow()

    override fun stopActiveReminder() {
        val intent = Intent(context, AdzanForegroundService::class.java).apply {
            action = AdzanForegroundService.ACTION_STOP_ADZAN
        }
        context.startService(intent)
    }
}
