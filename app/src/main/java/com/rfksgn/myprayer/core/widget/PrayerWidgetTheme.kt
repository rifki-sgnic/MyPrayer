package com.rfksgn.myprayer.core.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.glance.color.ColorProvider as dayNightColorProvider
import androidx.glance.color.ColorProviders as GlanceColorProviders
import androidx.glance.material3.ColorProviders as material3ColorProviders
import androidx.glance.unit.ColorProvider
import com.rfksgn.myprayer.data.local.ThemeMode
import com.rfksgn.myprayer.ui.theme.AmberGold
import com.rfksgn.myprayer.ui.theme.BrassInk
import com.rfksgn.myprayer.ui.theme.CrispWhite
import com.rfksgn.myprayer.ui.theme.CypressPrimary
import com.rfksgn.myprayer.ui.theme.DarkColorScheme
import com.rfksgn.myprayer.ui.theme.InkCharcoal
import com.rfksgn.myprayer.ui.theme.JadePrimary
import com.rfksgn.myprayer.ui.theme.LightColorScheme
import com.rfksgn.myprayer.ui.theme.SageMuted
import com.rfksgn.myprayer.ui.theme.StoneMuted

/**
 * Widget palette following DESIGN.md ("The Brand Palette Rule": no Dynamic Color).
 * Honors the in-app [ThemeMode] override (AUTO, LIGHT, DARK).
 */
object PrayerWidgetTheme {

    fun colors(themeMode: ThemeMode): GlanceColorProviders = when (themeMode) {
        ThemeMode.LIGHT -> material3ColorProviders(light = LightColorScheme, dark = LightColorScheme)
        ThemeMode.DARK -> material3ColorProviders(light = DarkColorScheme, dark = DarkColorScheme)
        ThemeMode.AUTO -> material3ColorProviders(light = LightColorScheme, dark = DarkColorScheme)
    }

    fun brassText(themeMode: ThemeMode): ColorProvider = when (themeMode) {
        ThemeMode.LIGHT -> ColorProvider(BrassInk)
        ThemeMode.DARK -> ColorProvider(AmberGold)
        ThemeMode.AUTO -> dayNightColorProvider(day = BrassInk, night = AmberGold)
    }

    fun passedText(themeMode: ThemeMode): ColorProvider {
        val dayPassed = StoneMuted.copy(alpha = 0.78f)
        val nightPassed = SageMuted.copy(alpha = 0.78f)
        return when (themeMode) {
            ThemeMode.LIGHT -> ColorProvider(dayPassed)
            ThemeMode.DARK -> ColorProvider(nightPassed)
            ThemeMode.AUTO -> dayNightColorProvider(day = dayPassed, night = nightPassed)
        }
    }

    fun divider(themeMode: ThemeMode): ColorProvider {
        val dayLine = Color(0xFFE2DDD2).copy(alpha = 0.85f)
        val nightLine = Color(0xFF23332B).copy(alpha = 0.90f)
        return when (themeMode) {
            ThemeMode.LIGHT -> ColorProvider(dayLine)
            ThemeMode.DARK -> ColorProvider(nightLine)
            ThemeMode.AUTO -> dayNightColorProvider(day = dayLine, night = nightLine)
        }
    }

    /**
     * Resolves an explicit ARGB text color for the native Chronometer view when the user overrides
     * the app theme to LIGHT or DARK. Returns null for AUTO so XML night qualifiers resolve natively.
     */
    fun chronometerOverrideArgb(themeMode: ThemeMode): Int? = when (themeMode) {
        ThemeMode.LIGHT -> CypressPrimary.toArgb()
        ThemeMode.DARK -> JadePrimary.toArgb()
        ThemeMode.AUTO -> null
    }

    fun isDarkResolved(context: Context, themeMode: ThemeMode): Boolean = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.AUTO -> {
            val nightMask = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            nightMask == Configuration.UI_MODE_NIGHT_YES
        }
    }

    fun primaryInkArgb(isDark: Boolean): Int =
        if (isDark) CrispWhite.toArgb() else InkCharcoal.toArgb()
}
