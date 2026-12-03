package com.rfksgn.myprayer.presentation.ramadan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rfksgn.myprayer.ui.theme.brassText

@Composable
internal fun RamadanImsakiyahTab(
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

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = scheme.surface,
            border = BorderStroke(1.dp, scheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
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
