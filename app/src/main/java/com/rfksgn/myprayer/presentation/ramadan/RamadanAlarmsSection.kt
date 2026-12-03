package com.rfksgn.myprayer.presentation.ramadan

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rfksgn.myprayer.core.alarm.AdzanAlarmScheduler
import com.rfksgn.myprayer.core.media.AudioDocumentHelper
import com.rfksgn.myprayer.domain.model.RamadanAlarmItemConfig
import com.rfksgn.myprayer.domain.model.RamadanConfig

@Composable
internal fun RamadanAlarmsCard(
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
            val (uriStr, name) = AudioDocumentHelper.persistAndResolveName(context, uri, "Audio Sahur Kustom")
            onSahurAudioSelected(uriStr, name)
        }
    }

    val imsakAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val (uriStr, name) = AudioDocumentHelper.persistAndResolveName(context, uri, "Audio Imsak Kustom")
            onImsakAudioSelected(uriStr, name)
        }
    }

    val iftarAudioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val (uriStr, name) = AudioDocumentHelper.persistAndResolveName(context, uri, "Audio Berbuka Kustom")
            onIftarAudioSelected(uriStr, name)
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
    icon: ImageVector,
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
