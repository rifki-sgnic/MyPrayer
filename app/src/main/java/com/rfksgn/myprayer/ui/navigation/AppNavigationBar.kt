package com.rfksgn.myprayer.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.rfksgn.myprayer.EmphasizedEasing
import kotlinx.coroutines.launch

/**
 * A destination's outlined and filled icon, and how it answers a tap: [turn] is a lasting turn in degrees
 * (Setelan's gear gives a quarter turn, which looks the same once it lands), [kick] a push in degrees per second
 * that swings the icon out and lets it settle back (Kiblat's needle). Every icon also dips in size.
 */
private class NavTab(
    val label: String,
    val outlined: ImageVector,
    val filled: ImageVector,
    val turn: Float = 0f,
    val kick: Float = 0f
)

private val navTabs = listOf(
    NavTab("Jadwal", Icons.Outlined.Schedule, Icons.Filled.Schedule),
    NavTab("Kiblat", Icons.Outlined.Explore, Icons.Filled.Explore, kick = -900f),
    NavTab("Al-Quran", Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook),
    NavTab("Setelan", Icons.Outlined.Settings, Icons.Filled.Settings, turn = 90f)
)

@Composable
internal fun AppNavigationBar(
    selectedTab: Int,
    scheme: ColorScheme,
    missingPermissions: Int,
    onSelect: (Int) -> Unit
) {
    // Colours move with the incoming page (75ms delay, 175ms), so bar and page change together
    val spec = tween<Color>(175, delayMillis = 75)
    val surface by animateColorAsState(scheme.surface, spec, label = "navSurface")
    val line by animateColorAsState(scheme.outline, spec, label = "navLine")
    val accent by animateColorAsState(scheme.primary, spec, label = "navAccent")
    val muted by animateColorAsState(scheme.onSurfaceVariant, spec, label = "navMuted")
    val badge by animateColorAsState(scheme.secondary, spec, label = "navBadge")
    // One pulse per tap, reselects included, so every tap is answered
    val pulses = remember { mutableStateListOf(0, 0, 0, 0) }
    // The pointer travels the scale with the 250ms page slide; read only in the draw phase
    val pointerPos by animateFloatAsState(
        selectedTab.toFloat(),
        tween(250, easing = EmphasizedEasing),
        label = "navPointer"
    )

    Column {
        HorizontalDivider(thickness = 1.dp, color = line)
        Row(
            Modifier
                .fillMaxWidth()
                // Read in draw, so the palette change repaints the bar rather than recomposing it
                .drawBehind { drawRect(surface) }
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(68.dp)
                .drawWithCache {
                    val u = 1.dp.toPx()
                    val slot = size.width / navTabs.size
                    val pointer = Path().apply {
                        moveTo(-5 * u, 0f)
                        lineTo(5 * u, 0f)
                        lineTo(0f, 6 * u)
                        close()
                    }
                    onDrawBehind {
                        // The astrolabe scale: a fine tick every 9dp, a longer one under each destination
                        val fine = muted.copy(alpha = 0.3f)
                        var x = 4 * u
                        while (x < size.width) {
                            drawRect(fine, Offset(x, 0f), Size(u, 4 * u))
                            x += 9 * u
                        }
                        val major = muted.copy(alpha = 0.55f)
                        repeat(navTabs.size) {
                            drawRect(major, Offset((it + 0.5f) * slot, 0f), Size(u, 7 * u))
                        }
                        // The pointer: a 36dp bar on the hairline with a small arrowhead under the selected tab
                        val cx = (pointerPos + 0.5f) * slot
                        drawRoundRect(accent, Offset(cx - 18 * u, -u), Size(36 * u, 2 * u), CornerRadius(u))
                        translate(left = cx) { drawPath(pointer, accent) }
                    }
                }
                .selectableGroup()
        ) {
            navTabs.forEachIndexed { index, tab ->
                val selected = selectedTab == index
                val flagged = index == 3 && missingPermissions > 0
                val color by animateColorAsState(if (selected) accent else muted, tween(200), label = "navItem")
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        // The icon's settle and the pointer answer each tap, so no ripple
                        .selectable(
                            selected = selected,
                            onClick = {
                                pulses[index]++
                                onSelect(index)
                            },
                            role = Role.Tab,
                            interactionSource = null,
                            indication = null
                        )
                        .semantics {
                            contentDescription =
                                if (flagged) "${tab.label}, $missingPermissions izin belum aktif" else tab.label
                        }
                        .padding(bottom = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.Bottom),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CompositionLocalProvider(LocalContentColor provides color) {
                        BadgedBox(
                            badge = {
                                // qualified: the item's ColumnScope would otherwise pick ColumnScope.AnimatedVisibility
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = flagged,
                                    enter = scaleIn(initialScale = 0.9f) + fadeIn(tween(150)),
                                    exit = scaleOut(targetScale = 0.9f) + fadeOut(tween(150))
                                ) {
                                    Badge(containerColor = badge)
                                }
                            }
                        ) {
                            NavIcon(tab, selected, pulses[index])
                        }
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.clearAndSetSemantics { }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NavIcon(tab: NavTab, selected: Boolean, pulse: Int) {
    // Each tap pushes from wherever the icon is, never from a jumped-to pose, so a second tap carries on
    // from the first: the size dips about 9% and returns, the turn springs on to its next resting angle.
    val scale = remember { Animatable(1f) }
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(pulse) {
        if (pulse > 0) {
            val settle = spring<Float>(dampingRatio = 0.8f, stiffness = 380f)
            launch { scale.animateTo(1f, settle, initialVelocity = -4f) }
            rotation.animateTo(rotation.targetValue + tab.turn, settle, initialVelocity = tab.kick)
        }
    }
    Crossfade(targetState = selected, animationSpec = tween(150), label = "navIconFill") { filled ->
        Icon(
            imageVector = if (filled) tab.filled else tab.outlined,
            contentDescription = null,
            modifier = Modifier.graphicsLayer {
                rotationZ = rotation.value
                scaleX = scale.value
                scaleY = scale.value
            }
        )
    }
}
