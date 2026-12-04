package com.rfksgn.myprayer.presentation.ramadan

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rfksgn.myprayer.domain.model.FastingStatus
import com.rfksgn.myprayer.domain.model.RamadanDaySchedule
import com.rfksgn.myprayer.ui.theme.Tnum
import com.rfksgn.myprayer.ui.theme.brassText
import com.rfksgn.myprayer.ui.theme.readout

private val TimeColumns = listOf("Imsak", "Subuh", "Dzuhur", "Ashar", "Maghrib", "Isya")
private val Gutter = 20.dp
private val CellPadding = 8.dp
private val EdgeFade = 24.dp

/** Column widths from the real text at the current font scale; shared by the sticky header and every row. */
@Immutable
internal class ImsakiyahColumns(val day: Dp, val time: Dp)

/**
 * The six time columns share the width when they fit, and keep their measured minimum and scroll sideways
 * together under the pinned day column when they don't (large text, narrow phone), so a time is never clipped.
 */
@Composable
internal fun rememberImsakiyahColumns(): ImsakiyahColumns {
    val type = MaterialTheme.typography
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val screen = LocalConfiguration.current.screenWidthDp.dp
    val header = headerStyle()
    val time = type.readout.copy(fontWeight = FontWeight.Bold)
    val date = type.labelSmall.merge(Tnum)
    return remember(measurer, density, screen, header, time, date) {
        fun widthOf(text: String, style: TextStyle) = measurer.measure(text, style).size.width
        val minTime = maxOf(widthOf("00:00", time), TimeColumns.maxOf { widthOf(it, header) })
        val day = maxOf(widthOf("30 Sep", date), widthOf("Hari", header) + 12)
        with(density) {
            val dayColumn = maxOf(day.toDp() + 8.dp, 48.dp)
            val viewport = screen - Gutter * 2 - CellPadding * 2 - dayColumn
            ImsakiyahColumns(dayColumn, maxOf(minTime.toDp() + 6.dp, viewport / TimeColumns.size))
        }
    }
}

@Composable
private fun headerStyle() = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)

/** The column header, pinned under the tabs while the Imsakiyah tab is open. */
@Composable
internal fun ImsakiyahHeader(columns: ImsakiyahColumns, hScroll: ScrollState) {
    val scheme = MaterialTheme.colorScheme
    val style = headerStyle()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Gutter)
            .padding(top = 8.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(scheme.surfaceVariant)
            .padding(horizontal = CellPadding, vertical = 10.dp)
            .clearAndSetSemantics { },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Hari", style = style, color = scheme.onSurfaceVariant, modifier = Modifier.width(columns.day))
        TimeColumnsRow(hScroll) {
            TimeColumns.forEach { label ->
                Text(
                    text = label,
                    style = style,
                    color = when (label) {
                        "Imsak" -> scheme.brassText
                        "Maghrib" -> scheme.primary
                        else -> scheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.width(columns.time)
                )
            }
        }
    }
}

