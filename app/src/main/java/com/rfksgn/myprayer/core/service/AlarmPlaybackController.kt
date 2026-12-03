package com.rfksgn.myprayer.core.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri

/** SRP: Manages MediaPlayer lifecycle and transient AudioFocus for alarm/adzan playback. */
class AlarmPlaybackController(private val context: Context) {

    private var mediaPlayer: MediaPlayer? = null
    private var focusRequest: AudioFocusRequest? = null

    fun play(
        primaryUri: Uri?,
        fallbackUri: Uri?,
        onCompleted: () -> Unit
    ): Boolean {
        stop()
        val startedPrimary = primaryUri != null && tryStart(primaryUri, onCompleted)
        if (startedPrimary) return true
        if (fallbackUri != null && fallbackUri != primaryUri) {
            return tryStart(fallbackUri, onCompleted)
        }
        return false
    }

    private fun tryStart(targetUri: Uri, onCompleted: () -> Unit): Boolean {
        return try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context.applicationContext, targetUri)
                setVolume(1.0f, 1.0f)
                isLooping = false
                setOnPreparedListener {
                    requestTransientFocus()
                    it.start()
                }
                setOnCompletionListener { onCompleted() }
                prepareAsync()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Asks other audio (Quran murottal, music) to pause while the adzan sounds; they resume once abandoned.
     */
    private fun requestTransientFocus() {
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .build()
        runCatching {
            (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).requestAudioFocus(request)
        }
        focusRequest = request
    }

    fun stop() {
        runCatching {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        }
        mediaPlayer = null
        focusRequest?.let { request ->
            runCatching {
                (context.getSystemService(Context.AUDIO_SERVICE) as AudioManager).abandonAudioFocusRequest(request)
            }
        }
        focusRequest = null
    }
}
