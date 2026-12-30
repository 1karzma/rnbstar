package com.onek.rnbstar.media

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.onek.rnbstar.data.FlatTrackItem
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

data class RnBPlaybackState(
    val currentTrack: FlatTrackItem? = null,
    val queue: List<FlatTrackItem> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val errorMessage: String? = null
)

object RnBStarPlayerController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: ExoPlayer? = null
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(RnBPlaybackState())
    val state: StateFlow<RnBPlaybackState> = _state.asStateFlow()

    private fun ensurePlayer(context: Context): ExoPlayer {
        player?.let { return it }
        val appCtx = context.applicationContext

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exo = ExoPlayer.Builder(appCtx)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        exo.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncState()
                val cur = _state.value.currentTrack
                if (isPlaying) {
                    BackgroundAudioService.startOrUpdate(
                        appCtx,
                        cur?.title ?: "RnBStar",
                        cur?.artistName ?: "",
                        true
                    )
                    startTicker()
                } else {
                    stopTicker()
                    if (cur != null && exo.playbackState != Player.STATE_IDLE && exo.playbackState != Player.STATE_ENDED) {
                        BackgroundAudioService.startOrUpdate(
                            appCtx,
                            cur.title,
                            cur.artistName,
                            false
                        )
                    }
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                syncState()
                val cur = _state.value.currentTrack
                if (cur != null && (exo.isPlaying || exo.playWhenReady)) {
                    BackgroundAudioService.startOrUpdate(
                        appCtx,
                        cur.title,
                        cur.artistName,
                        exo.isPlaying
                    )
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                syncState()
                if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
                    stopTicker()
                }
            }

            override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
                syncState()
            }

            override fun onRepeatModeChanged(repeatMode: Int) {
                syncState()
            }

            override fun onPlayerError(error: PlaybackException) {
                stopTicker()
                _state.value = _state.value.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = error.localizedMessage ?: "Unable to stream this track"
                )
            }
        })

        player = exo
        return exo
    }

    fun playTrack(context: Context, track: FlatTrackItem, queue: List<FlatTrackItem>): Boolean {
        val current = _state.value.currentTrack
        if (current != null && current.key == track.key && player != null) {
            togglePlayPause(context)
            return true
        }

        if (track.audioUrl.isBlank()) {
            return false
        }

        val playableQueue = queue.filter { it.audioUrl.isNotBlank() }
            .ifEmpty { listOf(track) }
        val startIdx = playableQueue.indexOfFirst { it.key == track.key }.coerceAtLeast(0)

        val exo = ensurePlayer(context)
        _state.value = _state.value.copy(
            currentTrack = playableQueue[startIdx],
            queue = playableQueue,
            currentIndex = startIdx,
            positionMs = 0L,
            durationMs = playableQueue[startIdx].durationSec * 1000L,
            isBuffering = true,
            errorMessage = null
        )

        val mediaItems = playableQueue.map { MediaItem.fromUri(it.audioUrl) }
        exo.setMediaItems(mediaItems, startIdx, 0L)
        exo.prepare()
        exo.play()
        syncState()
        return true
    }

    fun togglePlayPause(context: Context) {
        val exo = ensurePlayer(context)
        if (_state.value.currentTrack == null) return
        if (exo.isPlaying) {
            exo.pause()
        } else {
            if (exo.playbackState == Player.STATE_ENDED) {
                exo.seekTo(0L)
            }
            exo.play()
        }
        syncState()
    }

    fun next(context: Context) {
        val exo = ensurePlayer(context)
        if (exo.mediaItemCount == 0) return
        if (exo.hasNextMediaItem()) {
            exo.seekToNextMediaItem()
            exo.play()
        } else {
            exo.seekTo(0, 0L)
            exo.play()
        }
        syncState()
    }

    fun previous(context: Context) {
        val exo = ensurePlayer(context)
        if (exo.mediaItemCount == 0) return
        if (exo.currentPosition > 3000L) {
            exo.seekTo(0L)
        } else if (exo.hasPreviousMediaItem()) {
            exo.seekToPreviousMediaItem()
            exo.play()
        } else {
            exo.seekTo(0L)
        }
        syncState()
    }

    fun seekTo(positionMs: Long) {
        val exo = player ?: return
        exo.seekTo(positionMs.coerceAtLeast(0L))
        syncState()
    }

    fun seekToRatio(context: Context, ratio: Float) {
        val exo = ensurePlayer(context)
        val duration = exo.duration.takeIf { it > 0L }
            ?: (_state.value.currentTrack?.durationSec?.times(1000L) ?: 0L)
        if (duration <= 0L) return
        val clamped = ratio.coerceIn(0f, 1f)
        exo.seekTo((clamped * duration).toLong())
        if (!exo.isPlaying) {
            exo.play()
        }
        syncState()
    }

    fun toggleShuffle(context: Context) {
        val exo = ensurePlayer(context)
        exo.shuffleModeEnabled = !exo.shuffleModeEnabled
        syncState()
    }

    fun setShuffleEnabled(context: Context, enabled: Boolean) {
        val exo = ensurePlayer(context)
        exo.shuffleModeEnabled = enabled
        syncState()
    }

    fun cycleRepeat(context: Context) {
        val exo = ensurePlayer(context)
        exo.repeatMode = when (exo.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        syncState()
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    fun stopPlayback(context: Context) {
        stopTicker()
        player?.let { exo ->
            exo.pause()
            exo.stop()
            exo.clearMediaItems()
        }
        _state.value = RnBPlaybackState()
        BackgroundAudioService.stop(context.applicationContext)
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                syncState()
                delay(300L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun syncState() {
        val exo = player ?: return
        val queue = _state.value.queue
        val idx = exo.currentMediaItemIndex
        val current = queue.getOrNull(idx) ?: _state.value.currentTrack
        val dur = exo.duration.takeIf { it > 0L } ?: ((current?.durationSec ?: 0) * 1000L)
        _state.value = _state.value.copy(
            currentTrack = current,
            currentIndex = idx,
            isPlaying = exo.isPlaying,
            isBuffering = exo.playbackState == Player.STATE_BUFFERING,
            positionMs = exo.currentPosition.coerceAtLeast(0L),
            durationMs = dur,
            shuffleEnabled = exo.shuffleModeEnabled,
            repeatMode = exo.repeatMode
        )
    }
}
