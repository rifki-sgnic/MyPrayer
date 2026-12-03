package com.rfksgn.myprayer.presentation.ramadan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rfksgn.myprayer.domain.model.FastingStatus
import com.rfksgn.myprayer.ui.theme.brassText

@Composable
internal fun ContributionGridCard(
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
