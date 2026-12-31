package com.onek.rnbstar.media

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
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
import java.io.File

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

@OptIn(UnstableApi::class)
object RnBStarPlayerController {
    private const val AUDIO_CACHE_BYTES = 150L * 1024L * 1024L // 150 MiB LRU cache
    private const val MAX_TARGET_BUFFER_BYTES = 64 * 1024 * 1024 // 64 MiB so full FLAC tracks buffer cleanly
    private const val MAX_AUTO_RECOVERY_ATTEMPTS = 2

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: ExoPlayer? = null
    private var audioCache: SimpleCache? = null
    private var tickerJob: Job? = null
    private var lastGoodPositionMs: Long = 0L
    private var autoRecoveryAttempts: Int = 0

    private val _state = MutableStateFlow(RnBPlaybackState())
    val state: StateFlow<RnBPlaybackState> = _state.asStateFlow()

    private fun ensureCache(appCtx: Context): SimpleCache {
        audioCache?.let { return it }
        val cacheDir = File(appCtx.cacheDir, "rnbstar_audio_cache").apply { mkdirs() }
        val evictor = LeastRecentlyUsedCacheEvictor(AUDIO_CACHE_BYTES)
        val dbProvider = StandaloneDatabaseProvider(appCtx)
        return SimpleCache(cacheDir, evictor, dbProvider).also { audioCache = it }
    }

    private fun ensurePlayer(context: Context): ExoPlayer {
        player?.let { return it }
        val appCtx = context.applicationContext

        val httpFactory = DefaultHttpDataSource.Factory()
            .setUserAgent("RnBStar-Android/1.0")
            .setConnectTimeoutMs(20_000)
            .setReadTimeoutMs(30_000)
            .setAllowCrossProtocolRedirects(true)

        val cacheDataSourceFactory = CacheDataSource.Factory()
            .setCache(ensureCache(appCtx))
            .setUpstreamDataSourceFactory(httpFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

        val routingDataSourceFactory = DefaultDataSource.Factory(appCtx, cacheDataSourceFactory)

        val mediaSourceFactory = DefaultMediaSourceFactory(routingDataSourceFactory)
            .setLoadErrorHandlingPolicy(DefaultLoadErrorHandlingPolicy(6))

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 60_000,
                /* maxBufferMs = */ 300_000,
                /* bufferForPlaybackMs = */ 750,
                /* bufferForPlaybackAfterRebufferMs = */ 1_500
            )
            .setTargetBufferBytes(MAX_TARGET_BUFFER_BYTES)
            .setPrioritizeTimeOverSizeThresholds(false)
            .setBackBuffer(/* backBufferDurationMs = */ 30_000, /* retainBackBufferFromKeyframe = */ true)
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val exo = ExoPlayer.Builder(appCtx)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .build()

        exo.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                syncState()
                val cur = _state.value.currentTrack
                if (isPlaying) {
                    autoRecoveryAttempts = 0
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
                lastGoodPositionMs = 0L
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
                val curIdx = exo.currentMediaItemIndex
                val resumePos = exo.currentPosition.takeIf { it > 0L } ?: lastGoodPositionMs
                if (exo.playWhenReady && exo.mediaItemCount > 0 && autoRecoveryAttempts < MAX_AUTO_RECOVERY_ATTEMPTS) {
                    autoRecoveryAttempts++
                    _state.value = _state.value.copy(
                        isBuffering = true,
                        errorMessage = null
                    )
                    scope.launch {
                        delay(800L)
                        exo.seekTo(curIdx.coerceAtLeast(0), resumePos.coerceAtLeast(0L))
                        exo.prepare()
                        exo.play()
                    }
                    return
                }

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

        autoRecoveryAttempts = 0
        lastGoodPositionMs = 0L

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
        autoRecoveryAttempts = 0
        lastGoodPositionMs = 0L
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
        autoRecoveryAttempts = 0
        if (exo.currentPosition > 3000L) {
            exo.seekTo(0L)
        } else if (exo.hasPreviousMediaItem()) {
            lastGoodPositionMs = 0L
            exo.seekToPreviousMediaItem()
            exo.play()
        } else {
            exo.seekTo(0L)
        }
        syncState()
    }

    fun seekTo(positionMs: Long) {
        val exo = player ?: return
        val safePos = positionMs.coerceAtLeast(0L)
        lastGoodPositionMs = safePos
        exo.seekTo(safePos)
        syncState()
    }

    fun seekToRatio(context: Context, ratio: Float) {
        val exo = ensurePlayer(context)
        val duration = exo.duration.takeIf { it > 0L }
            ?: (_state.value.currentTrack?.durationSec?.times(1000L) ?: 0L)
        if (duration <= 0L) return
        val clamped = ratio.coerceIn(0f, 1f)
        val target = (clamped * duration).toLong()
        lastGoodPositionMs = target
        exo.seekTo(target)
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
        autoRecoveryAttempts = 0
        lastGoodPositionMs = 0L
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
        val pos = exo.currentPosition.coerceAtLeast(0L)
        if (pos > 0L) {
            lastGoodPositionMs = pos
        }
        _state.value = _state.value.copy(
            currentTrack = current,
            currentIndex = idx,
            isPlaying = exo.isPlaying,
            isBuffering = exo.playbackState == Player.STATE_BUFFERING,
            positionMs = pos,
            durationMs = dur,
            shuffleEnabled = exo.shuffleModeEnabled,
            repeatMode = exo.repeatMode
        )
    }
}
