package com.rfksgn.myprayer.presentation.ramadan

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rfksgn.myprayer.core.alarm.AdzanAlarmScheduler
import com.rfksgn.myprayer.core.alarm.AlarmSchedulerGateway
import com.rfksgn.myprayer.core.service.ReminderPlaybackLauncher
import com.rfksgn.myprayer.data.local.LocationStore
import com.rfksgn.myprayer.data.local.RamadanSettingsStore
import com.rfksgn.myprayer.data.repository.RamadanLogStore
import com.rfksgn.myprayer.domain.model.FastingStatus
import com.rfksgn.myprayer.domain.model.RamadanConfig
import com.rfksgn.myprayer.domain.model.RamadanContext
import com.rfksgn.myprayer.domain.model.RamadanDayLog
import com.rfksgn.myprayer.domain.model.RamadanDaySchedule
import com.rfksgn.myprayer.domain.usecase.GetPrayerScheduleUseCase
import com.rfksgn.myprayer.domain.usecase.GetRamadanScheduleUseCase
import com.rfksgn.myprayer.presentation.home.HomeMessage
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class RamadanUiState(
    val config: RamadanConfig = RamadanConfig(),
    val context: RamadanContext = GetRamadanScheduleUseCase().resolveContext(0),
    val locationName: String = "Jakarta Pusat",
    val imsakiyah: List<RamadanDaySchedule> = emptyList(),
    val logsByDay: Map<Int, RamadanDayLog> = emptyMap(),
    val selectedDay: Int = 1,
    val selectedSubTab: Int = 0, // 0 = Ibadah, 1 = Imsakiyah
    /** Today's and tomorrow's real times, for the Imsak / Berbuka countdown (in preview too). */
    val today: RamadanDaySchedule? = null,
    val tomorrow: RamadanDaySchedule? = null,
    /** A reminder or test is sounding, so the sheet offers Hentikan. */
    val reminderPlaying: Boolean = false
) {
    val isCardVisible: Boolean
        get() = context.isActualRamadan || config.previewMode

    val selectedLog: RamadanDayLog
        get() = logsByDay[selectedDay] ?: RamadanDayLog(
            hijriYear = context.hijriYear,
            ramadanDay = selectedDay
        )

    val todayLog: RamadanDayLog
        get() = logsByDay[context.currentDay] ?: RamadanDayLog(
            hijriYear = context.hijriYear,
            ramadanDay = context.currentDay
        )

    val activeDaysCount: Int
        get() = logsByDay.values.count { it.hasAnyActivity }

    val fastingDaysCount: Int
        get() = logsByDay.values.count { it.fastingStatus == FastingStatus.FASTING }

    val qadhaDaysCount: Int
        get() = logsByDay.values.count { it.fastingStatus == FastingStatus.EXCUSED }
}

