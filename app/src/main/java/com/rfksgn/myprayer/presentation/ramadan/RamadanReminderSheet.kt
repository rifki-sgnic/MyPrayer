package com.rfksgn.myprayer.presentation.ramadan

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Swipe
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.rfksgn.myprayer.core.media.AudioDocumentHelper
import com.rfksgn.myprayer.domain.model.RamadanConfig
import com.rfksgn.myprayer.domain.model.RamadanDaySchedule
import com.rfksgn.myprayer.ui.theme.Tnum
import com.rfksgn.myprayer.ui.theme.brassText
import com.rfksgn.myprayer.ui.theme.prayerSkyColors
import com.rfksgn.myprayer.ui.theme.quietSheet
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** What the sheet can do to one reminder; RamadanScreen builds one per [ReminderKey] from the ViewModel's calls. */
internal class ReminderActions(
    val update: (enabled: Boolean, minutes: Int, vibrateOnly: Boolean) -> Unit,
    val setAudio: (uri: String?, name: String) -> Unit,
    val test: () -> Unit
)


/**
 * One reminder's settings, opened from its moment on the timeline, in two titled groups over a fixed footer.
 * "Kapan berbunyi" leads with the clock time it will ring and what that leaves the user ("20 menit untuk sahur"),
 * then the dawn scale with a bell to drag and the minute keys, each naming its own clock time. "Bunyi" holds
 * Suara / Getar and the audio. The footer tests the reminder and closes. The sheet wears [quietSheet]: one
 * accent, the bell.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun RamadanReminderSheet(
    key: ReminderKey,
    config: RamadanConfig,
    /** The day on screen, so the time matches the timeline row that opened the sheet. */
    day: RamadanDaySchedule?,
    actions: ReminderActions,
    playing: Boolean,
    /** Whether the user has moved the bell this session; until then it rocks once when the sheet opens. */
    scaleLearned: Boolean,
    onScaleLearned: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val base = MaterialTheme.colorScheme
    val dark = base.background.luminance() < 0.5f
    val quiet = remember(base, dark) { base.quietSheet(dark) }
    val item = key.item(config)
    val minutes = key.minutes(config)
    // Hentikan stays while the reminder sounds and returns to Tes when it ends. The tap shows it at once,
    // before the service reports playing; if the service never starts, it falls back to Tes after 3s.
    var pending by remember { mutableStateOf(false) }
    LaunchedEffect(playing) { if (playing) pending = false }
    LaunchedEffect(pending) {
        if (pending) {
            delay(3_000)
            pending = false
        }
    }
    val testing = playing || pending
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val (uriStr, name) = AudioDocumentHelper.persistAndResolveName(context, uri, "Audio ${key.title} Kustom")
            actions.setAudio(uriStr, name)
        }
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val close: () -> Unit = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } }

    // The reminder's own sky, Subuh's dawn or Maghrib's dusk, as a breath at 40% under the handle and title
    val (sky, body) = prayerSkyColors(if (key == ReminderKey.IFTAR) "Maghrib" else "Subuh", dark)
    val wash = lerp(base.surface, sky, 0.4f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = base.surface,
        dragHandle = {
            Box(Modifier.fillMaxWidth().background(wash), contentAlignment = Alignment.Center) {
                BottomSheetDefaults.DragHandle()
            }
        }
    ) {
        MaterialTheme(colorScheme = quiet) {
            val scheme = MaterialTheme.colorScheme
            val type = MaterialTheme.typography
            val surface = scheme.surface
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .drawBehind {
                        drawRect(Brush.verticalGradient(listOf(wash, surface), endY = 200.dp.toPx()), size = Size(size.width, 200.dp.toPx()))
                    }
                    .verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = key.title,
                            style = type.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = if (item.enabled) "Tiap hari selama Ramadhan · ${if (item.vibrateOnly) "Getar" else "Suara"}"
                            else "Nonaktif · tidak akan berbunyi",
                            style = type.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = item.enabled,
                        colors = reminderSwitchColors(),
                        onCheckedChange = {
                            actions.update(it, minutes, item.vibrateOnly)
                            // Silencing closes the sheet, so its undo snackbar is not hidden under the scrim
                            if (!it) close()
                        },
                        modifier = Modifier.semantics { contentDescription = key.title }
                    )
                }

                AnimatedVisibility(visible = item.enabled, enter = RevealEnter, exit = RevealExit) {
                    Column {
                        GroupTitle("Kapan berbunyi")
                        WhenGroup(
                            key = key,
                            config = config,
                            day = day,
                            body = body,
                            testing = testing,
                            scaleLearned = scaleLearned,
                            onScaleLearned = onScaleLearned,
                            onSelect = { actions.update(true, it, item.vibrateOnly) }
                        )

                        HorizontalDivider(color = scheme.outline, modifier = Modifier.padding(top = 28.dp))
                        GroupTitle("Bunyi", top = 20.dp)
                        ChoiceRow(
                            options = listOf(false, true),
                            selected = item.vibrateOnly,
                            label = { if (it) "Getar" else "Suara" },
                            onSelect = { actions.update(true, minutes, it) },
                            idleIcon = { if (it) Icons.Filled.Vibration else Icons.Filled.NotificationsActive },
                            modifier = Modifier.padding(top = 12.dp).fillMaxWidth()
                        )
                        AnimatedVisibility(visible = !item.vibrateOnly, enter = RevealEnter, exit = RevealExit) {
                            AudioRow(
                                name = item.customAudioName,
                                custom = item.customAudioUri != null,
                                onReset = { actions.setAudio(null, "Notifikasi Default Sistem") },
                                onPick = { picker.launch(arrayOf("audio/*")) }
                            )
                        }
                    }
                }
            }

            // Fixed footer: test, and a plain way to finish (changes are already saved as they are made)
            HorizontalDivider(color = scheme.outline)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                TestButton(
                    testing = testing,
                    enabled = item.enabled,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (testing) {
                            pending = false
                            onStop()
                        } else {
                            pending = true
                            actions.test()
                        }
                    }
                )
                FilledTonalButton(
                    onClick = close,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Text(text = "Selesai", style = type.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun GroupTitle(text: String, top: androidx.compose.ui.unit.Dp = 16.dp) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = top).semantics { heading() }
    )
}

