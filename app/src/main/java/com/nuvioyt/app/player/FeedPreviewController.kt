package com.nuvioyt.app.player

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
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
    private val dataSourceFactory = OkHttpDataSource.Factory(YouTubeEngine.mediaHttpClient)

    var activeVideoId by mutableStateOf<String?>(null)
        private set
    var isFirstFrameRendered by mutableStateOf(false)
        private set
    var isMuted by mutableStateOf(initialSound == AutoplaySound.MUTED)
        private set

    private val listener = object : Player.Listener {
        override fun onRenderedFirstFrame() {
            isFirstFrameRendered = true
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.d("VisionPreview", "Inline preview stopped on error: ${error.errorCodeName}")
            stop()
        }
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
                repeatMode = Player.REPEAT_MODE_ONE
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
        if (activeVideoId == item.id && _exoPlayer != null) {
            _exoPlayer?.playWhenReady = true
            return
        }
        stop(clearActiveId = false)
        activeVideoId = item.id
        isFirstFrameRendered = false

        loadJob = scope.launch {
            val bundle = runCatching { YouTubeEngine.loadStreamData(item.id) }.getOrNull()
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

    fun stop(clearActiveId: Boolean = true) {
        loadJob?.cancel()
        loadJob = null
        isFirstFrameRendered = false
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
