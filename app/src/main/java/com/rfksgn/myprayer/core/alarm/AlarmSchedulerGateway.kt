package com.rfksgn.myprayer.core.alarm

import com.rfksgn.myprayer.data.local.FridayReminderConfig
import com.rfksgn.myprayer.domain.model.PrayerSchedule
import com.rfksgn.myprayer.domain.model.RamadanConfig
import com.rfksgn.myprayer.domain.model.ReminderMode

/** DIP: Abstraction for scheduling exact prayer, Friday prep, and Ramadan alarms. */
interface AlarmSchedulerGateway {
    fun scheduleDailyAlarms(
        schedule: PrayerSchedule,
        modesMap: Map<String, ReminderMode>,
        latitude: Double = -6.1754,
        longitude: Double = 106.8272,
        fridayConfig: FridayReminderConfig = FridayReminderConfig(),
        ramadanConfig: RamadanConfig? = null
    )

    fun scheduleRamadanAlarms(
        todaySchedule: PrayerSchedule,
        latitude: Double,
        longitude: Double,
        config: RamadanConfig
    )
}