/** The reading, the scale and the keys. Imsak is fixed (Kemenag), so it shows the scale still and a note. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WhenGroup(
    key: ReminderKey,
    config: RamadanConfig,
    day: RamadanDaySchedule?,
    body: androidx.compose.ui.graphics.Color,
    testing: Boolean,
    scaleLearned: Boolean,
    onScaleLearned: () -> Unit,
    onSelect: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val options = key.minuteOptions
    val minutes = key.minutes(config)
    val vibrate = key.item(config).vibrateOnly
    val anchor = day?.let { (if (key == ReminderKey.IFTAR) it.maghrib else it.fajr).toSecondOfDay() }
    val imsak = day?.imsak?.toSecondOfDay()
    val ring = day?.let { key.ringsAt(config, it) }
    val gap = when (key) {
        ReminderKey.SAHUR -> "${if (ring != null && imsak != null) (imsak - ring) / 60 else minutes - 10} menit untuk sahur"
        ReminderKey.IMSAK -> "Tepat saat Imsak"
        ReminderKey.IFTAR -> "$minutes menit untuk bersiap"
    }
    val before = "$minutes menit sebelum ${key.anchor}"
    val time = ring?.let { hhmm(it) } ?: "--:--"

    if (options.isNotEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
            Icon(Icons.Filled.Swipe, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(text = "Geser lonceng atau ketuk pilihan.", style = type.bodySmall, color = scheme.onSurfaceVariant)
        }
    }

    // The reading: the time large and light, its meaning beside it. One sentence for screen readers.
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(top = 16.dp)
            .clearAndSetSemantics { contentDescription = "Berbunyi pukul $time, $before, $gap" }
    ) {
        RollingTime(
            text = time,
            style = type.displayLarge.copy(fontSize = 60.sp, lineHeight = 1.em, fontWeight = FontWeight.Light),
            color = scheme.onSurface
        )
        Column {
            Text(text = before, style = type.bodyMedium, color = scheme.onSurfaceVariant)
            Text(text = gap, style = type.bodyMedium, fontWeight = FontWeight.SemiBold, color = scheme.onSurface)
        }
    }

    if (anchor != null) {
        DawnScale(
            options = options,
            minutes = minutes,
            span = if (key == ReminderKey.SAHUR) 100 else 20,
            imsakAt = if (key == ReminderKey.SAHUR && imsak != null) (anchor - imsak) / 60 else null,
            vibrate = vibrate,
            testing = testing,
            body = body,
            scaleLearned = scaleLearned,
            onScaleLearned = onScaleLearned,
            onSelect = onSelect,
            modifier = Modifier.padding(top = 8.dp)
        )
        // The legend under the scale: which way is earlier, and the two fixed marks at its right end
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            if (options.isNotEmpty()) Text("← lebih awal", style = type.labelMedium, color = scheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            if (key == ReminderKey.SAHUR && day != null) {
                Text("Imsak ${day.imsak}", style = type.labelMedium.merge(Tnum), fontWeight = FontWeight.Bold, color = scheme.brassText)
                Spacer(Modifier.width(12.dp))
            }
            Text(
                text = "${key.anchor} ${hhmm(anchor)}",
                style = type.labelMedium.merge(Tnum),
                fontWeight = FontWeight.Bold,
                color = if (key == ReminderKey.IFTAR) scheme.primary else scheme.onSurface
            )
        }
    }

    if (options.isNotEmpty()) {
        MinuteKeys(
            options = options,
            selected = minutes,
            anchor = key.anchor,
            timeFor = { o -> anchor?.let { hhmm(it - o * 60) } },
            onSelect = {
                onScaleLearned()
                onSelect(it)
            }
        )
    } else {
        Row(verticalAlignment = Alignment.Top, modifier = Modifier.padding(top = 16.dp)) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(text = "Jamnya tetap, sesuai standar Kemenag, jadi tidak bisa digeser.", style = type.bodyMedium, color = scheme.onSurfaceVariant)
        }
    }
}

/**
 * The dawn scale: a shallow arc across the full width, earlier on the left, Subuh (or Maghrib) at its right end
 * with the sun. The bell stands at the ring time and travels the arc when the minutes change; dragging it along
 * the arc (or tapping the arc) picks the nearest option, with a tick at each step. Silent to screen readers:
 * the minute keys under it carry the same choice.
 */
