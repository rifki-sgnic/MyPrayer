package com.rfksgn.myprayer.presentation.ramadan

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rfksgn.myprayer.domain.model.FastingStatus
import com.rfksgn.myprayer.domain.model.RamadanAlarmItemConfig
import com.rfksgn.myprayer.domain.model.RamadanConfig
import com.rfksgn.myprayer.domain.model.RamadanDayLog
import com.rfksgn.myprayer.domain.model.RamadanDaySchedule
import com.rfksgn.myprayer.ui.theme.Tnum
import com.rfksgn.myprayer.ui.theme.badge
import com.rfksgn.myprayer.ui.theme.brassText
import java.time.LocalTime

/** The three Ramadan reminders, as the timeline and the sheet name them. */
internal enum class ReminderKey(val title: String, val lead: String, val minuteOptions: List<Int>, val anchor: String) {
    SAHUR("Alarm Sahur", "Alarm", listOf(30, 45, 60, 90), "Subuh"),
    IMSAK("Pengingat Imsak", "Pengingat", emptyList(), "Subuh"),
    IFTAR("Jelang Berbuka", "Pengingat", listOf(5, 10, 15), "Maghrib");

    fun item(config: RamadanConfig): RamadanAlarmItemConfig = when (this) {
        SAHUR -> config.sahur
        IMSAK -> config.imsak
        IFTAR -> config.iftar
    }

    /** Imsak is fixed at 10 minutes before Subuh (Kemenag). */
    fun minutes(config: RamadanConfig): Int = if (this == IMSAK) 10 else item(config).minutesBefore

    /** When it rings on [day], in seconds after midnight. */
    fun ringsAt(config: RamadanConfig, day: RamadanDaySchedule): Int =
        (if (this == IFTAR) day.maghrib else day.fajr).toSecondOfDay() - minutes(config) * 60

    /** "Alarm · 30 mnt · Suara", or "Alarm nonaktif". */
    fun summary(config: RamadanConfig): String {
        val item = item(config)
        if (!item.enabled) return "$lead nonaktif"
        val mode = if (item.vibrateOnly) "Getar" else "Suara"
        return if (this == IMSAK) "$lead · $mode" else "$lead · ${item.minutesBefore} mnt · $mode"
    }
}

/** "HH:mm" to seconds after midnight. */
internal fun String.toSecondOfDay(): Int =
    split(":").let { (h, m) -> h.toInt() * 3600 + m.toInt() * 60 }

internal fun hhmm(secondOfDay: Int): String {
    val s = Math.floorMod(secondOfDay, 86_400)
    return "%02d:%02d".format(s / 3600, s % 3600 / 60)
}

