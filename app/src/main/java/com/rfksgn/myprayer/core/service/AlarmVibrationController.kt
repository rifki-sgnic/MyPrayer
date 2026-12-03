package com.rfksgn.myprayer.core.service

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** SRP: Manages device vibration waveform start & cancellation for reminders. */
class AlarmVibrationController(private val context: Context) {

    private var vibrator: Vibrator? = null

    fun startWaveform() {
        stop()
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        val pattern = longArrayOf(0, 800, 400, 800, 1000)
        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
    }

    fun stop() {
        runCatching { vibrator?.cancel() }
        vibrator = null
    }
}
