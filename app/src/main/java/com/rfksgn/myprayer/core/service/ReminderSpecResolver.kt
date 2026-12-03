package com.rfksgn.myprayer.core.service

import com.rfksgn.myprayer.core.alarm.AdzanAlarmScheduler
import com.rfksgn.myprayer.data.local.AdzanSettingsStore
import com.rfksgn.myprayer.data.local.RamadanSettingsStore
import com.rfksgn.myprayer.domain.model.RamadanAlarmItemConfig
import com.rfksgn.myprayer.domain.model.ReminderMode
import kotlinx.coroutines.flow.first

data class ReminderRequest(
    val key: String,
    val isTest: Boolean = false,
    val fallbackMode: ReminderMode = ReminderMode.ADZAN,
    val minutesBefore: Int = 0
)

/**
 * Pure specification of how a reminder should notify, sound, and vibrate.
 * Keeps URI strings as plain Strings so unit tests run on the JVM without Android Robolectric.
 */
data class ReminderSpec(
    val title: String,
    val subtitle: String,
    val shouldStopImmediately: Boolean = false,
    val playAudio: Boolean = false,
    val primaryUriString: String? = null,
    val fallbackUriString: String? = null,
    val syncAlarmVolumeTo: Float? = null,
    val vibrate: Boolean = false,
    /** If > 0, service stops after vibration finishes; if null, service stops when audio completes. */
    val autoStopAfterVibrationMs: Long? = null
)

/** OCP: New reminder types can be added by implementing this strategy without modifying AdzanForegroundService. */
interface ReminderSpecRule {
    fun matches(request: ReminderRequest): Boolean
    suspend fun resolve(request: ReminderRequest): ReminderSpec
}

interface DefaultReminderUriProvider {
    fun defaultAdzanUriString(isFajr: Boolean): String?
    fun defaultNotificationUriString(): String?
}

/**
 * Evaluates registered [ReminderSpecRule] strategies in order (OCP + DIP).
 */
class ReminderSpecResolver(
    private val rules: List<ReminderSpecRule>
) {
    constructor(
        adzanStore: AdzanSettingsStore,
        ramadanStore: RamadanSettingsStore,
        uriProvider: DefaultReminderUriProvider
    ) : this(
        listOf(
            FridayPrepReminderRule(uriProvider),
            RamadanReminderRule(adzanStore, ramadanStore, uriProvider),
            PrayerAdzanReminderRule(adzanStore, uriProvider)
        )
    )

    suspend fun resolve(request: ReminderRequest): ReminderSpec {
        val rule = rules.firstOrNull { it.matches(request) }
            ?: error("No ReminderSpecRule registered for key=${request.key}")
        return rule.resolve(request)
    }

    fun initialNotificationCopy(key: String, minutesBefore: Int): Pair<String, String> = when (key) {
        AdzanAlarmScheduler.FRIDAY_PREP_PRAYER_KEY ->
            "Persiapan Sholat Jumat ($minutesBefore Menit Lagi)" to
                "Sunnah mandi Jumat, memakai wewangian, dan berangkat lebih awal ke masjid."
        AdzanAlarmScheduler.RAMADAN_SAHUR_KEY ->
            "Waktunya Sahur ($minutesBefore Menit Menuju Subuh)" to
                "Bangun untuk makan sahur sebelum waktu Imsak tiba."
        AdzanAlarmScheduler.RAMADAN_IMSAK_KEY ->
            "Waktu Imsak Telah Tiba" to
                "10 menit menuju Subuh. Segera selesaikan sahur Anda."
        AdzanAlarmScheduler.RAMADAN_IFTAR_KEY ->
            "Jelang Berbuka Puasa ($minutesBefore Menit Lagi)" to
                "Bersiap menuju waktu Maghrib dan membaca doa berbuka."
        else ->
            "Waktu $key Telah Tiba" to
                "Geser hapus notifikasi ini atau ketuk tombol di bawah untuk menghentikan adzan."
    }
}

class FridayPrepReminderRule(
    private val uriProvider: DefaultReminderUriProvider
) : ReminderSpecRule {

    override fun matches(request: ReminderRequest): Boolean =
        request.key == AdzanAlarmScheduler.FRIDAY_PREP_PRAYER_KEY

    override suspend fun resolve(request: ReminderRequest): ReminderSpec {
        val mins = if (request.minutesBefore > 0) request.minutesBefore else 45
        val notifUri = uriProvider.defaultNotificationUriString()
        return ReminderSpec(
            title = "Persiapan Sholat Jumat ($mins Menit Lagi)",
            subtitle = "Sunnah mandi Jumat, memakai wewangian, dan berangkat lebih awal ke masjid.",
            playAudio = notifUri != null,
            primaryUriString = notifUri,
            fallbackUriString = notifUri,
            vibrate = true,
            autoStopAfterVibrationMs = 15_000L
        )
    }
}

