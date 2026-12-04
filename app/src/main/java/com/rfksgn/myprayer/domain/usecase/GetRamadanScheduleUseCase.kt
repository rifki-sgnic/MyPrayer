package com.rfksgn.myprayer.domain.usecase

import com.rfksgn.myprayer.domain.model.RamadanContext
import com.rfksgn.myprayer.domain.model.RamadanDaySchedule
import java.time.LocalDate
import java.time.LocalTime
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import java.util.Locale

class GetRamadanScheduleUseCase(
    private val getPrayerSchedule: GetPrayerScheduleUseCase = GetPrayerScheduleUseCase()
) {
    private val idLocale = Locale.forLanguageTag("id-ID")
    private val shortDateFormatter = DateTimeFormatter.ofPattern("d MMM", idLocale)
    private val shortDayFormatter = DateTimeFormatter.ofPattern("EEE", idLocale)

    /**
     * Resolves current Ramadan context using Umm al-Qura calendar adjusted by [hijriOffsetDays]
     * (positive offset moves the Hijri date forward, e.g. +1 means 1 day earlier start in Gregorian).
     */
    fun resolveContext(
        hijriOffsetDays: Int = 0,
        today: LocalDate = LocalDate.now()
    ): RamadanContext {
        val adjustedToday = today.plusDays(hijriOffsetDays.toLong())
        val hijriToday = HijrahDate.from(adjustedToday)
        val hijriMonth = hijriToday.get(ChronoField.MONTH_OF_YEAR)
        val hijriDay = hijriToday.get(ChronoField.DAY_OF_MONTH)
        val hijriYear = hijriToday.get(ChronoField.YEAR)

        val targetHijriYear = if (hijriMonth > 9) hijriYear + 1 else hijriYear
        val firstRamadanHijri = HijrahDate.of(targetHijriYear, 9, 1)
        // Subtract offset because a +1 Hijri offset means 1 Ramadan falls 1 Gregorian day earlier
        val startGregorian = LocalDate.from(firstRamadanHijri).minusDays(hijriOffsetDays.toLong())

        val isActualRamadan = hijriMonth == 9
        val currentDay = if (isActualRamadan) hijriDay.coerceIn(1, 30) else 1
        val daysUntil = ChronoUnit.DAYS.between(today, startGregorian).toInt().coerceAtLeast(0)

        return RamadanContext(
            hijriYear = targetHijriYear,
            isActualRamadan = isActualRamadan,
            currentDay = currentDay,
            ramadanStartDate = startGregorian,
            daysUntilRamadan = daysUntil
        )
    }

    /** Generates an offline Imsakiyah schedule of [days] days (the whole month by default) from [ramadanStartDate]. */
    operator fun invoke(
        latitude: Double,
        longitude: Double,
        ramadanStartDate: LocalDate,
        days: Int = 30
    ): List<RamadanDaySchedule> {
        return (1..days).map { dayNumber ->
            val date = ramadanStartDate.plusDays((dayNumber - 1).toLong())
            val schedule = getPrayerSchedule(latitude, longitude, date)
            RamadanDaySchedule(
                ramadanDay = dayNumber,
                gregorianDate = date,
                gregorianShort = date.format(shortDateFormatter),
                dayOfWeekShort = date.format(shortDayFormatter).replace(".", ""),
                imsak = subtractMinutes(schedule.fajr, 10),
                fajr = schedule.fajr,
                sunrise = schedule.sunrise,
                dhuhr = schedule.dhuhr,
                asr = schedule.asr,
                maghrib = schedule.maghrib,
                isha = schedule.isha
            )
        }
    }

    companion object {
        /** Kemenag RI standard: Imsak is 10 minutes before Subuh. */
        fun subtractMinutes(timeStr: String, minutes: Int): String {
            return try {
                val parts = timeStr.split(":")
                val localTime = LocalTime.of(parts[0].toInt(), parts[1].toInt())
                val adjusted = localTime.minusMinutes(minutes.toLong())
                "%02d:%02d".format(adjusted.hour, adjusted.minute)
            } catch (_: Exception) {
                timeStr
            }
        }

        fun formatHijriDate(hijriOffsetDays: Int = 0, today: LocalDate = LocalDate.now()): String {
            return try {
                val hijri = HijrahDate.from(today.plusDays(hijriOffsetDays.toLong()))
                val day = hijri.get(ChronoField.DAY_OF_MONTH)
                val month = hijri.get(ChronoField.MONTH_OF_YEAR)
                val year = hijri.get(ChronoField.YEAR)
                val monthNames = listOf(
                    "Muharram", "Safar", "Rabiul Awal", "Rabiul Akhir",
                    "Jumadil Awal", "Jumadil Akhir", "Rajab", "Sya'ban",
                    "Ramadhan", "Syawal", "Dzulqa'dah", "Dzulhijjah"
                )
                "$day ${monthNames.getOrElse(month - 1) { "" }} $year H"
            } catch (_: Exception) {
                "Kalender Hijriah"
            }
        }
    }
}
