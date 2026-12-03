package com.rfksgn.myprayer.core.service

import android.content.Context
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.roundToInt

/** DIP/ISP: Abstraction for reading, observing, and updating the hardware STREAM_ALARM level. */
interface AlarmVolumeController {
    fun currentFraction(): Float
    fun setVolumeFraction(fraction: Float)
    fun observeChanges(): Flow<Float>
}

/** SRP: Encapsulates all AudioManager STREAM_ALARM and ContentObserver interactions. */
class SystemAlarmVolumeController(private val context: Context) : AlarmVolumeController {

    private val audioManager: AudioManager
        get() = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private fun maxVolume(): Int =
        audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)

    override fun currentFraction(): Float {
        return runCatching {
            val current = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            (current.toFloat() / maxVolume().toFloat()).coerceIn(0f, 1f)
        }.getOrDefault(0.7f)
    }

    override fun setVolumeFraction(fraction: Float) {
        runCatching {
            val max = maxVolume()
            val targetIndex = (fraction.coerceIn(0f, 1f) * max).roundToInt().coerceIn(1, max)
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetIndex, 0)
        }
    }

    override fun observeChanges(): Flow<Float> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(currentFraction())
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.System.CONTENT_URI,
            true,
            observer
        )
        awaitClose {
            context.contentResolver.unregisterContentObserver(observer)
        }
    }
}
