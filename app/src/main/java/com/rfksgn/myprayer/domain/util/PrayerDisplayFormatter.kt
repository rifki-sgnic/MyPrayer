package com.rfksgn.myprayer.domain.util

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

/**
 * Pure JVM time/prayer formatting helpers shared across screens and home/lock-screen widgets.
 */
object PrayerDisplayFormatter {

    /** Returns WIB / WITA / WIT for Indonesian offsets, or GMT±h elsewhere. */
    fun localZoneLabel(zoneId: ZoneId = ZoneId.systemDefault()): String {
        val offsetSeconds = ZonedDateTime.now(zoneId).offset.totalSeconds
        return when (offsetSeconds) {
            7 * 3600 -> "WIB"
            8 * 3600 -> "WITA"
            9 * 3600 -> "WIT"
            else -> {
                val hours = offsetSeconds / 3600
                val minutes = abs(offsetSeconds % 3600) / 60
                val sign = if (offsetSeconds >= 0) "+" else "-"
                "GMT$sign${abs(hours)}" + if (minutes > 0) ":%02d".format(minutes) else ""
            }
        }
    }

    /** Displays "Jumat" in place of "Dzuhur" on Fridays while preserving the canonical "Dzuhur" key. */
    fun displayPrayerName(keyName: String, date: LocalDate = LocalDate.now()): String =
        if (keyName == "Dzuhur" && date.dayOfWeek == DayOfWeek.FRIDAY) "Jumat" else keyName

    fun isPrayerPassed(timeStr: String, now: LocalTime, isNext: Boolean): Boolean {
        if (isNext) return false
        return try {
            val parts = timeStr.split(":")
            val prayerTime = LocalTime.of(parts[0].toInt(), parts[1].toInt())
            prayerTime.isBefore(now)
        } catch (_: Exception) {
            false
        }
    }
}