@Composable
private fun DawnScale(
    options: List<Int>,
    minutes: Int,
    /** Minutes the arc covers, from its left end to the anchor at its right end. */
    span: Int,
    /** Where Imsak falls, in minutes before the anchor, for its brass mark; null when not shown. */
    imsakAt: Int?,
    vibrate: Boolean,
    testing: Boolean,
    body: androidx.compose.ui.graphics.Color,
    scaleLearned: Boolean,
    onScaleLearned: () -> Unit,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    // Drawn on a 320 × 84 unit plate: a 58° slice of a 316-unit circle centred far below
    val a0 = 90f - Sweep / 2f
    fun angleOf(m: Float) = a0 + Sweep * m / span
    val angle = remember { Animatable(angleOf(minutes.toFloat())) }
    val nudge = remember { Animatable(0f) }
    val swing = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(minutes) }

    var held by remember { mutableStateOf(false) }
    LaunchedEffect(minutes) { sent = minutes }
    LaunchedEffect(minutes, dragging) {
        if (dragging) { held = true; return@LaunchedEffect }
        // Let go: settle onto the chosen time with a slight overshoot; otherwise travel there
        val spec = if (held) spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow) else tween(280, easing = TravelEasing)
        held = false
        angle.animateTo(angleOf(sent.toFloat()), spec)
    }
    // The bell swings once it lands: after a tap, or on letting go of a drag. During a drag the haptic tick
    // marks each step, so the swing waits rather than restarting at every one.
    var first by remember { mutableStateOf(true) }
    var grabbed by remember { mutableStateOf(false) }
    LaunchedEffect(minutes, vibrate, dragging) {
        if (first) { first = false; return@LaunchedEffect }
        if (dragging) { grabbed = true; return@LaunchedEffect }
        if (!grabbed) delay(200)
        grabbed = false
        swing.animateTo(0f, keyframes { durationMillis = 420; -12f at 90; 7f at 200; -3f at 310 })
    }
    // Until the user has moved it once this session, the bell rocks along the arc to show it can
    LaunchedEffect(Unit) {
        if (scaleLearned || options.isEmpty()) return@LaunchedEffect
        delay(520)
        nudge.animateTo(0f, keyframes { durationMillis = 1100; 9f at 275; -6f at 550; 3f at 825 })
    }

    BoxWithConstraints(modifier.fillMaxWidth().aspectRatio(PlateW / PlateH)) {
        val s = constraints.maxWidth / PlateW
        fun point(deg: Float, rad: Float): Offset {
            val r = Math.toRadians(deg.toDouble())
            return Offset((Cx + rad * cos(r)).toFloat() * s, (Cy - rad * sin(r)).toFloat() * s)
        }
        fun angleAt(p: Offset): Float {
            val deg = Math.toDegrees(atan2((Cy - p.y / s).toDouble(), (p.x / s - Cx).toDouble())).toFloat()
            val lo = angleOf(options.min().toFloat()) - 6f
            val hi = angleOf(options.max().toFloat()) + 6f
            return deg.coerceIn(maxOf(a0, lo), minOf(a0 + Sweep, hi))
        }
        fun nearest(deg: Float) = options.minBy { abs(angleOf(it.toFloat()) - deg) }
        fun follow(p: Offset) {
            val deg = angleAt(p)
            scope.launch { angle.snapTo(deg) }
            val n = nearest(deg)
            if (n != sent) {
                sent = n
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                onSelect(n)
            }
        }

        val ink = scheme.onSurface
        val stone = scheme.onSurfaceVariant
        val brass = scheme.secondary
        // The sun steps down at night like the rest of the quiet palette
        val sun = if (scheme.background.luminance() < 0.5f) lerp(body, scheme.surface, 0.3f) else body
        Canvas(
            Modifier
                .fillMaxSize()
                .clearAndSetSemantics { }
                .then(
                    if (options.isEmpty()) Modifier else Modifier
                        .pointerInput(options, span) {
                            detectTapGestures { p ->
                                onScaleLearned()
                                scope.launch { nudge.snapTo(0f) }
                                val n = nearest(angleAt(p))
                                if (n != sent) { sent = n; onSelect(n) }
                            }
                        }
                        .pointerInput(options, span) {
                            // Horizontal only, so a vertical swipe still scrolls the sheet or drags it down
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    // Stop the hint at once, or the bell would sit off the finger while it rocks
                                    scope.launch { nudge.snapTo(0f) }
                                    onScaleLearned()
                                    dragging = true
                                    follow(it)
                                },
                                onHorizontalDrag = { change, _ -> follow(change.position) },
                                onDragEnd = { dragging = false },
                                onDragCancel = { dragging = false }
                            )
                        }
                )
        ) {
            val topLeft = Offset((Cx - R) * s, (Cy - R) * s)
            val arcSize = Size(2 * R * s, 2 * R * s)
            drawArc(
                color = sun.copy(alpha = 0.55f), startAngle = -(a0 + Sweep), sweepAngle = Sweep, useCenter = false,
                topLeft = topLeft, size = arcSize,
                style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 5.dp.toPx())))
            )
            val now = angle.value + nudge.value
            drawArc(
                color = ink.copy(alpha = 0.5f), startAngle = -now, sweepAngle = now - a0, useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
            )
            for (m in 0..span step 5) {
                val big = m in options
                val deg = angleOf(m.toFloat())
                drawLine(
                    stone.copy(alpha = if (big) 0.5f else 0.28f),
                    point(deg, R + if (big) 4f else 6f), point(deg, R + if (big) 13f else 11f), 1.dp.toPx()
                )
            }
            if (imsakAt != null) {
                val deg = angleOf(imsakAt.toFloat())
                drawLine(brass, point(deg, R - 7f), point(deg, R + 13f), 2.dp.toPx(), cap = StrokeCap.Round)
            }
            val end = point(a0, R)
            drawCircle(sun.copy(alpha = 0.08f), 15f * s, end)
            drawCircle(sun.copy(alpha = 0.16f), 10f * s, end)
            drawCircle(sun, 5.5f * s, end)
        }

        // The bell: a 40dp disc with a 4dp surface ring, in a 48dp box; the scale itself takes the touch
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset {
                    val p = point(angle.value + nudge.value, R)
                    IntOffset((p.x - 24.dp.toPx()).roundToInt(), (p.y - 24.dp.toPx()).roundToInt())
                }
                .size(48.dp)
        ) {
            if (testing) PingRing(scheme.primary)
            val lift by animateFloatAsState(
                targetValue = if (dragging) 1.08f else 1f,
                animationSpec = tween(if (dragging) 100 else 160, easing = ResponseEasing),
                label = "bellLift"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer { scaleX = lift; scaleY = lift }
                    .background(scheme.surface, CircleShape)
                    .padding(4.dp)
                    .background(scheme.primary, CircleShape)
            ) {
                Icon(
                    imageVector = if (vibrate) Icons.Filled.Vibration else Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = scheme.onPrimary,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.12f)
                            rotationZ = swing.value
                        }
                )
            }
        }
    }
}