/** Day header, then Status puasa with its Qadha note. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DayHeader(
    dayLog: RamadanDayLog,
    daySchedule: RamadanDaySchedule?,
    isToday: Boolean,
    onSelectDay: (Int) -> Unit,
    onSetFastingStatus: (FastingStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val day = dayLog.ramadanDay
    val complete = dayLog.completedItems == dayLog.totalItems

    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Ramadhan hari ke-$day",
                        style = type.titleMedium.merge(Tnum),
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (isToday) {
                        Surface(shape = RoundedCornerShape(6.dp), color = scheme.secondaryContainer) {
                            Text(
                                text = "HARI INI",
                                style = type.badge,
                                color = scheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                val countColor by animateColorAsState(
                    if (complete) scheme.primary else scheme.onSurfaceVariant, tween(200), label = "countColor"
                )
                Text(
                    text = buildString {
                        if (daySchedule != null) append("${daySchedule.dayOfWeekShort}, ${daySchedule.gregorianShort} · ")
                        append(if (complete) "Lengkap, ${dayLog.completedItems} dari ${dayLog.totalItems} ibadah" else "${dayLog.completedItems} dari ${dayLog.totalItems} ibadah")
                    },
                    style = type.labelMedium.merge(Tnum),
                    color = countColor
                )
            }
            // The full-size way to change day; the ledger cells are under 48dp
            IconButton(onClick = { onSelectDay(day - 1) }, enabled = day > 1) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Hari sebelumnya")
            }
            IconButton(onClick = { onSelectDay(day + 1) }, enabled = day < 30) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Hari berikutnya")
            }
        }

        Spacer(Modifier.height(20.dp))
        Text(
            text = "Status puasa",
            style = type.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onSurface,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        ChoiceRow(
            options = listOf(FastingStatus.FASTING, FastingStatus.EXCUSED, FastingStatus.NONE),
            selected = dayLog.fastingStatus,
            label = { it.label },
            onSelect = onSetFastingStatus
        )
        AnimatedVisibility(
            visible = dayLog.fastingStatus == FastingStatus.EXCUSED,
            enter = RevealEnter,
            exit = RevealExit
        ) {
            Text(
                text = "Hari udzur dicatat otomatis ke hitungan Qadha.",
                style = type.bodySmall,
                color = scheme.brassText,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

private class Moment(
    val name: String,
    val second: Int,
    val timeLabel: String,
    val timeColor: Color,
    val note: String? = null,
    val checked: Boolean? = null,
    val checkLabel: String = name,
    val onToggle: () -> Unit = {},
    val reminder: ReminderKey? = null
)

private val AxisColumn = 30.dp
private val LineHeight = 48.dp

/**
 * The fasting day as one rail, Sahur to Tarawih. Each moment carries its own check, and Sahur, Imsak and
 * Maghrib carry their reminder. Passed nodes fill in cypress; on today a brass dot stands at the current time
 * between them. The rail, nodes and dot are drawn behind the rows and read the clock in the draw phase only.
 */
