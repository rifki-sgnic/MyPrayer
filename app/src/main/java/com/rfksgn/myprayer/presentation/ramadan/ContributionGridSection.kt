package com.rfksgn.myprayer.presentation.ramadan

import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.rfksgn.myprayer.domain.model.FastingStatus
import com.rfksgn.myprayer.domain.model.RamadanDayLog
import com.rfksgn.myprayer.ui.theme.Tnum
import com.rfksgn.myprayer.ui.theme.brassText
import kotlin.math.roundToInt

private val CellShape = RoundedCornerShape(6.dp)
private val CellGap = 6.dp
private val RingInset = 3.dp

/**
 * "30 hari": three rows of ten, one per phase. One cypress ring marks the selected day and glides to a new
 * cell (240ms, strong ease-out) rather than jumping, so a day change answers itself without anything else
 * moving. Today is the brass bar under the number; the odd nights of the last ten carry a brass dot.
 * ponytail: ~26dp cells on a 360dp phone, under the 48dp target; the day header's chevrons are the
 * full-size way to change day.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RamadanLedger(
    uiState: RamadanUiState,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val density = LocalDensity.current
    val phases = listOf(Triple("Rahmat", 1, 10), Triple("Maghfirah", 11, 20), Triple("Pembebasan", 21, 30))
    val rowTops = remember { mutableStateListOf(-1f, -1f, -1f) }
    var rowWidth by remember { mutableStateOf(0) }
    val today = if (uiState.context.isActualRamadan) uiState.context.currentDay else -1

    Column(modifier) {
        SectionTitle(
            text = "30 hari",
            trailing = buildString {
                append("${uiState.activeDaysCount} hari tercatat")
                if (uiState.qadhaDaysCount > 0) append(" · Qadha ${uiState.qadhaDaysCount}")
            }
        )

        Box(Modifier.selectableGroup()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                phases.forEachIndexed { index, (name, start, end) ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(text = "$name · $start–$end", style = type.labelSmall, color = scheme.onSurfaceVariant)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .onPlaced {
                                    // Row's y inside the grid: the phase column's y plus the label above it
                                    rowTops[index] = it.parentLayoutCoordinates?.positionInParent()?.y?.plus(it.positionInParent().y) ?: -1f
                                    rowWidth = it.size.width
                                },
                            horizontalArrangement = Arrangement.spacedBy(CellGap)
                        ) {
                            for (day in start..end) {
                                LedgerCell(
                                    day = day,
                                    log = uiState.logsByDay[day],
                                    isSelected = uiState.selectedDay == day,
                                    isToday = today == day,
                                    isOddLastTen = day >= 21 && day % 2 == 1,
                                    onClick = { onSelectDay(day) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            val row = (uiState.selectedDay - 1) / 10
            val col = (uiState.selectedDay - 1) % 10
            if (rowWidth > 0 && rowTops[row] >= 0f) {
                val gap = with(density) { CellGap.toPx() }
                val inset = with(density) { RingInset.toPx() }
                val cell = (rowWidth - gap * 9) / 10
                val target = IntOffset(
                    (col * (cell + gap) - inset).roundToInt(),
                    (rowTops[row] - inset).roundToInt()
                )
                val ringOffset by animateIntOffsetAsState(target, tween(240, easing = TravelEasing), label = "dayRing")
                val ringSize = with(density) { (cell + inset * 2).toDp() }
                Box(
                    Modifier
                        .offset { ringOffset }
                        .size(ringSize)
                        .border(2.dp, scheme.primary, RoundedCornerShape(9.dp))
                )
            }
        }

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "Sedikit", style = type.labelSmall, color = scheme.onSurfaceVariant)
                (0..4).forEach { lvl ->
                    Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(contributionColor(lvl, isExcused = false)))
                }
                Text(text = "Penuh", style = type.labelSmall, color = scheme.onSurfaceVariant)
            }
            if (today > 0) {
                LegendMark("Hari ini") { Box(Modifier.size(width = 10.dp, height = 2.dp).background(scheme.secondary, CircleShape)) }
            }
            LegendMark("Malam ganjil") { Box(Modifier.size(4.dp).background(scheme.secondary, CircleShape)) }
        }
    }
}

@Composable
private fun LegendMark(label: String, mark: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        mark()
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun LedgerCell(
    day: Int,
    log: RamadanDayLog?,
    isSelected: Boolean,
    isToday: Boolean,
    isOddLastTen: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val level = log?.contributionLevel ?: 0
    val isExcused = log?.fastingStatus == FastingStatus.EXCUSED
    val textColor = when {
        level >= 3 -> scheme.onPrimary
        level == 0 && isExcused -> scheme.brassText
        else -> scheme.onSurface
    }
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    val state = buildList {
        if (isToday) add("hari ini")
        if (isExcused) add("udzur")
        if (isOddLastTen) add("malam ganjil")
        val done = log?.completedItems ?: 0
        add(if (log != null && done > 0) "$done dari ${log.totalItems} ibadah" else "belum dicatat")
    }.joinToString(", ")

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CellShape)
            .background(contributionColor(level, isExcused))
            .selectable(selected = isSelected, interactionSource = interaction, indication = ripple(), onClick = onClick)
            .semantics {
                contentDescription = "Hari ke-$day"
                stateDescription = state
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$day",
            style = MaterialTheme.typography.labelSmall.merge(Tnum),
            fontWeight = if (isSelected || isToday || level >= 3) FontWeight.Bold else FontWeight.Medium,
            color = textColor
        )
        if (isOddLastTen) {
            Box(Modifier.align(Alignment.TopEnd).padding(3.dp).size(4.dp).background(scheme.secondary, CircleShape))
        }
        if (isToday) {
            Box(Modifier.fillMaxSize().padding(bottom = 3.dp), contentAlignment = Alignment.BottomCenter) {
                Box(Modifier.size(width = 10.dp, height = 2.dp).background(scheme.secondary, CircleShape))
            }
        }
    }
}

/** A day's fill: Sand when empty, then cypress at 30 / 52 / 76 / 100%; brass at 22% for an excused day. */
@Composable
internal fun contributionColor(level: Int, isExcused: Boolean): Color {
    val scheme = MaterialTheme.colorScheme
    return when {
        level == 0 && isExcused -> scheme.secondary.copy(alpha = 0.22f)
        level == 0 -> scheme.surfaceVariant
        level == 1 -> scheme.primary.copy(alpha = 0.30f)
        level == 2 -> scheme.primary.copy(alpha = 0.52f)
        level == 3 -> scheme.primary.copy(alpha = 0.76f)
        else -> scheme.primary
    }
}