private const val PlateW = 320f
private const val PlateH = 84f
private const val Cx = 160f
private const val Cy = 342f
private const val R = 316f
private const val Sweep = 58f

/** While a test sounds, a ring leaves the bell every 1.1s. */
@Composable
private fun PingRing(color: androidx.compose.ui.graphics.Color) {
    val t = rememberInfiniteTransition(label = "ping")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = ResponseEasing), RepeatMode.Restart), label = "pingP")
    Canvas(Modifier.size(48.dp)) {
        drawCircle(color.copy(alpha = 0.55f * (1f - p)), radius = 20.dp.toPx() * (1f + 1.1f * p), style = Stroke(2.dp.toPx()))
    }
}

/** Minute keys: each names its clock time, so nobody does the sum. Selection is mist, an ink edge and a check. */
@Composable
private fun MinuteKeys(
    options: List<Int>,
    selected: Int,
    anchor: String,
    timeFor: (Int) -> String?,
    onSelect: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 12.dp).fillMaxWidth().selectableGroup()
    ) {
        options.forEach { o ->
            val active = o == selected
            val time = timeFor(o)
            val interaction = remember { MutableInteractionSource() }
            val press = rememberPressScale(interaction)
            val fill by animateColorAsState(if (active) scheme.secondaryContainer else scheme.surface, tween(150), label = "keyFill")
            val edge by animateColorAsState(if (active) scheme.onSurface.copy(alpha = 0.28f) else scheme.outline, tween(150), label = "keyEdge")
            Box(Modifier.weight(1f).graphicsLayer { scaleX = press; scaleY = press }) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(fill)
                        .border(1.dp, edge, RoundedCornerShape(12.dp))
                        .selectable(selected = active, interactionSource = interaction, indication = androidx.compose.material3.ripple(), role = Role.RadioButton) { onSelect(o) }
                        .semantics(mergeDescendants = true) {
                            contentDescription = "$o menit sebelum $anchor" + (time?.let { ", pukul $it" } ?: "")
                        }
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = "$o mnt",
                        style = type.titleMedium.merge(Tnum),
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        color = scheme.onSurface,
                        maxLines = 1
                    )
                    if (time != null) Text(text = time, style = type.labelLarge.merge(Tnum), color = scheme.onSurfaceVariant)
                }
                androidx.compose.animation.AnimatedVisibility(
                    visible = active,
                    enter = scaleIn(tween(200, easing = ResponseEasing), initialScale = 0.9f) + fadeIn(tween(120)),
                    exit = scaleOut(tween(120), targetScale = 0.9f) + fadeOut(tween(90)),
                    modifier = Modifier.align(Alignment.TopEnd).offset(x = 5.dp, y = (-7).dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(22.dp)
                            .background(scheme.surface, CircleShape)
                            .padding(2.dp)
                            .background(scheme.onSurface, CircleShape)
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = scheme.surface, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

/** HH:mm where only the digits that change roll: later times roll up, earlier ones down. */
@Composable
private fun RollingTime(text: String, style: androidx.compose.ui.text.TextStyle, color: androidx.compose.ui.graphics.Color) {
    val previous = remember { arrayOf(text) }
    val later = text > previous[0]
    LaunchedEffect(text) { previous[0] = text }
    Row {
        text.forEachIndexed { i, c ->
            // Odometer order: the rightmost digit, the one that changes most, rolls first
            val wait = (text.lastIndex - i) * 30
            AnimatedContent(
                targetState = c,
                transitionSpec = {
                    val d = if (later) 1 else -1
                    (slideInVertically(tween(300, delayMillis = wait, easing = ResponseEasing)) { it * d * 7 / 10 } +
                        fadeIn(tween(220, delayMillis = wait))) togetherWith
                        (slideOutVertically(tween(260, delayMillis = wait, easing = ResponseEasing)) { -it * d * 7 / 10 } +
                            fadeOut(tween(160, delayMillis = wait))) using SizeTransform(clip = true)
                },
                label = "digit$i"
            ) { ch -> Text(text = ch.toString(), style = style, color = color) }
        }
    }
}

@Composable
private fun AudioRow(name: String, custom: Boolean, onReset: () -> Unit, onPick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Row(
        modifier = Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(scheme.surfaceVariant)
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = "Audio", style = type.labelSmall, color = scheme.onSurfaceVariant)
            Text(
                text = name,
                style = type.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (custom) {
            IconButton(onClick = onReset) {
                Icon(
                    imageVector = Icons.Filled.Restore,
                    contentDescription = "Kembalikan suara default sistem",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        TextButton(onClick = onPick, colors = ButtonDefaults.textButtonColors(contentColor = scheme.onSurface)) {
            Text(text = "Ganti", style = type.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

/** Coba bunyi and Hentikan share one button: the fill crosses to Stop Rose as the label swaps (fade and a short rise). */
@Composable
private fun TestButton(testing: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val container by animateColorAsState(if (testing) scheme.errorContainer else scheme.surface, tween(200), label = "testFill")
    val content by animateColorAsState(if (testing) scheme.onErrorContainer else scheme.onSurface, tween(200), label = "testInk")
    val edge by animateColorAsState(if (testing) scheme.errorContainer else scheme.outline, tween(200), label = "testEdge")
    OutlinedButton(
        onClick = onClick,
        enabled = enabled || testing,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, edge),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = container, contentColor = content),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        AnimatedContent(
            targetState = testing,
            transitionSpec = {
                (fadeIn(tween(200)) + slideInVertically(tween(200, easing = ResponseEasing)) { it / 3 }) togetherWith
                    (fadeOut(tween(120)) + slideOutVertically(tween(160)) { -it / 3 })
            },
            label = "testLabel"
        ) { on ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Icon(if (on) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(text = if (on) "Hentikan" else "Coba bunyi", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
