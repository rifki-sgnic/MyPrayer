package com.rfksgn.myprayer.presentation.ramadan

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rfksgn.myprayer.core.alarm.AdzanAlarmScheduler
import com.rfksgn.myprayer.domain.model.FastingStatus
import com.rfksgn.myprayer.domain.model.RamadanAlarmItemConfig
import com.rfksgn.myprayer.domain.model.RamadanConfig
import com.rfksgn.myprayer.domain.model.RamadanDayLog
import com.rfksgn.myprayer.domain.model.RamadanDaySchedule
import com.rfksgn.myprayer.presentation.home.localZoneLabel
import com.rfksgn.myprayer.ui.theme.SkyStone
import com.rfksgn.myprayer.ui.theme.badge
import com.rfksgn.myprayer.ui.theme.brassText
import com.rfksgn.myprayer.ui.theme.prayerSkyColors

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
    val (skyTarget, _) = prayerSkyColors(nextPrayerName, isDark)
    val sky by key(isDark) {
        animateColorAsState(skyTarget, tween(800), label = "ramadanSky")
    }
    val zoneLabel = remember { localZoneLabel() }

    MaterialTheme(colorScheme = scheme) {
        val background = scheme.background
        Column(
            modifier = modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(background)
                    val skyHeight = 240.dp.toPx()
                    drawRect(
                        Brush.verticalGradient(listOf(sky, background), startY = 0f, endY = skyHeight),
                        size = size.copy(height = minOf(size.height, skyHeight))
                    )
                }
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali ke Jadwal",
                        tint = scheme.onSurface
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Ramadhan ${uiState.context.hijriYear} H",
                            style = TextStyle(
                                fontSize = 20.sp,
                                lineHeight = 26.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = scheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )
                        if (!uiState.context.isActualRamadan && uiState.config.previewMode) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = scheme.secondaryContainer
                            ) {
                                Text(
                                    text = "PREVIEW",
                                    style = MaterialTheme.typography.badge,
                                    color = scheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${uiState.locationName} · $zoneLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 2-Segment Sub-Tab Bar (Ibadah | Imsakiyah)
            SubTabBar(
                selectedIndex = uiState.selectedSubTab,
                onSelect = onSelectSubTab,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )

            AnimatedContent(
                targetState = uiState.selectedSubTab,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "ramadanSubTab",
                modifier = Modifier.weight(1f)
            ) { tab ->
                if (tab == 0) {
                    RamadanIbadahTab(
                        uiState = uiState,
                        onSelectDay = onSelectDay,
                        onSetFastingStatus = onSetFastingStatus,
                        onTogglePrayer = onTogglePrayer,
                        onToggleTarawih = onToggleTarawih,
                        onToggleQuran = onToggleQuran,
                        onToggleSahur = onToggleSahur,
                        onToggleDhikrCharity = onToggleDhikrCharity,
                        onOpenQuranTab = onOpenQuranTab,
                        onUpdateSahur = onUpdateSahur,
                        onSahurAudioSelected = onSahurAudioSelected,
                        onUpdateImsak = onUpdateImsak,
                        onImsakAudioSelected = onImsakAudioSelected,
                        onUpdateIftar = onUpdateIftar,
                        onIftarAudioSelected = onIftarAudioSelected,
                        onTestReminder = onTestReminder,
                        onStopReminder = onStopReminder
                    )
                } else {
                    RamadanImsakiyahTab(
                        uiState = uiState,
                        zoneLabel = zoneLabel,
                        onSetHijriOffset = onSetHijriOffset,
                        onRowClick = { day ->
                            onSelectDay(day)
                            onSelectSubTab(0)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SubTabBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val tabs = listOf("Ibadah & Progres", "Imsakiyah 30 Hari")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(scheme.surfaceVariant)
            .padding(3.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        tabs.forEachIndexed { index, label ->
            val selected = selectedIndex == index
            val fill by animateColorAsState(
                targetValue = if (selected) scheme.primary else Color.Transparent,
                animationSpec = tween(180),
                label = "subTabFill"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(fill)
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        onClick = { onSelect(index) }
                    )
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = TextStyle(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RamadanIbadahTab(
    uiState: RamadanUiState,
    onSelectDay: (Int) -> Unit,
    onSetFastingStatus: (Int, FastingStatus) -> Unit,
    onTogglePrayer: (Int, String) -> Unit,
    onToggleTarawih: (Int) -> Unit,
    onToggleQuran: (Int) -> Unit,
    onToggleSahur: (Int) -> Unit,
    onToggleDhikrCharity: (Int) -> Unit,
    onOpenQuranTab: () -> Unit,
    onUpdateSahur: (Boolean, Int, Boolean) -> Unit,
    onSahurAudioSelected: (String?, String) -> Unit,
    onUpdateImsak: (Boolean, Boolean) -> Unit,
    onImsakAudioSelected: (String?, String) -> Unit,
    onUpdateIftar: (Boolean, Int, Boolean) -> Unit,
    onIftarAudioSelected: (String?, String) -> Unit,
    onTestReminder: (String) -> Unit,
    onStopReminder: () -> Unit
) {
    val selectedDaySchedule = uiState.imsakiyah.getOrNull(uiState.selectedDay - 1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. GitHub-style 30-Day Contribution Grid
        ContributionGridCard(
            uiState = uiState,
            onSelectDay = onSelectDay
        )

        // 2. Daily Ibadah Checklist for Selected Day
        DailyChecklistCard(
            dayLog = uiState.selectedLog,
            daySchedule = selectedDaySchedule,
            isCurrentDay = uiState.context.isActualRamadan && uiState.selectedDay == uiState.context.currentDay,
            onSetFastingStatus = { status -> onSetFastingStatus(uiState.selectedDay, status) },
            onTogglePrayer = { prayer -> onTogglePrayer(uiState.selectedDay, prayer) },
            onToggleTarawih = { onToggleTarawih(uiState.selectedDay) },
            onToggleQuran = { onToggleQuran(uiState.selectedDay) },
            onToggleSahur = { onToggleSahur(uiState.selectedDay) },
            onToggleDhikrCharity = { onToggleDhikrCharity(uiState.selectedDay) },
            onOpenQuranTab = onOpenQuranTab
        )

        // 3. Pengingat Ramadhan (Sahur, Imsak, Jelang Berbuka)
        RamadanAlarmsCard(
            config = uiState.config,
            onUpdateSahur = onUpdateSahur,
            onSahurAudioSelected = onSahurAudioSelected,
            onUpdateImsak = onUpdateImsak,
            onImsakAudioSelected = onImsakAudioSelected,
            onUpdateIftar = onUpdateIftar,
            onIftarAudioSelected = onIftarAudioSelected,
            onTestReminder = onTestReminder,
            onStopReminder = onStopReminder
        )

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ContributionGridCard(
    uiState: RamadanUiState,
    onSelectDay: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val phases = listOf(
        Triple("1–10 · Rahmat", 1, 10),
        Triple("11–20 · Maghfirah", 11, 20),
        Triple("21–30 · Pembebasan", 21, 30)
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Kontribusi 30 Hari",
                        style = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface
                    )
                    Text(
                        text = "${uiState.activeDaysCount} dari 30 hari tercatat · ${uiState.fastingDaysCount} puasa",
                        style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = "tnum"),
                        color = scheme.onSurfaceVariant
                    )
                }

                if (uiState.qadhaDaysCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = scheme.secondary.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "Qadha ${uiState.qadhaDaysCount}",
                            style = TextStyle(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = scheme.brassText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            phases.forEach { (phaseLabel, startDay, endDay) ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = phaseLabel,
                        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                        color = scheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (day in startDay..endDay) {
                            val log = uiState.logsByDay[day]
                            val level = log?.contributionLevel ?: 0
                            val isExcused = log?.fastingStatus == FastingStatus.EXCUSED
                            val isSelected = uiState.selectedDay == day
                            val isToday = uiState.context.isActualRamadan && uiState.context.currentDay == day
                            val isOddLastTen = day >= 21 && day % 2 == 1

                            ContributionCell(
                                day = day,
                                level = level,
                                isExcused = isExcused,
                                isSelected = isSelected,
                                isToday = isToday,
                                isOddLastTen = isOddLastTen,
                                onClick = { onSelectDay(day) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = scheme.outline.copy(alpha = 0.5f))

            // Legend row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Sedikit",
                        style = TextStyle(fontSize = 11.sp),
                        color = scheme.onSurfaceVariant
                    )
                    (0..4).forEach { lvl ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(contributionColor(lvl, isExcused = false))
                        )
                    }
                    Text(
                        text = "Penuh",
                        style = TextStyle(fontSize = 11.sp),
                        color = scheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(scheme.secondary, CircleShape)
                    )
                    Text(
                        text = "Malam ganjil",
                        style = TextStyle(fontSize = 11.sp),
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ContributionCell(
    day: Int,
    level: Int,
    isExcused: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    isOddLastTen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val bgColor = contributionColor(level, isExcused)
    val textColor = when {
        level >= 3 -> scheme.onPrimary
        level == 0 && isExcused -> scheme.brassText
        level > 0 -> scheme.onSurface
        else -> scheme.onSurfaceVariant
    }
    val borderColor = when {
        isSelected -> scheme.secondary
        isToday -> scheme.primary
        else -> Color.Transparent
    }
    val borderWidth = if (isSelected) 2.dp else if (isToday) 1.5.dp else 0.dp

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .then(
                if (borderWidth > 0.dp) {
                    Modifier.border(borderWidth, borderColor, RoundedCornerShape(6.dp))
                } else {
                    Modifier
                }
            )
            .clickable(role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = "Ramadhan hari ke-$day, tingkat kontribusi $level dari 4"
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$day",
            style = TextStyle(
                fontSize = 11.sp,
                fontWeight = if (isSelected || level >= 3) FontWeight.Bold else FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = textColor
        )
        if (isOddLastTen) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(4.dp)
                    .background(scheme.secondary, CircleShape)
            )
        }
    }
}

@Composable
private fun contributionColor(level: Int, isExcused: Boolean): Color {
    val scheme = MaterialTheme.colorScheme
    return when {
        level == 0 && isExcused -> scheme.secondary.copy(alpha = 0.22f)
        level == 0 -> scheme.surfaceVariant
        level == 1 -> scheme.primary.copy(alpha = 0.22f)
        level == 2 -> scheme.primary.copy(alpha = 0.45f)
        level == 3 -> scheme.primary.copy(alpha = 0.72f)
        else -> scheme.primary
    }
}

@Composable
private fun DailyChecklistCard(
    dayLog: RamadanDayLog,
    daySchedule: RamadanDaySchedule?,
    isCurrentDay: Boolean,
    onSetFastingStatus: (FastingStatus) -> Unit,
    onTogglePrayer: (String) -> Unit,
    onToggleTarawih: () -> Unit,
    onToggleQuran: () -> Unit,
    onToggleSahur: () -> Unit,
    onToggleDhikrCharity: () -> Unit,
    onOpenQuranTab: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val prayers = listOf(
        "Subuh" to dayLog.fajrDone,
        "Dzuhur" to dayLog.dhuhrDone,
        "Ashar" to dayLog.asrDone,
        "Maghrib" to dayLog.maghribDone,
        "Isya" to dayLog.ishaDone
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Ramadhan Hari ke-${dayLog.ramadanDay}",
                            style = TextStyle(
                                fontSize = 16.sp,
                                lineHeight = 22.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = scheme.onSurface
                        )
                        if (isCurrentDay) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = scheme.secondaryContainer
                            ) {
                                Text(
                                    text = "HARI INI",
                                    style = MaterialTheme.typography.badge,
                                    color = scheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (daySchedule != null) {
                        Text(
                            text = "${daySchedule.dayOfWeekShort}, ${daySchedule.gregorianShort}",
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = scheme.secondaryContainer
                ) {
                    Text(
                        text = "${dayLog.completedItems}/${dayLog.totalItems}",
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = scheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (daySchedule != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = scheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MiniTimeReadout("Imsak", daySchedule.imsak)
                        MiniTimeReadout("Subuh", daySchedule.fajr)
                        MiniTimeReadout("Maghrib", daySchedule.maghrib, highlight = true)
                    }
                }
            }

            // 1. Puasa (3 options)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Status Puasa",
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(scheme.surfaceVariant)
                        .padding(3.dp)
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    listOf(
                        FastingStatus.FASTING,
                        FastingStatus.EXCUSED,
                        FastingStatus.NONE
                    ).forEach { status ->
                        val selected = dayLog.fastingStatus == status
                        val fill by animateColorAsState(
                            targetValue = when {
                                selected && status == FastingStatus.EXCUSED -> scheme.secondary
                                selected -> scheme.primary
                                else -> Color.Transparent
                            },
                            animationSpec = tween(150),
                            label = "fastingPill"
                        )
                        val textColor = when {
                            selected && status == FastingStatus.EXCUSED -> scheme.onSecondary
                            selected -> scheme.onPrimary
                            else -> scheme.onSurfaceVariant
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(fill)
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { onSetFastingStatus(status) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = status.label,
                                style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                                color = textColor
                            )
                        }
                    }
                }
                if (dayLog.fastingStatus == FastingStatus.EXCUSED) {
                    Text(
                        text = "Hari udzur dicatat otomatis ke hitungan Qadha.",
                        style = TextStyle(fontSize = 12.sp),
                        color = scheme.brassText
                    )
                }
            }

            // 2. Shalat 5 Waktu
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Shalat Wajib",
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface
                    )
                    Text(
                        text = "${dayLog.prayersCompletedCount}/5",
                        style = TextStyle(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = scheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    prayers.forEach { (name, done) ->
                        val fill by animateColorAsState(
                            targetValue = if (done) scheme.primary else scheme.surfaceVariant,
                            animationSpec = tween(150),
                            label = "prayerChip_$name"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(fill)
                                .clickable(role = Role.Checkbox) { onTogglePrayer(name) }
                                .semantics {
                                    contentDescription = "Shalat $name: ${if (done) "selesai" else "belum"}"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = name,
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = if (done) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (done) scheme.onPrimary else scheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = scheme.outline.copy(alpha = 0.5f))

            // 3. Amalan Harian lainnya
            Column {
                IbadahToggleRow(
                    title = "Membaca Al-Quran",
                    subtitle = "Otomatis tercentang saat membaca di tab Al-Quran",
                    checked = dayLog.quranDone,
                    onToggle = onToggleQuran,
                    trailingAction = {
                        TextButton(
                            onClick = onOpenQuranTab,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Baca",
                                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                color = scheme.primary
                            )
                        }
                    }
                )
                HorizontalDivider(color = scheme.outline.copy(alpha = 0.5f))
                IbadahToggleRow(
                    title = "Shalat Tarawih / Witir",
                    subtitle = null,
                    checked = dayLog.tarawihDone,
                    onToggle = onToggleTarawih
                )
                HorizontalDivider(color = scheme.outline.copy(alpha = 0.5f))
                IbadahToggleRow(
                    title = "Makan Sahur",
                    subtitle = null,
                    checked = dayLog.sahurDone,
                    onToggle = onToggleSahur
                )
                HorizontalDivider(color = scheme.outline.copy(alpha = 0.5f))
                IbadahToggleRow(
                    title = "Dzikir / Sedekah",
                    subtitle = null,
                    checked = dayLog.dhikrCharityDone,
                    onToggle = onToggleDhikrCharity
                )
            }
        }
    }
}

@Composable
private fun MiniTimeReadout(label: String, time: String, highlight: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(fontSize = 11.sp),
            color = scheme.onSurfaceVariant
        )
        Text(
            text = time,
            style = TextStyle(
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = if (highlight) scheme.primary else scheme.onSurface
        )
    }
}

@Composable
private fun IbadahToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onToggle: () -> Unit,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = if (checked) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (checked) scheme.primary else scheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = TextStyle(
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = scheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = TextStyle(fontSize = 11.sp, lineHeight = 15.sp),
                    color = scheme.onSurfaceVariant
                )
            }
        }
        trailingAction?.invoke()
    }
}

@Composable
private fun RamadanAlarmsCard(
    config: RamadanConfig,
    onUpdateSahur: (Boolean, Int, Boolean) -> Unit,
    onSahurAudioSelected: (String?, String) -> Unit,
    onUpdateImsak: (Boolean, Boolean) -> Unit,
    onImsakAudioSelected: (String?, String) -> Unit,
    onUpdateIftar: (Boolean, Int, Boolean) -> Unit,
    onIftarAudioSelected: (String?, String) -> Unit,
    onTestReminder: (String) -> Unit,
    onStopReminder: () -> Unit
) {
    val context = LocalContext.current
    val scheme = MaterialTheme.colorScheme

    val sahurAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            persistAudioUri(context, uri)
            onSahurAudioSelected(uri.toString(), getDisplayName(context, uri) ?: "Audio Sahur Kustom")
        }
    }

    val imsakAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            persistAudioUri(context, uri)
            onImsakAudioSelected(uri.toString(), getDisplayName(context, uri) ?: "Audio Imsak Kustom")
        }
    }

    val iftarAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            persistAudioUri(context, uri)
            onIftarAudioSelected(uri.toString(), getDisplayName(context, uri) ?: "Audio Berbuka Kustom")
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, scheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pengingat Ramadhan",
                        style = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface
                    )
                    Text(
                        text = "Notifikasi default sistem, bisa diganti audio sendiri",
                        style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
                        color = scheme.onSurfaceVariant
                    )
                }

                Surface(
                    onClick = onStopReminder,
                    shape = RoundedCornerShape(10.dp),
                    color = scheme.errorContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = null,
                            tint = scheme.onErrorContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Hentikan",
                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = scheme.onErrorContainer
                        )
                    }
                }
            }

            HorizontalDivider(color = scheme.outline.copy(alpha = 0.5f))

            // 1. Alarm Sahur
            RamadanAlarmBlock(
                title = "Alarm Sahur",
                subtitle = "${config.sahur.minutesBefore} menit sebelum Subuh",
                item = config.sahur,
                minuteOptions = listOf(30, 45, 60, 90),
                onToggleEnabled = { enabled ->
                    onUpdateSahur(enabled, config.sahur.minutesBefore, config.sahur.vibrateOnly)
                },
                onSelectMinutes = { mins ->
                    onUpdateSahur(true, mins, config.sahur.vibrateOnly)
                },
                onToggleVibrateOnly = { vib ->
                    onUpdateSahur(true, config.sahur.minutesBefore, vib)
                },
                onPickAudio = { sahurAudioPicker.launch(arrayOf("audio/*")) },
                onResetAudio = { onSahurAudioSelected(null, "Notifikasi Default Sistem") },
                onTest = { onTestReminder(AdzanAlarmScheduler.RAMADAN_SAHUR_KEY) }
            )

            HorizontalDivider(color = scheme.outline.copy(alpha = 0.5f))

            // 2. Pengingat Imsak
            RamadanAlarmBlock(
                title = "Pengingat Imsak",
                subtitle = "10 menit sebelum Subuh (standar Kemenag)",
                item = config.imsak,
                minuteOptions = emptyList(),
                onToggleEnabled = { enabled ->
                    onUpdateImsak(enabled, config.imsak.vibrateOnly)
                },
                onSelectMinutes = {},
                onToggleVibrateOnly = { vib ->
                    onUpdateImsak(true, vib)
                },
                onPickAudio = { imsakAudioPicker.launch(arrayOf("audio/*")) },
                onResetAudio = { onImsakAudioSelected(null, "Notifikasi Default Sistem") },
                onTest = { onTestReminder(AdzanAlarmScheduler.RAMADAN_IMSAK_KEY) }
            )

            HorizontalDivider(color = scheme.outline.copy(alpha = 0.5f))

            // 3. Pengingat Jelang Berbuka
            RamadanAlarmBlock(
                title = "Jelang Berbuka",
                subtitle = "${config.iftar.minutesBefore} menit sebelum Maghrib",
                item = config.iftar,
                minuteOptions = listOf(5, 10, 15),
                onToggleEnabled = { enabled ->
                    onUpdateIftar(enabled, config.iftar.minutesBefore, config.iftar.vibrateOnly)
                },
                onSelectMinutes = { mins ->
                    onUpdateIftar(true, mins, config.iftar.vibrateOnly)
                },
                onToggleVibrateOnly = { vib ->
                    onUpdateIftar(true, config.iftar.minutesBefore, vib)
                },
                onPickAudio = { iftarAudioPicker.launch(arrayOf("audio/*")) },
                onResetAudio = { onIftarAudioSelected(null, "Notifikasi Default Sistem") },
                onTest = { onTestReminder(AdzanAlarmScheduler.RAMADAN_IFTAR_KEY) }
            )
        }
    }
}

