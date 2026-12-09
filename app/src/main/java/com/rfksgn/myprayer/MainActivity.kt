package com.rfksgn.myprayer

import android.Manifest
import android.app.UiModeManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.animation.PathInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rfksgn.myprayer.core.di.AppContainer
import com.rfksgn.myprayer.core.permission.rememberAdzanReadiness
import com.rfksgn.myprayer.core.widget.PrayerWidgetUpdater
import com.rfksgn.myprayer.data.local.SavedLocation
import com.rfksgn.myprayer.data.local.ThemeMode
import com.rfksgn.myprayer.presentation.home.HomeScreen
import com.rfksgn.myprayer.presentation.home.HomeViewModel
import com.rfksgn.myprayer.presentation.qibla.QiblaScreen
import com.rfksgn.myprayer.presentation.quran.QuranScreen
import com.rfksgn.myprayer.presentation.quran.QuranViewModel
import com.rfksgn.myprayer.presentation.ramadan.RamadanScreen
import com.rfksgn.myprayer.presentation.ramadan.RamadanViewModel
import com.rfksgn.myprayer.presentation.settings.SettingsScreen
import com.rfksgn.myprayer.presentation.settings.SettingsViewModel
import com.rfksgn.myprayer.ui.navigation.AppNavigationBar
import com.rfksgn.myprayer.ui.theme.LaunchCascadeMs
import com.rfksgn.myprayer.ui.theme.LocalLaunchProgress
import com.rfksgn.myprayer.ui.theme.MyPrayerTheme
import com.rfksgn.myprayer.ui.theme.QuranTheme
import com.rfksgn.myprayer.ui.theme.quranColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

// Material 3 emphasized easing: quick start, long gentle settle
internal val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

class MainActivity : ComponentActivity() {
    // Set once Jadwal has its theme and schedule; the splash stays up until then
    @Volatile private var contentReady = false

    private val container: AppContainer by lazy { AppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { PrayerWidgetUpdater.refresh(applicationContext) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                runCatching { PrayerWidgetUpdater.publishPreviewsIfNeeded(applicationContext) }
            }
        }

        // Hold the splash over DataStore's first answer and the first schedule, so neither a blank frame nor
        // the loading spinner shows. 1.5s cap, so a stuck load still opens the app.
        val splashStart = SystemClock.uptimeMillis()
        splash.setKeepOnScreenCondition { !contentReady && SystemClock.uptimeMillis() - splashStart < 1500 }
        // The mark shrinks as the splash fades in 160ms; Jadwal's cascade plays underneath.
        splash.setOnExitAnimationListener { provider ->
            val easeOut = PathInterpolator(0.23f, 1f, 0.32f, 1f)
            provider.iconView.animate().scaleX(0.8f).scaleY(0.8f)
                .setDuration(160).setInterpolator(easeOut).start()
            provider.view.animate().alpha(0f).setDuration(160).setInterpolator(easeOut)
                .withEndAction { provider.remove() }.start()
        }
        // A config change or restored process doesn't replay the launch
        val playLaunch = savedInstanceState == null

