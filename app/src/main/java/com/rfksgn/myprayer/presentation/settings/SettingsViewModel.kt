package com.rfksgn.myprayer.presentation.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rfksgn.myprayer.core.service.AlarmVolumeController
import com.rfksgn.myprayer.core.service.ReminderPlaybackLauncher
import com.rfksgn.myprayer.data.local.AdzanSettingsStore
import com.rfksgn.myprayer.data.local.CustomAdzanAudio
import com.rfksgn.myprayer.data.local.FridayReminderConfig
import com.rfksgn.myprayer.domain.model.ReminderMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class SettingsUiState(
    val reminderModes: Map<String, ReminderMode> = emptyMap(),
    val customAudio: CustomAdzanAudio = CustomAdzanAudio(),
    val fridayConfig: FridayReminderConfig = FridayReminderConfig(),
    val alarmVolumeFraction: Float = 0.7f
)

/**
 * SRP + DIP: Owns all Setelan screen state and actions (reminder modes, two-way hardware alarm volume sync,
 * custom audio URIs, Friday reminder config, and test playback) without touching Android Context/AudioManager directly.
 */
class SettingsViewModel(
    private val adzanStore: AdzanSettingsStore,
    private val volumeController: AlarmVolumeController,
    private val playbackLauncher: ReminderPlaybackLauncher
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(alarmVolumeFraction = volumeController.currentFraction())
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private var isDraggingVolume = false

    init {
        viewModelScope.launch {
            combine(
                adzanStore.reminderModesFlow,
                adzanStore.customAudioFlow,
                adzanStore.fridayReminderFlow
            ) { modes, audio, friday ->
                Triple(modes, audio, friday)
            }.collect { (modes, audio, friday) ->
                _uiState.update {
                    it.copy(
                        reminderModes = modes,
                        customAudio = audio,
                        fridayConfig = friday
                    )
                }
            }
        }

        viewModelScope.launch {
            volumeController.observeChanges().collect { newFraction ->
                if (!isDraggingVolume) {
                    _uiState.update { it.copy(alarmVolumeFraction = newFraction) }
                    adzanStore.setAdzanVolume(newFraction)
                }
            }
        }
    }

    fun onVolumeDrag(newFraction: Float) {
        isDraggingVolume = true
        val clamped = newFraction.coerceIn(0f, 1f)
        _uiState.update { it.copy(alarmVolumeFraction = clamped) }
        volumeController.setVolumeFraction(clamped)
    }

    fun onVolumeDragFinished() {
        isDraggingVolume = false
        val current = _uiState.value.alarmVolumeFraction
        viewModelScope.launch {
            adzanStore.setAdzanVolume(current)
        }
    }

    fun setReminderMode(prayerName: String, mode: ReminderMode) {
        viewModelScope.launch {
            adzanStore.setPrayerReminderMode(prayerName, mode)
        }
    }

    fun updateCustomRegularAudio(uriString: String?, fileName: String) {
        viewModelScope.launch {
            adzanStore.saveCustomRegularAudio(uriString, fileName)
        }
    }

    fun updateCustomFajrAudio(uriString: String?, fileName: String) {
        viewModelScope.launch {
            adzanStore.saveCustomFajrAudio(uriString, fileName)
        }
    }

    fun setFridayReminder(enabled: Boolean, minutesBefore: Int) {
        viewModelScope.launch {
            adzanStore.setFridayReminder(enabled, minutesBefore)
        }
    }

    fun testPlayAdzan(mode: ReminderMode, isFajr: Boolean) {
        playbackLauncher.testAdzan(mode, isFajr)
    }

    fun testFridayReminder() {
        playbackLauncher.testFridayReminder(_uiState.value.fridayConfig.minutesBefore)
    }

    fun stopAdzan() {
        playbackLauncher.stopActiveReminder()
    }
}