@Composable
private fun RamadanAlarmBlock(
    title: String,
    subtitle: String,
    item: RamadanAlarmItemConfig,
    minuteOptions: List<Int>,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectMinutes: (Int) -> Unit,
    onToggleVibrateOnly: (Boolean) -> Unit,
    onPickAudio: () -> Unit,
    onResetAudio: () -> Unit,
    onTest: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = title,
                    style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
                    color = scheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontFeatureSettings = "tnum"),
                    color = scheme.onSurfaceVariant
                )
            }
            Switch(
                checked = item.enabled,
                onCheckedChange = onToggleEnabled
            )
        }

        if (item.enabled) {
            if (minuteOptions.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(scheme.surfaceVariant)
                        .padding(3.dp)
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    minuteOptions.forEach { mins ->
                        val selected = item.minutesBefore == mins
                        val fill by animateColorAsState(
                            if (selected) scheme.primary else Color.Transparent,
                            label = "mins_$mins"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(fill)
                                .selectable(
                                    selected = selected,
                                    role = Role.RadioButton,
                                    onClick = { onSelectMinutes(mins) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$mins mnt",
                                style = TextStyle(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Mode & Test Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModeChip(
                        label = "Suara",
                        icon = Icons.Filled.NotificationsActive,
                        selected = !item.vibrateOnly,
                        onClick = { onToggleVibrateOnly(false) }
                    )
                    ModeChip(
                        label = "Getar",
                        icon = Icons.Filled.Vibration,
                        selected = item.vibrateOnly,
                        onClick = { onToggleVibrateOnly(true) }
                    )
                }

                Surface(
                    onClick = onTest,
                    shape = RoundedCornerShape(10.dp),
                    color = scheme.surface,
                    border = BorderStroke(1.dp, scheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Tes",
                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                            color = scheme.primary
                        )
                    }
                }
            }

            // Custom audio row (only when Sound mode is active)
            if (!item.vibrateOnly) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(scheme.surfaceVariant.copy(alpha = 0.65f))
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.customAudioName,
                        style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.customAudioUri != null) {
                        IconButton(onClick = onResetAudio, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Restore,
                                contentDescription = "Kembalikan suara default sistem",
                                tint = scheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    TextButton(
                        onClick = onPickAudio,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Ganti",
                            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            color = scheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) scheme.secondaryContainer else scheme.surfaceVariant.copy(alpha = 0.5f),
        border = if (selected) BorderStroke(1.dp, scheme.primary.copy(alpha = 0.45f)) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
                color = if (selected) scheme.primary else scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RamadanImsakiyahTab(
    uiState: RamadanUiState,
    zoneLabel: String,
    onSetHijriOffset: (Int) -> Unit,
    onRowClick: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val offset = uiState.config.hijriOffsetDays

    LaunchedEffect(uiState.context.currentDay, uiState.imsakiyah.size) {
        if (uiState.imsakiyah.isNotEmpty() && uiState.context.isActualRamadan) {
            val target = (uiState.context.currentDay - 1).coerceIn(0, uiState.imsakiyah.lastIndex)
            listState.scrollToItem(target)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Koreksi Awal Ramadhan (Sidang Isbat)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Koreksi Awal Ramadhan",
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
                        color = scheme.onSurface
                    )
                    Text(
                        text = "Sesuaikan dengan hasil Sidang Isbat ($zoneLabel)",
                        style = TextStyle(fontSize = 12.sp),
                        color = scheme.onSurfaceVariant
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = { onSetHijriOffset(offset - 1) },
                        enabled = offset > -2,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceVariant)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Kurangi 1 hari",
                            tint = if (offset > -2) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = when {
                            offset > 0 -> "+$offset hr"
                            offset < 0 -> "$offset hr"
                            else -> "0 hr"
                        },
                        style = TextStyle(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = scheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(44.dp)
                    )
                    IconButton(
                        onClick = { onSetHijriOffset(offset + 1) },
                        enabled = offset < 2,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceVariant)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Tambah 1 hari",
                            tint = if (offset < 2) scheme.onSurface else scheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 30-Day Imsakiyah Table
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Table Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(scheme.surfaceVariant)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TableHeaderCell("Hari", Modifier.weight(1.35f), TextAlign.Start)
                    TableHeaderCell("Imsak", Modifier.weight(1f), TextAlign.Center, highlight = true)
                    TableHeaderCell("Subuh", Modifier.weight(1f), TextAlign.Center)
                    TableHeaderCell("Dzuhur", Modifier.weight(1f), TextAlign.Center)
                    TableHeaderCell("Ashar", Modifier.weight(1f), TextAlign.Center)
                    TableHeaderCell("Maghrib", Modifier.weight(1f), TextAlign.Center, highlight = true)
                    TableHeaderCell("Isya", Modifier.weight(1f), TextAlign.Center)
                }

                HorizontalDivider(color = scheme.outline)

                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.imsakiyah, key = { it.ramadanDay }) { row ->
                        val isToday = uiState.context.isActualRamadan && row.ramadanDay == uiState.context.currentDay
                        val isSelected = row.ramadanDay == uiState.selectedDay
                        val rowBg = when {
                            isToday -> scheme.secondaryContainer.copy(alpha = 0.7f)
                            isSelected -> scheme.secondaryContainer.copy(alpha = 0.35f)
                            row.ramadanDay % 2 == 0 -> scheme.surfaceVariant.copy(alpha = 0.25f)
                            else -> Color.Transparent
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(rowBg)
                                .clickable { onRowClick(row.ramadanDay) }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.35f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "${row.ramadanDay}",
                                        style = TextStyle(
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (isToday) scheme.primary else scheme.onSurface
                                    )
                                    val log = uiState.logsByDay[row.ramadanDay]
                                    if (log != null && log.contributionLevel >= 3) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = scheme.primary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = row.gregorianShort,
                                    style = TextStyle(fontSize = 10.sp, fontFeatureSettings = "tnum"),
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }

                            TableTimeCell(row.imsak, Modifier.weight(1f), color = scheme.brassText, bold = true)
                            TableTimeCell(row.fajr, Modifier.weight(1f), color = scheme.onSurface)
                            TableTimeCell(row.dhuhr, Modifier.weight(1f), color = scheme.onSurfaceVariant)
                            TableTimeCell(row.asr, Modifier.weight(1f), color = scheme.onSurfaceVariant)
                            TableTimeCell(row.maghrib, Modifier.weight(1f), color = scheme.primary, bold = true)
                            TableTimeCell(row.isha, Modifier.weight(1f), color = scheme.onSurfaceVariant)
                        }

                        if (row.ramadanDay < 30) {
                            HorizontalDivider(color = scheme.outline.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(
    text: String,
    modifier: Modifier,
    align: TextAlign,
    highlight: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    Text(
        text = text,
        style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold),
        color = if (highlight) scheme.primary else scheme.onSurfaceVariant,
        textAlign = align,
        maxLines = 1,
        modifier = modifier
    )
}

@Composable
private fun TableTimeCell(
    time: String,
    modifier: Modifier,
    color: Color,
    bold: Boolean = false
) {
    Text(
        text = time,
        style = TextStyle(
            fontSize = 11.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            fontFeatureSettings = "tnum"
        ),
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
    )
}

private fun persistAudioUri(context: Context, uri: Uri) {
    runCatching {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION
        )
    }
}

private fun getDisplayName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (cursor.moveToFirst() && idx >= 0) cursor.getString(idx) else null
        }
    }.getOrNull()
}
