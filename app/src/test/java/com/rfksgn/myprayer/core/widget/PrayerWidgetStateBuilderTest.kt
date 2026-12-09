package com.rfksgn.myprayer.core.widget

import com.rfksgn.myprayer.data.local.SavedLocation
import com.rfksgn.myprayer.data.local.ThemeMode
import com.rfksgn.myprayer.domain.model.PrayerSchedule
import com.rfksgn.myprayer.domain.model.ReminderMode
import com.rfksgn.myprayer.domain.util.PrayerDisplayFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class PrayerWidgetStateBuilderTest {

    private val jakarta = SavedLocation(
        latitude = -6.1754,
        longitude = 106.8272,
        cityName = "Jakarta Pusat",
        isDefault = false
    )

    private fun sampleSchedule(nextPrayerName: String) = PrayerSchedule(
        dateFormatted = "Jumat, 11 Desember 2026",
        fajr = "04:12",
        sunrise = "05:31",
        dhuhr = "11:48",
        asr = "15:18",
        maghrib = "17:59",
        isha = "19:14",
        qiblaDirection = 295.1,
        nextPrayerName = nextPrayerName,
        nextPrayerTimeMillis = 1_800_000_000_000L
    )

    @Test
    fun `friday maps Dzuhur display name to Jumat and highlights it when next`() {
        val friday = LocalDate.of(2026, 12, 11) // Friday
        val state = PrayerWidgetStateBuilder.build(
            schedule = sampleSchedule("Dzuhur"),
            location = jakarta,
            modesMap = mapOf("Dzuhur" to ReminderMode.SILENT),
            hijriOffsetDays = 0,
            themeMode = ThemeMode.AUTO,
            today = friday,
            nowTime = LocalTime.of(10, 0),
            zoneId = ZoneId.of("Asia/Jakarta")
        )

        assertEquals("Dzuhur", state.nextPrayerKeyName)
        assertEquals("Jumat", state.nextPrayerDisplayName)
        assertEquals("11:48", state.nextPrayerTime)
        assertEquals("05:31", state.sunriseTime)
        assertEquals(295, state.qiblaDegrees)
        assertEquals("WIB", state.zoneLabel)

        val dhuhrItem = state.prayers.first { it.keyName == "Dzuhur" }
        assertEquals("Jumat", dhuhrItem.displayName)
        assertTrue(dhuhrItem.isNext)
        assertFalse(dhuhrItem.isPassed)
        assertEquals(ReminderMode.SILENT, dhuhrItem.reminderMode)

        val fajrItem = state.prayers.first { it.keyName == "Subuh" }
        assertTrue(fajrItem.isPassed)
        assertFalse(fajrItem.isNext)
    }

    @Test
    fun `non-friday keeps Dzuhur label`() {
        val thursday = LocalDate.of(2026, 12, 10)
        val state = PrayerWidgetStateBuilder.build(
            schedule = sampleSchedule("Dzuhur"),
            location = jakarta,
            modesMap = emptyMap(),
            hijriOffsetDays = 0,
            themeMode = ThemeMode.LIGHT,
            today = thursday,
            nowTime = LocalTime.of(10, 0),
            zoneId = ZoneId.of("Asia/Jakarta")
        )

        assertEquals("Dzuhur", state.nextPrayerDisplayName)
        assertEquals("Dzuhur", state.prayers.first { it.keyName == "Dzuhur" }.displayName)
    }

    @Test
    fun `terbit next prayer uses sunrise time and leaves 5 fardhu prayers unhighlighted`() {
        val date = LocalDate.of(2026, 12, 10)
        val state = PrayerWidgetStateBuilder.build(
            schedule = sampleSchedule("Terbit"),
            location = jakarta,
            modesMap = emptyMap(),
            hijriOffsetDays = 0,
            themeMode = ThemeMode.DARK,
            today = date,
            nowTime = LocalTime.of(5, 0),
            zoneId = ZoneId.of("Asia/Jakarta")
        )

        assertEquals("Terbit", state.nextPrayerKeyName)
        assertEquals("Terbit", state.nextPrayerDisplayName)
        assertEquals("05:31", state.nextPrayerTime)
        assertTrue(state.prayers.none { it.isNext })
        assertTrue(state.prayers.first { it.keyName == "Subuh" }.isPassed)
        assertFalse(state.prayers.first { it.keyName == "Dzuhur" }.isPassed)
    }

    @Test
    fun `after isha marks Subuh as next and not passed`() {
        val date = LocalDate.of(2026, 12, 10)
        val state = PrayerWidgetStateBuilder.build(
            schedule = sampleSchedule("Subuh"),
            location = jakarta,
            modesMap = emptyMap(),
            hijriOffsetDays = 0,
            themeMode = ThemeMode.AUTO,
            today = date,
            nowTime = LocalTime.of(21, 0),
            zoneId = ZoneId.of("Asia/Jakarta")
        )

        val fajrItem = state.prayers.first { it.keyName == "Subuh" }
        assertTrue(fajrItem.isNext)
        assertFalse(fajrItem.isPassed)
        assertTrue(state.prayers.drop(1).all { it.isPassed && !it.isNext })
    }

    @Test
    fun `hijriOffsetDays updates formatted hijri date`() {
        val date = LocalDate.of(2026, 12, 10)
        val base = PrayerWidgetStateBuilder.build(
            schedule = sampleSchedule("Ashar"),
            location = jakarta,
            modesMap = emptyMap(),
            hijriOffsetDays = 0,
            themeMode = ThemeMode.AUTO,
            today = date,
            nowTime = LocalTime.of(13, 0)
        )
        val shifted = PrayerWidgetStateBuilder.build(
            schedule = sampleSchedule("Ashar"),
            location = jakarta,
            modesMap = emptyMap(),
            hijriOffsetDays = 1,
            themeMode = ThemeMode.AUTO,
            today = date,
            nowTime = LocalTime.of(13, 0)
        )

        assertNotEquals(base.hijriDate, shifted.hijriDate)
    }

    @Test
    fun `localZoneLabel resolves WIB WITA WIT correctly`() {
        assertEquals("WIB", PrayerDisplayFormatter.localZoneLabel(ZoneId.of("Asia/Jakarta")))
        assertEquals("WITA", PrayerDisplayFormatter.localZoneLabel(ZoneId.of("Asia/Makassar")))
        assertEquals("WIT", PrayerDisplayFormatter.localZoneLabel(ZoneId.of("Asia/Jayapura")))
    }
}
