package com.rfksgn.myprayer.domain.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate

enum class FastingStatus(val label: String) {
    NONE("Belum"),
    FASTING("Puasa"),
    EXCUSED("Udzur");

    companion object {
        fun fromName(value: String?): FastingStatus =
            entries.firstOrNull { it.name == value } ?: NONE
    }
}

@Immutable
data class RamadanDaySchedule(
    val ramadanDay: Int,
    val gregorianDate: LocalDate,
    val gregorianShort: String,
    val dayOfWeekShort: String,
    val imsak: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String
)

@Immutable
data class RamadanDayLog(
    val hijriYear: Int,
    val ramadanDay: Int,
    val fastingStatus: FastingStatus = FastingStatus.NONE,
    val fajrDone: Boolean = false,
    val dhuhrDone: Boolean = false,
    val asrDone: Boolean = false,
    val maghribDone: Boolean = false,
    val ishaDone: Boolean = false,
    val tarawihDone: Boolean = false,
    val quranDone: Boolean = false,
    val sahurDone: Boolean = false,
    val dhikrCharityDone: Boolean = false
) {
    val prayersCompletedCount: Int
        get() = listOf(fajrDone, dhuhrDone, asrDone, maghribDone, ishaDone).count { it }

    val totalItems: Int
        get() = if (fastingStatus == FastingStatus.EXCUSED) 9 else 10

    val completedItems: Int
        get() {
            var count = prayersCompletedCount
            if (fastingStatus == FastingStatus.FASTING) count++
            if (tarawihDone) count++
            if (quranDone) count++
            if (sahurDone) count++
            if (dhikrCharityDone) count++
            return count
        }

    /** GitHub-style intensity level 0..4 based on daily ibadah completion ratio. */
    val contributionLevel: Int
        get() {
            val done = completedItems
            if (done == 0) return 0
            val ratio = done.toFloat() / totalItems.toFloat()
            return when {
                ratio <= 0.30f -> 1
                ratio <= 0.60f -> 2
                ratio <= 0.85f -> 3
                else -> 4
            }
        }

    val hasAnyActivity: Boolean
        get() = completedItems > 0 || fastingStatus != FastingStatus.NONE
}

@Immutable
data class RamadanAlarmItemConfig(
    val enabled: Boolean = true,
    val minutesBefore: Int = 10,
    val vibrateOnly: Boolean = false,
    val customAudioUri: String? = null,
    val customAudioName: String = "Notifikasi Default Sistem"
)

@Immutable
data class RamadanConfig(
    /** Active by default during development/testing so Ramadan card & alarms can be tested anytime. */
    val previewMode: Boolean = true,
    /** Adjusts Umm al-Qura Hijri date (-2..+2 days) to match Sidang Isbat Kemenag / Muhammadiyah. */
    val hijriOffsetDays: Int = 0,
    val sahur: RamadanAlarmItemConfig = RamadanAlarmItemConfig(
        enabled = true,
        minutesBefore = 60,
        vibrateOnly = false
    ),
    val imsak: RamadanAlarmItemConfig = RamadanAlarmItemConfig(
        enabled = true,
        minutesBefore = 10,
        vibrateOnly = false
    ),
    val iftar: RamadanAlarmItemConfig = RamadanAlarmItemConfig(
        enabled = true,
        minutesBefore = 10,
        vibrateOnly = false
    )
)

@Immutable
data class RamadanContext(
    val hijriYear: Int,
    val isActualRamadan: Boolean,
    /** Active day 1..30 (during actual Ramadan, today's day; in preview outside Ramadan, defaults to 1). */
    val currentDay: Int,
    val ramadanStartDate: LocalDate,
    val daysUntilRamadan: Int
)
