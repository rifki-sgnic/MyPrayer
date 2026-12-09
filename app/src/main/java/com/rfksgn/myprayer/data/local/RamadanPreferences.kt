package com.rfksgn.myprayer.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rfksgn.myprayer.core.widget.PrayerWidgetUpdater
import com.rfksgn.myprayer.domain.model.RamadanAlarmItemConfig
import com.rfksgn.myprayer.domain.model.RamadanConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ramadanDataStore by preferencesDataStore(name = "ramadan_settings")

class RamadanPreferences(private val context: Context) : RamadanSettingsStore {

    companion object {
        private val PREVIEW_MODE_KEY = booleanPreferencesKey("ramadan_preview_mode")
        private val HIJRI_OFFSET_KEY = intPreferencesKey("ramadan_hijri_offset_days")

        private val SAHUR_ENABLED_KEY = booleanPreferencesKey("ramadan_sahur_enabled")
        private val SAHUR_MINUTES_KEY = intPreferencesKey("ramadan_sahur_minutes")
        private val SAHUR_VIBRATE_ONLY_KEY = booleanPreferencesKey("ramadan_sahur_vibrate_only")
        private val SAHUR_AUDIO_URI_KEY = stringPreferencesKey("ramadan_sahur_audio_uri")
        private val SAHUR_AUDIO_NAME_KEY = stringPreferencesKey("ramadan_sahur_audio_name")

        private val IMSAK_ENABLED_KEY = booleanPreferencesKey("ramadan_imsak_enabled")
        private val IMSAK_VIBRATE_ONLY_KEY = booleanPreferencesKey("ramadan_imsak_vibrate_only")
        private val IMSAK_AUDIO_URI_KEY = stringPreferencesKey("ramadan_imsak_audio_uri")
        private val IMSAK_AUDIO_NAME_KEY = stringPreferencesKey("ramadan_imsak_audio_name")

        private val IFTAR_ENABLED_KEY = booleanPreferencesKey("ramadan_iftar_enabled")
        private val IFTAR_MINUTES_KEY = intPreferencesKey("ramadan_iftar_minutes")
        private val IFTAR_VIBRATE_ONLY_KEY = booleanPreferencesKey("ramadan_iftar_vibrate_only")
        private val IFTAR_AUDIO_URI_KEY = stringPreferencesKey("ramadan_iftar_audio_uri")
        private val IFTAR_AUDIO_NAME_KEY = stringPreferencesKey("ramadan_iftar_audio_name")

        private const val DEFAULT_AUDIO_LABEL = "Notifikasi Default Sistem"
    }

    override val configFlow: Flow<RamadanConfig> = context.ramadanDataStore.data.map { prefs ->
        RamadanConfig(
            previewMode = prefs[PREVIEW_MODE_KEY] ?: true,
            hijriOffsetDays = (prefs[HIJRI_OFFSET_KEY] ?: 0).coerceIn(-2, 2),
            sahur = RamadanAlarmItemConfig(
                enabled = prefs[SAHUR_ENABLED_KEY] ?: true,
                minutesBefore = prefs[SAHUR_MINUTES_KEY] ?: 60,
                vibrateOnly = prefs[SAHUR_VIBRATE_ONLY_KEY] ?: false,
                customAudioUri = prefs[SAHUR_AUDIO_URI_KEY],
                customAudioName = prefs[SAHUR_AUDIO_NAME_KEY] ?: DEFAULT_AUDIO_LABEL
            ),
            imsak = RamadanAlarmItemConfig(
                enabled = prefs[IMSAK_ENABLED_KEY] ?: true,
                minutesBefore = 10,
                vibrateOnly = prefs[IMSAK_VIBRATE_ONLY_KEY] ?: false,
                customAudioUri = prefs[IMSAK_AUDIO_URI_KEY],
                customAudioName = prefs[IMSAK_AUDIO_NAME_KEY] ?: DEFAULT_AUDIO_LABEL
            ),
            iftar = RamadanAlarmItemConfig(
                enabled = prefs[IFTAR_ENABLED_KEY] ?: true,
                minutesBefore = prefs[IFTAR_MINUTES_KEY] ?: 10,
                vibrateOnly = prefs[IFTAR_VIBRATE_ONLY_KEY] ?: false,
                customAudioUri = prefs[IFTAR_AUDIO_URI_KEY],
                customAudioName = prefs[IFTAR_AUDIO_NAME_KEY] ?: DEFAULT_AUDIO_LABEL
            )
        )
    }

    override suspend fun setPreviewMode(enabled: Boolean) {
        context.ramadanDataStore.edit { it[PREVIEW_MODE_KEY] = enabled }
    }

    override suspend fun setHijriOffsetDays(offset: Int) {
        context.ramadanDataStore.edit { it[HIJRI_OFFSET_KEY] = offset.coerceIn(-2, 2) }
        PrayerWidgetUpdater.refreshAsync(context)
    }

    override suspend fun updateSahur(enabled: Boolean, minutesBefore: Int, vibrateOnly: Boolean) {
        context.ramadanDataStore.edit { prefs ->
            prefs[SAHUR_ENABLED_KEY] = enabled
            prefs[SAHUR_MINUTES_KEY] = minutesBefore
            prefs[SAHUR_VIBRATE_ONLY_KEY] = vibrateOnly
        }
    }

    override suspend fun setSahurCustomAudio(uriString: String?, fileName: String) {
        context.ramadanDataStore.edit { prefs ->
            if (uriString == null) {
                prefs.remove(SAHUR_AUDIO_URI_KEY)
                prefs[SAHUR_AUDIO_NAME_KEY] = DEFAULT_AUDIO_LABEL
            } else {
                prefs[SAHUR_AUDIO_URI_KEY] = uriString
                prefs[SAHUR_AUDIO_NAME_KEY] = fileName
            }
        }
    }

    override suspend fun updateImsak(enabled: Boolean, vibrateOnly: Boolean) {
        context.ramadanDataStore.edit { prefs ->
            prefs[IMSAK_ENABLED_KEY] = enabled
            prefs[IMSAK_VIBRATE_ONLY_KEY] = vibrateOnly
        }
    }

    override suspend fun setImsakCustomAudio(uriString: String?, fileName: String) {
        context.ramadanDataStore.edit { prefs ->
            if (uriString == null) {
                prefs.remove(IMSAK_AUDIO_URI_KEY)
                prefs[IMSAK_AUDIO_NAME_KEY] = DEFAULT_AUDIO_LABEL
            } else {
                prefs[IMSAK_AUDIO_URI_KEY] = uriString
                prefs[IMSAK_AUDIO_NAME_KEY] = fileName
            }
        }
    }

    override suspend fun updateIftar(enabled: Boolean, minutesBefore: Int, vibrateOnly: Boolean) {
        context.ramadanDataStore.edit { prefs ->
            prefs[IFTAR_ENABLED_KEY] = enabled
            prefs[IFTAR_MINUTES_KEY] = minutesBefore
            prefs[IFTAR_VIBRATE_ONLY_KEY] = vibrateOnly
        }
    }

    override suspend fun setIftarCustomAudio(uriString: String?, fileName: String) {
        context.ramadanDataStore.edit { prefs ->
            if (uriString == null) {
                prefs.remove(IFTAR_AUDIO_URI_KEY)
                prefs[IFTAR_AUDIO_NAME_KEY] = DEFAULT_AUDIO_LABEL
            } else {
                prefs[IFTAR_AUDIO_URI_KEY] = uriString
                prefs[IFTAR_AUDIO_NAME_KEY] = fileName
            }
        }
    }
}
