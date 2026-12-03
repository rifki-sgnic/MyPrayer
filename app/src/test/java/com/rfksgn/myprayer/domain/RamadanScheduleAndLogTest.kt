package com.rfksgn.myprayer.domain

import com.rfksgn.myprayer.domain.model.FastingStatus
import com.rfksgn.myprayer.domain.model.RamadanDayLog
import com.rfksgn.myprayer.domain.usecase.GetRamadanScheduleUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class RamadanScheduleAndLogTest {

    private val useCase = GetRamadanScheduleUseCase()

    @Test
    fun `subtractMinutes handles hour boundary cleanly`() {
        assertEquals("03:55", GetRamadanScheduleUseCase.subtractMinutes("04:05", 10))
        assertEquals("04:20", GetRamadanScheduleUseCase.subtractMinutes("04:30", 10))
    }

    @Test
    fun `generates 30 days of imsakiyah with imsak 10 minutes before subuh`() {
        val start = LocalDate.of(2026, 2, 19)
        val days = useCase(-6.1754, 106.8272, start)

        assertEquals(30, days.size)
        assertEquals(1, days.first().ramadanDay)
        assertEquals(30, days.last().ramadanDay)
        assertEquals(start, days.first().gregorianDate)
        assertEquals(start.plusDays(29), days.last().gregorianDate)

        days.forEach { day ->
            val imsak = LocalTime.parse(day.imsak)
            val fajr = LocalTime.parse(day.fajr)
            assertEquals(fajr.minusMinutes(10), imsak)
        }
    }

    @Test
    fun `hijri offset shifts ramadan start date correctly`() {
        val refDate = LocalDate.of(2026, 12, 3)
        val base = useCase.resolveContext(hijriOffsetDays = 0, today = refDate)
        val plusOne = useCase.resolveContext(hijriOffsetDays = 1, today = refDate)
        val minusOne = useCase.resolveContext(hijriOffsetDays = -1, today = refDate)

        assertEquals(base.ramadanStartDate.minusDays(1), plusOne.ramadanStartDate)
        assertEquals(base.ramadanStartDate.plusDays(1), minusOne.ramadanStartDate)
    }

    @Test
    fun `contribution level scales 0 to 4 and respects excused fasting`() {
        val empty = RamadanDayLog(hijriYear = 1448, ramadanDay = 1)
        assertEquals(0, empty.contributionLevel)
        assertEquals(10, empty.totalItems)

        val partial = empty.copy(fastingStatus = FastingStatus.FASTING, fajrDone = true, dhuhrDone = true)
        assertEquals(3, partial.completedItems)
        assertEquals(1, partial.contributionLevel)

        val full = RamadanDayLog(
            hijriYear = 1448,
            ramadanDay = 1,
            fastingStatus = FastingStatus.FASTING,
            fajrDone = true,
            dhuhrDone = true,
            asrDone = true,
            maghribDone = true,
            ishaDone = true,
            tarawihDone = true,
            quranDone = true,
            sahurDone = true,
            dhikrCharityDone = true
        )
        assertEquals(10, full.completedItems)
        assertEquals(4, full.contributionLevel)

        // Excused fasting reduces denominator to 9 so non-fasting ibadah can still reach level 4
        val excusedFull = full.copy(fastingStatus = FastingStatus.EXCUSED)
        assertEquals(9, excusedFull.totalItems)
        assertEquals(9, excusedFull.completedItems)
        assertEquals(4, excusedFull.contributionLevel)
        assertTrue(excusedFull.hasAnyActivity)
    }
}
