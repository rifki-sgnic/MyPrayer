package com.rfksgn.myprayer.core.alarm

import com.rfksgn.myprayer.data.local.AdzanSettingsStore
import com.rfksgn.myprayer.data.local.LocationStore
import com.rfksgn.myprayer.data.local.RamadanSettingsStore
import com.rfksgn.myprayer.domain.usecase.GetPrayerScheduleUseCase
import kotlinx.coroutines.flow.first

/**
 * SRP + DIP: Coordinates reading stored location & reminder settings and rescheduling all alarms
 * after BOOT_COMPLETED, TIME_CHANGED, or when an alarm fires.
 */
class AlarmRescheduler(
    private val locationStore: LocationStore,
    private val adzanStore: AdzanSettingsStore,
    private val ramadanStore: RamadanSettingsStore,
    private val alarmScheduler: AlarmSchedulerGateway,
    private val getPrayerSchedule: GetPrayerScheduleUseCase = GetPrayerScheduleUseCase()
) {
    suspend fun rescheduleAll() {
        val savedLoc = locationStore.locationFlow.first()
        val modesMap = adzanStore.reminderModesFlow.first()
        val fridayConfig = adzanStore.fridayReminderFlow.first()
        val ramadanConfig = ramadanStore.configFlow.first()
        val schedule = getPrayerSchedule(savedLoc.latitude, savedLoc.longitude)

        alarmScheduler.scheduleDailyAlarms(
            schedule = schedule,
            modesMap = modesMap,
            latitude = savedLoc.latitude,
            longitude = savedLoc.longitude,
            fridayConfig = fridayConfig,
            ramadanConfig = ramadanConfig
        )
    }
}
