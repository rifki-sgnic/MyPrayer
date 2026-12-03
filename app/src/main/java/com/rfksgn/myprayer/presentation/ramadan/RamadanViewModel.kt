package com.rfksgn.myprayer.presentation.ramadan

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rfksgn.myprayer.core.alarm.AdzanAlarmScheduler
import com.rfksgn.myprayer.core.database.RamadanDao
import com.rfksgn.myprayer.core.database.toDomain
import com.rfksgn.myprayer.core.database.toEntity
import com.rfksgn.myprayer.core.service.AdzanForegroundService
import com.rfksgn.myprayer.data.local.LocationPreferences
import com.rfksgn.myprayer.data.local.RamadanPreferences
import com.rfksgn.myprayer.domain.model.FastingStatus
import com.rfksgn.myprayer.domain.model.RamadanConfig
import com.rfksgn.myprayer.domain.model.RamadanContext
import com.rfksgn.myprayer.domain.model.RamadanDayLog
import com.rfksgn.myprayer.domain.model.RamadanDaySchedule
import com.rfksgn.myprayer.domain.usecase.GetPrayerScheduleUseCase
import com.rfksgn.myprayer.domain.usecase.GetRamadanScheduleUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

@Immutable
data class RamadanUiState(
    val config: RamadanConfig = RamadanConfig(),
    val context: RamadanContext = GetRamadanScheduleUseCase().resolveContext(0),
    val locationName: String = "Jakarta Pusat",
    val imsakiyah: List<RamadanDaySchedule> = emptyList(),
    val logsByDay: Map<Int, RamadanDayLog> = emptyMap(),
    val selectedDay: Int = 1,
    val selectedSubTab: Int = 0 // 0 = Ibadah, 1 = Imsakiyah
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

@OptIn(ExperimentalCoroutinesApi::class)
class RamadanViewModel(
    private val appContext: Context,
    private val ramadanDao: RamadanDao,
    private val ramadanPrefs: RamadanPreferences,
    private val locationPrefs: LocationPreferences,
    private val alarmScheduler: AdzanAlarmScheduler,
    private val getRamadanSchedule: GetRamadanScheduleUseCase = GetRamadanScheduleUseCase(),
    private val getPrayerSchedule: GetPrayerScheduleUseCase = GetPrayerScheduleUseCase()
) : ViewModel() {

    private val _uiState = MutableStateFlow(RamadanUiState())
    val uiState: StateFlow<RamadanUiState> = _uiState.asStateFlow()

    private var hasUserSelectedDay = false

    init {
        observeScheduleAndConfig()
        observeYearLogs()
    }

    private fun observeScheduleAndConfig() {
        viewModelScope.launch {
            combine(
                locationPrefs.locationFlow,
                ramadanPrefs.configFlow
            ) { savedLoc, config ->
                val context = getRamadanSchedule.resolveContext(config.hijriOffsetDays)
                val imsakiyah = getRamadanSchedule(
                    latitude = savedLoc.latitude,
                    longitude = savedLoc.longitude,
                    ramadanStartDate = context.ramadanStartDate
                )
                val todaySchedule = getPrayerSchedule(savedLoc.latitude, savedLoc.longitude, LocalDate.now())
                alarmScheduler.scheduleRamadanAlarms(
                    todaySchedule = todaySchedule,
                    latitude = savedLoc.latitude,
                    longitude = savedLoc.longitude,
                    config = config
                )
                Triple(savedLoc.cityName, config, context to imsakiyah)
            }.collect { (cityName, config, pair) ->
                val (context, imsakiyah) = pair
                _uiState.update { state ->
                    state.copy(
                        config = config,
                        context = context,
                        locationName = cityName,
                        imsakiyah = imsakiyah,
                        selectedDay = if (hasUserSelectedDay) state.selectedDay else context.currentDay
                    )
                }
            }
        }
    }

    private fun observeYearLogs() {
        viewModelScope.launch {
            _uiState
                .map { it.context.hijriYear }
                .distinctUntilChanged()
                .flatMapLatest { year -> ramadanDao.getLogsForYearFlow(year) }
                .collect { entities ->
                    val logsMap = entities.associate { it.ramadanDay to it.toDomain() }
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
        val existing = state.logsByDay[day]
        if (existing?.quranDone == true) return
        updateLog(day) { it.copy(quranDone = true) }
    }

    private fun updateLog(day: Int, transform: (RamadanDayLog) -> RamadanDayLog) {
        val year = _uiState.value.context.hijriYear
        val targetDay = day.coerceIn(1, 30)
        viewModelScope.launch {
            val current = ramadanDao.getLog(year, targetDay)?.toDomain()
                ?: RamadanDayLog(hijriYear = year, ramadanDay = targetDay)
            val updated = transform(current)
            ramadanDao.upsertLog(updated.toEntity())
        }
    }

    fun setPreviewMode(enabled: Boolean) {
        viewModelScope.launch { ramadanPrefs.setPreviewMode(enabled) }
    }

    fun setHijriOffsetDays(offset: Int) {
        viewModelScope.launch { ramadanPrefs.setHijriOffsetDays(offset) }
    }

    fun updateSahur(enabled: Boolean, minutesBefore: Int, vibrateOnly: Boolean) {
        viewModelScope.launch { ramadanPrefs.updateSahur(enabled, minutesBefore, vibrateOnly) }
    }

    fun setSahurCustomAudio(uri: String?, fileName: String) {
        viewModelScope.launch { ramadanPrefs.setSahurCustomAudio(uri, fileName) }
    }

    fun updateImsak(enabled: Boolean, vibrateOnly: Boolean) {
        viewModelScope.launch { ramadanPrefs.updateImsak(enabled, vibrateOnly) }
    }

    fun setImsakCustomAudio(uri: String?, fileName: String) {
        viewModelScope.launch { ramadanPrefs.setImsakCustomAudio(uri, fileName) }
    }

    fun updateIftar(enabled: Boolean, minutesBefore: Int, vibrateOnly: Boolean) {
        viewModelScope.launch { ramadanPrefs.updateIftar(enabled, minutesBefore, vibrateOnly) }
    }

    fun setIftarCustomAudio(uri: String?, fileName: String) {
        viewModelScope.launch { ramadanPrefs.setIftarCustomAudio(uri, fileName) }
    }

    fun testRamadanReminder(key: String) {
        val cfg = _uiState.value.config
        val minutesBefore = when (key) {
            AdzanAlarmScheduler.RAMADAN_SAHUR_KEY -> cfg.sahur.minutesBefore
            AdzanAlarmScheduler.RAMADAN_IMSAK_KEY -> 10
            else -> cfg.iftar.minutesBefore
        }
        val intent = Intent(appContext, AdzanForegroundService::class.java).apply {
            action = AdzanForegroundService.ACTION_START_ADZAN
            putExtra(AdzanForegroundService.EXTRA_PRAYER_NAME, key)
            putExtra(AdzanForegroundService.EXTRA_MINUTES_BEFORE, minutesBefore)
        }
        ContextCompat.startForegroundService(appContext, intent)
    }

    fun stopReminder() {
        val intent = Intent(appContext, AdzanForegroundService::class.java).apply {
            action = AdzanForegroundService.ACTION_STOP_ADZAN
        }
        appContext.startService(intent)
    }
}
