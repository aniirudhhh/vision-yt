package com.nuvioyt.app.player

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import com.nuvioyt.app.data.AutoplayMode
import com.nuvioyt.app.data.AutoplaySound
import com.nuvioyt.app.data.NetworkMonitor
import com.nuvioyt.app.data.NetworkType
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.data.YouTubeEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class VisibleFeedCard(
    val videoId: String,
    val topPx: Int,
    val bottomPx: Int,
)

/**
 * Pure, unit-testable rules for Home feed inline autoplay.
 */
object FeedAutoplayPolicy {
    const val DEFAULT_MIN_VISIBLE_FRACTION = 0.60f

    fun canAutoplay(
        mode: AutoplayMode,
        network: NetworkType,
        isHomeActive: Boolean,
        isAppForeground: Boolean,
        isFullPlayerActive: Boolean,
    ): Boolean {
        if (!isHomeActive || !isAppForeground || isFullPlayerActive) return false
        return NetworkMonitor.isAutoplayAllowed(mode, network)
    }

    /**
     * Picks the single card with the highest visible fraction inside [0, viewportHeight],
     * provided it meets [minVisibleFraction] (prevents flicker & rapid switching on scroll).
     */
    fun pickMostVisibleVideoId(
        cards: List<VisibleFeedCard>,
        viewportHeight: Int,
        minVisibleFraction: Float = DEFAULT_MIN_VISIBLE_FRACTION,
    ): String? {
        if (cards.isEmpty() || viewportHeight <= 0) return null
        var bestId: String? = null
        var bestFraction = minVisibleFraction - 0.0001f
        for (card in cards) {
            val height = (card.bottomPx - card.topPx).coerceAtLeast(0)
            if (height == 0) continue
            val visibleTop = card.topPx.coerceAtLeast(0)
            val visibleBottom = card.bottomPx.coerceAtMost(viewportHeight)
            val visibleHeight = (visibleBottom - visibleTop).coerceAtLeast(0)
            val fraction = visibleHeight.toFloat() / height.toFloat()
            if (fraction > bestFraction) {
                bestFraction = fraction
                bestId = card.videoId
            }
        }
        return bestId
    }

    /** Formats live remaining countdown while previewing, restoring static duration when stopped/ended. */
    fun formatPreviewTimestamp(
        isPlaying: Boolean,
        positionMs: Long,
        durationMs: Long,
        fallbackDurationSec: Long,
    ): String {
        val totalMs = if (durationMs > 0L) durationMs else fallbackDurationSec * 1000L
        if (!isPlaying || totalMs <= 0L) {
            return formatSec(fallbackDurationSec)
        }
        val remainingSec = ((totalMs - positionMs).coerceAtLeast(0L) + 500L) / 1000L
        return if (remainingSec <= 0L) formatSec(fallbackDurationSec) else formatSec(remainingSec)
    }

    private fun formatSec(sec: Long): String {
        if (sec <= 0L) return "0:00"
        val h = sec / 3600L
        val m = (sec % 3600L) / 60L
        val s = sec % 60L
        return if (h > 0L) String.format("%d:%02d:%02d", h, m, s) else String.format("%d:%02d", m, s)
    }
}

/**
 * Single shared lightweight ExoPlayer for inline Home feed previews.
 *
 * - Strictly ONE player instance across the entire Home feed (never one per card).
 * - Completely isolated from `PlayerBridge.exoPlayer` so full/mini playback is never disturbed.
 * - Low-buffer config and 360p/480p stream preference keep scrolling smooth & data usage low.
 */
