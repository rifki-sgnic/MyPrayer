package com.rfksgn.myprayer.core.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.net.toUri
import com.rfksgn.myprayer.R
import com.rfksgn.myprayer.data.local.AdzanPreferences
import com.rfksgn.myprayer.data.local.RamadanPreferences
import com.rfksgn.myprayer.domain.model.ReminderMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * SRP: Orchestrates foreground service lifecycle and WakeLock while delegating specification resolution,
 * notification building, audio playback, volume sync, and vibration to dedicated single-purpose collaborators.
 */
class AdzanForegroundService : Service() {

    private lateinit var notificationFactory: AdzanNotificationFactory
    private lateinit var playbackController: AlarmPlaybackController
    private lateinit var vibrationController: AlarmVibrationController
    private lateinit var volumeController: AlarmVolumeController
    private lateinit var specResolver: ReminderSpecResolver

    private var wakeLock: PowerManager.WakeLock? = null
    private var serviceJob: Job? = null

    companion object {
        const val NOTIFICATION_ID = 1001
        const val ACTION_START_ADZAN = "ACTION_START_ADZAN"
        const val ACTION_STOP_ADZAN = "ACTION_STOP_ADZAN"
        const val EXTRA_PRAYER_NAME = "EXTRA_PRAYER_NAME"
        const val EXTRA_REMINDER_MODE = "EXTRA_REMINDER_MODE"
        const val EXTRA_IS_TEST = "EXTRA_IS_TEST"
        const val EXTRA_MINUTES_BEFORE = "EXTRA_MINUTES_BEFORE"

        /** True from a start until the reminder stops (sound ends, vibration ends, or stopped), for in-app stop buttons. */
        val isActive = MutableStateFlow(false)
    }

    override fun onCreate() {
        super.onCreate()
        val appCtx = applicationContext
        notificationFactory = AdzanNotificationFactory(appCtx)
        playbackController = AlarmPlaybackController(appCtx)
        vibrationController = AlarmVibrationController(appCtx)
        volumeController = SystemAlarmVolumeController(appCtx)
        specResolver = ReminderSpecResolver(
            adzanStore = AdzanPreferences(appCtx),
            ramadanStore = RamadanPreferences(appCtx),
            uriProvider = AndroidDefaultReminderUriProvider(packageName)
        )
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ADZAN -> stopAdzanAndService()
            ACTION_START_ADZAN -> handleStartCommand(intent)
        }
        return START_NOT_STICKY
    }

    private fun handleStartCommand(intent: Intent) {
        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Sholat"
        val isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)
        val minutesBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 0)
        val fallbackMode = runCatching {
            ReminderMode.valueOf(intent.getStringExtra(EXTRA_REMINDER_MODE) ?: ReminderMode.ADZAN.name)
        }.getOrDefault(ReminderMode.ADZAN)

        val (initialTitle, initialSubtitle) = specResolver.initialNotificationCopy(prayerName, minutesBefore)
        promoteToForeground(initialTitle, initialSubtitle)
        isActive.value = true
        acquireWakeLock()
        stopOutputsAndJob()

        serviceJob = CoroutineScope(Dispatchers.Main).launch {
            val spec = specResolver.resolve(
                ReminderRequest(
                    key = prayerName,
                    isTest = isTest,
                    fallbackMode = fallbackMode,
                    minutesBefore = minutesBefore
                )
            )

            if (spec.shouldStopImmediately) {
                stopAdzanAndService()
                return@launch
            }

            promoteToForeground(spec.title, spec.subtitle)
            spec.syncAlarmVolumeTo?.let { volumeController.setVolumeFraction(it) }

            if (spec.playAudio) {
                playbackController.play(
                    primaryUri = spec.primaryUriString?.toUri(),
                    fallbackUri = spec.fallbackUriString?.toUri(),
                    onCompleted = ::stopAdzanAndService
                )
            }

            if (spec.vibrate) {
                vibrationController.startWaveform()
                val duration = spec.autoStopAfterVibrationMs ?: 15_000L
                delay(duration.milliseconds)
                if (!spec.playAudio) {
                    stopAdzanAndService()
                } else {
                    vibrationController.stop()
                }
            }
        }
    }

    private fun promoteToForeground(title: String, subtitle: String) {
        val notification = notificationFactory.build(title, subtitle)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "MyDeen::AdzanWakeLock"
        ).apply {
            acquire(5 * 60 * 1000L)
        }
    }

    private fun stopOutputsAndJob() {
        serviceJob?.cancel()
        serviceJob = null
        playbackController.stop()
        vibrationController.stop()
    }

    private fun stopAdzanAndService() {
        stopOutputsAndJob()
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        isActive.value = false
        stopSelf()
    }

    override fun onDestroy() {
        stopOutputsAndJob()
        isActive.value = false
        super.onDestroy()
    }
}

private class AndroidDefaultReminderUriProvider(
    private val packageName: String
) : DefaultReminderUriProvider {

    override fun defaultAdzanUriString(isFajr: Boolean): String? {
        val rawResId = if (isFajr) R.raw.adzan_subuh else R.raw.adzan
        return runCatching {
            "android.resource://$packageName/$rawResId"
        }.getOrElse {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.toString()
        }
    }

    override fun defaultNotificationUriString(): String? {
        return (RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))?.toString()
    }
}