/** Thirty rows, then the start-of-Ramadan correction. A row's tap opens that day's log on the Hari ini tab. */
internal fun LazyListScope.imsakiyahItems(
    uiState: RamadanUiState,
    columns: ImsakiyahColumns,
    hScroll: ScrollState,
    rowModifier: Modifier,
    onRowClick: (Int) -> Unit,
    onSetHijriOffset: (Int) -> Unit
) {
    items(uiState.imsakiyah, key = { "imsak-${it.ramadanDay}" }) { row ->
        ImsakiyahRow(
            row = row,
            level = uiState.logsByDay[row.ramadanDay]?.contributionLevel ?: 0,
            isExcused = uiState.logsByDay[row.ramadanDay]?.fastingStatus == FastingStatus.EXCUSED,
            isToday = uiState.context.isActualRamadan && row.ramadanDay == uiState.context.currentDay,
            isSelected = row.ramadanDay == uiState.selectedDay,
            columns = columns,
            hScroll = hScroll,
            onClick = { onRowClick(row.ramadanDay) },
            modifier = rowModifier
        )
    }
    item(key = "imsak-correction") {
        Column(rowModifier.padding(horizontal = Gutter).padding(top = 20.dp)) {
            Text(
                text = "Ketuk baris untuk membuka catatan hari itu.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HijriCorrection(uiState.config.hijriOffsetDays, onSetHijriOffset, Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
private fun HijriCorrection(offset: Int, onSetHijriOffset: (Int) -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = "Awal Ramadhan", style = type.titleSmall, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
            Text(text = "Sesuaikan dengan hasil Sidang Isbat", style = type.bodySmall, color = scheme.onSurfaceVariant)
        }
        FilledTonalIconButton(onClick = { onSetHijriOffset(offset - 1) }, enabled = offset > -2) {
            Icon(Icons.Filled.Remove, contentDescription = "Mundurkan awal Ramadhan 1 hari", modifier = Modifier.size(18.dp))
        }
        Text(
            text = if (offset > 0) "+$offset hr" else "$offset hr",
            style = type.labelLarge.merge(Tnum),
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier
                .widthIn(min = 44.dp)
                .semantics {
                    contentDescription = when {
                        offset == 0 -> "Tanpa koreksi"
                        offset > 0 -> "Koreksi maju $offset hari"
                        else -> "Koreksi mundur ${-offset} hari"
                    }
                    liveRegion = LiveRegionMode.Polite
                }
        )
        FilledTonalIconButton(onClick = { onSetHijriOffset(offset + 1) }, enabled = offset < 2) {
            Icon(Icons.Filled.Add, contentDescription = "Majukan awal Ramadhan 1 hari", modifier = Modifier.size(18.dp))
        }
    }
}

/** The six time cells; every row shares [hScroll], so the columns move as one. The cut edge fades. */
@Composable
private fun RowScope.TimeColumnsRow(hScroll: ScrollState, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .weight(1f)
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithContent {
                drawContent()
                if (hScroll.canScrollForward) {
                    drawRect(
                        Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - EdgeFade.toPx(), endX = size.width),
                        blendMode = BlendMode.DstIn
                    )
                }
            }
            .horizontalScroll(hScroll),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

@Composable
private fun ImsakiyahRow(
    row: RamadanDaySchedule,
    level: Int,
    isExcused: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    columns: ImsakiyahColumns,
    hScroll: ScrollState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val timeStyle = type.readout.copy(fontWeight = FontWeight.Bold)
    val rowBg = when {
        isToday -> scheme.secondaryContainer.copy(alpha = 0.75f)
        isSelected -> scheme.secondaryContainer.copy(alpha = 0.4f)
        else -> Color.Transparent
    }
    val description = buildString {
        append("Hari ${row.ramadanDay}, ${row.dayOfWeekShort} ${row.gregorianShort}")
        if (isToday) append(", hari ini")
        append(". Imsak ${row.imsak}, Subuh ${row.fajr}, Dzuhur ${row.dhuhr}, ")
        append("Ashar ${row.asr}, Maghrib ${row.maghrib}, Isya ${row.isha}")
    }

    Column(modifier.padding(horizontal = Gutter)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(rowBg)
                .clickable(onClickLabel = "buka catatan hari ${row.ramadanDay}", onClick = onClick)
                .semantics {
                    contentDescription = description
                    selected = isSelected
                }
                .padding(horizontal = CellPadding, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.width(columns.day).clearAndSetSemantics { }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(text = "${row.ramadanDay}", style = timeStyle, color = if (isToday) scheme.primary else scheme.onSurface)
                    // The day's ledger fill, so the table and the 30-day grid read the same month
                    Box(Modifier.size(7.dp).background(contributionColor(level, isExcused), CircleShape))
                }
                Text(text = row.gregorianShort, style = type.labelSmall.merge(Tnum), color = scheme.onSurfaceVariant, maxLines = 1)
            }
            Row(Modifier.weight(1f).clearAndSetSemantics { }) {
                TimeColumnsRow(hScroll) {
                    TimeCell(row.imsak, columns.time, timeStyle, scheme.brassText)
                    TimeCell(row.fajr, columns.time, timeStyle, scheme.onSurface, bold = false)
                    TimeCell(row.dhuhr, columns.time, timeStyle, scheme.onSurfaceVariant, bold = false)
                    TimeCell(row.asr, columns.time, timeStyle, scheme.onSurfaceVariant, bold = false)
                    TimeCell(row.maghrib, columns.time, timeStyle, scheme.primary)
                    TimeCell(row.isha, columns.time, timeStyle, scheme.onSurfaceVariant, bold = false)
                }
            }
        }
        if (row.ramadanDay < 30) HorizontalDivider(color = scheme.outline.copy(alpha = 0.5f))
    }
}

@Composable
private fun TimeCell(time: String, width: Dp, style: TextStyle, color: Color, bold: Boolean = true) {
    Text(
        text = time,
        style = style,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
        color = color,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier.width(width)
    )
}
