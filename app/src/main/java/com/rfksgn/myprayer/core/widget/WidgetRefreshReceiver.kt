package com.rfksgn.myprayer.core.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Refreshes active home/lock-screen widgets immediately when a prayer time or midnight passes,
 * rolling the Chronometer target to the next prayer without requiring 1-second background wakeups.
 */
class WidgetRefreshReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.rfksgn.myprayer.action.REFRESH_WIDGET"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                PrayerWidgetUpdater.refresh(appCtx)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
