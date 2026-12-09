package com.rfksgn.myprayer.core.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LocalAppWidgetOptions
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import com.rfksgn.myprayer.MainActivity
import com.rfksgn.myprayer.R

class PrayerScheduleWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = runCatching {
            PrayerWidgetStateLoader(context.applicationContext).load(isPreview = false)
        }.getOrElse {
            PrayerWidgetStateBuilder.previewFallback().copy(isPreview = false)
        }
        provideContent {
            WidgetRoot(state = state, isLockScreenOverride = null)
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val state = runCatching {
            PrayerWidgetStateLoader(context.applicationContext).load(isPreview = true)
        }.getOrElse {
            PrayerWidgetStateBuilder.previewFallback()
        }
        val isLockScreen = widgetCategory == AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD
        provideContent {
            WidgetRoot(state = state, isLockScreenOverride = isLockScreen)
        }
    }
}

@Composable
private fun WidgetRoot(
    state: PrayerWidgetUiState,
    isLockScreenOverride: Boolean?
) {
    val options = LocalAppWidgetOptions.current
    val isLockScreen = isLockScreenOverride ?: (
        options.getInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY, -1) ==
            AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD
    )

    GlanceTheme(colors = PrayerWidgetTheme.colors(state.themeMode)) {
        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .appWidgetBackground()
                .background(GlanceTheme.colors.background)
                .cornerRadius(16.dp)
                .clickable(actionStartActivity<MainActivity>())
        ) {
            FullWidgetContent(state = state, isLockScreen = isLockScreen)
        }
    }
}

@Composable
private fun FullWidgetContent(
    state: PrayerWidgetUiState,
    isLockScreen: Boolean
) {
    val horizontalPad = if (isLockScreen) 12.dp else 14.dp
    val verticalPad = if (isLockScreen) 10.dp else 12.dp

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .padding(horizontal = horizontalPad, vertical = verticalPad)
    ) {
        // Header: Lokasi di kiri, Tanggal Hijriah di kanan
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = state.cityName,
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurfaceVariant,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Text(
                text = state.hijriDate,
                style = TextStyle(
                    color = PrayerWidgetTheme.brassText(state.themeMode),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End
                ),
                maxLines = 1
            )
        }

        // Hero tengah besar: Nama sholat besar di kiri, Jam besar + Pill hitung mundur di kanan
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = "BERIKUTNYA",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = state.nextPrayerDisplayName,
                    style = TextStyle(
                        color = GlanceTheme.colors.onBackground,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
            Spacer(modifier = GlanceModifier.width(8.dp))
            Column(horizontalAlignment = Alignment.Horizontal.End) {
                Text(
                    text = "${state.nextPrayerTime} ${state.zoneLabel}",
                    style = TextStyle(
                        color = GlanceTheme.colors.onBackground,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End
                    ),
                    maxLines = 1
                )
                Spacer(modifier = GlanceModifier.height(3.dp))
                Box(
                    modifier = GlanceModifier
                        .background(GlanceTheme.colors.secondaryContainer)
                        .cornerRadius(8.dp)
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    CountdownBadge(state = state)
                }
            }
        }

        // Garis pemisah tipis
        Box(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(1.dp)
                .background(PrayerWidgetTheme.divider(state.themeMode))
        ) {}

        Spacer(modifier = GlanceModifier.height(8.dp))

        // Baris 5 waktu sholat wajib — lebih besar dan mudah terbaca
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            state.prayers.forEachIndexed { index, item ->
                if (index > 0) {
                    Spacer(modifier = GlanceModifier.width(5.dp))
                }

                val tileBg = if (item.isNext) {
                    GlanceTheme.colors.secondaryContainer
                } else {
                    GlanceTheme.colors.surface
                }

                val nameColor = when {
                    item.isNext -> GlanceTheme.colors.onSecondaryContainer
                    item.isPassed -> PrayerWidgetTheme.passedText(state.themeMode)
                    else -> GlanceTheme.colors.onSurfaceVariant
                }
                val timeColor = when {
                    item.isNext -> GlanceTheme.colors.onSecondaryContainer
                    item.isPassed -> PrayerWidgetTheme.passedText(state.themeMode)
                    else -> GlanceTheme.colors.onSurface
                }

                Column(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .background(tileBg)
                        .cornerRadius(12.dp)
                        .padding(horizontal = 2.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.Horizontal.CenterHorizontally
                ) {
                    Text(
                        text = item.displayName,
                        style = TextStyle(
                            color = nameColor,
                            fontSize = 11.sp,
                            fontWeight = if (item.isNext) FontWeight.Bold else FontWeight.Medium,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(3.dp))
                    Text(
                        text = item.time,
                        style = TextStyle(
                            color = timeColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownBadge(state: PrayerWidgetUiState) {
    val remainingMillis = (state.nextPrayerTimeMillis - System.currentTimeMillis()).coerceAtLeast(0L)
    if (state.isPreview) {
        Text(
            text = formatPreviewRemaining(remainingMillis),
            style = TextStyle(
                color = GlanceTheme.colors.primary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            ),
            maxLines = 1
        )
        return
    }

    val context = LocalContext.current
    val baseElapsedRealtime = SystemClock.elapsedRealtime() + remainingMillis

    val remoteViews = RemoteViews(context.packageName, R.layout.widget_chronometer_hero).apply {
        setChronometerCountDown(R.id.widget_chronometer, true)
        setChronometer(R.id.widget_chronometer, baseElapsedRealtime, "%s lagi", true)
        PrayerWidgetTheme.chronometerOverrideArgb(state.themeMode)?.let { overrideArgb ->
            setTextColor(R.id.widget_chronometer, overrideArgb)
        }
    }
    AndroidRemoteViews(remoteViews = remoteViews)
}

private fun formatPreviewRemaining(remainingMillis: Long): String {
    val totalSeconds = (remainingMillis / 1_000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%02d:%02d:%02d lagi".format(hours, minutes, seconds)
    } else {
        "%02d:%02d lagi".format(minutes, seconds)
    }
}