/**
 * SRP + DIP: Depends solely on segregated interfaces ([RamadanLogStore], [RamadanSettingsStore],
 * [LocationStore], [AlarmSchedulerGateway], [ReminderPlaybackLauncher]) with zero Android Context/Intent imports.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RamadanViewModel(
    private val logStore: RamadanLogStore,
    private val ramadanStore: RamadanSettingsStore,
    private val locationStore: LocationStore,
    private val alarmScheduler: AlarmSchedulerGateway,
    private val playbackLauncher: ReminderPlaybackLauncher,
    private val getRamadanSchedule: GetRamadanScheduleUseCase = GetRamadanScheduleUseCase(),
    private val getPrayerSchedule: GetPrayerScheduleUseCase = GetPrayerScheduleUseCase()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RamadanUiState())
    val uiState: StateFlow<RamadanUiState> = _uiState.asStateFlow()

    private val _messages = Channel<HomeMessage>(Channel.BUFFERED)
    /** Undo for a reminder switched off, shown through Home's snackbar host. */
    val messages: Flow<HomeMessage> = _messages.receiveAsFlow()

    private var hasUserSelectedDay = false

    init {
        viewModelScope.launch {
            playbackLauncher.isPlaying.collect { playing -> _uiState.update { it.copy(reminderPlaying = playing) } }
        }
        observeScheduleAndConfig()
        observeYearLogs()
    }

    /** Today's date, again just after each midnight, so a ViewModel kept overnight moves to the new day. */
    private fun dateFlow(): Flow<LocalDate> = flow {
        while (true) {
            emit(LocalDate.now())
            val untilMidnight = Duration.between(LocalDateTime.now(), LocalDate.now().plusDays(1).atStartOfDay())
            delay(untilMidnight.toMillis() + 1_000)
        }
    }

    private fun observeScheduleAndConfig() {
        viewModelScope.launch {
            combine(
                locationStore.locationFlow,
                ramadanStore.configFlow,
                dateFlow()
            ) { savedLoc, config, date ->
                val context = getRamadanSchedule.resolveContext(config.hijriOffsetDays, date)
                val imsakiyah = getRamadanSchedule(
                    latitude = savedLoc.latitude,
                    longitude = savedLoc.longitude,
                    ramadanStartDate = context.ramadanStartDate
                )
                val todaySchedule = getPrayerSchedule(savedLoc.latitude, savedLoc.longitude, date)
                alarmScheduler.scheduleRamadanAlarms(
                    todaySchedule = todaySchedule,
                    latitude = savedLoc.latitude,
                    longitude = savedLoc.longitude,
                    config = config
                )
                val (today, tomorrow) = getRamadanSchedule(savedLoc.latitude, savedLoc.longitude, date, days = 2)
                val apply = { state: RamadanUiState ->
                    state.copy(
                        config = config,
                        context = context,
                        locationName = savedLoc.cityName,
                        imsakiyah = imsakiyah,
                        selectedDay = if (hasUserSelectedDay) state.selectedDay else context.currentDay,
                        today = today,
                        tomorrow = tomorrow
                    )
                }
                apply
            }.collect { apply -> _uiState.update(apply) }
        }
    }

    private fun observeYearLogs() {
        viewModelScope.launch {
            _uiState
                .map { it.context.hijriYear }
                .distinctUntilChanged()
                .flatMapLatest { year -> logStore.getLogsForYearFlow(year) }
                .collect { logsMap ->
                    _uiState.update { it.copy(logsByDay = logsMap) }
                }
        }
    }

    fun selectDay(day: Int) {
        hasUserSelectedDay = true
        _uiState.update { it.copy(selectedDay = day.coerceIn(1, 30)) }
    }

    fun selectSubTab(index: Int) {
        _uiState.update { it.copy(selectedSubTab = index.coerceIn(0, 1)) }
    }

    fun setFastingStatus(day: Int, status: FastingStatus) {
        updateLog(day) { it.copy(fastingStatus = status) }
    }

    fun togglePrayer(day: Int, prayerName: String) {
        updateLog(day) { log ->
            when (prayerName) {
                "Subuh" -> log.copy(fajrDone = !log.fajrDone)
                "Dzuhur" -> log.copy(dhuhrDone = !log.dhuhrDone)
                "Ashar" -> log.copy(asrDone = !log.asrDone)
                "Maghrib" -> log.copy(maghribDone = !log.maghribDone)
                "Isya" -> log.copy(ishaDone = !log.ishaDone)
                else -> log
            }
        }
    }

    fun toggleTarawih(day: Int) {
        updateLog(day) { it.copy(tarawihDone = !it.tarawihDone) }
    }

    fun toggleQuran(day: Int) {
        updateLog(day) { it.copy(quranDone = !it.quranDone) }
    }

    fun toggleSahur(day: Int) {
        updateLog(day) { it.copy(sahurDone = !it.sahurDone) }
    }

    fun toggleDhikrCharity(day: Int) {
        updateLog(day) { it.copy(dhikrCharityDone = !it.dhikrCharityDone) }
    }

    /** Automatically checks off today's Al-Quran contribution when reading in the Al-Quran tab. */
    fun markQuranReadToday() {
        val state = _uiState.value
        if (!state.isCardVisible) return
        val day = state.context.currentDay
        if (state.logsByDay[day]?.quranDone == true) return
        updateLog(day) { it.copy(quranDone = true) }
    }

    private fun updateLog(day: Int, transform: (RamadanDayLog) -> RamadanDayLog) {
        val year = _uiState.value.context.hijriYear
        viewModelScope.launch {
            logStore.updateDayLog(year, day, transform)
        }
    }

    fun setPreviewMode(enabled: Boolean) {
        viewModelScope.launch { ramadanStore.setPreviewMode(enabled) }
    }

    fun setHijriOffsetDays(offset: Int) {
        viewModelScope.launch { ramadanStore.setHijriOffsetDays(offset) }
    }

    fun updateSahur(enabled: Boolean, minutesBefore: Int, vibrateOnly: Boolean) {
        val before = _uiState.value.config.sahur
        viewModelScope.launch { ramadanStore.updateSahur(enabled, minutesBefore, vibrateOnly) }
        offerUndo(before.enabled && !enabled, "Alarm Sahur dinonaktifkan") {
            updateSahur(true, before.minutesBefore, before.vibrateOnly)
        }
    }

    fun setSahurCustomAudio(uri: String?, fileName: String) {
        viewModelScope.launch { ramadanStore.setSahurCustomAudio(uri, fileName) }
    }

    fun updateImsak(enabled: Boolean, vibrateOnly: Boolean) {
        val before = _uiState.value.config.imsak
        viewModelScope.launch { ramadanStore.updateImsak(enabled, vibrateOnly) }
        offerUndo(before.enabled && !enabled, "Pengingat Imsak dinonaktifkan") {
            updateImsak(true, before.vibrateOnly)
        }
    }

    fun setImsakCustomAudio(uri: String?, fileName: String) {
        viewModelScope.launch { ramadanStore.setImsakCustomAudio(uri, fileName) }
    }

    fun updateIftar(enabled: Boolean, minutesBefore: Int, vibrateOnly: Boolean) {
        val before = _uiState.value.config.iftar
        viewModelScope.launch { ramadanStore.updateIftar(enabled, minutesBefore, vibrateOnly) }
        offerUndo(before.enabled && !enabled, "Pengingat berbuka dinonaktifkan") {
            updateIftar(true, before.minutesBefore, before.vibrateOnly)
        }
    }

    // A switch that silences a reminder announces itself and offers undo (DESIGN.md Do's).
    private fun offerUndo(silenced: Boolean, text: String, undo: () -> Unit) {
        if (silenced) viewModelScope.launch { _messages.send(HomeMessage(text, "Urungkan", undo)) }
    }

    fun setIftarCustomAudio(uri: String?, fileName: String) {
        viewModelScope.launch { ramadanStore.setIftarCustomAudio(uri, fileName) }
    }

    fun testRamadanReminder(key: String) {
        val cfg = _uiState.value.config
        val minutesBefore = when (key) {
            AdzanAlarmScheduler.RAMADAN_SAHUR_KEY -> cfg.sahur.minutesBefore
            AdzanAlarmScheduler.RAMADAN_IMSAK_KEY -> 10
            else -> cfg.iftar.minutesBefore
        }
        playbackLauncher.testRamadanReminder(key, minutesBefore)
    }

    fun stopReminder() {
        playbackLauncher.stopActiveReminder()
    }
}
