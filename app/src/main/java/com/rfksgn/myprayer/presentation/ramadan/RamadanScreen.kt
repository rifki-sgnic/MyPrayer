package com.rfksgn.myprayer.presentation.ramadan

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rfksgn.myprayer.EmphasizedEasing
import com.rfksgn.myprayer.core.alarm.AdzanAlarmScheduler
import com.rfksgn.myprayer.domain.model.FastingStatus
import com.rfksgn.myprayer.presentation.home.localZoneLabel
import com.rfksgn.myprayer.ui.theme.SkyStone
import com.rfksgn.myprayer.ui.theme.Tnum
import com.rfksgn.myprayer.ui.theme.badge
import com.rfksgn.myprayer.ui.theme.prayerSkyColors
import kotlinx.coroutines.delay
import java.time.LocalTime

/** Strong ease-out for UI that responds to a touch: moves at once, settles softly. */
internal val ResponseEasing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/** Strong ease-in-out for something already on screen moving to a new place: the bell, the day ring. */
internal val TravelEasing = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)

/** Sections that open under a switch: in at 220ms, out faster at 160ms. */
internal val RevealEnter: EnterTransition =
    expandVertically(tween(220, easing = ResponseEasing), expandFrom = Alignment.Top) +
        fadeIn(tween(180, delayMillis = 40))
internal val RevealExit: ExitTransition =
    shrinkVertically(tween(160, easing = ResponseEasing), shrinkTowards = Alignment.Top) + fadeOut(tween(90))

/** Press feedback for the screen's own tiles: settles to 96% while held, springs back on release. */
@Composable
internal fun rememberPressScale(interaction: InteractionSource): Float {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(if (pressed) 100 else 160, easing = ResponseEasing),
        label = "pressScale"
    )
    return scale
}

/**
 * Single choice as a Material segmented row: Cypress Mist and a check mark the choice, so it never rests on
 * colour alone. [idleIcon] gives an unselected segment its own glyph (Suara / Getar).
 */
