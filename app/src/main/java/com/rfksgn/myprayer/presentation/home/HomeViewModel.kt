package com.rfksgn.myprayer.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rfksgn.myprayer.core.alarm.AlarmSchedulerGateway
import com.rfksgn.myprayer.core.location.LocationProvider
import com.rfksgn.myprayer.core.navigation.SystemSettingsNavigator
import com.rfksgn.myprayer.data.local.AdzanSettingsStore
import com.rfksgn.myprayer.data.local.LocationStore
import com.rfksgn.myprayer.domain.model.PrayerSchedule
import com.rfksgn.myprayer.domain.model.ReminderMode
import com.rfksgn.myprayer.domain.usecase.GetPrayerScheduleUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.time.Duration.Companion.milliseconds

data class HomeUiState(
    val schedule: PrayerSchedule? = null,
    val locationName: String = "Memuat lokasi...",
    val countdownText: String = "--:--:--",
    val isDefaultLocation: Boolean = false,
    val isUpdatingLocation: Boolean = false,
    val reminderModes: Map<String, ReminderMode> = emptyMap()
)

/** One-off feedback shown as a snackbar; the action (undo, retry, open settings) is optional. */
data class HomeMessage(
    val text: String,
    val actionLabel: String? = null,
    val action: (() -> Unit)? = null
)

/**
 * SRP + DIP: Focused solely on the Jadwal screen (prayer schedule, live countdown, GPS location refresh,
 * and quick reminder-mode toggles). Settings audio/volume/Friday controls live in SettingsViewModel.
 */
class HomeViewModel(
    private val locationStore: LocationStore,
    private val adzanStore: AdzanSettingsStore,
    private val locationProvider: LocationProvider,
    private val alarmScheduler: AlarmSchedulerGateway,
    private val systemSettingsNavigator: SystemSettingsNavigator,
    private val getPrayerSchedule: GetPrayerScheduleUseCase = GetPrayerScheduleUseCase()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _messages = Channel<HomeMessage>(Channel.BUFFERED)
    val messages: Flow<HomeMessage> = _messages.receiveAsFlow()

    // The day the schedule was computed for, so it rolls over at midnight
    private var scheduleDate: LocalDate = LocalDate.now()

    init {
        observeScheduleAndAlarms()
        startCountdownTicker()
    }

    private fun observeScheduleAndAlarms() {
        viewModelScope.launch {
            combine(
                locationStore.locationFlow,
                adzanStore.reminderModesFlow,
                adzanStore.fridayReminderFlow
            ) { savedLoc, modesMap, fridayCfg ->
                scheduleDate = LocalDate.now()
                val schedule = getPrayerSchedule(savedLoc.latitude, savedLoc.longitude)
                alarmScheduler.scheduleDailyAlarms(
                    schedule = schedule,
                    modesMap = modesMap,
                    latitude = savedLoc.latitude,
                    longitude = savedLoc.longitude,
                    fridayConfig = fridayCfg
                )
                Triple(schedule, savedLoc, modesMap)
            }.collect { (schedule, savedLoc, modesMap) ->
                _uiState.update {
                    it.copy(
                        schedule = schedule,
                        locationName = savedLoc.cityName,
                        isDefaultLocation = savedLoc.isDefault,
                        reminderModes = modesMap
                    )
                }
            }
        }
    }

    private fun startCountdownTicker() {
        viewModelScope.launch {
            while (true) {
                val schedule = _uiState.value.schedule
                if (schedule != null && LocalDate.now() != scheduleDate) {
                    // New day: refresh the date header and the day's times
                    scheduleDate = LocalDate.now()
                    val loc = locationStore.locationFlow.first()
                    _uiState.update {
                        it.copy(schedule = getPrayerSchedule(loc.latitude, loc.longitude))
                    }
                } else if (schedule != null) {
                    val diffMillis = schedule.nextPrayerTimeMillis - System.currentTimeMillis()
                    if (diffMillis > 0) {
                        val totalSeconds = diffMillis / 1000
                        val hours = totalSeconds / 3600
                        val minutes = (totalSeconds % 3600) / 60
                        val seconds = totalSeconds % 60
                        _uiState.update {
                            it.copy(countdownText = "%02d:%02d:%02d".format(hours, minutes, seconds))
                        }
                    } else {
                        // Waktu sholat telah tiba, hitung ulang untuk jadwal berikutnya
                        val loc = locationStore.locationFlow.first()
                        _uiState.update {
                            it.copy(schedule = getPrayerSchedule(loc.latitude, loc.longitude))
                        }
                    }
                }
                delay(1000L.milliseconds)
            }
        }
    }

    fun refreshGpsLocation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingLocation = true) }
            val result = locationProvider.getCurrentLocation()
            if (result != null) {
                locationStore.saveLocation(result.first, result.second, result.third)
                _messages.send(HomeMessage("Jadwal diperbarui untuk ${result.third}"))
            } else {
                _messages.send(
                    HomeMessage(
                        text = "Lokasi belum ditemukan. Pastikan GPS aktif, lalu coba lagi.",
                        actionLabel = "Coba Lagi",
                        action = ::refreshGpsLocation
                    )
                )
            }
            _uiState.update { it.copy(isUpdatingLocation = false) }
        }
    }

    fun onLocationPermissionDenied() {
        val schedulePlace = if (_uiState.value.isDefaultLocation) "Jakarta" else "lokasi terakhir"
        _messages.trySend(
            HomeMessage(
                text = "Izin lokasi ditolak. Jadwal tetap memakai $schedulePlace.",
                actionLabel = "Buka Setelan",
                action = systemSettingsNavigator::openAppDetailsSettings
            )
        )
    }

    fun cycleReminderMode(prayerName: String) {
        viewModelScope.launch {
            val current = _uiState.value.reminderModes[prayerName] ?: ReminderMode.ADZAN
            val next = current.next()
            adzanStore.setPrayerReminderMode(prayerName, next)
            val text = when (next) {
                ReminderMode.SILENT -> "Pengingat $prayerName dinonaktifkan"
                else -> "$prayerName: ${next.label}"
            }
            _messages.send(
                HomeMessage(
                    text = text,
                    actionLabel = "Urungkan",
                    action = {
                        viewModelScope.launch { adzanStore.setPrayerReminderMode(prayerName, current) }
                    }
                )
            )
        }
    }
}
