package com.rfksgn.myprayer.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.rfksgn.myprayer.core.widget.PrayerWidgetUpdater
import com.rfksgn.myprayer.domain.model.ReminderMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class CustomAdzanAudio(
    val regularUriString: String? = null,
    val regularFileName: String = "Default (Bawaan Aplikasi)",
    val fajrUriString: String? = null,
    val fajrFileName: String = "Default Subuh (Bawaan Aplikasi)"
)

data class FridayReminderConfig(
    val enabled: Boolean = true,
    val minutesBefore: Int = 45 // Pilihan: 30, 45, atau 60 menit sebelum Dzuhur
)

/** SRP: Manages only adzan reminder modes, custom audio URIs, alarm volume, and Friday reminder settings. */
class AdzanPreferences(private val context: Context) : AdzanSettingsStore {

    companion object {
        private val CUSTOM_URI_KEY = stringPreferencesKey("custom_adzan_uri")
        private val CUSTOM_NAME_KEY = stringPreferencesKey("custom_adzan_name")

        private val CUSTOM_FAJR_URI_KEY = stringPreferencesKey("custom_fajr_adzan_uri")
        private val CUSTOM_FAJR_NAME_KEY = stringPreferencesKey("custom_fajr_adzan_name")

        private val ADZAN_VOLUME_KEY = floatPreferencesKey("adzan_volume")
        private val FRIDAY_REMINDER_ENABLED_KEY = booleanPreferencesKey("friday_reminder_enabled")
        private val FRIDAY_REMINDER_MINUTES_KEY = intPreferencesKey("friday_reminder_minutes")

        private const val DEFAULT_REGULAR_LABEL = "Default (Bawaan Aplikasi)"
        private const val DEFAULT_FAJR_LABEL = "Default Subuh (Bawaan Aplikasi)"

        fun modeKeyFor(prayerName: String) = stringPreferencesKey("reminder_mode_$prayerName")
    }

    override val reminderModesFlow: Flow<Map<String, ReminderMode>> =
        context.userSettingsDataStore.data.map { prefs ->
            listOf("Subuh", "Dzuhur", "Ashar", "Maghrib", "Isya").associateWith { name ->
                val saved = prefs[modeKeyFor(name)]
                runCatching { ReminderMode.valueOf(saved ?: "ADZAN") }.getOrDefault(ReminderMode.ADZAN)
            }
        }

    override val customAudioFlow: Flow<CustomAdzanAudio> =
        context.userSettingsDataStore.data.map { prefs ->
            CustomAdzanAudio(
                regularUriString = prefs[CUSTOM_URI_KEY],
                regularFileName = prefs[CUSTOM_NAME_KEY] ?: DEFAULT_REGULAR_LABEL,
                fajrUriString = prefs[CUSTOM_FAJR_URI_KEY],
                fajrFileName = prefs[CUSTOM_FAJR_NAME_KEY] ?: DEFAULT_FAJR_LABEL
            )
        }

    override val adzanVolumeFlow: Flow<Float> =
        context.userSettingsDataStore.data.map { prefs ->
            prefs[ADZAN_VOLUME_KEY] ?: 0.7f
        }

    override val fridayReminderFlow: Flow<FridayReminderConfig> =
        context.userSettingsDataStore.data.map { prefs ->
            FridayReminderConfig(
                enabled = prefs[FRIDAY_REMINDER_ENABLED_KEY] ?: true,
                minutesBefore = prefs[FRIDAY_REMINDER_MINUTES_KEY] ?: 45
            )
        }

    override suspend fun setPrayerReminderMode(prayerName: String, mode: ReminderMode) {
        context.userSettingsDataStore.edit { prefs ->
            prefs[modeKeyFor(prayerName)] = mode.name
        }
        PrayerWidgetUpdater.refreshAsync(context)
    }

    override suspend fun saveCustomRegularAudio(uriString: String?, fileName: String) {
        context.userSettingsDataStore.edit { prefs ->
            if (uriString != null) {
                prefs[CUSTOM_URI_KEY] = uriString
                prefs[CUSTOM_NAME_KEY] = fileName
            } else {
                prefs.remove(CUSTOM_URI_KEY)
                prefs[CUSTOM_NAME_KEY] = DEFAULT_REGULAR_LABEL
            }
        }
    }

    override suspend fun saveCustomFajrAudio(uriString: String?, fileName: String) {
        context.userSettingsDataStore.edit { prefs ->
            if (uriString != null) {
                prefs[CUSTOM_FAJR_URI_KEY] = uriString
                prefs[CUSTOM_FAJR_NAME_KEY] = fileName
            } else {
                prefs.remove(CUSTOM_FAJR_URI_KEY)
                prefs[CUSTOM_FAJR_NAME_KEY] = DEFAULT_FAJR_LABEL
            }
        }
    }

    override suspend fun setAdzanVolume(volume: Float) {
        context.userSettingsDataStore.edit { prefs ->
            prefs[ADZAN_VOLUME_KEY] = volume.coerceIn(0f, 1f)
        }
    }

    override suspend fun setFridayReminder(enabled: Boolean, minutesBefore: Int) {
        context.userSettingsDataStore.edit { prefs ->
            prefs[FRIDAY_REMINDER_ENABLED_KEY] = enabled
            prefs[FRIDAY_REMINDER_MINUTES_KEY] = minutesBefore
        }
    }
}
