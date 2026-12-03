package com.rfksgn.myprayer.core.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.rfksgn.myprayer.MainActivity
import com.rfksgn.myprayer.data.local.FridayReminderConfig
import com.rfksgn.myprayer.domain.model.PrayerSchedule
import com.rfksgn.myprayer.domain.model.RamadanConfig
import com.rfksgn.myprayer.domain.model.ReminderMode
import com.rfksgn.myprayer.domain.usecase.GetPrayerScheduleUseCase
import com.rfksgn.myprayer.domain.usecase.GetRamadanScheduleUseCase
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

class AdzanAlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private val prayerCodes = mapOf(
        "Subuh" to 201,
        "Dzuhur" to 202,
        "Ashar" to 203,
        "Maghrib" to 204,
        "Isya" to 205
    )

    companion object {
        const val FRIDAY_PREP_REQUEST_CODE = 207
        const val FRIDAY_PREP_PRAYER_KEY = "FRIDAY_PREP"

        const val RAMADAN_SAHUR_REQUEST_CODE = 208
        const val RAMADAN_SAHUR_KEY = "RAMADAN_SAHUR"

        const val RAMADAN_IMSAK_REQUEST_CODE = 209
        const val RAMADAN_IMSAK_KEY = "RAMADAN_IMSAK"

        const val RAMADAN_IFTAR_REQUEST_CODE = 210
        const val RAMADAN_IFTAR_KEY = "RAMADAN_IFTAR"
    }

    fun scheduleDailyAlarms(
        schedule: PrayerSchedule,
        modesMap: Map<String, ReminderMode>,
        latitude: Double = -6.1754,
        longitude: Double = 106.8272,
        fridayConfig: FridayReminderConfig = FridayReminderConfig(),
        ramadanConfig: RamadanConfig? = null
    ) {
        val prayerTimesMap = mapOf(
            "Subuh" to schedule.fajr,
            "Dzuhur" to schedule.dhuhr,
            "Ashar" to schedule.asr,
            "Maghrib" to schedule.maghrib,
            "Isya" to schedule.isha
        )

        val nowMillis = System.currentTimeMillis()
        val today = LocalDate.now()

        prayerTimesMap.forEach { (prayerName, timeString) ->
            val requestCode = prayerCodes[prayerName] ?: return@forEach
            val mode = modesMap[prayerName] ?: ReminderMode.ADZAN

            // Jika mode SILENT (Nonaktif), batalkan alarm untuk waktu sholat tersebut
            if (mode == ReminderMode.SILENT) {
                cancelAlarm(prayerName, requestCode)
                return@forEach
            }

            val triggerMillis = parseTimeToMillis(today, timeString)

            // Jika waktu sholat hari ini masih akan datang, jadwalkan hari ini.
            // Jika sudah lewat (misal Subuh hari ini sudah lewat), jadwalkan untuk besok.
            val targetMillis = if (triggerMillis > nowMillis) {
                triggerMillis
            } else {
                parseTimeToMillis(today.plusDays(1), timeString)
            }

            setExactPrayerAlarm(
                prayerName = prayerName,
                requestCode = requestCode,
                triggerAtMillis = targetMillis,
                extraMinutesBefore = 0
            )
        }

        // Penjadwalan Pengingat Persiapan Sholat Jumat
        scheduleFridayPrepAlarm(latitude, longitude, fridayConfig)

        // Penjadwalan Pengingat Ramadhan (Sahur, Imsak, Jelang Berbuka)
        if (ramadanConfig != null) {
            scheduleRamadanAlarms(schedule, latitude, longitude, ramadanConfig)
        }
    }

    fun scheduleRamadanAlarms(
        todaySchedule: PrayerSchedule,
        latitude: Double,
        longitude: Double,
        config: RamadanConfig
    ) {
        val ramadanUseCase = GetRamadanScheduleUseCase()
        val ramadanContext = ramadanUseCase.resolveContext(config.hijriOffsetDays)
        val isActive = ramadanContext.isActualRamadan || config.previewMode

        if (!isActive) {
            cancelAlarm(RAMADAN_SAHUR_KEY, RAMADAN_SAHUR_REQUEST_CODE)
            cancelAlarm(RAMADAN_IMSAK_KEY, RAMADAN_IMSAK_REQUEST_CODE)
            cancelAlarm(RAMADAN_IFTAR_KEY, RAMADAN_IFTAR_REQUEST_CODE)
            return
        }

        val nowMillis = System.currentTimeMillis()
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        val tomorrowSchedule by lazy { GetPrayerScheduleUseCase()(latitude, longitude, tomorrow) }

        // 1. Alarm Sahur (X menit sebelum Subuh)
        if (config.sahur.enabled) {
            val offsetMs = config.sahur.minutesBefore * 60_000L
            val todayTrigger = parseTimeToMillis(today, todaySchedule.fajr) - offsetMs
            val targetMillis = if (todayTrigger > nowMillis) {
                todayTrigger
            } else {
                parseTimeToMillis(tomorrow, tomorrowSchedule.fajr) - offsetMs
            }
            setExactPrayerAlarm(
                prayerName = RAMADAN_SAHUR_KEY,
                requestCode = RAMADAN_SAHUR_REQUEST_CODE,
                triggerAtMillis = targetMillis,
                extraMinutesBefore = config.sahur.minutesBefore
            )
        } else {
            cancelAlarm(RAMADAN_SAHUR_KEY, RAMADAN_SAHUR_REQUEST_CODE)
        }

        // 2. Pengingat Imsak (10 menit sebelum Subuh)
        if (config.imsak.enabled) {
            val offsetMs = 10 * 60_000L
            val todayTrigger = parseTimeToMillis(today, todaySchedule.fajr) - offsetMs
            val targetMillis = if (todayTrigger > nowMillis) {
                todayTrigger
            } else {
                parseTimeToMillis(tomorrow, tomorrowSchedule.fajr) - offsetMs
            }
            setExactPrayerAlarm(
                prayerName = RAMADAN_IMSAK_KEY,
                requestCode = RAMADAN_IMSAK_REQUEST_CODE,
                triggerAtMillis = targetMillis,
                extraMinutesBefore = 10
            )
        } else {
            cancelAlarm(RAMADAN_IMSAK_KEY, RAMADAN_IMSAK_REQUEST_CODE)
        }

        // 3. Pengingat Jelang Berbuka (X menit sebelum Maghrib)
        if (config.iftar.enabled) {
            val offsetMs = config.iftar.minutesBefore * 60_000L
            val todayTrigger = parseTimeToMillis(today, todaySchedule.maghrib) - offsetMs
            val targetMillis = if (todayTrigger > nowMillis) {
                todayTrigger
            } else {
                parseTimeToMillis(tomorrow, tomorrowSchedule.maghrib) - offsetMs
            }
            setExactPrayerAlarm(
                prayerName = RAMADAN_IFTAR_KEY,
                requestCode = RAMADAN_IFTAR_REQUEST_CODE,
                triggerAtMillis = targetMillis,
                extraMinutesBefore = config.iftar.minutesBefore
            )
        } else {
            cancelAlarm(RAMADAN_IFTAR_KEY, RAMADAN_IFTAR_REQUEST_CODE)
        }
    }

    private fun scheduleFridayPrepAlarm(
        latitude: Double,
        longitude: Double,
        config: FridayReminderConfig
    ) {
        if (!config.enabled) {
            cancelAlarm(FRIDAY_PREP_PRAYER_KEY, FRIDAY_PREP_REQUEST_CODE)
            return
        }

        val nowMillis = System.currentTimeMillis()
        val today = LocalDate.now()
        val getSchedule = GetPrayerScheduleUseCase()

        // Cari hari Jumat terdekat (hari ini jika hari ini Jumat, atau Jumat berikutnya)
        var targetFriday = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY))
        var fridaySchedule = getSchedule(latitude, longitude, targetFriday)
        var triggerMillis = parseTimeToMillis(targetFriday, fridaySchedule.dhuhr) - (config.minutesBefore * 60_000L)

        // Jika hari ini hari Jumat tetapi jam pengingatnya sudah terlewat, jadwalkan untuk Jumat minggu depan
        if (triggerMillis <= nowMillis) {
            targetFriday = today.plusDays(1).with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY))
            fridaySchedule = getSchedule(latitude, longitude, targetFriday)
            triggerMillis = parseTimeToMillis(targetFriday, fridaySchedule.dhuhr) - (config.minutesBefore * 60_000L)
        }

        setExactPrayerAlarm(
            prayerName = FRIDAY_PREP_PRAYER_KEY,
            requestCode = FRIDAY_PREP_REQUEST_CODE,
            triggerAtMillis = triggerMillis,
            extraMinutesBefore = config.minutesBefore
        )
    }

    private fun setExactPrayerAlarm(
        prayerName: String,
        requestCode: Int,
        triggerAtMillis: Long,
        extraMinutesBefore: Int
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            return
        }

        val receiverIntent = Intent(context, AdzanAlarmReceiver::class.java).apply {
            putExtra(AdzanAlarmReceiver.EXTRA_PRAYER_NAME, prayerName)
            putExtra(AdzanAlarmReceiver.EXTRA_MINUTES_BEFORE, extraMinutesBefore)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showAppIntent = Intent(context, MainActivity::class.java)
        val showAppPendingIntent = PendingIntent.getActivity(
            context,
            0,
            showAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showAppPendingIntent)
        alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
    }

    private fun cancelAlarm(prayerName: String, requestCode: Int) {
        val intent = Intent(context, AdzanAlarmReceiver::class.java).apply {
            putExtra(AdzanAlarmReceiver.EXTRA_PRAYER_NAME, prayerName)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    private fun parseTimeToMillis(date: LocalDate, timeStr: String): Long {
        val parts = timeStr.split(":")
        val localTime = LocalTime.of(parts[0].toInt(), parts[1].toInt(), 0)
        return LocalDateTime.of(date, localTime)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
    }
}
