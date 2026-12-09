package com.rfksgn.myprayer.core.widget

import android.content.Context
import com.rfksgn.myprayer.data.local.AdzanPreferences
import com.rfksgn.myprayer.data.local.LocationPreferences
import com.rfksgn.myprayer.data.local.RamadanPreferences
import com.rfksgn.myprayer.data.local.SavedLocation
import com.rfksgn.myprayer.data.local.ThemeMode
import com.rfksgn.myprayer.data.local.ThemePreferences
import com.rfksgn.myprayer.domain.model.PrayerSchedule
import com.rfksgn.myprayer.domain.model.ReminderMode
import com.rfksgn.myprayer.domain.usecase.GetPrayerScheduleUseCase
import com.rfksgn.myprayer.domain.usecase.GetRamadanScheduleUseCase
import com.rfksgn.myprayer.domain.util.PrayerDisplayFormatter
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.roundToInt

data class WidgetPrayerItem(
    val keyName: String,
    val displayName: String,
    val time: String,
    val isNext: Boolean,
    val isPassed: Boolean,
    val reminderMode: ReminderMode
)

data class PrayerWidgetUiState(
    val cityName: String,
    val hijriDate: String,
    val dateFormatted: String,
    val sunriseTime: String,
    val qiblaDegrees: Int,
    val zoneLabel: String,
    val nextPrayerKeyName: String,
    val nextPrayerDisplayName: String,
    val nextPrayerTime: String,
    val nextPrayerTimeMillis: Long,
    val prayers: List<WidgetPrayerItem>,
    val themeMode: ThemeMode,
    val isPreview: Boolean = false
)

object PrayerWidgetStateBuilder {

    fun build(
        schedule: PrayerSchedule,
        location: SavedLocation,
        modesMap: Map<String, ReminderMode>,
        hijriOffsetDays: Int,
        themeMode: ThemeMode,
        today: LocalDate = LocalDate.now(),
        nowTime: LocalTime = LocalTime.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        isPreview: Boolean = false
    ): PrayerWidgetUiState {
        val rawPrayers = listOf(
            "Subuh" to schedule.fajr,
            "Dzuhur" to schedule.dhuhr,
            "Ashar" to schedule.asr,
            "Maghrib" to schedule.maghrib,
            "Isya" to schedule.isha
        )

        val prayerItems = rawPrayers.map { (keyName, time) ->
            val isNext = schedule.nextPrayerName == keyName
            WidgetPrayerItem(
                keyName = keyName,
                displayName = PrayerDisplayFormatter.displayPrayerName(keyName, today),
                time = time,
                isNext = isNext,
                isPassed = PrayerDisplayFormatter.isPrayerPassed(time, nowTime, isNext),
                reminderMode = modesMap[keyName] ?: ReminderMode.ADZAN
            )
        }

        val nextTime = when (schedule.nextPrayerName) {
            "Subuh" -> schedule.fajr
            "Terbit" -> schedule.sunrise
            "Dzuhur" -> schedule.dhuhr
            "Ashar" -> schedule.asr
            "Maghrib" -> schedule.maghrib
            "Isya" -> schedule.isha
            else -> schedule.fajr
        }

        return PrayerWidgetUiState(
            cityName = location.cityName,
            hijriDate = GetRamadanScheduleUseCase.formatHijriDate(hijriOffsetDays, today),
            dateFormatted = schedule.dateFormatted,
            sunriseTime = schedule.sunrise,
            qiblaDegrees = schedule.qiblaDirection.roundToInt(),
            zoneLabel = PrayerDisplayFormatter.localZoneLabel(zoneId),
            nextPrayerKeyName = schedule.nextPrayerName,
            nextPrayerDisplayName = PrayerDisplayFormatter.displayPrayerName(schedule.nextPrayerName, today),
            nextPrayerTime = nextTime,
            nextPrayerTimeMillis = schedule.nextPrayerTimeMillis,
            prayers = prayerItems,
            themeMode = themeMode,
            isPreview = isPreview
        )
    }

    fun previewFallback(
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PrayerWidgetUiState {
        val sampleLoc = SavedLocation(-6.1754, 106.8272, "Jakarta Pusat", isDefault = false)
        val schedule = GetPrayerScheduleUseCase()(sampleLoc.latitude, sampleLoc.longitude, today)
        return build(
            schedule = schedule,
            location = sampleLoc,
            modesMap = emptyMap(),
            hijriOffsetDays = 0,
            themeMode = ThemeMode.AUTO,
            today = today,
            nowTime = LocalTime.now(),
            zoneId = zoneId,
            isPreview = true
        )
    }
}

class PrayerWidgetStateLoader(
    private val context: Context,
    private val getPrayerSchedule: GetPrayerScheduleUseCase = GetPrayerScheduleUseCase()
) {
    suspend fun load(isPreview: Boolean = false): PrayerWidgetUiState {
        val appContext = context.applicationContext
        val locationPrefs = LocationPreferences(appContext)
        val themePrefs = ThemePreferences(appContext)
        val adzanPrefs = AdzanPreferences(appContext)
        val ramadanPrefs = RamadanPreferences(appContext)

        val location = locationPrefs.locationFlow.first()
        val themeMode = themePrefs.themeModeFlow.first()
        val modesMap = adzanPrefs.reminderModesFlow.first()
        val ramadanConfig = ramadanPrefs.configFlow.first()

        val today = LocalDate.now()
        val schedule = getPrayerSchedule(location.latitude, location.longitude, today)

        return PrayerWidgetStateBuilder.build(
            schedule = schedule,
            location = location,
            modesMap = modesMap,
            hijriOffsetDays = ramadanConfig.hijriOffsetDays,
            themeMode = themeMode,
            today = today,
            nowTime = LocalTime.now(),
            isPreview = isPreview
        )
    }
}
