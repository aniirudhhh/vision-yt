package com.nuvioyt.app.player

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.dash.manifest.DashManifestParser
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import com.nuvioyt.app.data.AppSettingsStore
import com.nuvioyt.app.data.ChapterParser
import com.nuvioyt.app.data.DownloadStore
import com.nuvioyt.app.data.NetworkMonitor
import com.nuvioyt.app.data.NetworkType
import com.nuvioyt.app.data.QualityOption
import com.nuvioyt.app.data.SponsorBlockClient
import com.nuvioyt.app.data.SponsorSegment
import com.nuvioyt.app.data.StreamBundle
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoChapter
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.data.YouTubeEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request

private suspend fun <T> runCatchingCancellable(block: suspend () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Throwable) {
        Result.failure(error)
    }

/**
 * Fails fast (zero retries) on auth/range HTTP rejections (403/404/410/416) so PlayerHost
 * rotates straight to a healthy YouTube client in <1s instead of hanging 4–7s in backoff.
 */
@OptIn(UnstableApi::class)
private class VisionLoadErrorPolicy : DefaultLoadErrorHandlingPolicy() {
    override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long {
        var cur: Throwable? = loadErrorInfo.exception
        var depth = 0
        while (cur != null && depth < 5) {
            if (cur is HttpDataSource.InvalidResponseCodeException) {
                val code = cur.responseCode
                if (code == 403 || code == 404 || code == 410 || code == 416) {
                    return C.TIME_UNSET
                }
            }
            cur = cur.cause
            depth++
        }
        return super.getRetryDelayMsFor(loadErrorInfo)
    }

    override fun getMinimumLoadableRetryCount(dataType: Int): Int = 2
}

enum class VisionRepeatMode(val label: String) {
    OFF("Repeat off"),
    ALL("Repeat queue"),
    ONE("Repeat one"),
}

data class SponsorNotice(
    val label: String,
    val fromMs: Long,
    val toMs: Long,
    val segmentUuid: String,
)

/**
 * Hoisted playback state owner that lives above Home/Search/Library/PlayerScreen so minimizing
 * into the floating mini-player, expanding back up, switching tabs, or entering PiP all share
 * the exact same ExoPlayer and queue with zero rebuffering.
 */
