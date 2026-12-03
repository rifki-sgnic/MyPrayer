package com.rfksgn.myprayer.core.service

import com.rfksgn.myprayer.core.alarm.AdzanAlarmScheduler
import com.rfksgn.myprayer.data.local.AdzanSettingsStore
import com.rfksgn.myprayer.data.local.CustomAdzanAudio
import com.rfksgn.myprayer.data.local.FridayReminderConfig
import com.rfksgn.myprayer.data.local.RamadanSettingsStore
import com.rfksgn.myprayer.domain.model.RamadanAlarmItemConfig
import com.rfksgn.myprayer.domain.model.RamadanConfig
import com.rfksgn.myprayer.domain.model.ReminderMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderSpecResolverTest {

    private class FakeAdzanStore(
        modes: Map<String, ReminderMode> = emptyMap(),
        audio: CustomAdzanAudio = CustomAdzanAudio(),
        volume: Float = 0.8f
    ) : AdzanSettingsStore {
        override val reminderModesFlow = MutableStateFlow(modes)
        override val customAudioFlow = MutableStateFlow(audio)
        override val adzanVolumeFlow = MutableStateFlow(volume)
        override val fridayReminderFlow: Flow<FridayReminderConfig> = MutableStateFlow(FridayReminderConfig())

        override suspend fun setPrayerReminderMode(prayerName: String, mode: ReminderMode) = Unit
        override suspend fun saveCustomRegularAudio(uriString: String?, fileName: String) = Unit
        override suspend fun saveCustomFajrAudio(uriString: String?, fileName: String) = Unit
        override suspend fun setAdzanVolume(volume: Float) = Unit
        override suspend fun setFridayReminder(enabled: Boolean, minutesBefore: Int) = Unit
    }

    private class FakeRamadanStore(config: RamadanConfig = RamadanConfig()) : RamadanSettingsStore {
        override val configFlow = MutableStateFlow(config)
        override suspend fun setPreviewMode(enabled: Boolean) = Unit
        override suspend fun setHijriOffsetDays(offset: Int) = Unit
        override suspend fun updateSahur(enabled: Boolean, minutesBefore: Int, vibrateOnly: Boolean) = Unit
        override suspend fun setSahurCustomAudio(uriString: String?, fileName: String) = Unit
        override suspend fun updateImsak(enabled: Boolean, vibrateOnly: Boolean) = Unit
        override suspend fun setImsakCustomAudio(uriString: String?, fileName: String) = Unit
        override suspend fun updateIftar(enabled: Boolean, minutesBefore: Int, vibrateOnly: Boolean) = Unit
        override suspend fun setIftarCustomAudio(uriString: String?, fileName: String) = Unit
    }

    private val fakeUris = object : DefaultReminderUriProvider {
        override fun defaultAdzanUriString(isFajr: Boolean): String =
            if (isFajr) "res://adzan_subuh" else "res://adzan_default"

        override fun defaultNotificationUriString(): String = "sys://default_notif"
    }

    @Test
    fun `friday prep rule resolves notification sound and 15s auto-stop`() = runBlocking {
        val resolver = ReminderSpecResolver(FakeAdzanStore(), FakeRamadanStore(), fakeUris)

        val spec = resolver.resolve(
            ReminderRequest(
                key = AdzanAlarmScheduler.FRIDAY_PREP_PRAYER_KEY,
                minutesBefore = 30
            )
        )

        assertTrue(spec.title.contains("30 Menit Lagi"))
        assertTrue(spec.playAudio)
        assertEquals("sys://default_notif", spec.primaryUriString)
        assertTrue(spec.vibrate)
        assertEquals(15_000L, spec.autoStopAfterVibrationMs)
    }

    @Test
    fun `ramadan sahur rule respects vibrateOnly and custom audio fallback`() = runBlocking {
        val vibrateConfig = RamadanConfig(
            sahur = RamadanAlarmItemConfig(enabled = true, minutesBefore = 60, vibrateOnly = true),
            iftar = RamadanAlarmItemConfig(
                enabled = true,
                minutesBefore = 10,
                vibrateOnly = false,
                customAudioUri = "content://custom/iftar.mp3"
            )
        )
        val resolver = ReminderSpecResolver(
            FakeAdzanStore(volume = 0.65f),
            FakeRamadanStore(vibrateConfig),
            fakeUris
        )

        val sahurSpec = resolver.resolve(ReminderRequest(key = AdzanAlarmScheduler.RAMADAN_SAHUR_KEY))
        assertFalse(sahurSpec.playAudio)
        assertTrue(sahurSpec.vibrate)
        assertEquals(15_000L, sahurSpec.autoStopAfterVibrationMs)

        val iftarSpec = resolver.resolve(ReminderRequest(key = AdzanAlarmScheduler.RAMADAN_IFTAR_KEY))
        assertTrue(iftarSpec.playAudio)
        assertEquals("content://custom/iftar.mp3", iftarSpec.primaryUriString)
        assertEquals("sys://default_notif", iftarSpec.fallbackUriString)
        assertEquals(0.65f, iftarSpec.syncAlarmVolumeTo)
    }

    @Test
    fun `prayer adzan rule selects fajr vs regular custom URI and handles silent mode`() = runBlocking {
        val adzanStore = FakeAdzanStore(
            modes = mapOf(
                "Subuh" to ReminderMode.ADZAN,
                "Dzuhur" to ReminderMode.SILENT,
                "Ashar" to ReminderMode.VIBRATE
            ),
            audio = CustomAdzanAudio(
                regularUriString = "content://custom/regular.mp3",
                fajrUriString = "content://custom/fajr.mp3"
            ),
            volume = 0.9f
        )
        val resolver = ReminderSpecResolver(adzanStore, FakeRamadanStore(), fakeUris)

        val subuhSpec = resolver.resolve(ReminderRequest(key = "Subuh"))
        assertTrue(subuhSpec.playAudio)
        assertEquals("content://custom/fajr.mp3", subuhSpec.primaryUriString)
        assertEquals("res://adzan_subuh", subuhSpec.fallbackUriString)
        assertEquals(0.9f, subuhSpec.syncAlarmVolumeTo)
        assertNull(subuhSpec.autoStopAfterVibrationMs)

        val dzuhurSpec = resolver.resolve(ReminderRequest(key = "Dzuhur"))
        assertTrue(dzuhurSpec.shouldStopImmediately)
        assertFalse(dzuhurSpec.playAudio)

        val asharSpec = resolver.resolve(ReminderRequest(key = "Ashar"))
        assertFalse(asharSpec.playAudio)
        assertTrue(asharSpec.vibrate)
        assertEquals(15_000L, asharSpec.autoStopAfterVibrationMs)
    }

    @Test
    fun `open-closed principle allows injecting custom rule without touching existing rules`() = runBlocking {
        val customRule = object : ReminderSpecRule {
            override fun matches(request: ReminderRequest): Boolean = request.key == "TAHAJUD_CUSTOM"
            override suspend fun resolve(request: ReminderRequest): ReminderSpec = ReminderSpec(
                title = "Waktunya Tahajud",
                subtitle = "Sepertiga malam terakhir",
                vibrate = true
            )
        }
        val resolver = ReminderSpecResolver(listOf(customRule))

        val spec = resolver.resolve(ReminderRequest(key = "TAHAJUD_CUSTOM"))
        assertEquals("Waktunya Tahajud", spec.title)
        assertTrue(spec.vibrate)
    }
}
