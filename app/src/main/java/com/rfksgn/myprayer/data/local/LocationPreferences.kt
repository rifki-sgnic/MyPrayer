package com.rfksgn.myprayer.data.local

import android.content.Context
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.rfksgn.myprayer.core.widget.PrayerWidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class SavedLocation(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    // True until a GPS location has been saved; the schedule is then still Jakarta's
    val isDefault: Boolean = false
)

/** SRP: Manages only saved user coordinates and city name. */
class LocationPreferences(private val context: Context) : LocationStore {

    companion object {
        private val LAT_KEY = doublePreferencesKey("latitude")
        private val LNG_KEY = doublePreferencesKey("longitude")
        private val CITY_KEY = stringPreferencesKey("city_name")
    }

    // Default ke Jakarta jika belum pernah ambil GPS
    override val locationFlow: Flow<SavedLocation> = context.userSettingsDataStore.data.map { prefs ->
        SavedLocation(
            latitude = prefs[LAT_KEY] ?: -6.1754,
            longitude = prefs[LNG_KEY] ?: 106.8272,
            cityName = prefs[CITY_KEY] ?: "Jakarta Pusat",
            isDefault = prefs[LAT_KEY] == null
        )
    }

    override suspend fun saveLocation(lat: Double, lng: Double, city: String) {
        context.userSettingsDataStore.edit { prefs ->
            prefs[LAT_KEY] = lat
            prefs[LNG_KEY] = lng
            prefs[CITY_KEY] = city
        }
        PrayerWidgetUpdater.refreshAsync(context)
    }
}