@Composable
internal fun <T> ChoiceRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    idleIcon: ((T) -> ImageVector)? = null
) {
    val scheme = MaterialTheme.colorScheme
    SingleChoiceSegmentedButtonRow(modifier) {
        options.forEachIndexed { index, option ->
            val active = option == selected
            SegmentedButton(
                selected = active,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = scheme.secondaryContainer,
                    activeContentColor = scheme.onSecondaryContainer,
                    activeBorderColor = scheme.outline,
                    inactiveContainerColor = scheme.surface,
                    inactiveContentColor = scheme.onSurfaceVariant,
                    inactiveBorderColor = scheme.outline
                ),
                icon = {
                    SegmentedButtonDefaults.Icon(
                        active = active,
                        inactiveContent = idleIcon?.let { iconFor ->
                            { Icon(iconFor(option), contentDescription = null, modifier = Modifier.size(SegmentedButtonDefaults.IconSize)) }
                        }
                    )
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = label(option),
                    style = MaterialTheme.typography.labelLarge.merge(Tnum),
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** Index of the pinned tab row in the list: header, arc, tabs. */
private const val TabsIndex = 2

/**
 * Ruang Ramadhan as one scroll: the title, the fasting arc, then the Hari ini / Imsakiyah tabs, pinned under
 * the status bar. Hari ini is the selected day's timeline, the two all-day ibadah and the 30-day ledger;
 * Imsakiyah is the month's table. Reminder settings open in a sheet from their moment on the timeline.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun RamadanScreen(
    uiState: RamadanUiState,
    nextPrayerName: String,
    onBack: () -> Unit,
    onSelectSubTab: (Int) -> Unit,
    onSelectDay: (Int) -> Unit,
    onSetFastingStatus: (Int, FastingStatus) -> Unit,
    onTogglePrayer: (Int, String) -> Unit,
    onToggleTarawih: (Int) -> Unit,
    onToggleQuran: (Int) -> Unit,
    onToggleSahur: (Int) -> Unit,
    onToggleDhikrCharity: (Int) -> Unit,
    onOpenQuranTab: () -> Unit,
    onSetHijriOffset: (Int) -> Unit,
    onUpdateSahur: (Boolean, Int, Boolean) -> Unit,
    onSahurAudioSelected: (String?, String) -> Unit,
    onUpdateImsak: (Boolean, Boolean) -> Unit,
    onImsakAudioSelected: (String?, String) -> Unit,
    onUpdateIftar: (Boolean, Int, Boolean) -> Unit,
    onIftarAudioSelected: (String?, String) -> Unit,
    onTestReminder: (String) -> Unit,
    onStopReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val baseScheme = MaterialTheme.colorScheme
    val isDark = baseScheme.background.luminance() < 0.5f
    val scheme = remember(baseScheme) {
        if (isDark) baseScheme else baseScheme.copy(onSurfaceVariant = SkyStone)
    }
    val (skyTarget, bodyTarget) = prayerSkyColors(nextPrayerName, isDark)
    val sky by key(isDark) { animateColorAsState(skyTarget, tween(800), label = "ramadanSky") }
    val body by key(isDark) { animateColorAsState(bodyTarget, tween(800), label = "ramadanSun") }
    val zoneLabel = remember { localZoneLabel() }
    // One tick a second, on the second; drives the countdown, the sun and the timeline's now dot
    val now = produceState(LocalTime.now()) {
        while (true) {
            delay(1000L - System.currentTimeMillis() % 1000L)
            value = LocalTime.now()
        }
    }

    val listState = rememberLazyListState()
    val hScroll = rememberScrollState()
    val columns = rememberImsakiyahColumns()
    var openReminder by rememberSaveable { mutableStateOf<ReminderKey?>(null) }
    // Once the bell on the reminder sheet's scale has been moved, it stops rocking to show that it can
    var scaleLearned by rememberSaveable { mutableStateOf(false) }

    // Shared axis on a tab change: the new page slides 10% in from the side it lies on as it fades in
    val tab = uiState.selectedSubTab
    val tabProgress = remember { Animatable(1f) }
    var tabDir by remember { mutableStateOf(1) }
    var shownTab by remember { mutableStateOf(tab) }
    LaunchedEffect(tab) {
        if (tab == shownTab) return@LaunchedEffect
        tabDir = if (tab > shownTab) 1 else -1
        shownTab = tab
        // Keep the tabs where the reader left them rather than dropping them into the other page's scroll
        if (listState.firstVisibleItemIndex > TabsIndex) listState.scrollToItem(TabsIndex)
        tabProgress.snapTo(0f)
        tabProgress.animateTo(1f, tween(250, easing = EmphasizedEasing))
    }
    val page = Modifier.graphicsLayer {
        val p = tabProgress.value
        translationX = tabDir * (1f - p) * size.width * 0.1f
        alpha = ((p - 0.3f) / 0.7f).coerceIn(0f, 1f)
    }

    val day = uiState.selectedDay
    // A day change, from the arrows or the ledger, nudges the day's sections in from the side the day lies on.
    // Skipped while a tab change plays (an Imsakiyah row changes both), so the two never stack.
    val dayProgress = remember { Animatable(1f) }
    var dayDir by remember { mutableStateOf(1) }
    var shownDay by remember { mutableStateOf(day) }
    LaunchedEffect(day) {
        if (day == shownDay) return@LaunchedEffect
        dayDir = if (day > shownDay) 1 else -1
        shownDay = day
        if (tab != 0 || tabProgress.isRunning) return@LaunchedEffect
        dayProgress.snapTo(0f)
        dayProgress.animateTo(1f, tween(200, easing = ResponseEasing))
    }
    val dayPage = page.graphicsLayer {
        val p = dayProgress.value
        translationX = dayDir * (1f - p) * 24.dp.toPx()
        alpha = 0.35f + 0.65f * p
    }
    val schedule = uiState.imsakiyah.getOrNull(day - 1)
    val isToday = uiState.context.isActualRamadan && day == uiState.context.currentDay
    val isPastDay = uiState.context.isActualRamadan && day < uiState.context.currentDay

    val actions = mapOf(
        ReminderKey.SAHUR to ReminderActions(onUpdateSahur, onSahurAudioSelected) { onTestReminder(AdzanAlarmScheduler.RAMADAN_SAHUR_KEY) },
        ReminderKey.IMSAK to ReminderActions({ on, _, vibrate -> onUpdateImsak(on, vibrate) }, onImsakAudioSelected) { onTestReminder(AdzanAlarmScheduler.RAMADAN_IMSAK_KEY) },
        ReminderKey.IFTAR to ReminderActions(onUpdateIftar, onIftarAudioSelected) { onTestReminder(AdzanAlarmScheduler.RAMADAN_IFTAR_KEY) }
    )

    MaterialTheme(colorScheme = scheme) {
        val background = scheme.background
        val type = MaterialTheme.typography
        Box(
            modifier = modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(background)
                    // The sky belongs to the top of the page and scrolls away with it
                    if (listState.firstVisibleItemIndex == 0) {
                        val skyHeight = 320.dp.toPx()
                        val top = -listState.firstVisibleItemScrollOffset.toFloat()
                        drawRect(
                            Brush.verticalGradient(listOf(sky, background), startY = top, endY = top + skyHeight),
                            size = size.copy(height = (top + skyHeight).coerceIn(0f, size.height))
                        )
                    }
                }
        ) {
            LazyColumn(
                state = listState,
                // No top padding: a pinned header sticks at the padding's edge and would leave a gap above it
                contentPadding = PaddingValues(
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 40.dp
                ),
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                item(key = "header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 20.dp, top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali ke Jadwal", tint = scheme.onSurface)
                        }
                        Spacer(Modifier.width(4.dp))
                        Column(Modifier.weight(1f)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                itemVerticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Ramadhan ${uiState.context.hijriYear} H",
                                    style = type.headlineSmall.merge(Tnum),
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onSurface,
                                    modifier = Modifier.semantics { heading() }
                                )
                                if (!uiState.context.isActualRamadan && uiState.config.previewMode) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = scheme.secondaryContainer) {
                                        Text(
                                            text = "PREVIEW",
                                            style = type.badge,
                                            color = scheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = buildString {
                                    if (uiState.context.isActualRamadan) append("Hari ke-${uiState.context.currentDay} · ")
                                    append("${uiState.locationName} · $zoneLabel")
                                },
                                style = type.labelMedium.merge(Tnum),
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                item(key = "arc") {
                    val today = uiState.today
                    if (today != null) {
                        FastingArcHero(
                            today = today,
                            tomorrow = uiState.tomorrow,
                            now = now,
                            body = body,
                            zoneLabel = zoneLabel,
                            modifier = Modifier.padding(top = 20.dp)
                        )
                    }
                }

                // The Imsakiyah column header rides with the tabs: a list pins one header at a time
                stickyHeader(key = "tabs") {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .drawBehind { drawRect(background) }
                            .padding(top = 20.dp)
                    ) {
                        PrimaryTabRow(
                            selectedTabIndex = tab,
                            containerColor = background,
                            contentColor = scheme.primary,
                            divider = { HorizontalDivider(color = scheme.outline) },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        ) {
                            listOf("Hari ini", "Imsakiyah").forEachIndexed { index, label ->
                                Tab(
                                    selected = tab == index,
                                    onClick = { onSelectSubTab(index) },
                                    selectedContentColor = scheme.primary,
                                    unselectedContentColor = scheme.onSurfaceVariant,
                                    text = { Text(text = label, style = type.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                                )
                            }
                        }
                        if (tab == 1) {
                            Box(page) { ImsakiyahHeader(columns, hScroll) }
                        }
                    }
                }

                if (tab == 0) {
                    item(key = "day") {
                        DayHeader(
                            dayLog = uiState.selectedLog,
                            daySchedule = schedule,
                            isToday = isToday,
                            onSelectDay = onSelectDay,
                            onSetFastingStatus = { onSetFastingStatus(day, it) },
                            modifier = dayPage.padding(start = 20.dp, end = 20.dp, top = 24.dp)
                        )
                    }
                    if (schedule != null) {
                        item(key = "timeline") {
                            DayTimeline(
                                schedule = schedule,
                                dayLog = uiState.selectedLog,
                                config = uiState.config,
                                isToday = isToday,
                                isPastDay = isPastDay,
                                now = now,
                                onTogglePrayer = { onTogglePrayer(day, it) },
                                onToggleSahur = { onToggleSahur(day) },
                                onToggleTarawih = { onToggleTarawih(day) },
                                onOpenReminder = { openReminder = it },
                                onSetReminderEnabled = { key, on ->
                                    val config = uiState.config
                                    actions.getValue(key).update(on, key.minutes(config), key.item(config).vibrateOnly)
                                },
                                modifier = dayPage.padding(start = 20.dp, end = 20.dp, top = 28.dp)
                            )
                        }
                    }
                    item(key = "allday") {
                        AllDayList(
                            dayLog = uiState.selectedLog,
                            onToggleQuran = { onToggleQuran(day) },
                            onToggleDhikrCharity = { onToggleDhikrCharity(day) },
                            onOpenQuranTab = onOpenQuranTab,
                            modifier = dayPage.padding(start = 20.dp, end = 20.dp, top = 32.dp)
                        )
                    }
                    item(key = "ledger") {
                        RamadanLedger(
                            uiState = uiState,
                            onSelectDay = onSelectDay,
                            modifier = page.padding(start = 20.dp, end = 20.dp, top = 40.dp)
                        )
                    }
                } else {
                    imsakiyahItems(
                        uiState = uiState,
                        columns = columns,
                        hScroll = hScroll,
                        rowModifier = page,
                        onRowClick = { row ->
                            onSelectDay(row)
                            onSelectSubTab(0)
                        },
                        onSetHijriOffset = onSetHijriOffset
                    )
                }
            }
        }

        openReminder?.let { key ->
            RamadanReminderSheet(
                key = key,
                config = uiState.config,
                day = schedule,
                actions = actions.getValue(key),
                playing = uiState.reminderPlaying,
                scaleLearned = scaleLearned,
                onScaleLearned = { scaleLearned = true },
                onStop = onStopReminder,
                onDismiss = { openReminder = null }
            )
        }
    }
}
