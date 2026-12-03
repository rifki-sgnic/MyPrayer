package com.rfksgn.myprayer.core.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.rfksgn.myprayer.core.alarm.AdzanAlarmScheduler
import com.rfksgn.myprayer.core.alarm.AlarmSchedulerGateway
import com.rfksgn.myprayer.core.audio.MurottalPlayer
import com.rfksgn.myprayer.core.database.QuranDatabase
import com.rfksgn.myprayer.core.database.RamadanDatabase
import com.rfksgn.myprayer.core.location.LocationProvider
import com.rfksgn.myprayer.core.location.LocationTracker
import com.rfksgn.myprayer.core.navigation.AndroidSystemSettingsNavigator
import com.rfksgn.myprayer.core.navigation.SystemSettingsNavigator
import com.rfksgn.myprayer.core.sensor.CompassSensorManager
import com.rfksgn.myprayer.core.service.AlarmVolumeController
import com.rfksgn.myprayer.core.service.AndroidReminderPlaybackLauncher
import com.rfksgn.myprayer.core.service.ReminderPlaybackLauncher
import com.rfksgn.myprayer.core.service.SystemAlarmVolumeController
import com.rfksgn.myprayer.data.local.AdzanPreferences
import com.rfksgn.myprayer.data.local.AdzanSettingsStore
import com.rfksgn.myprayer.data.local.LocationPreferences
import com.rfksgn.myprayer.data.local.LocationStore
import com.rfksgn.myprayer.data.local.QuranPreferences
import com.rfksgn.myprayer.data.local.QuranSettingsStore
import com.rfksgn.myprayer.data.local.RamadanPreferences
import com.rfksgn.myprayer.data.local.RamadanSettingsStore
import com.rfksgn.myprayer.data.local.ThemePreferences
import com.rfksgn.myprayer.data.local.ThemeStore
import com.rfksgn.myprayer.data.remote.NetworkClient
import com.rfksgn.myprayer.data.repository.QuranDataSource
import com.rfksgn.myprayer.data.repository.QuranRepository
import com.rfksgn.myprayer.data.repository.RamadanLogStore
import com.rfksgn.myprayer.data.repository.RamadanRepository
import com.rfksgn.myprayer.presentation.home.HomeViewModel
import com.rfksgn.myprayer.presentation.quran.QuranViewModel
import com.rfksgn.myprayer.presentation.ramadan.RamadanViewModel
import com.rfksgn.myprayer.presentation.settings.SettingsViewModel

/**
 * Manual composition root (SRP + DIP).
 * Centralizes concrete object creation and interface bindings out of MainActivity without adding Hilt/Dagger overhead.
 */
class AppContainer(context: Context) {
    private val appContext: Context = context.applicationContext

    val locationStore: LocationStore = LocationPreferences(appContext)
    val themeStore: ThemeStore = ThemePreferences(appContext)
    val adzanStore: AdzanSettingsStore = AdzanPreferences(appContext)
    val quranStore: QuranSettingsStore = QuranPreferences(appContext)
    val ramadanStore: RamadanSettingsStore = RamadanPreferences(appContext)

    val locationProvider: LocationProvider = LocationTracker(appContext)
    val compassSensor: CompassSensorManager = CompassSensorManager(appContext)
    val alarmScheduler: AlarmSchedulerGateway = AdzanAlarmScheduler(appContext)
    val volumeController: AlarmVolumeController = SystemAlarmVolumeController(appContext)
    val playbackLauncher: ReminderPlaybackLauncher = AndroidReminderPlaybackLauncher(appContext)
    val systemSettingsNavigator: SystemSettingsNavigator = AndroidSystemSettingsNavigator(appContext)

    val quranDataSource: QuranDataSource by lazy {
        val db = QuranDatabase.getInstance(appContext)
        QuranRepository(db.quranDao(), NetworkClient.quranApiService)
    }

    val ramadanLogStore: RamadanLogStore by lazy {
        val db = RamadanDatabase.getInstance(appContext)
        RamadanRepository(db.ramadanDao())
    }

    fun homeViewModelFactory(): ViewModelProvider.Factory = singleViewModelFactory {
        HomeViewModel(
            locationStore = locationStore,
            adzanStore = adzanStore,
            locationProvider = locationProvider,
            alarmScheduler = alarmScheduler,
            systemSettingsNavigator = systemSettingsNavigator
        )
    }

    fun settingsViewModelFactory(): ViewModelProvider.Factory = singleViewModelFactory {
        SettingsViewModel(
            adzanStore = adzanStore,
            volumeController = volumeController,
            playbackLauncher = playbackLauncher
        )
    }

    fun quranViewModelFactory(): ViewModelProvider.Factory = singleViewModelFactory {
        QuranViewModel(
            repository = quranDataSource,
            preferences = quranStore,
            murottal = MurottalPlayer(appContext)
        )
    }

    fun ramadanViewModelFactory(): ViewModelProvider.Factory = singleViewModelFactory {
        RamadanViewModel(
            logStore = ramadanLogStore,
            ramadanStore = ramadanStore,
            locationStore = locationStore,
            alarmScheduler = alarmScheduler,
            playbackLauncher = playbackLauncher
        )
    }

    private inline fun <reified VM : ViewModel> singleViewModelFactory(
        crossinline creator: () -> VM
    ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
    }
}