@OptIn(UnstableApi::class)
@Stable
class PlayerHost(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onLibraryChanged: () -> Unit,
) {
    val exoPlayer: ExoPlayer = PlayerBridge.getOrCreatePlayer(context)

    // Do NOT override User-Agent here; mediaHttpClient's interceptor matches UA to `?c=` client.
    // Unresolved refusals escalate immediately to recoverWithNextClient instead of extracting
    // streams synchronously on Media3's loading thread.
    private val rawHttpDataSourceFactory = OkHttpDataSource.Factory(YouTubeEngine.mediaHttpClient)
    private val streamHandler = RefusedStreamHandler()
    private val dataSourceFactory = RefusedStreamRetryDataSource.Factory(rawHttpDataSourceFactory, streamHandler)
    private val loadErrorPolicy = VisionLoadErrorPolicy()

    var queue by mutableStateOf<List<VideoItem>>(emptyList())
        private set
    var currentIndex by mutableIntStateOf(0)
        private set
    var bundle by mutableStateOf<StreamBundle?>(null)
        private set
    var selectedQuality by mutableStateOf<QualityOption?>(null)
        private set
    var isAutoQuality by mutableStateOf(true)
        private set
    var activeAutoHeight by mutableIntStateOf(0)
        private set
    var isLoadingStream by mutableStateOf(false)
        private set
    var errorMsg by mutableStateOf<String?>(null)
        private set
    var isSaved by mutableStateOf(false)
        private set
    var reaction by mutableIntStateOf(0)
        private set

    var isPlaying by mutableStateOf(false)
        private set
    var isBuffering by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var isResumingFromSavedPosition by mutableStateOf(false)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    var bufferedMs by mutableLongStateOf(0L)
        private set
    var playbackSpeed by mutableFloatStateOf(AppSettingsStore.current.defaultSpeed)
        private set
    var isMinimized by mutableStateOf(false)
        private set
    var isVideoTransitioning by mutableStateOf(false)
        private set
    var videoSwitchCount by mutableIntStateOf(0)
        private set
    var sponsorSegments by mutableStateOf<List<SponsorSegment>>(emptyList())
        private set
    var sponsorNotice by mutableStateOf<SponsorNotice?>(null)
        private set
    var chapters by mutableStateOf<List<VideoChapter>>(emptyList())
        private set
    var repeatMode by mutableStateOf(VisionRepeatMode.OFF)
        private set
    // 0 = off, >0 = seconds remaining, -1 = pause at end of current video
    var sleepTimerRemainingSec by mutableIntStateOf(0)
        private set
    private var sleepTimerJob: Job? = null

    val sleepTimerLabel: String
        get() = when {
            sleepTimerRemainingSec == -1 -> "End"
            sleepTimerRemainingSec >= 60 -> "${(sleepTimerRemainingSec + 59) / 60}m"
            sleepTimerRemainingSec > 0 -> "${sleepTimerRemainingSec}s"
            else -> "Timer"
        }

    private var fallbackStage by mutableIntStateOf(0)
    private var refreshAttempts by mutableIntStateOf(0)
    private val failedClients = mutableSetOf<String>()
    private val skippedSponsorUuids = mutableSetOf<String>()
    private val manualQueueIds = mutableSetOf<String>()
    private var isPlaylistQueue by mutableStateOf(false)
    private var isRecovering by mutableStateOf(false)
    private var lastSavedPosMs: Long = 0L
    private var pauseUntilUserStarts = false
    private var loadJob: Job? = null
    private var stallWatchdogJob: Job? = null
    private var prewarmJob: Job? = null
    private var artworkJob: Job? = null
    private var sponsorJob: Job? = null
    private var sponsorNoticeJob: Job? = null
    private var prewarmedBundle: StreamBundle? = null
    private var prewarmedForVideoId: String? = null
    private var lastPrefetchedNextId: String? = null

    val currentItem: VideoItem?
        get() = queue.getOrNull(currentIndex)

    val hasActiveVideo: Boolean
        get() = currentItem != null

    val hasNext: Boolean
        get() = currentIndex + 1 < queue.size

    private val playerListener = object : Player.Listener {
        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            // Only clear Continue Watching when the user explicitly pauses — never during
            // automated startPaused hydration right after launch/update!
            if (!playWhenReady &&
                !pauseUntilUserStarts &&
                reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST
            ) {
                currentItem?.let { TasteStore.clearContinueWatching(it.id) }
            }
        }

        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }

        override fun onTracksChanged(tracks: Tracks) {
            val videoGroup = tracks.groups.firstOrNull { it.type == C.TRACK_TYPE_VIDEO && it.isSelected }
            val hasVideo = videoGroup != null
            val hasAudio = tracks.groups.any { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }
            if (isAutoQuality && videoGroup != null) {
                for (i in 0 until videoGroup.length) {
                    if (videoGroup.isTrackSelected(i)) {
                        val h = videoGroup.getTrackFormat(i).height
                        if (h > 0) activeAutoHeight = h
                        break
                    }
                }
            }
            Log.d("NuvioYTPlayer", "Tracks: video=$hasVideo audio=$hasAudio h=$activeAutoHeight auto=$isAutoQuality vol=${exoPlayer.volume}")
        }

        override fun onPlayerError(error: PlaybackException) {
            stallWatchdogJob?.cancel()
            val httpErr = findHttpError(error)
            val httpCode = httpErr?.responseCode
            val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val item = currentItem
            val opt = selectedQuality
            val data = bundle
            Log.e(
                "NuvioYTPlayer",
                "Playback error client=${data?.sourceClient} itag=${opt?.videoDash?.itag} stage=$fallbackStage refresh=$refreshAttempts http=$httpCode code=${error.errorCodeName} pos=${pos}ms",
                error,
            )

            val isBadHttp = error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS ||
                httpCode == 403 || httpCode == 410 || httpCode == 416
            val isNetworkRecoverable =
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                    error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE ||
                    error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED
            val forceNonDash = httpCode == 416 ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE ||
                error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED

            if ((isBadHttp || isNetworkRecoverable) && item != null && refreshAttempts < 4 && !isRecovering) {
                recoverWithNextClient(
                    item = item,
                    reason = "http=${httpCode ?: error.errorCodeName}",
                    pos = pos,
                    preferredHeight = opt?.height ?: AppSettingsStore.current.defaultQualityHeight,
                    forceNonDash = forceNonDash,
                )
                return
            }

            fallbackLocally(opt, data, pos, error)
        }

        private fun findHttpError(error: Throwable?): HttpDataSource.InvalidResponseCodeException? {
            var cur = error
            var depth = 0
            while (cur != null && depth < 6) {
                if (cur is HttpDataSource.InvalidResponseCodeException) return cur
                cur = cur.cause
                depth++
            }
            return null
        }

        private fun fallbackLocally(
            opt: QualityOption?,
            data: StreamBundle?,
            pos: Long,
            error: PlaybackException,
        ) {
            when {
                fallbackStage == 0 && opt != null && opt.isAdaptive && opt.audioUrl != null -> {
                    playOption(opt, startPosMs = pos, stage = 1)
                }
                fallbackStage < 2 -> {
                    val lowerH264 = data?.qualities?.firstOrNull {
                        it.isAdaptive && it.height <= 1080 && it.height < (opt?.height ?: 2160) &&
                            it.codecHint == "H.264"
                    }
                    val progressive = data?.qualities?.firstOrNull { !it.isAdaptive }
                    when {
                        lowerH264 != null && opt != null && opt.height > 1080 -> {
                            playOption(lowerH264, startPosMs = pos, stage = 1)
                        }
                        progressive != null -> {
                            playOption(progressive, startPosMs = pos, stage = 2)
                        }
                        else -> {
                            isBuffering = false
                            PlayerBridge.isTransitioningTrack = false
                            PlayerBridge.releaseTransitionWakeLock()
                            errorMsg = "Playback error: ${error.errorCodeName}"
                        }
                    }
                }
                else -> {
                    isBuffering = false
                    PlayerBridge.isTransitioningTrack = false
                    PlayerBridge.releaseTransitionWakeLock()
                    errorMsg = "Playback error: ${error.errorCodeName}"
                }
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            isBuffering = playbackState == Player.STATE_BUFFERING || isLoadingStream
            if (playbackState == Player.STATE_READY) {
                stallWatchdogJob?.cancel()
                PlayerBridge.isTransitioningTrack = false
                PlayerBridge.releaseTransitionWakeLock()
                errorMsg = null
                isRecovering = false
                isVideoTransitioning = false
                val dur = exoPlayer.duration
                if (dur > 0L) durationMs = dur
            } else if (playbackState == Player.STATE_BUFFERING && exoPlayer.playWhenReady && !isLoadingStream && !isRecovering) {
                startStallWatchdog()
            } else if (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE) {
                stallWatchdogJob?.cancel()
            }
            if (playbackState == Player.STATE_ENDED) {
                currentItem?.let { TasteStore.clearContinueWatching(it.id) }
            }
            if (playbackState == Player.STATE_ENDED) {
                if (sleepTimerRemainingSec == -1) {
                    sleepTimerRemainingSec = 0
                    PlayerBridge.isTransitioningTrack = false
                    PlayerBridge.releaseTransitionWakeLock()
                    exoPlayer.pause()
                    return
                }
                when (repeatMode) {
                    VisionRepeatMode.ONE -> {
                        exoPlayer.seekTo(0L)
                        exoPlayer.playWhenReady = !pauseUntilUserStarts
                        return
                    }
                    VisionRepeatMode.ALL -> {
                        if (queue.isNotEmpty()) {
                            PlayerBridge.isTransitioningTrack = true
                            PlayerBridge.acquireTransitionWakeLock(context)
                            playAt((currentIndex + 1) % queue.size)
                            return
                        }
                    }
                    VisionRepeatMode.OFF -> {
                        if (AppSettingsStore.current.autoplayRadio && currentIndex + 1 < queue.size) {
                            PlayerBridge.isTransitioningTrack = true
                            PlayerBridge.acquireTransitionWakeLock(context)
                            playAt(currentIndex + 1)
                        } else {
                            PlayerBridge.isTransitioningTrack = false
                            PlayerBridge.releaseTransitionWakeLock()
                        }
                    }
                }
            }
        }
    }

    private fun startStallWatchdog() {
        stallWatchdogJob?.cancel()
        val startPos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val startBuffered = exoPlayer.bufferedPosition.coerceAtLeast(0L)
        val watchItem = currentItem ?: return
        stallWatchdogJob = scope.launch {
            delay(12_000L)
            if (currentItem?.id != watchItem.id) return@launch
            if (!exoPlayer.playWhenReady || exoPlayer.playbackState != Player.STATE_BUFFERING) return@launch
            if (isLoadingStream || isRecovering || refreshAttempts >= 4) return@launch
            val nowPos = exoPlayer.currentPosition.coerceAtLeast(0L)
            val nowBuffered = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            val progressed = (nowPos - startPos) > 1_000L || (nowBuffered - startBuffered) > 2_000L
            if (!progressed) {
                Log.w(
                    "NuvioYTPlayer",
                    "Stall watchdog triggered on ${watchItem.id} (client=${bundle?.sourceClient} pos=${nowPos}ms buf=${nowBuffered}ms) — stepping down & rotating client",
                )
                val baseHeight = if (isAutoQuality && activeAutoHeight > 0) {
                    activeAutoHeight
                } else {
                    selectedQuality?.height ?: effectiveAutoMaxHeight(
                        AppSettingsStore.current.defaultQualityHeight,
                        NetworkMonitor.networkType.value,
                    )
                }
                recoverWithNextClient(
                    item = watchItem,
                    reason = "stall>12s",
                    pos = nowPos,
                    preferredHeight = baseHeight,
                    forceNonDash = refreshAttempts >= 3,
                )
            }
        }
    }

    private fun recoverWithNextClient(
        item: VideoItem,
        reason: String,
        pos: Long,
        preferredHeight: Int,
        forceNonDash: Boolean,
    ) {
        val t0 = System.currentTimeMillis()
        val previous = bundle
        val urlAgeMs = if (previous != null) System.currentTimeMillis() - previous.extractedAtMs else 0L
        val retrySameFreshClient = refreshAttempts == 0 &&
            previous?.sourceClient.equals("VISIONOS", ignoreCase = true) &&
            urlAgeMs > 45_000L
        if (!retrySameFreshClient) {
            previous?.sourceClient?.takeIf { it.isNotBlank() }?.let { failedClients.add(it.uppercase()) }
        }
        YouTubeEngine.invalidateStream(item.id)
        refreshAttempts++
        isRecovering = true
        isBuffering = true
        errorMsg = null
        val stepDown = reason.startsWith("stall") || refreshAttempts >= 2
        val readyWarm = prewarmedBundle?.takeIf {
            it.videoId == item.id && (System.currentTimeMillis() - it.extractedAtMs) < 90_000L
        }
        prewarmedBundle = null
        loadJob?.cancel()
        loadJob = scope.launch {
            val result = if (readyWarm != null && refreshAttempts == 1) {
                Result.success(readyWarm)
            } else {
                runCatchingCancellable {
                    YouTubeEngine.loadStreamData(
                        videoId = item.id,
                        forceRefresh = true,
                        excludeClients = if (retrySameFreshClient) emptySet() else failedClients.toSet(),
                    )
                }
            }
            result.onSuccess { fresh ->
                isRecovering = false
                if (currentItem?.id != item.id) return@onSuccess
                val merged = if (previous != null) {
                    fresh.copy(
                        related = fresh.related.ifEmpty { previous.related },
                        uploaderUrl = fresh.uploaderUrl.ifBlank { previous.uploaderUrl },
                        uploaderAvatar = fresh.uploaderAvatar.ifBlank { previous.uploaderAvatar },
                        uploaderVerified = fresh.uploaderVerified || previous.uploaderVerified,
                        uploaderSubscribers = if (fresh.uploaderSubscribers >= 0L) fresh.uploaderSubscribers else previous.uploaderSubscribers,
                    )
                } else fresh
                bundle = merged
                // On attempt 2+, if HLS manifest is available on a non-VISIONOS client, prefer it (avoids DASH 403)
                if (!merged.hlsUrl.isNullOrBlank() && refreshAttempts >= 2 && forceNonDash) {
                    val meta = MediaMetadata.Builder()
                        .setTitle(merged.title)
                        .setArtist(merged.author)
                        .setArtworkUri(Uri.parse(merged.thumbnail))
                        .build()
                    val hls = HlsMediaSource.Factory(dataSourceFactory)
                        .setLoadErrorHandlingPolicy(loadErrorPolicy)
                        .createMediaSource(MediaItem.Builder().setUri(merged.hlsUrl).setMediaMetadata(meta).build())
                    Log.d(
                        "NuvioYTPlayer",
                        "Recovered ${item.id} ($reason) -> client=${merged.sourceClient} HLS at ${pos}ms in ${System.currentTimeMillis() - t0}ms (attempt=$refreshAttempts)",
                    )
                    exoPlayer.setMediaSource(hls)
                    exoPlayer.prepare()
                    if (pos > 0L) exoPlayer.seekTo(pos)
                    exoPlayer.volume = 1f
                    exoPlayer.playWhenReady = !pauseUntilUserStarts
                    return@onSuccess
                }
                val targetOpt = pickQualityAfterRefresh(
                    data = merged,
                    requestedHeight = preferredHeight,
                    stepDown = stepDown,
                )
                if (targetOpt != null) {
                    val nextStage = when {
                        !targetOpt.isAdaptive -> 2
                        forceNonDash || refreshAttempts >= 3 -> 1
                        else -> 0
                    }
                    Log.d(
                        "NuvioYTPlayer",
                        "Recovered ${item.id} ($reason) -> client=${merged.sourceClient} ${targetOpt.label} stage=$nextStage at ${pos}ms in ${System.currentTimeMillis() - t0}ms (attempt=$refreshAttempts, freshSame=$retrySameFreshClient)",
                    )
                    playOption(targetOpt, startPosMs = pos, stage = nextStage, useAbrAuto = isAutoQuality && !stepDown)
                } else {
                    isBuffering = false
                    reportPlayerFailure(
                        tag = "no_playable_streams_recovery",
                        videoId = item.id,
                        message = "No playable streams found after recovery ($reason)",
                        sourceClient = merged.sourceClient,
                        qualitiesCount = merged.qualities.size,
                        extraInfo = mapOf("reason" to reason, "is_live" to merged.isLive.toString()),
                    )
                    errorMsg = "No playable streams found"
                }
            }.onFailure { err ->
                isRecovering = false
                if (currentItem?.id != item.id) return@onFailure
                Log.e("NuvioYTPlayer", "Recovery failed for ${item.id} ($reason): ${err.message}")
                reportPlayerFailure(
                    tag = "recovery_failed",
                    videoId = item.id,
                    message = err.message ?: "Recovery failed",
                    throwable = err,
                    extraInfo = mapOf("reason" to reason),
                )
                isBuffering = false
                errorMsg = "Stream unavailable — tap Retry"
            }
        }
    }

    private fun reportPlayerFailure(
        tag: String,
        videoId: String,
        message: String,
        throwable: Throwable? = null,
        sourceClient: String? = bundle?.sourceClient,
        qualitiesCount: Int? = bundle?.qualities?.size,
        extraInfo: Map<String, String> = emptyMap(),
    ) {
        runCatching {
            io.sentry.Sentry.withScope { scope ->
                scope.setTag("player_error", tag)
                scope.setTag("source_client", sourceClient?.ifBlank { "unknown" } ?: "unknown")
                if (YouTubeEngine.isBotBlockError(throwable)) {
                    scope.setTag("youtube_access_error", "login_required")
                    scope.setExtra("youtube_verification_required", "true")
                }
                scope.setExtra("video_id", videoId)
                if (qualitiesCount != null) scope.setExtra("qualities_count", qualitiesCount.toString())
                extraInfo.forEach { (k, v) -> scope.setExtra(k, v) }
                if (throwable != null) {
                    io.sentry.Sentry.captureException(throwable)
                } else {
                    io.sentry.Sentry.captureMessage("$tag: $message", io.sentry.SentryLevel.ERROR)
                }
            }
        }
    }

    private fun pickQualityAfterRefresh(
        data: StreamBundle,
        requestedHeight: Int,
        stepDown: Boolean,
    ): QualityOption? {
        if (stepDown) {
            return data.qualities.firstOrNull {
                it.isAdaptive && it.height <= minOf(requestedHeight, 1080) && it.codecHint == "H.264"
            } ?: data.qualities.firstOrNull {
                it.isAdaptive && it.height < requestedHeight
            } ?: data.qualities.firstOrNull { !it.isAdaptive }
                ?: data.qualities.firstOrNull()
        }
        return data.qualities.firstOrNull { it.height == requestedHeight && it.codecHint == "H.264" }
            ?: data.qualities.firstOrNull { it.height == requestedHeight }
            ?: data.qualities.filter { it.height <= requestedHeight }.maxByOrNull { it.height }
            ?: data.qualities.firstOrNull()
    }

    fun retryCurrent() {
        val item = currentItem ?: return
        failedClients.clear()
        refreshAttempts = 0
        YouTubeEngine.invalidateStream(item.id)
        loadCurrent(item)
    }

    init {
        exoPlayer.addListener(playerListener)
        PlayerBridge.hasNextProvider = { currentIndex + 1 < queue.size }
        PlayerBridge.hasPrevProvider = { currentIndex > 0 }
        PlayerBridge.onSkipNext = { skipNext() }
        PlayerBridge.onSkipPrevious = { skipPrevious() }
        // Reattach seamlessly if Android/One UI ever recreated MainActivity while audio kept playing
        if (PlayerBridge.isVideoActive &&
            PlayerBridge.activeQueue.isNotEmpty() &&
            exoPlayer.playbackState != Player.STATE_IDLE
        ) {
            queue = PlayerBridge.activeQueue
            currentIndex = PlayerBridge.activeIndex.coerceIn(0, queue.lastIndex)
            bundle = PlayerBridge.activeBundle
            selectedQuality = PlayerBridge.activeQuality
            isMinimized = PlayerBridge.activeIsMinimized
            isSaved = PlayerBridge.activeIsSaved
            reaction = PlayerBridge.activeReaction
            isPlaying = exoPlayer.isPlaying
            isBuffering = exoPlayer.playbackState == Player.STATE_BUFFERING
            positionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            durationMs = exoPlayer.duration.takeIf { it > 0L } ?: (currentItem?.durationSec ?: 0L) * 1000L
            bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            isResumingFromSavedPosition = currentItem?.let {
                positionMs >= 5_000L &&
                    durationMs > 0L &&
                    positionMs < durationMs - 10_000L &&
                    positionMs.toFloat() / durationMs.toFloat() < 0.94f
            } == true
            isVideoTransitioning = false
        }
    }

    private fun syncSnapshot() {
        if (queue.isNotEmpty()) {
            PlayerBridge.saveSnapshot(
                queue = queue,
                index = currentIndex,
                bundle = bundle,
                quality = selectedQuality,
                isMinimized = isMinimized,
                isSaved = isSaved,
                reaction = reaction,
            )
        } else {
            PlayerBridge.clearSnapshot()
        }
    }

    fun openVideo(
        item: VideoItem,
        startMinimized: Boolean = false,
        startPaused: Boolean = false,
    ) {
        val existingIdx = queue.indexOfFirst { it.id == item.id }
        isMinimized = startMinimized
        pauseUntilUserStarts = startPaused
        if (currentItem?.id == item.id) {
            // Same video already loaded — just expand back up with zero reload!
            return
        }
        playbackSpeed = AppSettingsStore.current.defaultSpeed
        if (existingIdx >= 0) {
            playAt(existingIdx)
        } else {
            isPlaylistQueue = false
            manualQueueIds.clear()
            queue = listOf(item)
            currentIndex = 0
            loadCurrent(item)
        }
    }

    fun playAt(index: Int) {
        val target = queue.getOrNull(index) ?: return
        currentIndex = index
        isVideoTransitioning = true
        videoSwitchCount++
        loadCurrent(target)
    }

    /** Plays a video selected from the Related Videos / filtered chips list with transition state. */
    fun playRelated(item: VideoItem, fromList: List<VideoItem> = emptyList()) {
        if (currentItem?.id == item.id) return
        isPlaylistQueue = false
        val manualTail = queue.drop(currentIndex + 1).filter { it.id in manualQueueIds && it.id != item.id }
        val nextUp = fromList.filter { it.id != item.id && !it.isLive && it.id !in manualQueueIds }.take(15)
        queue = listOf(item) + manualTail + nextUp
        currentIndex = 0
        isVideoTransitioning = true
        videoSwitchCount++
        loadCurrent(item)
    }

    fun skipNext() {
        if (currentIndex + 1 < queue.size) playAt(currentIndex + 1)
    }

    fun skipPrevious() {
        if (exoPlayer.currentPosition > 3_500L || currentIndex <= 0) {
            seekTo(0L)
        } else {
            playAt(currentIndex - 1)
        }
    }

    fun playNextInQueue(item: VideoItem) {
        if (queue.isEmpty()) {
            openVideo(item)
            return
        }
        val cleaned = queue.toMutableList()
        val existingIdx = cleaned.indexOfFirst { it.id == item.id }
        if (existingIdx == currentIndex) return
        if (existingIdx >= 0) {
            cleaned.removeAt(existingIdx)
            if (existingIdx < currentIndex) currentIndex--
        }
        val insertAt = (currentIndex + 1).coerceIn(0, cleaned.size)
        cleaned.add(insertAt, item)
        manualQueueIds += item.id
        queue = cleaned
        syncSnapshot()
    }

    fun addLastInQueue(item: VideoItem) {
        if (queue.isEmpty()) {
            openVideo(item)
            return
        }
        if (queue.any { it.id == item.id }) return
        manualQueueIds += item.id
        queue = queue + item
        syncSnapshot()
    }

    fun removeFromQueue(index: Int) {
        if (index !in queue.indices || queue.size <= 1) return
        val mutable = queue.toMutableList()
        val wasCurrent = index == currentIndex
        mutable.removeAt(index)
        when {
            index < currentIndex -> {
                currentIndex--
                queue = mutable
            }
            wasCurrent -> {
                val nextIdx = index.coerceAtMost(mutable.lastIndex)
                queue = mutable
                currentIndex = nextIdx
                loadCurrent(mutable[nextIdx])
            }
            else -> {
                queue = mutable
            }
        }
        syncSnapshot()
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        if (fromIndex !in queue.indices || toIndex !in queue.indices || fromIndex == toIndex) return
        val mutable = queue.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        currentIndex = when {
            currentIndex == fromIndex -> toIndex
            fromIndex < currentIndex && toIndex >= currentIndex -> currentIndex - 1
            fromIndex > currentIndex && toIndex <= currentIndex -> currentIndex + 1
            else -> currentIndex
        }
        queue = mutable
        syncSnapshot()
    }

    fun shuffleUpcomingQueue() {
        if (queue.size <= currentIndex + 2) return
        val head = queue.take(currentIndex + 1)
        val tail = queue.drop(currentIndex + 1).shuffled()
        queue = head + tail
        syncSnapshot()
    }

    fun cycleRepeatMode() {
        repeatMode = when (repeatMode) {
            VisionRepeatMode.OFF -> VisionRepeatMode.ALL
            VisionRepeatMode.ALL -> VisionRepeatMode.ONE
            VisionRepeatMode.ONE -> VisionRepeatMode.OFF
        }
    }

    fun openPlaylist(items: List<VideoItem>, startIndex: Int = 0) {
        if (items.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, items.lastIndex)
        isPlaylistQueue = true
        manualQueueIds.clear()
        queue = items
        currentIndex = safeIdx
        isMinimized = false
        playbackSpeed = AppSettingsStore.current.defaultSpeed
        loadCurrent(items[safeIdx])
    }

    fun togglePlayback() {
        if (exoPlayer.isPlaying) {
            currentItem?.let { TasteStore.recordPosition(it.id, exoPlayer.currentPosition, durationMs) }
            exoPlayer.pause()
        } else {
            pauseUntilUserStarts = false
            exoPlayer.play()
        }
    }

    fun seekTo(posMs: Long) {
        exoPlayer.seekTo(posMs)
        positionMs = posMs.coerceAtLeast(0L)
    }

    fun seekBy(deltaMs: Long): Long {
        val dur = exoPlayer.duration.takeIf { it > 0L } ?: durationMs
        val target = (exoPlayer.currentPosition + deltaMs).let {
            if (dur > 0L) it.coerceIn(0L, dur) else it.coerceAtLeast(0L)
        }
        seekTo(target)
        return target
    }

    fun setSpeed(speed: Float) {
        playbackSpeed = speed
        exoPlayer.playbackParameters = PlaybackParameters(speed)
    }

    fun minimize() {
        isMinimized = true
        syncSnapshot()
    }

    fun expand() {
        isMinimized = false
        syncSnapshot()
    }

    fun toggleSaved() {
        val item = currentItem ?: return
        isSaved = TasteStore.toggleSaved(item)
        syncSnapshot()
        onLibraryChanged()
    }

    fun toggleLike() {
        val item = currentItem ?: return
        reaction = TasteStore.toggleLike(item)
        syncSnapshot()
    }

    fun toggleDislike() {
        val item = currentItem ?: return
        reaction = TasteStore.toggleDislike(item)
        syncSnapshot()
    }

    fun refreshProgress() {
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        positionMs = pos
        val dur = exoPlayer.duration
        if (dur > 0L) durationMs = dur
        bufferedMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
        val item = currentItem
        val appPrefs = AppSettingsStore.current
        if (item != null && !item.isLive && !isBuffering &&
            appPrefs.sponsorBlockEnabled && appPrefs.sponsorBlockAutoSkip &&
            sponsorSegments.isNotEmpty()
        ) {
            val hit = sponsorSegments.firstOrNull { seg ->
                seg.uuid !in skippedSponsorUuids &&
                    pos >= seg.startMs &&
                    pos < seg.endMs - 400L
            }
            if (hit != null) {
                skippedSponsorUuids += hit.uuid
                val targetMs = if (dur > 0L) hit.endMs.coerceAtMost(dur - 250L) else hit.endMs
                seekTo(targetMs)
                sponsorNotice = SponsorNotice(
                    label = hit.label,
                    fromMs = pos,
                    toMs = targetMs,
                    segmentUuid = hit.uuid,
                )
                sponsorNoticeJob?.cancel()
                sponsorNoticeJob = scope.launch {
                    delay(4_500L)
                    sponsorNotice = null
                }
                Log.d("VisionSponsorBlock", "Auto-skipped ${hit.category} (${pos}ms -> ${targetMs}ms) on ${item.id}")
                return
            }
        }
        if (item != null && !item.isLive && dur > 0L && kotlin.math.abs(pos - lastSavedPosMs) >= 5_000L) {
            lastSavedPosMs = pos
            if (exoPlayer.playWhenReady) {
                TasteStore.recordContinueWatching(item, pos, dur)
            } else {
                TasteStore.recordPosition(item.id, pos, dur)
            }
        }
        // Silently refresh the next queued track's URL in the last 35s so background
        // auto-advance starts immediately without hitting an expired stream or Doze stall.
        if (item != null && !item.isLive && dur > 0L && (dur - pos) in 5_000L..35_000L) {
            val nextItem = queue.getOrNull(currentIndex + 1)
                ?: if (repeatMode == VisionRepeatMode.ALL) queue.firstOrNull() else null
            if (nextItem != null && nextItem.id != item.id && lastPrefetchedNextId != nextItem.id) {
                lastPrefetchedNextId = nextItem.id
                scope.launch {
                    runCatchingCancellable { YouTubeEngine.prefetchStreamData(nextItem.id) }
                }
            }
        }
        // Silently pre-warm a fresh URL once a VISIONOS stream passes 38s age,
        // so YouTube's ~48–64s Range 403 cutoff recovers instantly instead of pausing ~1.5s.
        val b = bundle
        if (item != null && b != null && !b.isLive &&
            b.sourceClient.equals("VISIONOS", ignoreCase = true) &&
            prewarmedForVideoId != item.id &&
            prewarmJob?.isActive != true &&
            pos >= 25_000L &&
            (System.currentTimeMillis() - b.extractedAtMs) >= 35_000L &&
            (dur <= 0L || dur - pos > 25_000L)
        ) {
            prewarmedForVideoId = item.id
            prewarmJob = scope.launch {
                runCatchingCancellable {
                    YouTubeEngine.loadStreamData(item.id, forceRefresh = true, excludeClients = emptySet())
                }.onSuccess { fresh ->
                    if (currentItem?.id == item.id && fresh.qualities.isNotEmpty()) {
                        prewarmedBundle = fresh
                        Log.d("NuvioYTPlayer", "Pre-warmed fresh URL for ${item.id} (${fresh.sourceClient})")
                    }
                }
            }
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        sleepTimerJob?.cancel()
        when {
            minutes == 0 -> sleepTimerRemainingSec = 0
            minutes < 0 -> sleepTimerRemainingSec = -1
            else -> {
                sleepTimerRemainingSec = minutes * 60
                sleepTimerJob = scope.launch {
                    while (sleepTimerRemainingSec > 0) {
                        delay(1_000L)
                        sleepTimerRemainingSec--
                    }
                    if (exoPlayer.isPlaying) {
                        currentItem?.let { TasteStore.recordPosition(it.id, exoPlayer.currentPosition, durationMs) }
                        exoPlayer.pause()
                    }
                }
            }
        }
    }

    fun undoSponsorSkip() {
        val notice = sponsorNotice ?: return
        sponsorNoticeJob?.cancel()
        sponsorNotice = null
        skippedSponsorUuids += notice.segmentUuid
        seekTo(notice.fromMs)
    }

    fun close() {
        persistCurrentPosition()
        currentItem?.let { TasteStore.clearContinueWatching(it.id) }
        loadJob?.cancel()
        stallWatchdogJob?.cancel()
        prewarmJob?.cancel()
        artworkJob?.cancel()
        sponsorJob?.cancel()
        sponsorNoticeJob?.cancel()
        sleepTimerJob?.cancel()
        sleepTimerRemainingSec = 0
        sponsorSegments = emptyList()
        chapters = emptyList()
        sponsorNotice = null
        skippedSponsorUuids.clear()
        prewarmedBundle = null
        prewarmedForVideoId = null
        lastPrefetchedNextId = null
        PlayerBridge.isTransitioningTrack = false
        PlayerBridge.releaseTransitionWakeLock()
        isRecovering = false
        refreshAttempts = 0
        failedClients.clear()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        PlayerBridge.isVideoActive = false
        PlayerBridge.clearSnapshot()
        queue = emptyList()
        currentIndex = 0
        bundle = null
        selectedQuality = null
        isMinimized = false
        isPlaying = false
        isBuffering = false
        isVideoTransitioning = false
        positionMs = 0L
        durationMs = 0L
        errorMsg = null
    }

    fun dispose() {
        persistCurrentPosition()
        syncSnapshot()
        com.nuvioyt.app.data.party.PartyRepository.detachHost(this)
        loadJob?.cancel()
        stallWatchdogJob?.cancel()
        prewarmJob?.cancel()
        artworkJob?.cancel()
        sponsorJob?.cancel()
        sponsorNoticeJob?.cancel()
        sleepTimerJob?.cancel()
        exoPlayer.removeListener(playerListener)
    }

    private fun persistCurrentPosition() {
        val item = currentItem ?: return
        val currentBundle = bundle ?: return
        if (item.isLive || currentBundle.isLive || currentBundle.videoId != item.id) return

        val duration = exoPlayer.duration.takeIf { it > 0L }
            ?: (currentBundle.durationSec.takeIf { it > 0L } ?: item.durationSec) * 1000L
        if (duration > 0L) {
            TasteStore.recordPosition(
                videoId = item.id,
                posMs = exoPlayer.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
            )
        }
    }

    fun playAutoQuality(startPosMs: Long = exoPlayer.currentPosition.coerceAtLeast(0L)) {
        val data = bundle ?: return
        val prefs = AppSettingsStore.current
        val maxHeight = effectiveAutoMaxHeight(prefs.defaultQualityHeight, NetworkMonitor.networkType.value)
        val initial = (if (prefs.preferH264) {
            data.qualities.firstOrNull { it.height == maxHeight && it.codecHint == "H.264" }
        } else null)
            ?: data.qualities.firstOrNull { it.height == maxHeight }
            ?: data.qualities.filter { it.height <= maxHeight }.maxByOrNull { it.height }
            ?: data.qualities.firstOrNull()
            ?: return
        playOption(initial, startPosMs = startPosMs, stage = 0, useAbrAuto = true)
    }

    fun playOption(
        opt: QualityOption,
        startPosMs: Long = 0L,
        stage: Int = 0,
        useAbrAuto: Boolean = false,
    ) {
        val item = currentItem ?: return
        selectedQuality = opt
        isAutoQuality = useAbrAuto
        if (!useAbrAuto) activeAutoHeight = opt.height
        fallbackStage = stage
        val vDash = opt.videoDash
        val aDash = opt.audioDash
        val durSec = (bundle?.durationSec ?: item.durationSec).coerceAtLeast(1L)

        val titleStr = bundle?.title ?: item.title
        val artistStr = bundle?.author ?: item.author
        val thumbUrl = bundle?.thumbnail ?: item.thumbnail
        val meta = MediaMetadata.Builder()
            .setTitle(titleStr)
            .setArtist(artistStr)
            .setDisplayTitle(titleStr)
            .setSubtitle(artistStr)
            .setArtworkUri(Uri.parse(thumbUrl))
            .build()
        PlayerBridge.notifyMetadataUpdated(meta)
        fetchArtworkForNotification(item.id, titleStr, artistStr, thumbUrl)

        val source = when {
            stage == 0 && opt.isAdaptive && vDash != null && aDash != null &&
                vDash.hasValidRanges && aDash.hasValidRanges -> {
                val abrTracks = if (useAbrAuto) {
                    val prefs = AppSettingsStore.current
                    val maxH = effectiveAutoMaxHeight(prefs.defaultQualityHeight, NetworkMonitor.networkType.value)
                    YouTubeEngine.selectAbrVideoTracks(
                        qualities = bundle?.qualities.orEmpty(),
                        maxHeight = maxH,
                        preferH264 = prefs.preferH264,
                    ).takeIf { it.isNotEmpty() } ?: listOf(vDash)
                } else {
                    listOf(vDash)
                }
                val mpdXml = runCatching {
                    YouTubeEngine.buildAdaptiveDashMpd(durSec, abrTracks, aDash)
                }.getOrNull()
                val manifest = mpdXml?.let { xml ->
                    runCatching {
                        DashManifestParser().parse(
                            Uri.parse("https://www.youtube.com/watch?v=${item.id}"),
                            xml.byteInputStream(Charsets.UTF_8),
                        )
                    }.getOrNull()
                }
                if (manifest != null) {
                    val mediaItem = MediaItem.Builder()
                        .setUri("https://www.youtube.com/watch?v=${item.id}")
                        .setMediaMetadata(meta)
                        .build()
                    Log.d(
                        "NuvioYTPlayer",
                        "Playing ${if (useAbrAuto) "Auto ABR (${abrTracks.joinToString("/") { "${it.height}p" }})" else opt.label} via DASH (client=${bundle?.sourceClient})",
                    )
                    DashMediaSource.Factory(dataSourceFactory)
                        .setLoadErrorHandlingPolicy(loadErrorPolicy)
                        .createMediaSource(manifest, mediaItem)
                } else {
                    fallbackStage = 1
                    val vSrc = ProgressiveMediaSource.Factory(dataSourceFactory)
                        .setLoadErrorHandlingPolicy(loadErrorPolicy)
                        .createMediaSource(MediaItem.Builder().setUri(opt.videoUrl).setMediaMetadata(meta).build())
                    val aSrc = ProgressiveMediaSource.Factory(dataSourceFactory)
                        .setLoadErrorHandlingPolicy(loadErrorPolicy)
                        .createMediaSource(MediaItem.fromUri(opt.audioUrl!!))
                    MergingMediaSource(true, true, vSrc, aSrc)
                }
            }
            stage <= 1 && opt.isAdaptive && opt.audioUrl != null -> {
                fallbackStage = 1
                val vSrc = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .setLoadErrorHandlingPolicy(loadErrorPolicy)
                    .createMediaSource(MediaItem.Builder().setUri(opt.videoUrl).setMediaMetadata(meta).build())
                val aSrc = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .setLoadErrorHandlingPolicy(loadErrorPolicy)
                    .createMediaSource(MediaItem.fromUri(opt.audioUrl))
                MergingMediaSource(true, true, vSrc, aSrc)
            }
            else -> {
                fallbackStage = 2
                ProgressiveMediaSource.Factory(dataSourceFactory)
                    .setLoadErrorHandlingPolicy(loadErrorPolicy)
                    .createMediaSource(MediaItem.Builder().setUri(opt.videoUrl).setMediaMetadata(meta).build())
            }
        }

        PlayerBridge.isVideoActive = true
        syncSnapshot()
        PlayerBridge.ensureServiceStarted(context)

        exoPlayer.setMediaSource(source)
        exoPlayer.prepare()
        if (startPosMs > 0L) exoPlayer.seekTo(startPosMs)
        exoPlayer.volume = 1f
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
        exoPlayer.playWhenReady = !pauseUntilUserStarts
    }

    /**
     * Fetches crisp cover art bytes asynchronously and pushes them into MediaMetadata.artworkData
     * so Lock Screen, Control Panel, and Samsung One UI Now Bar display immediate high-res art
     * with zero video reload or stutter.
     */
    private fun fetchArtworkForNotification(
        videoId: String,
        title: String,
        artist: String,
        fallbackUrl: String,
    ) {
        artworkJob?.cancel()
        artworkJob = scope.launch {
            val candidates = if (videoId.length == 11) {
                listOf(
                    "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                    "https://i.ytimg.com/vi/$videoId/mqdefault.jpg",
                    fallbackUrl,
                ).distinct()
            } else {
                listOf(fallbackUrl)
            }
            val bytes = withContext(Dispatchers.IO) {
                for (url in candidates) {
                    if (url.isBlank()) continue
                    val got = runCatching {
                        val req = Request.Builder().url(url).build()
                        YouTubeEngine.httpClient.newCall(req).execute().use { resp ->
                            if (resp.isSuccessful) resp.body.bytes() else null
                        }
                    }.getOrNull()
                    if (got != null && got.size in 1_000..1_500_000) return@withContext got
                }
                null
            }
            if (currentItem?.id == videoId && bytes != null) {
                val richMeta = MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setDisplayTitle(title)
                    .setSubtitle(artist)
                    .setArtworkUri(Uri.parse(fallbackUrl))
                    .setArtworkData(bytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                    .build()
                PlayerBridge.notifyMetadataUpdated(richMeta)
            }
        }
    }

    private fun loadCurrent(item: VideoItem) {
        loadJob?.cancel()
        stallWatchdogJob?.cancel()
        prewarmJob?.cancel()
        artworkJob?.cancel()
        sponsorJob?.cancel()
        sponsorNoticeJob?.cancel()
        sleepTimerJob?.cancel()
        sleepTimerRemainingSec = 0
        isResumingFromSavedPosition = false
        sponsorSegments = emptyList()
        chapters = emptyList()
        sponsorNotice = null
        skippedSponsorUuids.clear()
        prewarmedBundle = null
        prewarmedForVideoId = null
        lastPrefetchedNextId = null
        PlayerBridge.isTransitioningTrack = true
        PlayerBridge.acquireTransitionWakeLock(context)
        isRecovering = false
        refreshAttempts = 0
        failedClients.clear()
        isLoadingStream = true
        isBuffering = true
        isVideoTransitioning = true
        errorMsg = null
        positionMs = 0L
        durationMs = item.durationSec * 1000L
        bufferedMs = 0L
        isSaved = TasteStore.isSaved(item.id)
        reaction = when {
            TasteStore.isLiked(item.id) -> 1
            TasteStore.isDisliked(item.id) -> -1
            else -> 0
        }
        if (item.title.isNotBlank()) {
            TasteStore.recordPlay(item)
            onLibraryChanged()
        }
        PlayerBridge.isVideoActive = true
        syncSnapshot()

        // Prefer private offline download when present (zero network, instant playback!)
        val offline = DownloadStore.getCompleted(item.id)
        if (offline != null && offline.hasValidFiles(context)) {
            val durSec = offline.video.durationSec.takeIf { it > 0L } ?: item.durationSec
            val syntheticBundle = StreamBundle(
                videoId = item.id,
                title = offline.video.title,
                author = offline.video.author,
                thumbnail = offline.video.thumbnail,
                views = offline.video.views,
                durationSec = durSec,
                description = "Playing offline from local VISION storage (${offline.qualityLabel} · ${DownloadStore.formatBytes(offline.totalBytes)}).",
                isLive = false,
                hlsUrl = null,
                qualities = emptyList(),
                related = emptyList(),
                uploaderUrl = offline.video.uploaderUrl,
                uploaderAvatar = offline.video.uploaderAvatar,
                sourceClient = "OFFLINE",
            )
            bundle = syntheticBundle
            selectedQuality = QualityOption(
                label = offline.qualityLabel,
                height = offline.height,
                videoUrl = offline.publicUri ?: offline.videoPath ?: offline.audioPath.orEmpty(),
                audioUrl = if (offline.publicUri == null && offline.videoPath != null) offline.audioPath else null,
                isAdaptive = offline.publicUri == null && offline.videoPath != null && offline.audioPath != null,
                codecHint = offline.codecHint,
            )
            isLoadingStream = false
            isVideoTransitioning = false
            durationMs = durSec * 1000L

            val meta = MediaMetadata.Builder()
                .setTitle(offline.video.title)
                .setArtist(offline.video.author)
                .setDisplayTitle(offline.video.title)
                .setSubtitle(offline.video.author)
                .setArtworkUri(Uri.parse(offline.video.thumbnail))
                .build()
            PlayerBridge.notifyMetadataUpdated(meta)
            fetchArtworkForNotification(item.id, offline.video.title, offline.video.author, offline.video.thumbnail)

            val localFactory = DefaultDataSource.Factory(context)
            val localSource = when {
                offline.publicUri != null -> {
                    val uri = Uri.parse(offline.publicUri)
                    ProgressiveMediaSource.Factory(localFactory)
                        .createMediaSource(MediaItem.Builder().setUri(uri).setMediaMetadata(meta).build())
                }
                offline.videoPath != null && offline.audioPath != null -> {
                    val vUri = Uri.fromFile(java.io.File(offline.videoPath))
                    val aUri = Uri.fromFile(java.io.File(offline.audioPath))
                    val vSrc = ProgressiveMediaSource.Factory(localFactory)
                        .createMediaSource(MediaItem.Builder().setUri(vUri).setMediaMetadata(meta).build())
                    val aSrc = ProgressiveMediaSource.Factory(localFactory)
                        .createMediaSource(MediaItem.fromUri(aUri))
                    MergingMediaSource(true, true, vSrc, aSrc)
                }
                else -> {
                    val path = offline.videoPath ?: offline.audioPath!!
                    val uri = Uri.fromFile(java.io.File(path))
                    ProgressiveMediaSource.Factory(localFactory)
                        .createMediaSource(MediaItem.Builder().setUri(uri).setMediaMetadata(meta).build())
                }
            }

            val saved = TasteStore.getSavedPosition(item.id)
            val durMs = durSec * 1000L
            val resumeMs = if (saved >= 5_000L && durMs > 0L && saved < durMs - 10_000L) saved else 0L
            lastSavedPosMs = resumeMs
            isResumingFromSavedPosition = resumeMs > 0L

            PlayerBridge.ensureServiceStarted(context)
            syncSnapshot()
            exoPlayer.setMediaSource(localSource)
            exoPlayer.prepare()
            if (resumeMs > 0L) exoPlayer.seekTo(resumeMs)
            exoPlayer.volume = 1f
            exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
            exoPlayer.playWhenReady = !pauseUntilUserStarts
            return
        }

        if (!item.isLive && AppSettingsStore.current.sponsorBlockEnabled) {
            sponsorJob = scope.launch {
                val segments = SponsorBlockClient.getSegments(item.id)
                if (currentItem?.id == item.id) {
                    sponsorSegments = segments
                }
            }
        }

        loadJob = scope.launch {
            runCatchingCancellable { YouTubeEngine.loadStreamData(item.id) }
                .onSuccess { data ->
                    if (currentItem?.id != item.id) return@onSuccess
                    bundle = data
                    // Enrich bare deep-link placeholders with real YouTube metadata before saving history.
                    val resolvedItem = if (item.title.isBlank() || item.author.isBlank() || item.thumbnail.isBlank()) {
                        val enriched = item.copy(
                            title = item.title.ifBlank { data.title },
                            author = item.author.ifBlank { data.author },
                            thumbnail = item.thumbnail.ifBlank { data.thumbnail },
                            uploaderUrl = item.uploaderUrl.ifBlank { data.uploaderUrl },
                            uploaderAvatar = item.uploaderAvatar.ifBlank { data.uploaderAvatar },
                            views = if (item.views >= 0L) item.views else data.views,
                            durationSec = if (item.durationSec > 0L) item.durationSec else data.durationSec,
                            isLive = item.isLive || data.isLive,
                        )
                        val updatedQ = queue.toMutableList()
                        if (currentIndex in updatedQ.indices && updatedQ[currentIndex].id == item.id) {
                            updatedQ[currentIndex] = enriched
                            queue = updatedQ
                        }
                        if (enriched.title.isNotBlank()) {
                            TasteStore.recordPlay(enriched)
                            onLibraryChanged()
                        }
                        enriched
                    } else {
                        item
                    }
                    chapters = ChapterParser.parse(data.description, data.durationSec * 1000L)
                    isLoadingStream = false
                    // Keep recommendations anchored to the CURRENTLY playing video (never stale earlier videos!)
                    // while preserving explicit Playlists and user-queued Play next / Play last items.
                    val updatedQueue = if (isPlaylistQueue) {
                        queue
                    } else {
                        val manualTail = queue.drop(currentIndex + 1).filter { it.id in manualQueueIds && it.id != item.id }
                        val manualIds = manualTail.map { it.id }.toSet()
                        val freshRelated = data.related
                            .filterNot { it.id == item.id || it.id in manualIds || TasteStore.isHiddenVideo(it) }
                            .take(15)
                        if (freshRelated.isNotEmpty()) {
                            val nextQ = listOf(resolvedItem) + manualTail + freshRelated
                            currentIndex = 0
                            queue = nextQ
                            nextQ
                        } else {
                            queue
                        }
                    }

                    if (data.isLive && data.hlsUrl != null) {
                        val meta = MediaMetadata.Builder()
                            .setTitle(data.title)
                            .setArtist(data.author)
                            .setDisplayTitle(data.title)
                            .setSubtitle(data.author)
                            .setArtworkUri(Uri.parse(data.thumbnail))
                            .build()
                        PlayerBridge.notifyMetadataUpdated(meta)
                        fetchArtworkForNotification(item.id, data.title, data.author, data.thumbnail)
                        val hls = HlsMediaSource.Factory(dataSourceFactory)
                            .setLoadErrorHandlingPolicy(loadErrorPolicy)
                            .createMediaSource(MediaItem.Builder().setUri(data.hlsUrl).setMediaMetadata(meta).build())
                        PlayerBridge.ensureServiceStarted(context)
                        exoPlayer.setMediaSource(hls)
                        exoPlayer.prepare()
                        exoPlayer.volume = 1f
                        exoPlayer.playWhenReady = !pauseUntilUserStarts
                    } else {
                        val prefs = AppSettingsStore.current
                        val preferredHeight = effectiveAutoMaxHeight(
                            prefs.defaultQualityHeight,
                            NetworkMonitor.networkType.value,
                        )
                        val initial = (if (prefs.preferH264) {
                            data.qualities.firstOrNull { it.height == preferredHeight && it.codecHint == "H.264" }
                        } else null)
                            ?: data.qualities.firstOrNull { it.height == preferredHeight }
                            ?: data.qualities.filter { it.height <= preferredHeight }.maxByOrNull { it.height }
                            ?: data.qualities.firstOrNull()
                        if (initial != null) {
                            val resumeMs = if (!data.isLive) {
                                val saved = TasteStore.getSavedPosition(item.id)
                                val durMs = data.durationSec * 1000L
                                if (saved >= 5_000L && durMs > 0L && saved < durMs - 10_000L) saved else 0L
                            } else 0L
                            lastSavedPosMs = resumeMs
                            isResumingFromSavedPosition = resumeMs > 0L
                            activeAutoHeight = initial.height
                            playOption(initial, startPosMs = resumeMs, useAbrAuto = true)
                        } else {
                            isBuffering = false
                            PlayerBridge.isTransitioningTrack = false
                            PlayerBridge.releaseTransitionWakeLock()
                            reportPlayerFailure(
                                tag = "no_playable_streams_initial",
                                videoId = item.id,
                                message = "No playable streams found on initial load",
                                sourceClient = data.sourceClient,
                                qualitiesCount = data.qualities.size,
                                extraInfo = mapOf(
                                    "is_live" to data.isLive.toString(),
                                    "has_hls" to (data.hlsUrl != null).toString(),
                                    "title" to data.title.take(80),
                                ),
                            )
                            errorMsg = "No playable streams found"
                        }
                    }

                    updatedQueue.getOrNull(currentIndex + 1)?.let { next ->
                        scope.launch { YouTubeEngine.prefetchStreamData(next.id) }
                    }
                    // If fallback InnerTube player returned no related items, fetch Up Next in background
                    if (data.related.isEmpty() && queue.size <= currentIndex + 1) {
                        scope.launch {
                            val q = "${data.author} ${data.title}".trim().take(48)
                            if (q.isNotBlank()) {
                                val found = YouTubeEngine.searchVideos(q)
                                    .filterNot { it.id == item.id || it.isLive || it.id in queue.map { v -> v.id } }
                                    .take(12)
                                if (found.isNotEmpty() && currentItem?.id == item.id) {
                                    queue = queue + found
                                    YouTubeEngine.prefetchStreamData(found.first().id)
                                }
                            }
                        }
                    }
                }
                .onFailure { err ->
                    if (currentItem?.id != item.id) return@onFailure
                    Log.e("NuvioYTPlayer", "loadStreamData failed for ${item.id}", err)
                    isLoadingStream = false
                    isBuffering = false
                    isVideoTransitioning = false
                    PlayerBridge.isTransitioningTrack = false
                    PlayerBridge.releaseTransitionWakeLock()
                    reportPlayerFailure(
                        tag = "load_stream_failed",
                        videoId = item.id,
                        message = err.message ?: "Failed to load video",
                        throwable = err,
                        extraInfo = mapOf("title" to item.title.take(80)),
                    )
                    errorMsg = YouTubeEngine.playbackErrorMessage(err)
                }
        }
    }
}

/**
 * Keeps Wi-Fi/Ethernet at the user's configured default height (1080p default),
 * while capping Auto playback to 720p on mobile data (like YouTube) to avoid buffering.
 */
internal fun effectiveAutoMaxHeight(
    defaultHeight: Int,
    networkType: NetworkType,
): Int = when (networkType) {
    NetworkType.WIFI, NetworkType.ETHERNET -> defaultHeight
    NetworkType.CELLULAR, NetworkType.NONE -> minOf(defaultHeight, 720)
}