        setContent {
            // null until DataStore answers, so a saved Gelap never flashes a light frame first
            val themeMode by container.themeStore.themeModeFlow.collectAsState(initial = null)
            val mode = themeMode ?: return@setContent
            val systemDark = isSystemInDarkTheme()
            val appDark = when (mode) {
                ThemeMode.AUTO -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val themeScope = rememberCoroutineScope()
            // Android 12+: the system splash reads "night" from the app's own choice, so a Gelap app on a light
            // phone opens on obsidian, not limestone. The manifest handles uiMode, so this never recreates.
            LaunchedEffect(mode) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    getSystemService(UiModeManager::class.java).setApplicationNightMode(
                        when (mode) {
                            ThemeMode.AUTO -> UiModeManager.MODE_NIGHT_AUTO
                            ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                            ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
                        }
                    )
                }
            }
            MyPrayerTheme(darkTheme = appDark) {
                val homeViewModel: HomeViewModel = viewModel(factory = container.homeViewModelFactory())
                val settingsViewModel: SettingsViewModel = viewModel(factory = container.settingsViewModelFactory())
                val quranViewModel: QuranViewModel = viewModel(factory = container.quranViewModelFactory())
                val ramadanViewModel: RamadanViewModel = viewModel(factory = container.ramadanViewModelFactory())

                val uiState by homeViewModel.uiState.collectAsState()
                val settingsUiState by settingsViewModel.uiState.collectAsState()
                val quranUiState by quranViewModel.uiState.collectAsState()
                val murottalState by quranViewModel.murottalState.collectAsState()
                val ramadanUiState by ramadanViewModel.uiState.collectAsState()

                val scheduleReady = uiState.schedule != null
                SideEffect { if (scheduleReady) contentReady = true }
                // The launch cascade starts as the splash begins to leave (the frame the schedule is ready)
                val launchProgress = remember { Animatable(if (playLaunch) 0f else 1f) }
                LaunchedEffect(scheduleReady) {
                    if (scheduleReady) launchProgress.animateTo(1f, tween(LaunchCascadeMs, easing = LinearEasing))
                }
                val savedLocation by container.locationStore.locationFlow.collectAsState(
                    initial = SavedLocation(-6.1754, 106.8272, "Jakarta Pusat")
                )

                // State tab aktif (0 = Jadwal, 1 = Kiblat, 2 = Al-Quran, 3 = Setelan)
                var selectedTab by rememberSaveable { mutableIntStateOf(0) }
                // Full-screen Ruang Ramadhan overlay (accessible from Home card or Settings without adding a 5th tab)
                var isRamadanOpen by rememberSaveable { mutableStateOf(false) }

                // Quran night follows a forced Terang/Gelap; on Otomatis it is night from Isya to Subuh
                val quranNight = when (mode) {
                    ThemeMode.AUTO -> systemDark || uiState.schedule?.nextPrayerName == "Subuh"
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                }
                val darkPage = if (!isRamadanOpen && selectedTab == 2) quranNight else appDark
                val view = LocalView.current
                SideEffect {
                    WindowCompat.getInsetsController(window, view).apply {
                        isAppearanceLightStatusBars = !darkPage
                        isAppearanceLightNavigationBars = !darkPage
                    }
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { permissions ->
                    val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                        permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                    if (granted) {
                        homeViewModel.refreshGpsLocation()
                    } else {
                        homeViewModel.onLocationPermissionDenied()
                    }
                }

                val snackbarHostState = remember { SnackbarHostState() }
                LaunchedEffect(homeViewModel, quranViewModel, ramadanViewModel) {
                    // collectLatest: a newer message replaces the one on screen; Quran's wirid and Ramadan's reminder undo share the host
                    merge(homeViewModel.messages, quranViewModel.messages, ramadanViewModel.messages).collectLatest { message ->
                        val result = snackbarHostState.showSnackbar(
                            message = message.text,
                            actionLabel = message.actionLabel,
                            withDismissAction = message.actionLabel == null,
                            duration = SnackbarDuration.Short
                        )
                        if (result == SnackbarResult.ActionPerformed) message.action?.invoke()
                    }
                }

                // Back from Kiblat, Al-Quran or Setelan returns to Jadwal.
                BackHandler(enabled = selectedTab != 0 && !isRamadanOpen) { selectedTab = 0 }
                // Closing Ruang Ramadhan takes priority over tab back navigation
                BackHandler(enabled = isRamadanOpen) { isRamadanOpen = false }

                val readiness = rememberAdzanReadiness()
                val missingPermissions = if (uiState.isDefaultLocation) 0 else readiness.missing
                val settingsScroll = rememberScrollState()
                val navScope = rememberCoroutineScope()
                val appScheme = MaterialTheme.colorScheme

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        AnimatedVisibility(
                            visible = !isRamadanOpen && !(selectedTab == 2 && quranUiState.isReaderActive),
                            enter = slideInVertically(tween(250, easing = EmphasizedEasing)) { it },
                            exit = slideOutVertically(tween(200, easing = EmphasizedEasing)) { it }
                        ) {
                            AppNavigationBar(
                                selectedTab = selectedTab,
                                scheme = if (selectedTab == 2) quranColorScheme(quranNight) else appScheme,
                                missingPermissions = missingPermissions,
                                onSelect = { tab ->
                                    if (tab != selectedTab) {
                                        selectedTab = tab
                                    } else if (tab == 3) {
                                        navScope.launch { settingsScroll.animateScrollTo(0) }
                                    }
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    val refreshLocation = {
                        val permissions = buildList {
                            add(Manifest.permission.ACCESS_FINE_LOCATION)
                            add(Manifest.permission.ACCESS_COARSE_LOCATION)
                            if (uiState.isDefaultLocation && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        permissionLauncher.launch(permissions.toTypedArray())
                    }

                    AnimatedContent(
                        targetState = isRamadanOpen,
                        transitionSpec = {
                            if (targetState) {
                                (slideInHorizontally(tween(250, easing = EmphasizedEasing)) { it / 6 } +
                                    fadeIn(tween(180))) togetherWith fadeOut(tween(120))
                            } else {
                                fadeIn(tween(180)) togetherWith
                                    (slideOutHorizontally(tween(200, easing = EmphasizedEasing)) { it / 6 } +
                                        fadeOut(tween(120)))
                            }
                        },
                        label = "ramadanOverlay"
                    ) { ramadanVisible ->
                        if (ramadanVisible) {
                            RamadanScreen(
                                uiState = ramadanUiState,
                                nextPrayerName = uiState.schedule?.nextPrayerName.orEmpty(),
                                onBack = { isRamadanOpen = false },
                                onSelectSubTab = ramadanViewModel::selectSubTab,
                                onSelectDay = ramadanViewModel::selectDay,
                                onSetFastingStatus = ramadanViewModel::setFastingStatus,
                                onTogglePrayer = ramadanViewModel::togglePrayer,
                                onToggleTarawih = ramadanViewModel::toggleTarawih,
                                onToggleQuran = ramadanViewModel::toggleQuran,
                                onToggleSahur = ramadanViewModel::toggleSahur,
                                onToggleDhikrCharity = ramadanViewModel::toggleDhikrCharity,
                                onOpenQuranTab = {
                                    isRamadanOpen = false
                                    selectedTab = 2
                                },
                                onUpdateSahur = ramadanViewModel::updateSahur,
                                onSahurAudioSelected = ramadanViewModel::setSahurCustomAudio,
                                onUpdateImsak = ramadanViewModel::updateImsak,
                                onImsakAudioSelected = ramadanViewModel::setImsakCustomAudio,
                                onUpdateIftar = ramadanViewModel::updateIftar,
                                onIftarAudioSelected = ramadanViewModel::setIftarCustomAudio,
                                onTestReminder = ramadanViewModel::testRamadanReminder,
                                onStopReminder = ramadanViewModel::stopReminder
                            )
                        } else {
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    val dir = if (targetState > initialState) 1 else -1
                                    val slide = tween<IntOffset>(250, easing = EmphasizedEasing)
                                    (slideInHorizontally(slide) { w -> dir * w / 10 } +
                                        fadeIn(tween(175, delayMillis = 75))) togetherWith
                                        (slideOutHorizontally(slide) { w -> -dir * w / 10 } + fadeOut(tween(75)))
                                },
                                label = "tabContent"
                            ) { tab ->
                                when (tab) {
                                    0 -> CompositionLocalProvider(LocalLaunchProgress provides { launchProgress.value }) {
                                        HomeScreen(
                                            uiState = uiState,
                                            ramadanState = ramadanUiState,
                                            onRefreshLocationClick = refreshLocation,
                                            onToggleAlarm = homeViewModel::cycleReminderMode,
                                            onOpenSettings = { selectedTab = 3 },
                                            onOpenQibla = { selectedTab = 1 },
                                            themeMode = mode,
                                            onCycleThemeMode = {
                                                val next = ThemeMode.entries[(mode.ordinal + 1) % ThemeMode.entries.size]
                                                themeScope.launch { container.themeStore.setThemeMode(next) }
                                            },
                                            onOpenAlKahf = {
                                                selectedTab = 2
                                                quranViewModel.openSurah(18, 1)
                                                ramadanViewModel.markQuranReadToday()
                                            },
                                            onOpenRamadan = { isRamadanOpen = true },
                                            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                                        )
                                    }

                                    1 -> {
                                        val compassSensor = container.compassSensor
                                        val readings = remember(savedLocation.latitude, savedLocation.longitude) {
                                            compassSensor.readings(savedLocation.latitude, savedLocation.longitude)
                                        }
                                        val reading by readings.collectAsState(initial = null)

                                        QiblaScreen(
                                            reading = reading,
                                            hasCompass = compassSensor.isAvailable,
                                            qiblaDirection = (uiState.schedule?.qiblaDirection ?: 295.1).toFloat(),
                                            latitude = savedLocation.latitude,
                                            longitude = savedLocation.longitude,
                                            locationName = uiState.locationName,
                                            isDefaultLocation = uiState.isDefaultLocation,
                                            isUpdatingLocation = uiState.isUpdatingLocation,
                                            onRefreshLocation = refreshLocation,
                                            nextPrayerName = uiState.schedule?.nextPrayerName.orEmpty(),
                                            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                                        )
                                    }

                                    2 -> QuranTheme(night = quranNight) {
                                        Box(
                                            Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.background)
                                        ) {
                                            QuranScreen(
                                                uiState = quranUiState,
                                                onSearchQueryChange = quranViewModel::onSearchQueryChange,
                                                onTabSelected = quranViewModel::onTabSelected,
                                                onOpenSurah = { surahNum, ayahNum ->
                                                    quranViewModel.openSurah(surahNum, ayahNum)
                                                    ramadanViewModel.markQuranReadToday()
                                                },
                                                onCloseSurah = quranViewModel::closeActiveSurah,
                                                onToggleBookmark = quranViewModel::toggleBookmark,
                                                onMarkLastRead = { surah, ayahNum ->
                                                    quranViewModel.markAsLastRead(surah, ayahNum)
                                                    ramadanViewModel.markQuranReadToday()
                                                },
                                                onToggleShowLatin = quranViewModel::toggleShowLatin,
                                                onSetArabicSize = quranViewModel::setArabicSize,
                                                onDownloadFullQuran = quranViewModel::downloadAll30JuzOffline,
                                                onNavigateSurah = quranViewModel::navigateSurah,
                                                onContinueKhatam = {
                                                    quranViewModel.continueKhatam()
                                                    ramadanViewModel.markQuranReadToday()
                                                },
                                                onResumeLastRead = {
                                                    quranViewModel.resumeLastRead()
                                                    ramadanViewModel.markQuranReadToday()
                                                },
                                                onToggleWiridDone = quranViewModel::toggleWiridDone,
                                                onToggleWiridActive = quranViewModel::toggleWiridActive,
                                                onStartNewKhatam = quranViewModel::startNewKhatam,
                                                murottal = murottalState,
                                                murottalProgress = quranViewModel::murottalProgress,
                                                onPlayMurottal = quranViewModel::playMurottal,
                                                onToggleMurottal = quranViewModel::toggleMurottal,
                                                onSkipMurottal = quranViewModel::skipMurottal,
                                                onPauseMurottal = quranViewModel::pauseMurottal,
                                                onStopMurottal = quranViewModel::stopMurottal,
                                                onSelectQari = quranViewModel::selectQari,
                                                schedule = uiState.schedule,
                                                contentPadding = innerPadding
                                            )
                                        }
                                    }

                                    3 -> SettingsScreen(
                                        schedule = uiState.schedule,
                                        settingsState = settingsUiState,
                                        onVolumeDrag = settingsViewModel::onVolumeDrag,
                                        onVolumeDragFinished = settingsViewModel::onVolumeDragFinished,
                                        onModeChange = settingsViewModel::setReminderMode,
                                        onRegularAudioSelected = settingsViewModel::updateCustomRegularAudio,
                                        onFajrAudioSelected = settingsViewModel::updateCustomFajrAudio,
                                        onTestAdzan = settingsViewModel::testPlayAdzan,
                                        onStopAdzan = settingsViewModel::stopAdzan,
                                        onFridayConfigChange = settingsViewModel::setFridayReminder,
                                        onTestFridayReminder = settingsViewModel::testFridayReminder,
                                        ramadanConfig = ramadanUiState.config,
                                        onToggleRamadanPreview = ramadanViewModel::setPreviewMode,
                                        onSetHijriOffset = ramadanViewModel::setHijriOffsetDays,
                                        onOpenRamadan = { isRamadanOpen = true },
                                        modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
                                        scrollState = settingsScroll
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
