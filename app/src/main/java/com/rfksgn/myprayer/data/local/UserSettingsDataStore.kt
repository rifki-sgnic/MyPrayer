package com.rfksgn.myprayer.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/**
 * Shared DataStore instance pointing to `"user_location_prefs"` so splitting preferences by SRP/ISP
 * preserves 100% of existing user data without migration or dual-instance crashes.
 */
internal val Context.userSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "user_location_prefs"
)
