package com.rfksgn.myprayer.presentation.ramadan

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rfksgn.myprayer.domain.model.FastingStatus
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
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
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
        ContributionGridCard(
            uiState = uiState,
            onSelectDay = onSelectDay
        )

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
