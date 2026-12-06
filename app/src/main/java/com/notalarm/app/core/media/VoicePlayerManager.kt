package com.notalarm.app.core.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class VoicePlayerState(
    val activeAttachmentId: Long? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

@Singleton
class VoicePlayerManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var focusRequest: AudioFocusRequest? = null

    private val _state = MutableStateFlow(VoicePlayerState())
    val state: StateFlow<VoicePlayerState> = _state.asStateFlow()

    fun togglePlay(attachmentId: Long, filePath: String) {
        val current = _state.value
        if (current.activeAttachmentId == attachmentId && mediaPlayer != null) {
            if (current.isPlaying) {
                pause()
            } else {
                resume()
            }
            return
        }

        stop()
        val file = File(filePath)
        if (!file.exists()) return

        val player = MediaPlayer()
        try {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            player.setDataSource(file.absolutePath)
            player.prepare()
            player.setOnCompletionListener {
                progressJob?.cancel()
                abandonFocus()
                _state.value = _state.value.copy(
                    isPlaying = false,
                    positionMs = 0L
                )
                runCatching { player.seekTo(0) }
            }
            requestFocus()
            player.start()
            mediaPlayer = player
            _state.value = VoicePlayerState(
                activeAttachmentId = attachmentId,
                isPlaying = true,
                positionMs = 0L,
                durationMs = player.duration.toLong().coerceAtLeast(1L)
            )
            startProgressTicker()
        } catch (_: Exception) {
            runCatching { player.release() }
            abandonFocus()
            _state.value = VoicePlayerState()
        }
    }

    fun seekTo(attachmentId: Long, positionMs: Long) {
        val current = _state.value
        if (current.activeAttachmentId != attachmentId) return
        val player = mediaPlayer ?: return
        val clamped = positionMs.coerceIn(0L, current.durationMs.coerceAtLeast(0L))
        runCatching {
            player.seekTo(clamped.toInt())
            _state.value = current.copy(positionMs = clamped)
        }
    }

    fun stop() {
        progressJob?.cancel()
        progressJob = null
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        abandonFocus()
        _state.value = VoicePlayerState()
    }

    private fun pause() {
        runCatching { mediaPlayer?.pause() }
        progressJob?.cancel()
        abandonFocus()
        _state.value = _state.value.copy(isPlaying = false)
    }

    private fun resume() {
        val player = mediaPlayer ?: return
        requestFocus()
        runCatching {
            player.start()
            _state.value = _state.value.copy(isPlaying = true)
            startProgressTicker()
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive && _state.value.isPlaying) {
                val pos = runCatching { mediaPlayer?.currentPosition?.toLong() ?: 0L }.getOrDefault(0L)
                _state.value = _state.value.copy(positionMs = pos)
                delay(100L)
            }
        }
    }

    private fun requestFocus() {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attrs)
            .build()
        focusRequest = req
        audioManager.requestAudioFocus(req)
    }

    private fun abandonFocus() {
        focusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        focusRequest = null
    }
}
