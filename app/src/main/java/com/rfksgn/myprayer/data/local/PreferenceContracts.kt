package com.rfksgn.myprayer.data.local

import com.rfksgn.myprayer.domain.model.RamadanConfig
import com.rfksgn.myprayer.domain.model.ReminderMode
import kotlinx.coroutines.flow.Flow

/** ISP: Consumers that only need GPS/city location depend solely on this contract. */
interface LocationStore {
    val locationFlow: Flow<SavedLocation>
    suspend fun saveLocation(lat: Double, lng: Double, city: String)
}

/** ISP: Consumers that only read/write app theme depend solely on this contract. */
interface ThemeStore {
    val themeModeFlow: Flow<ThemeMode>
    suspend fun setThemeMode(mode: ThemeMode)
}

/** ISP: Consumers that manage prayer reminder modes, custom adzan audio, volume & Friday prep. */
interface AdzanSettingsStore {
    val reminderModesFlow: Flow<Map<String, ReminderMode>>
    val customAudioFlow: Flow<CustomAdzanAudio>
    val adzanVolumeFlow: Flow<Float>
    val fridayReminderFlow: Flow<FridayReminderConfig>

    suspend fun setPrayerReminderMode(prayerName: String, mode: ReminderMode)
    suspend fun saveCustomRegularAudio(uriString: String?, fileName: String)
    suspend fun saveCustomFajrAudio(uriString: String?, fileName: String)
    suspend fun setAdzanVolume(volume: Float)
    suspend fun setFridayReminder(enabled: Boolean, minutesBefore: Int)
}

/** ISP: Consumers that manage Ramadan preview, Hijri offset, and Sahur/Imsak/Iftar alarms. */
interface RamadanSettingsStore {
    val configFlow: Flow<RamadanConfig>
    suspend fun setPreviewMode(enabled: Boolean)
    suspend fun setHijriOffsetDays(offset: Int)
    suspend fun updateSahur(enabled: Boolean, minutesBefore: Int, vibrateOnly: Boolean)
    suspend fun setSahurCustomAudio(uriString: String?, fileName: String)
    suspend fun updateImsak(enabled: Boolean, vibrateOnly: Boolean)
    suspend fun setImsakCustomAudio(uriString: String?, fileName: String)
    suspend fun updateIftar(enabled: Boolean, minutesBefore: Int, vibrateOnly: Boolean)
    suspend fun setIftarCustomAudio(uriString: String?, fileName: String)
}
