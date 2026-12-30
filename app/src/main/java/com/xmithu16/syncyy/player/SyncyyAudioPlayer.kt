package com.xmithu16.syncyy.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AudioPlayerState(
    val isLoaded: Boolean = false,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val pitchSemitones: Int = 0,
    val errorMessage: String? = null
)

class SyncyyAudioPlayer(
    context: Context,
    private val scope: CoroutineScope
) {
    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(context.applicationContext).build()

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    private var tickerJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.value = _state.value.copy(
                isPlaying = isPlaying,
                positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                durationMs = exoPlayer.duration.coerceAtLeast(0L)
            )
            if (isPlaying) startTicker() else stopTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val dur = exoPlayer.duration.coerceAtLeast(0L)
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            _state.value = _state.value.copy(
                isLoaded = playbackState != Player.STATE_IDLE,
                durationMs = dur,
                positionMs = pos
            )
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.value = _state.value.copy(
                isPlaying = false,
                errorMessage = error.localizedMessage ?: "Audio playback error"
            )
            stopTicker()
        }
    }

    init {
        exoPlayer.addListener(listener)
    }

    fun loadUri(uri: Uri) {
        _state.value = _state.value.copy(errorMessage = null, isLoaded = false, positionMs = 0L)
        exoPlayer.setMediaItem(MediaItem.fromUri(uri))
        exoPlayer.prepare()
    }

    fun togglePlayPause() {
        if (!_state.value.isLoaded) return
        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                exoPlayer.seekTo(0L)
            }
            exoPlayer.play()
        }
    }

    fun play() {
        if (!_state.value.isLoaded) return
        if (exoPlayer.playbackState == Player.STATE_ENDED) {
            exoPlayer.seekTo(0L)
        }
        exoPlayer.play()
    }

    fun pause() {
        if (exoPlayer.isPlaying) exoPlayer.pause()
    }

    fun seekTo(ms: Long) {
        val dur = exoPlayer.duration.coerceAtLeast(0L)
        val target = if (dur > 0L) ms.coerceIn(0L, dur) else ms.coerceAtLeast(0L)
        exoPlayer.seekTo(target)
        _state.value = _state.value.copy(positionMs = target)
    }

    fun setSpeed(speed: Float) = apply(speed.coerceIn(0.25f, 2.0f), _state.value.pitchSemitones)

    fun setPitch(semitones: Int) = apply(_state.value.playbackSpeed, semitones.coerceIn(-12, 12))

    private fun apply(speed: Float, semitones: Int) {
        exoPlayer.playbackParameters = PlaybackParameters(speed, Math.pow(2.0, semitones / 12.0).toFloat())
        _state.value = _state.value.copy(playbackSpeed = speed, pitchSemitones = semitones)
    }

    fun currentPositionMs(): Long = exoPlayer.currentPosition.coerceAtLeast(0L)

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive && exoPlayer.isPlaying) {
                _state.value = _state.value.copy(
                    positionMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                    durationMs = exoPlayer.duration.coerceAtLeast(0L)
                )
                delay(16L) // ~60fps jitter-free ticker
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    fun release() {
        stopTicker()
        exoPlayer.removeListener(listener)
        exoPlayer.release()
    }
}