class RamadanReminderRule(
    private val adzanStore: AdzanSettingsStore,
    private val ramadanStore: RamadanSettingsStore,
    private val uriProvider: DefaultReminderUriProvider
) : ReminderSpecRule {

    override fun matches(request: ReminderRequest): Boolean =
        request.key == AdzanAlarmScheduler.RAMADAN_SAHUR_KEY ||
            request.key == AdzanAlarmScheduler.RAMADAN_IMSAK_KEY ||
            request.key == AdzanAlarmScheduler.RAMADAN_IFTAR_KEY

    override suspend fun resolve(request: ReminderRequest): ReminderSpec {
        val cfg = ramadanStore.configFlow.first()
        val item: RamadanAlarmItemConfig = when (request.key) {
            AdzanAlarmScheduler.RAMADAN_SAHUR_KEY -> cfg.sahur
            AdzanAlarmScheduler.RAMADAN_IMSAK_KEY -> cfg.imsak
            else -> cfg.iftar
        }
        val mins = if (request.minutesBefore > 0) request.minutesBefore else item.minutesBefore
        val (title, subtitle) = when (request.key) {
            AdzanAlarmScheduler.RAMADAN_SAHUR_KEY ->
                "Waktunya Sahur ($mins Menit Menuju Subuh)" to
                    "Bangun untuk makan sahur sebelum waktu Imsak tiba."
            AdzanAlarmScheduler.RAMADAN_IMSAK_KEY ->
                "Waktu Imsak Telah Tiba" to
                    "10 menit menuju Subuh. Segera selesaikan sahur Anda."
            else ->
                "Jelang Berbuka Puasa ($mins Menit Lagi)" to
                    "Bersiap menuju waktu Maghrib dan membaca doa berbuka."
        }

        if (item.vibrateOnly) {
            return ReminderSpec(
                title = title,
                subtitle = subtitle,
                playAudio = false,
                vibrate = true,
                autoStopAfterVibrationMs = 15_000L
            )
        }

        val defaultNotif = uriProvider.defaultNotificationUriString()
        val primary = item.customAudioUri?.takeIf { it.isNotBlank() } ?: defaultNotif
        return ReminderSpec(
            title = title,
            subtitle = subtitle,
            playAudio = primary != null,
            primaryUriString = primary,
            fallbackUriString = defaultNotif,
            syncAlarmVolumeTo = adzanStore.adzanVolumeFlow.first(),
            vibrate = true,
            autoStopAfterVibrationMs = 8_000L
        )
    }
}

class PrayerAdzanReminderRule(
    private val adzanStore: AdzanSettingsStore,
    private val uriProvider: DefaultReminderUriProvider
) : ReminderSpecRule {

    override fun matches(request: ReminderRequest): Boolean = true

    override suspend fun resolve(request: ReminderRequest): ReminderSpec {
        val mode = if (request.isTest) {
            request.fallbackMode
        } else {
            adzanStore.reminderModesFlow.first()[request.key] ?: ReminderMode.ADZAN
        }

        val title = "Waktu ${request.key} Telah Tiba"
        val subtitle = if (mode == ReminderMode.VIBRATE) {
            "Mode Getar Aktif • Geser hapus notifikasi atau ketuk tombol untuk berhenti."
        } else {
            "Geser hapus notifikasi ini atau ketuk tombol di bawah untuk menghentikan adzan."
        }

        return when (mode) {
            ReminderMode.SILENT -> ReminderSpec(
                title = title,
                subtitle = subtitle,
                shouldStopImmediately = true
            )

            ReminderMode.VIBRATE -> ReminderSpec(
                title = title,
                subtitle = subtitle,
                vibrate = true,
                autoStopAfterVibrationMs = 15_000L
            )

            ReminderMode.ADZAN -> {
                val customAudio = adzanStore.customAudioFlow.first()
                val savedVolume = adzanStore.adzanVolumeFlow.first()
                val isFajr = request.key.contains("Subuh", ignoreCase = true)
                val customUri = if (isFajr) customAudio.fajrUriString else customAudio.regularUriString
                val defaultUri = uriProvider.defaultAdzanUriString(isFajr)
                val primary = customUri?.takeIf { it.isNotBlank() } ?: defaultUri

                ReminderSpec(
                    title = title,
                    subtitle = subtitle,
                    playAudio = primary != null,
                    primaryUriString = primary,
                    fallbackUriString = defaultUri,
                    syncAlarmVolumeTo = savedVolume
                )
            }
        }
    }
}