@OptIn(UnstableApi::class)
@Stable
class FeedPreviewController(
    private val context: Context,
    private val scope: CoroutineScope,
    initialSound: AutoplaySound,
) {
    private var _exoPlayer: ExoPlayer? = null
    private var loadJob: Job? = null
    private var progressJob: Job? = null
    private val dataSourceFactory = OkHttpDataSource.Factory(YouTubeEngine.mediaHttpClient)

    var activeVideoId by mutableStateOf<String?>(null)
        private set
    var isFirstFrameRendered by mutableStateOf(false)
        private set
    var isMuted by mutableStateOf(initialSound == AutoplaySound.MUTED)
        private set
    var previewPositionMs by mutableLongStateOf(0L)
        private set
    var previewDurationMs by mutableLongStateOf(0L)
        private set

    private val listener = object : Player.Listener {
        override fun onRenderedFirstFrame() {
            isFirstFrameRendered = true
            startProgressTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                val player = _exoPlayer
                val duration = player?.duration?.takeIf { it > 0L } ?: previewDurationMs
                if (duration > 0L) {
                    previewDurationMs = duration
                    previewPositionMs = duration
                } else {
                    previewPositionMs = player?.currentPosition?.coerceAtLeast(0L) ?: previewPositionMs
                }
                stopProgressTicker()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.d("VisionPreview", "Inline preview stopped on error: ${error.errorCodeName}")
            stop()
        }
    }

    private fun startProgressTicker() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive && activeVideoId != null) {
                val p = _exoPlayer
                if (p != null && p.isPlaying) {
                    previewPositionMs = p.currentPosition.coerceAtLeast(0L)
                    val d = p.duration
                    if (d > 0L) previewDurationMs = d
                }
                delay(400L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    fun getOrCreatePlayer(): ExoPlayer {
        _exoPlayer?.let { return it }
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 4_000,
                /* maxBufferMs = */ 15_000,
                /* bufferForPlaybackMs = */ 600,
                /* bufferForPlaybackAfterRebufferMs = */ 1_200,
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        return ExoPlayer.Builder(context.applicationContext)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttrs, /* handleAudioFocus = */ false)
            .build()
            .apply {
                volume = if (isMuted) 0f else 1f
                repeatMode = Player.REPEAT_MODE_OFF
                playWhenReady = false
                addListener(listener)
            }
            .also { _exoPlayer = it }
    }

    fun applySoundPreference(sound: AutoplaySound) {
        isMuted = sound == AutoplaySound.MUTED
        _exoPlayer?.volume = if (isMuted) 0f else 1f
    }

    fun toggleMute() {
        isMuted = !isMuted
        _exoPlayer?.volume = if (isMuted) 0f else 1f
    }

    fun playPreview(item: VideoItem) {
        if (item.isLive) {
            stop()
            return
        }
        // Back off inline previews during YouTube's LOGIN_REQUIRED cooldown so scrolling doesn't hammer the IP
        if (YouTubeEngine.isBotBlocked() && !YouTubeEngine.hasCachedStream(item.id)) {
            stop()
            return
        }
        if (activeVideoId == item.id && _exoPlayer != null) {
            _exoPlayer?.playWhenReady = true
            return
        }
        stop(clearActiveId = false)
        activeVideoId = item.id
        isFirstFrameRendered = false
        previewDurationMs = (item.durationSec * 1000L).coerceAtLeast(0L)

        loadJob = scope.launch {
            val bundle = try {
                YouTubeEngine.loadStreamData(item.id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.d("VisionPreview", "Inline preview extraction failed: ${error.message}")
                null
            }
            if (activeVideoId != item.id) return@launch
            if (bundle == null || bundle.isLive || bundle.qualities.isEmpty()) {
                stop()
                return@launch
            }
            // Prefer lightweight progressive MP4 or lowest HD/SD adaptive stream for instant, low-data previews
            val opt = bundle.qualities.firstOrNull { !it.isAdaptive && it.height in 360..480 }
                ?: bundle.qualities.filter { !it.isAdaptive }.minByOrNull { it.height }
                ?: bundle.qualities.filter { it.isAdaptive && it.audioUrl != null && it.height <= 480 }
                    .maxByOrNull { it.height }
                ?: bundle.qualities.minByOrNull { it.height }
                ?: run {
                    stop()
                    return@launch
                }

            val player = getOrCreatePlayer()
            player.volume = if (isMuted) 0f else 1f

            val source = if (opt.isAdaptive && opt.audioUrl != null) {
                val vSrc = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(opt.videoUrl))
                val aSrc = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(opt.audioUrl))
                MergingMediaSource(true, true, vSrc, aSrc)
            } else {
                ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(opt.videoUrl))
            }

            player.setMediaSource(source)
            player.prepare()
            player.playWhenReady = true
        }
    }

    fun pause() {
        _exoPlayer?.playWhenReady = false
    }

    fun seekTo(positionMs: Long) {
        val player = _exoPlayer ?: return
        val duration = player.duration.takeIf { it > 0L } ?: previewDurationMs
        if (duration <= 0L) return
        val target = positionMs.coerceIn(0L, duration)
        player.seekTo(target)
        previewPositionMs = target
    }

    fun stop(clearActiveId: Boolean = true) {
        loadJob?.cancel()
        loadJob = null
        stopProgressTicker()
        isFirstFrameRendered = false
        previewPositionMs = 0L
        previewDurationMs = 0L
        _exoPlayer?.let { p ->
            p.playWhenReady = false
            p.stop()
            p.clearMediaItems()
        }
        if (clearActiveId) {
            activeVideoId = null
        }
    }

    fun release() {
        stop(clearActiveId = true)
        _exoPlayer?.let { p ->
            p.removeListener(listener)
            p.release()
        }
        _exoPlayer = null
    }
}
