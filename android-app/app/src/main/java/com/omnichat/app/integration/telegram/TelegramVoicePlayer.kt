package com.omnichat.app.integration.telegram

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

@Immutable
data class VoicePlaybackState(
    val activeMessageId: String? = null,
    val isPlaying: Boolean = false,
    val positionSecs: Int = 0,
    val durationSecs: Int = 0,
    val progressFraction: Float = 0f,
    val speedMultiplier: Float = 1.0f,
    val error: String? = null
)

/**
 * Lightweight audio/voice-note player using Android [MediaPlayer] with throttled
 * 200ms progress ticks for inline chat bubble playback.
 */
class TelegramVoicePlayer {
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate + CoroutineExceptionHandler { _, _ -> }
    )
    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(VoicePlaybackState())
    val state: StateFlow<VoicePlaybackState> = _state.asStateFlow()

    @Volatile
    private var preferredSpeed: Float = 1.0f

    fun cyclePlaybackSpeed() {
        preferredSpeed = when {
            preferredSpeed < 1.25f -> 1.5f
            preferredSpeed < 1.75f -> 2.0f
            else -> 1.0f
        }
        mediaPlayer?.let { player ->
            runCatching {
                player.playbackParams = player.playbackParams.setSpeed(preferredSpeed)
            }
        }
        _state.value = _state.value.copy(speedMultiplier = preferredSpeed)
    }

    fun seekToFraction(fraction: Float) {
        val player = mediaPlayer ?: return
        val clamped = fraction.coerceIn(0f, 1f)
        val durMs = runCatching { player.duration }.getOrDefault(0)
        if (durMs > 0) {
            val targetMs = (durMs * clamped).toInt()
            runCatching { player.seekTo(targetMs) }
            _state.value = _state.value.copy(
                positionSecs = targetMs / 1000,
                progressFraction = clamped
            )
        }
    }

    fun togglePlayPause(messageId: String, localPath: String, fallbackDurationSecs: Int) {
        val current = _state.value
        val existingPlayer = mediaPlayer
        if (current.activeMessageId == messageId && existingPlayer != null) {
            if (current.isPlaying) {
                runCatching { existingPlayer.pause() }
                progressJob?.cancel()
                _state.value = current.copy(isPlaying = false)
            } else {
                runCatching { existingPlayer.start() }
                _state.value = current.copy(isPlaying = true, error = null)
                startProgressLoop()
            }
            return
        }

        stopPlaybackInternal()

        val file = File(localPath)
        if (!file.exists() || file.length() <= 0L) {
            _state.value = VoicePlaybackState(error = "Audio file not found on disk.")
            return
        }

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(localPath)
                setOnPreparedListener { mp ->
                    val realDurationSecs = (mp.duration / 1000).coerceAtLeast(fallbackDurationSecs)
                    if (preferredSpeed != 1.0f) {
                        runCatching { mp.playbackParams = mp.playbackParams.setSpeed(preferredSpeed) }
                    }
                    mp.start()
                    _state.value = VoicePlaybackState(
                        activeMessageId = messageId,
                        isPlaying = true,
                        positionSecs = 0,
                        durationSecs = realDurationSecs,
                        progressFraction = 0f,
                        speedMultiplier = preferredSpeed
                    )
                    startProgressLoop()
                }
                setOnCompletionListener {
                    stopPlaybackInternal()
                }
                setOnErrorListener { _, what, _ ->
                    stopPlaybackInternal(error = "Playback error ($what)")
                    true
                }
            }
            mediaPlayer = player
            _state.value = VoicePlaybackState(
                activeMessageId = messageId,
                isPlaying = true,
                durationSecs = fallbackDurationSecs
            )
            player.prepareAsync()
        } catch (e: Exception) {
            stopPlaybackInternal(error = e.message ?: "Unable to play audio.")
        }
    }

    private fun startProgressLoop() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer ?: break
                val current = _state.value
                if (!current.isPlaying) break

                val durationMs = runCatching { player.duration }.getOrDefault(current.durationSecs * 1000)
                    .coerceAtLeast(1)
                val posMs = runCatching { player.currentPosition }.getOrDefault(0).coerceIn(0, durationMs)
                _state.value = current.copy(
                    positionSecs = posMs / 1000,
                    durationSecs = (durationMs / 1000).coerceAtLeast(current.durationSecs),
                    progressFraction = (posMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                )
                delay(200L)
            }
        }
    }

    private fun stopPlaybackInternal(error: String? = null) {
        progressJob?.cancel()
        progressJob = null
        mediaPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.release() }
        }
        mediaPlayer = null
        _state.value = VoicePlaybackState(error = error)
    }

    fun release() {
        stopPlaybackInternal()
        scope.cancel()
    }
}