@Composable
internal fun DayTimeline(
    schedule: RamadanDaySchedule,
    dayLog: RamadanDayLog,
    config: RamadanConfig,
    isToday: Boolean,
    isPastDay: Boolean,
    now: State<LocalTime>,
    onTogglePrayer: (String) -> Unit,
    onToggleSahur: () -> Unit,
    onToggleTarawih: () -> Unit,
    onOpenReminder: (ReminderKey) -> Unit,
    onSetReminderEnabled: (ReminderKey, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val muted = scheme.onSurfaceVariant
    fun prayer(name: String, time: String, done: Boolean, color: Color = muted, note: String? = null, reminder: ReminderKey? = null) =
        Moment(name, time.toSecondOfDay(), time, color, note, done, "Shalat $name", { onTogglePrayer(name) }, reminder)

    val sahurAt = ReminderKey.SAHUR.ringsAt(config, schedule)
    val moments = listOf(
        Moment("Makan sahur", sahurAt, hhmm(sahurAt), muted, checked = dayLog.sahurDone, onToggle = onToggleSahur, reminder = ReminderKey.SAHUR),
        Moment("Imsak", schedule.imsak.toSecondOfDay(), schedule.imsak, scheme.brassText, reminder = ReminderKey.IMSAK),
        prayer("Subuh", schedule.fajr, dayLog.fajrDone),
        prayer("Dzuhur", schedule.dhuhr, dayLog.dhuhrDone),
        prayer("Ashar", schedule.asr, dayLog.asrDone),
        prayer("Maghrib", schedule.maghrib, dayLog.maghribDone, scheme.primary, note = "Berbuka", reminder = ReminderKey.IFTAR),
        prayer("Isya", schedule.isha, dayLog.ishaDone),
        Moment("Tarawih / Witir", schedule.isha.toSecondOfDay() + 1800, "Malam", muted, checked = dayLog.tarawihDone, onToggle = onToggleTarawih)
    )
    // Wide enough for "Malam" and a time at large font scales
    val timeColumn = (48f * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp
    val tops = remember { mutableStateListOf<Float>().apply { repeat(8) { add(-1f) } } }
    val rail = scheme.outline
    val primary = scheme.primary
    val ring = scheme.onSurfaceVariant
    val ground = scheme.background
    val brass = scheme.secondary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                if (tops.any { it < 0f }) return@drawBehind
                val x = (timeColumn + AxisColumn / 2).toPx()
                val half = (LineHeight / 2).toPx()
                val nodes = tops.map { it + half }
                val first = nodes.first()
                val last = nodes.last()
                val nowSec = now.value.toSecondOfDay()
                val nowY: Float? = if (!isToday) null else {
                    val next = moments.indexOfFirst { it.second > nowSec }
                    when (next) {
                        0 -> first - 20.dp.toPx()
                        -1 -> last + 22.dp.toPx()
                        else -> {
                            val a = moments[next - 1].second
                            val b = moments[next].second
                            nodes[next - 1] + (nodes[next] - nodes[next - 1]) * (nowSec - a).toFloat() / (b - a)
                        }
                    }
                }
                val stroke = 2.dp.toPx()
                drawLine(rail, Offset(x, first), Offset(x, last), stroke, StrokeCap.Round)
                val fillTo = if (isPastDay) last else nowY?.coerceIn(first, last)
                if (fillTo != null && fillTo > first) drawLine(primary, Offset(x, first), Offset(x, fillTo), stroke, StrokeCap.Round)
                moments.forEachIndexed { i, m ->
                    val c = Offset(x, nodes[i])
                    if (isPastDay || (isToday && m.second <= nowSec)) {
                        drawCircle(primary, radius = 5.dp.toPx(), center = c)
                    } else {
                        drawCircle(ground, radius = 5.dp.toPx(), center = c)
                        drawCircle(ring, radius = 4.dp.toPx(), center = c, style = Stroke(stroke))
                    }
                }
                if (nowY != null) {
                    val c = Offset(x, nowY)
                    drawCircle(brass.copy(alpha = 0.09f), radius = 15.dp.toPx(), center = c)
                    drawCircle(brass.copy(alpha = 0.22f), radius = 10.dp.toPx(), center = c)
                    drawCircle(brass, radius = 6.dp.toPx(), center = c)
                }
            }
    ) {
        moments.forEachIndexed { i, m ->
            Row(Modifier.onPlaced { tops[i] = it.positionInParent().y }) {
                Box(Modifier.width(timeColumn).height(LineHeight), contentAlignment = Alignment.CenterStart) {
                    Text(
                        text = m.timeLabel,
                        style = MaterialTheme.typography.labelLarge.merge(Tnum),
                        // Imsak (brass) and Maghrib (cypress) are the fast's two edges, so they read bold
                        fontWeight = if (m.timeColor != muted) FontWeight.Bold else FontWeight.SemiBold,
                        color = m.timeColor,
                        modifier = Modifier.clearAndSetSemantics { }
                    )
                }
                Spacer(Modifier.width(AxisColumn))
                Column(Modifier.weight(1f).padding(bottom = 6.dp)) {
                    MomentLine(m)
                    m.reminder?.let { key ->
                        ReminderLine(
                            key = key,
                            config = config,
                            onOpen = { onOpenReminder(key) },
                            onSetEnabled = { onSetReminderEnabled(key, it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MomentLine(m: Moment) {
    val scheme = MaterialTheme.colorScheme
    val checked = m.checked
    val base = Modifier
        .fillMaxWidth()
        .heightIn(min = LineHeight)
    Row(
        modifier = if (checked == null) base.semantics(mergeDescendants = true) { contentDescription = "${m.name}, ${m.timeLabel}" }
        else base
            .clip(RoundedCornerShape(10.dp))
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { m.onToggle() })
            .semantics { contentDescription = "${m.checkLabel}, ${m.timeLabel}" },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = m.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (checked == true) FontWeight.SemiBold else FontWeight.Medium,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (m.note != null) {
                Text(
                    text = m.note,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
        if (checked != null) CheckMark(checked, Modifier.padding(horizontal = 14.dp))
    }
}

/** The reminder on its moment: a summary that opens the sheet, and the switch. */
@Composable
private fun ReminderLine(
    key: ReminderKey,
    config: RamadanConfig,
    onOpen: () -> Unit,
    onSetEnabled: (Boolean) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val enabled = key.item(config).enabled
    val interaction = remember { MutableInteractionSource() }
    val press = rememberPressScale(interaction)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.padding(bottom = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .graphicsLayer { scaleX = press; scaleY = press }
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(scheme.surfaceVariant)
                .clickable(interactionSource = interaction, indication = ripple(), onClickLabel = "atur ${key.title}", onClick = onOpen)
                .semantics(mergeDescendants = true) { contentDescription = "${key.title}: ${key.summary(config)}" }
                .padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (enabled) Icons.Filled.Notifications else Icons.Filled.NotificationsOff,
                contentDescription = null,
                tint = if (enabled) scheme.secondary else scheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = key.summary(config),
                style = MaterialTheme.typography.labelMedium.merge(Tnum),
                color = scheme.onSurfaceVariant,
                // Wraps rather than drop the mode (Suara / Getar) at large font scales
                maxLines = 2
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = onSetEnabled,
            colors = reminderSwitchColors(),
            modifier = Modifier.semantics { contentDescription = key.title }
        )
    }
}

/** "Sepanjang hari": the two ibadah that have no moment of their own. */
@Composable
internal fun AllDayList(
    dayLog: RamadanDayLog,
    onToggleQuran: () -> Unit,
    onToggleDhikrCharity: () -> Unit,
    onOpenQuranTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        SectionTitle("Sepanjang hari")
        IbadahToggleRow(
            title = "Membaca Al-Quran",
            subtitle = "Otomatis tercentang saat membaca di tab Al-Quran",
            checked = dayLog.quranDone,
            onToggle = onToggleQuran,
            trailingAction = {
                TextButton(onClick = onOpenQuranTab) {
                    Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(text = "Baca", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
        IbadahToggleRow(title = "Dzikir / Sedekah", subtitle = null, checked = dayLog.dhikrCharityDone, onToggle = onToggleDhikrCharity)
    }
}

@Composable
internal fun SectionTitle(text: String, trailing: String? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium.merge(Tnum),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CheckMark(checked)
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
                    color = scheme.onSurface
                )
                if (subtitle != null) {
                    Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                }
            }
        }
        trailingAction?.invoke()
    }
}

/**
 * The check is the state, so it answers the tap: the circle fills (150ms), then the tick draws itself
 * (260ms, strong ease-out, 70ms late) while the mark settles from 92%. Unchecking is quicker.
 */
@Composable
internal fun CheckMark(checked: Boolean, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (checked) scheme.primary else Color.Transparent, tween(150), label = "checkFill")
    val edge by animateColorAsState(if (checked) scheme.primary else scheme.onSurfaceVariant, tween(150), label = "checkEdge")
    val tick by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = if (checked) tween(260, delayMillis = 70, easing = ResponseEasing) else tween(110),
        label = "checkTick"
    )
    val settle = remember { Animatable(1f) }
    var seen by remember { mutableStateOf(false) }
    LaunchedEffect(checked) {
        if (seen && checked) {
            settle.snapTo(0.92f)
            settle.animateTo(1f, tween(200, easing = ResponseEasing))
        }
        seen = true
    }
    val onPrimary = scheme.onPrimary
    val path = remember { Path() }
    val segment = remember { Path() }
    val measure = remember { PathMeasure() }

    Canvas(
        modifier
            .size(24.dp)
            .graphicsLayer {
                scaleX = settle.value
                scaleY = settle.value
            }
    ) {
        val u = size.width / 24f
        drawCircle(fill, radius = 10f * u)
        drawCircle(edge, radius = 10f * u, style = Stroke(1.75.dp.toPx()))
        if (tick > 0f) {
            path.reset()
            path.moveTo(7.4f * u, 12.4f * u)
            path.relativeLineTo(3.1f * u, 3.1f * u)
            path.relativeLineTo(6.1f * u, -6.6f * u)
            measure.setPath(path, false)
            segment.reset()
            measure.getSegment(0f, measure.length * tick, segment, true)
            drawPath(segment, onPrimary, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** The theme's outline is too faint for an off switch's thumb and edge in dark; Stone keeps "off" legible. */
@Composable
internal fun reminderSwitchColors() = SwitchDefaults.colors(
    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
    uncheckedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant
)
