package com.rfksgn.myprayer.presentation.ramadan

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rfksgn.myprayer.domain.model.RamadanDaySchedule
import com.rfksgn.myprayer.ui.theme.Tnum
import com.rfksgn.myprayer.ui.theme.brassText
import com.rfksgn.myprayer.ui.theme.subLine
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** "HH:mm" to seconds after midnight. */
internal fun String.toSecondOfDay(): Int =
    split(":").let { (h, m) -> h.toInt() * 3600 + m.toInt() * 60 }

internal fun formatCountdown(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    return "%02d:%02d:%02d".format(s / 3600, s % 3600 / 60, s % 60)
}

/** What the arc counts down to: Imsak before dawn, Berbuka while fasting, tomorrow's Imsak after Maghrib. */
private data class FastPhase(val name: String, val at: String, val secondsLeft: Int, val progress: Float, val tomorrow: Boolean)

private fun phaseAt(now: Int, today: RamadanDaySchedule, tomorrow: RamadanDaySchedule?): FastPhase {
    val imsak = today.imsak.toSecondOfDay()
    val maghrib = today.maghrib.toSecondOfDay()
    return when {
        now < imsak -> FastPhase("Imsak", today.imsak, imsak - now, 0f, tomorrow = false)
        now < maghrib -> FastPhase("Berbuka", today.maghrib, maghrib - now, (now - imsak).toFloat() / (maghrib - imsak), tomorrow = false)
        else -> {
            val next = tomorrow?.imsak ?: today.imsak
            FastPhase("Imsak", next, 86_400 - now + next.toSecondOfDay(), 1f, tomorrow = true)
        }
    }
}

// The arc is drawn on a 320 x 172 unit plate and scales with the width.
private const val PlateW = 320f
private const val PlateH = 172f
private const val ArcCx = 160f
private const val ArcCy = 156f
private const val ArcR = 136f

/**
 * The fasting day as the sun's path: Imsak on the left horizon, Maghrib on the right, the sun at the share of
 * the fast already passed. The target's name sits inside the arc in display type; the countdown sits between
 * the two end times. [body] is the sky's sun colour, so the arc follows the time of day like Jadwal's plate.
 * Recomposes once a second with [now]; the drawing itself only invalidates the canvas.
 */
@Composable
internal fun FastingArcHero(
    today: RamadanDaySchedule,
    tomorrow: RamadanDaySchedule?,
    now: State<LocalTime>,
    body: Color,
    zoneLabel: String,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val phase = phaseAt(now.value.toSecondOfDay(), today, tomorrow)
    val countdown = formatCountdown(phase.secondsLeft)
    val ink = scheme.onSurface

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .semantics(mergeDescendants = true) {
                contentDescription = buildString {
                    append(phase.name)
                    append(if (phase.tomorrow) ", besok pukul " else ", pukul ")
                    // Spoken as a duration that changes once a minute, not a clock reading every second
                    val minutes = (phase.secondsLeft + 59) / 60
                    append("${phase.at} $zoneLabel, ")
                    if (minutes >= 60) append("${minutes / 60} jam ")
                    append("${minutes % 60} menit lagi. ")
                    append("Imsak ${today.imsak}, Maghrib ${today.maghrib}.")
                }
            }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(PlateW / PlateH)
        ) {
            val unit = maxWidth / PlateW
            Canvas(Modifier.matchParentSize().clipToBounds()) {
                val s = size.width / PlateW
                val center = Offset(ArcCx * s, ArcCy * s)
                val r = ArcR * s
                val hairline = 1.dp.toPx()
                for (ring in listOf(34f, 68f, 102f)) {
                    drawCircle(body.copy(alpha = 0.25f), radius = ring * s, center = center, style = Stroke(hairline))
                }
                drawLine(ink.copy(alpha = 0.16f), Offset(0f, center.y), Offset(size.width, center.y), hairline)
                val topLeft = Offset(center.x - r, center.y - r)
                val box = Size(r * 2, r * 2)
                drawArc(
                    color = body.copy(alpha = 0.5f), startAngle = 180f, sweepAngle = 180f, useCenter = false,
                    topLeft = topLeft, size = box,
                    style = Stroke(
                        width = 1.5.dp.toPx(), cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 5.dp.toPx()))
                    )
                )
                // Reading the clock here keeps the per-second redraw in the draw phase
                val progress = phaseAt(now.value.toSecondOfDay(), today, tomorrow).progress
                if (progress > 0f) {
                    drawArc(
                        color = body, startAngle = 180f, sweepAngle = 180f * progress, useCenter = false,
                        topLeft = topLeft, size = box, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                val a = PI * (1 - progress)
                val sun = Offset(center.x + r * cos(a).toFloat(), center.y - r * sin(a).toFloat())
                drawCircle(body.copy(alpha = 0.08f), radius = 17.dp.toPx(), center = sun)
                drawCircle(body.copy(alpha = 0.18f), radius = 11.dp.toPx(), center = sun)
                drawCircle(body, radius = 6.dp.toPx(), center = sun)
            }

            // Inside the arc: the chord at this height is about 77% of the width
            AnimatedContent(
                targetState = phase.name,
                transitionSpec = {
                    (fadeIn(tween(320)) + slideInVertically(tween(320, easing = ResponseEasing)) { it / 8 }) togetherWith
                        fadeOut(tween(120))
                },
                label = "arcName",
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = unit * 98f)
                    .widthIn(max = unit * 236f)
            ) { name ->
                BasicText(
                    text = name,
                    style = type.displayLarge.copy(color = ink, textAlign = TextAlign.Center, fontSize = 52.sp),
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(minFontSize = 32.sp, maxFontSize = 52.sp),
                    modifier = Modifier.semantics { heading() }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ArcEnd("Imsak", today.imsak, scheme.brassText, Alignment.Start)
            Text(
                text = buildAnnotatedString {
                    if (phase.tomorrow) append("besok ")
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = ink, fontSize = 17.sp)) { append(countdown) }
                    append(" lagi")
                },
                style = type.subLine,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .clearAndSetSemantics { }
            )
            ArcEnd("Maghrib", today.maghrib, scheme.primary, Alignment.End)
        }
    }
}

@Composable
private fun ArcEnd(label: String, time: String, color: Color, align: Alignment.Horizontal) {
    Column(horizontalAlignment = align, modifier = Modifier.clearAndSetSemantics { }) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = time,
            style = MaterialTheme.typography.titleSmall.merge(Tnum),
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
