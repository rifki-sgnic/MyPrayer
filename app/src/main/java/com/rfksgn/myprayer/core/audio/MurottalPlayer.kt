package com.rfksgn.myprayer.core.audio

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The six reciters equran.id serves; [folder] is the CDN's directory name for each. */
enum class Qari(val displayName: String, val folder: String) {
    AL_JUHANY("Abdullah Al-Juhany", "Abdullah-Al-Juhany"),
    AL_QASIM("Abdul Muhsin Al-Qasim", "Abdul-Muhsin-Al-Qasim"),
    AS_SUDAIS("Abdurrahman As-Sudais", "Abdurrahman-as-Sudais"),
    AL_DOSSARI("Ibrahim Al-Dossari", "Ibrahim-Al-Dossari"),
    AL_AFASI("Misyari Rasyid Al-Afasi", "Misyari-Rasyid-Al-Afasi"),
    YASSER("Yasser Al-Dosari", "Yasser-Al-Dosari");

    // ponytail: built from equran.id's CDN layout instead of the API's per-ayah `audio` map, so surahs saved
    // offline need no schema change; if the CDN layout ever moves, store the API's URLs in Room instead
    fun ayahUrl(surah: Int, ayah: Int) =
        "https://cdn.equran.id/audio-partial/$folder/%03d%03d.mp3".format(surah, ayah)

    companion object {
        val Default = AL_AFASI
    }
}

enum class MurottalStatus { Idle, Buffering, Playing, Paused, Ended, Error }

data class MurottalState(
    /** 0 while nothing is loaded; the reader shows its dock only for the surah that is playing. */
    val surahNumber: Int = 0,
    val ayahNumber: Int = 1,
    val ayahCount: Int = 0,
    val status: MurottalStatus = MurottalStatus.Idle
) {
    /** The ayah the reader marks: kept while paused or failing, cleared once the surah has finished. */
    val recitingAyah: Int
        get() = if (surahNumber == 0 || status == MurottalStatus.Ended) -1 else ayahNumber
    val isActive: Boolean get() = status == MurottalStatus.Playing || status == MurottalStatus.Buffering
}

/** DIP: Abstraction over ExoPlayer-backed ayah-by-ayah recitation so QuranViewModel is unit-testable. */
interface MurottalController {
    val state: StateFlow<MurottalState>
    fun play(surah: Int, ayahCount: Int, fromAyah: Int, qari: Qari)
    fun togglePlayPause()
    fun pause()
    fun skip(delta: Int)
    fun changeQari(qari: Qari)
    fun stop()
    fun progress(): Float
    fun release()
}

/**
 * Plays a surah ayah by ayah, one media item per ayah. The player always knows which ayah is sounding,
 * which the full-surah recordings (no timestamps) cannot tell, and ExoPlayer buffers the next item gaplessly.
 */
class MurottalPlayer(context: Context) : MurottalController {

    private val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext)
        // Recitation is speech: it pauses for calls and the adzan (which takes transient focus) and resumes after
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .build(),
            /* handleAudioFocus = */ true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    private val _state = MutableStateFlow(MurottalState())
    override val state: StateFlow<MurottalState> = _state.asStateFlow()

    private var qari = Qari.Default

    init {
        player.addListener(object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) = publish()
        })
    }

    private fun publish() {
        val current = _state.value
        if (current.surahNumber == 0) return
        val status = when {
            player.playerError != null -> MurottalStatus.Error
            player.playbackState == Player.STATE_ENDED -> MurottalStatus.Ended
            player.isPlaying -> MurottalStatus.Playing
            player.playWhenReady && player.playbackState == Player.STATE_BUFFERING -> MurottalStatus.Buffering
            else -> MurottalStatus.Paused
        }
        _state.value = current.copy(ayahNumber = player.currentMediaItemIndex + 1, status = status)
    }

    /** Starts [surah] at [fromAyah], replacing whatever was playing. */
    override fun play(surah: Int, ayahCount: Int, fromAyah: Int, qari: Qari) {
        this.qari = qari
        _state.value = MurottalState(surah, fromAyah, ayahCount, MurottalStatus.Buffering)
        load(fromAyah, playWhenReady = true)
    }

    private fun load(fromAyah: Int, playWhenReady: Boolean) {
        val s = _state.value
        val items = (1..s.ayahCount).map { MediaItem.fromUri(qari.ayahUrl(s.surahNumber, it)) }
        player.setMediaItems(items, fromAyah - 1, 0L)
        player.playWhenReady = playWhenReady
        player.prepare()
    }

    override fun togglePlayPause() {
        when (_state.value.status) {
            MurottalStatus.Error -> { player.prepare(); player.play() }
            MurottalStatus.Ended -> { player.seekTo(0, 0L); player.play() }
            MurottalStatus.Playing, MurottalStatus.Buffering -> player.pause()
            else -> player.play()
        }
    }

    override fun pause() = player.pause()

    /** Moves [delta] ayahs, keeping play or pause as it was. */
    override fun skip(delta: Int) {
        val s = _state.value
        val target = (s.ayahNumber - 1 + delta).coerceIn(0, s.ayahCount - 1)
        player.seekTo(target, 0L)
        if (s.status == MurottalStatus.Error || s.status == MurottalStatus.Ended) player.prepare()
    }

    /** Switches reciter at the current ayah, carrying on if it was playing. */
    override fun changeQari(qari: Qari) {
        this.qari = qari
        val s = _state.value
        if (s.surahNumber == 0) return
        load(s.ayahNumber, playWhenReady = s.isActive || s.status == MurottalStatus.Ended || player.playWhenReady)
    }

    override fun stop() {
        player.stop()
        player.clearMediaItems()
        _state.value = MurottalState()
    }

    /** How far the current ayah has sounded, 0 to 1. Read every frame by the reader's fill, never stored in state. */
    override fun progress(): Float {
        val duration = player.duration
        if (duration == C.TIME_UNSET || duration <= 0L) return 0f
        return (player.currentPosition.toFloat() / duration).coerceIn(0f, 1f)
    }

    override fun release() = player.release()
}
