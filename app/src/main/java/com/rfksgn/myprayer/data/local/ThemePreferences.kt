package com.rfksgn.myprayer.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.rfksgn.myprayer.core.widget.PrayerWidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** App theme, picked from the hub on the schedule screen. AUTO follows the phone. */
enum class ThemeMode { AUTO, LIGHT, DARK }

/** SRP: Manages only application theme persistence. */
class ThemePreferences(private val context: Context) : ThemeStore {

    companion object {
        internal val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
    }

    override val themeModeFlow: Flow<ThemeMode> = context.userSettingsDataStore.data.map { prefs ->
        ThemeMode.entries.firstOrNull { it.name == prefs[THEME_MODE_KEY] } ?: ThemeMode.AUTO
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.userSettingsDataStore.edit { it[THEME_MODE_KEY] = mode.name }
        PrayerWidgetUpdater.refreshAsync(context)
    }
}
