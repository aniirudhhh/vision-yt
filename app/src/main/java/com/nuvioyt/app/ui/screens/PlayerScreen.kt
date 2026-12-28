package com.nuvioyt.app.ui.screens

import com.nuvioyt.app.ui.components.VisionIcons

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.net.Uri
import android.text.Html
import android.view.LayoutInflater
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.ClickableText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp as floatLerp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.nuvioyt.app.R
import com.nuvioyt.app.data.AppSettingsStore
import com.nuvioyt.app.data.ChannelNavRequest
import com.nuvioyt.app.data.ChapterParser
import com.nuvioyt.app.data.DownloadStore
import com.nuvioyt.app.data.LyricsClient
import com.nuvioyt.app.data.LyricsResult
import com.nuvioyt.app.data.RelatedChip
import com.nuvioyt.app.data.RelatedChipKind
import com.nuvioyt.app.data.RelatedVideosClient
import com.nuvioyt.app.data.SubscribedChannel
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.data.party.PartyRepository
import com.nuvioyt.app.data.formatDuration
import com.nuvioyt.app.data.formatSubscribers
import com.nuvioyt.app.data.formatViews
import com.nuvioyt.app.player.PlayerHost
import com.nuvioyt.app.player.VisionRepeatMode
import com.nuvioyt.app.ui.components.AmbientGlowLayer
import com.nuvioyt.app.ui.components.ChaptersSheet
import com.nuvioyt.app.ui.components.ConfettiBurst
import com.nuvioyt.app.ui.components.DownloadQualitySheet
import com.nuvioyt.app.ui.components.DownloadQualitySheetContent
import com.nuvioyt.app.ui.components.SaveToPlaylistSheet
import com.nuvioyt.app.ui.components.SaveToPlaylistSheetContent
import com.nuvioyt.app.ui.components.SkeletonDescriptionBlock
import com.nuvioyt.app.ui.components.SkeletonLyricsBlock
import com.nuvioyt.app.ui.components.SkeletonVideoFeedList
import com.nuvioyt.app.ui.components.VideoFeedCard
import com.nuvioyt.app.ui.nuvio.components.NavbarGlassDivider
import com.nuvioyt.app.ui.nuvio.components.NuvioFloatingBottomSheet
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetActionRow
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetPageHeader
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetPageTransition
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.NuvioSurfaceEdge
import com.nuvioyt.app.ui.nuvio.theme.RobotoCondensed
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private enum class PlayerSettingsPage { ROOT, QUALITY, SPEED, DOWNLOAD, SLEEP_TIMER, QUEUE }
private enum class VideoMorePage { ROOT, SAVE_PLAYLIST, DOWNLOAD }
private enum class PlayerBottomPanel { DETAILS, LYRICS, DESCRIPTION, COMMENTS }

private val SpeedOptions = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
private val MiniWidth = 188.dp
private val MiniHeight = 106.dp // Crisp 16:9 floating YouTube mini-player window
private val MiniCornerRadius = 14.dp
private val MiniMarginEnd = 12.dp
private val MiniMarginBottomAboveNav = 98.dp

private fun Context.findActivity(): Activity? {
    var cur = this
    while (cur is ContextWrapper) {
        if (cur is Activity) return cur
        cur = cur.baseContext
    }
    return null
}

/**
 * Unified single-PlayerView morphing player (TextureView-backed for razor-sharp rounded corners):
 * - expandProgress = 1f -> full portrait/landscape player
 * - expandProgress = 0f -> YouTube's NEW floating rounded 16:9 live-video mini-player window!
 * - Zero flicker, zero reload, continuous 1:1 finger drag morph, spring settle, draggable mini-player.
 */
@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    host: PlayerHost,
    isInPip: Boolean,
    showNavbarBehindMini: Boolean,
    subscriptionsVersion: Int = 0,
    onOpenChannel: (ChannelNavRequest) -> Unit = {},
    onSubscriptionsChanged: () -> Unit = {},
    onMoreClick: (VideoItem) -> Unit = {},
    onExpandFractionChanged: (Float) -> Unit = {},
) {
    val currentItem = host.currentItem ?: return
    val exoPlayer = host.exoPlayer
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val palette = MaterialTheme.nuvioPalette
    val latestPalette = rememberUpdatedState(palette)

    val isLandscape = (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE && !host.isMinimized) || isInPip

    var scrubPosMs by remember { mutableStateOf<Long?>(null) }
    var resizeMode by remember { mutableStateOf(NuvioResizeMode.Fit) }
    var showRemainingTime by remember { mutableStateOf(false) }

    // Chrome, lock & gesture state
    var controlsVisible by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var interactionTick by remember { mutableIntStateOf(0) }
    var gestureFeedback by remember { mutableStateOf<NuvioGestureFeedback?>(null) }
    var feedbackTick by remember { mutableIntStateOf(0) }
    var holdSpeedActive by remember { mutableStateOf(false) }
    var preHoldSpeed by remember { mutableFloatStateOf(1.0f) }

    // Unified morph progress: 0f = floating mini-player, 1f = full player
    val expandAnim = remember { Animatable(if (host.isMinimized) 0f else 0f) }
    val fullscreenPushUpAnim = remember { Animatable(0f) }
    val fullscreenPullDownAnim = remember { Animatable(0f) }
    val fullscreenPinchScale = remember { Animatable(1f) }
    val view = LocalView.current
    LaunchedEffect(isLandscape) {
        fullscreenPushUpAnim.snapTo(0f)
        fullscreenPullDownAnim.snapTo(0f)
        fullscreenPinchScale.snapTo(1f)
    }
    // Draggable mini-player extra offset (snaps cleanly to left/right edge)
    val miniDockRight = remember { mutableStateOf(true) }
    val miniExtraX = remember { Animatable(0f) }
    val miniExtraY = remember { Animatable(0f) }

    // Animate smoothly whenever host.isMinimized toggles (open / expand / minimize)
    LaunchedEffect(host.isMinimized) {
        val target = if (host.isMinimized) 0f else 1f
        if (target == 1f) {
            miniExtraX.snapTo(0f)
            miniExtraY.snapTo(0f)
        }
        expandAnim.animateTo(
            targetValue = target,
            animationSpec = spring(
                dampingRatio = 0.88f,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }

    // Zero-recomposition morph state: read floats ONLY inside graphicsLayer {}!
    val isMiniState by remember {
        derivedStateOf { expandAnim.value < 0.05f && host.isMinimized }
    }
    val showBgLayer by remember {
        derivedStateOf { expandAnim.value > 0.01f }
    }
    val showDetailsLayer by remember {
        derivedStateOf { expandAnim.value > 0.36f }
    }
    val showFullControlsLayer by remember {
        derivedStateOf { expandAnim.value > 0.66f && !host.isMinimized }
    }
    val showMiniControlsLayer by remember {
        derivedStateOf { expandAnim.value < 0.34f }
    }
    val showAmbientLayer by remember {
        derivedStateOf { expandAnim.value > 0.72f }
    }
    val showMiniBorder by remember {
        derivedStateOf { expandAnim.value < 0.85f }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { expandAnim.value.coerceIn(0f, 1f) }.collect { frac ->
            onExpandFractionChanged(frac)
        }
    }

    // Modal sheets & lyrics panel
    val appSettings by AppSettingsStore.state.collectAsState()
    val partyState by PartyRepository.state.collectAsState()
    var showQualitySheet by remember { mutableStateOf(false) }
    var showSpeedSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showCommentsSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showChaptersSheet by remember { mutableStateOf(false) }
    var showDownloadSheet by remember { mutableStateOf(false) }
    var showPlayerSettingsSheet by remember { mutableStateOf(false) }
    var showSavePlaylistSheet by remember { mutableStateOf(false) }
    var showVideoMoreSheet by remember { mutableStateOf(false) }
    var showWatchPartySheet by remember { mutableStateOf(false) }
    val tasteProfile by TasteStore.profileFlow.collectAsState()
    val completedDownloads by DownloadStore.completed.collectAsState()
    val activeDownloads by DownloadStore.active.collectAsState()
    var showDescriptionSheet by remember { mutableStateOf(false) }
    var likeBurstKey by remember(currentItem.id) { mutableIntStateOf(0) }
    var subBurstKey by remember(currentItem.id) { mutableIntStateOf(0) }
    LaunchedEffect(likeBurstKey) {
        if (likeBurstKey > 0) {
            delay(740L)
            likeBurstKey = 0
        }
    }
    LaunchedEffect(subBurstKey) {
        if (subBurstKey > 0) {
            delay(740L)
            subBurstKey = 0
        }
    }
    var showLyricsPanel by remember { mutableStateOf(false) }
    var lyricsResult by remember(currentItem.id) { mutableStateOf<LyricsResult?>(null) }
    var isLoadingLyrics by remember(currentItem.id) { mutableStateOf(false) }
    var lyricsAttempted by remember(currentItem.id) { mutableStateOf(false) }

    // Portrait list scroll state + YouTube-style Related Videos filter chips
    val portraitListState = rememberLazyListState()
    val relatedAuthor = host.bundle?.author?.ifBlank { currentItem.author } ?: currentItem.author
    val relatedTitle = host.bundle?.title?.ifBlank { currentItem.title } ?: currentItem.title
    var relatedChips by remember(currentItem.id) {
        mutableStateOf(RelatedVideosClient.buildFallbackChips(relatedAuthor, relatedTitle))
    }
    var selectedChipId by remember(currentItem.id) { mutableStateOf(relatedChips.firstOrNull()?.id ?: "all") }
    var watchNextVideos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var isLoadingWatchNext by remember(currentItem.id) { mutableStateOf(true) }
    var nextRelatedToken by remember(currentItem.id) { mutableStateOf<String?>(null) }
    var isLoadingMoreRelated by remember(currentItem.id) { mutableStateOf(false) }
    val requestedRelatedTokens = remember(currentItem.id) { mutableSetOf<String>() }
    var chipFilteredVideos by remember(currentItem.id) { mutableStateOf<List<VideoItem>?>(null) }
    var isLoadingChipVideos by remember(currentItem.id) { mutableStateOf(false) }

    // Scroll calmly back to top of details/related whenever switching videos (single scroll call — no double animation!)
    LaunchedEffect(host.videoSwitchCount) {
        if (host.videoSwitchCount > 0) {
            runCatching {
                if (portraitListState.firstVisibleItemIndex > 2) {
                    portraitListState.scrollToItem(0)
                } else if (portraitListState.firstVisibleItemIndex > 0 || portraitListState.firstVisibleItemScrollOffset > 0) {
                    portraitListState.animateScrollToItem(0)
                }
            }
        }
    }

    // Fetch real YouTube Watch-Next filter chips (`All`, `From <Channel>`, `Related`, `For you`, topics)
    LaunchedEffect(currentItem.id) {
        isLoadingWatchNext = true
        try {
            val payload = RelatedVideosClient.fetchWatchNext(
                videoId = currentItem.id,
                author = relatedAuthor,
                title = relatedTitle,
            )
            if (payload.chips.isNotEmpty()) {
                relatedChips = payload.chips
                if (payload.chips.none { it.id == selectedChipId }) {
                    selectedChipId = payload.chips.first().id
                }
            }
            if (payload.videos.isNotEmpty()) {
                watchNextVideos = payload.videos
            }
            nextRelatedToken = payload.continuationToken
        } finally {
            isLoadingWatchNext = false
        }
    }

    // Combined "All" pool (prefers real Watch-Next items, falls back to bundle/queue related)
    val allRelatedPool = remember(watchNextVideos, host.bundle?.related, host.queue, currentItem.id) {
        val fromWatchNext = watchNextVideos.filter { it.id != currentItem.id && !it.isLive }
        val fromQueue = host.queue.filter { it.id != currentItem.id && !it.isLive }
        val fromBundle = host.bundle?.related.orEmpty().filter { it.id != currentItem.id && !it.isLive }
        (fromWatchNext + fromBundle + fromQueue).distinctBy { it.id }
    }

    val activeChip = relatedChips.firstOrNull { it.id == selectedChipId } ?: relatedChips.firstOrNull()
    val displayedRelatedVideos = remember(activeChip?.id, chipFilteredVideos, allRelatedPool) {
        if (activeChip == null || activeChip.kind == RelatedChipKind.ALL) {
            allRelatedPool
        } else {
            chipFilteredVideos.orEmpty()
        }
    }

    LaunchedEffect(selectedChipId, currentItem.id) {
        val chip = relatedChips.firstOrNull { it.id == selectedChipId } ?: return@LaunchedEffect
        if (chip.kind == RelatedChipKind.ALL) {
            chipFilteredVideos = null
            isLoadingChipVideos = false
            return@LaunchedEffect
        }
        isLoadingChipVideos = true
        val fetched = RelatedVideosClient.fetchChipVideos(
            videoId = currentItem.id,
            chip = chip,
            author = relatedAuthor,
            title = relatedTitle,
            allPool = allRelatedPool,
        )
        if (selectedChipId == chip.id) {
            chipFilteredVideos = fetched
            isLoadingChipVideos = false
        }
    }

    LaunchedEffect(activeChip?.id, currentItem.id, nextRelatedToken) {
        if (activeChip?.kind != RelatedChipKind.ALL) return@LaunchedEffect
        while (true) {
            snapshotFlow {
                val layout = portraitListState.layoutInfo
                val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
                layout.totalItemsCount > 0 && lastVisible >= layout.totalItemsCount - 5
            }.first { it }
            val token = nextRelatedToken ?: return@LaunchedEffect
            if (!requestedRelatedTokens.add(token)) return@LaunchedEffect
            isLoadingMoreRelated = true
            val page = try {
                RelatedVideosClient.fetchNextWatchNext(currentItem.id, token)
            } catch (cancelled: CancellationException) {
                requestedRelatedTokens.remove(token)
                throw cancelled
            } finally {
                isLoadingMoreRelated = false
            }
            if (page.videos.isNotEmpty()) {
                watchNextVideos = (watchNextVideos + page.videos).distinctBy { it.id }
            }
            nextRelatedToken = page.continuationToken
            if (page.continuationToken == null) {
                return@LaunchedEffect
            }
        }
    }

    LaunchedEffect(showLyricsPanel, currentItem.id) {
        if (showLyricsPanel && !lyricsAttempted) {
            isLoadingLyrics = true
            lyricsResult = LyricsClient.fetchLyrics(
                videoId = currentItem.id,
                title = host.bundle?.title ?: currentItem.title,
                author = host.bundle?.author ?: currentItem.author,
                durationSec = host.bundle?.durationSec ?: currentItem.durationSec,
            )
            isLoadingLyrics = false
            lyricsAttempted = true
        }
    }
    val anySheetOpen = showQualitySheet || showSpeedSheet || showQueueSheet
    val currentChapterTitle = remember(host.chapters, host.positionMs) {
        if (host.chapters.isEmpty()) null
        else {
            val idx = ChapterParser.currentChapterIndex(host.chapters, host.positionMs).coerceAtLeast(0)
            host.chapters.getOrNull(idx)?.title
        }
    }

    fun bumpInteraction() {
        interactionTick++
    }

    fun showTransientFeedback(feedback: NuvioGestureFeedback) {
        gestureFeedback = feedback
        feedbackTick++
    }

    fun setFullscreen(enable: Boolean) {
        activity?.requestedOrientation = if (enable) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    fun setSystemBarsHidden(hidden: Boolean) {
        val window = activity?.window ?: return
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (hidden) {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    fun requestMinimize() {
        if (isLandscape) setFullscreen(false)
        controlsVisible = false
        host.minimize()
    }

    // Keep screen awake while actively playing in foreground (full player, mini-player, or PiP)
    // FLAG_KEEP_SCREEN_ON only applies while the Activity is visible; Home/lock button still work normally.
    DisposableEffect(host.isPlaying, activity) {
        val window = activity?.window
        if (host.isPlaying) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    LaunchedEffect(isLandscape, isInPip) {
        if (!isInPip) setSystemBarsHidden(isLandscape)
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.window?.let { win ->
                win.attributes = win.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
            setSystemBarsHidden(false)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(controlsVisible, host.isPlaying, interactionTick, anySheetOpen, scrubPosMs, isLocked, host.isMinimized) {
        if (!host.isMinimized && controlsVisible && host.isPlaying && !anySheetOpen && scrubPosMs == null && !host.isLoadingStream) {
            delay(AppSettingsStore.current.controlsHideMs)
            controlsVisible = false
        }
    }

    LaunchedEffect(feedbackTick) {
        if (feedbackTick > 0 && !holdSpeedActive) {
            delay(950L)
            gestureFeedback = null
        }
    }

    // Back only intercepts when expanded (or fullscreen/locked) — NOT when minimized!
    BackHandler(enabled = !isInPip && !host.isMinimized) {
        when {
            showWatchPartySheet && isLandscape -> showWatchPartySheet = false
            showQueueSheet && isLandscape -> showQueueSheet = false
            !isLandscape && showCommentsSheet -> showCommentsSheet = false
            !isLandscape && showDescriptionSheet -> showDescriptionSheet = false
            !isLandscape && showLyricsPanel -> showLyricsPanel = false
            isLocked -> {
                controlsVisible = true
                bumpInteraction()
            }
            isLandscape -> setFullscreen(false)
            else -> requestMinimize()
        }
    }

    val latestIsLocked = rememberUpdatedState(isLocked)
    val latestIsLandscape = rememberUpdatedState(isLandscape)
    val latestPositionMs = rememberUpdatedState(host.positionMs)
    val latestDurationMs = rememberUpdatedState(host.durationMs)
    val latestSpeed = rememberUpdatedState(host.playbackSpeed)
    val latestIsLive = rememberUpdatedState(host.bundle?.isLive == true)
    val latestIsMinimized = rememberUpdatedState(host.isMinimized)

    fun seekBy(deltaMs: Long) {
        val target = host.seekBy(deltaMs)
        showTransientFeedback(
            NuvioGestureFeedback.TextFeedback(
                message = formatPlayerTime(target),
                secondary = formatSeekDelta(deltaMs),
                secondaryColor = latestPalette.value.accent,
            ),
        )
    }

    val qualityBadge = remember(host.selectedQuality) {
        host.selectedQuality?.let { opt ->
            val hLabel = when {
                opt.height >= 2160 -> "4K"
                opt.height >= 1440 -> "2K"
                opt.height > 0 -> "${opt.height}p"
                else -> opt.label
            }
            if (opt.codecHint.isNotBlank()) "$hLabel · ${opt.codecHint.uppercase()}" else hLabel
        }
    }

    val subtitleText = remember(host.bundle, currentItem) {
        listOf(
            host.bundle?.author ?: currentItem.author,
            formatViews(host.bundle?.views ?: currentItem.views),
        ).filter { it.isNotBlank() }.joinToString(" · ")
    }
    // Portrait view-only meta (avoids duplicating channel name directly above the channel row)
    val portraitMetaText = remember(host.bundle, currentItem) {
        formatViews(host.bundle?.views ?: currentItem.views)
    }

    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }

    // Single shared TextureView-backed PlayerView (razor-sharp rounded corners during morph!)
    val sharedPlayerView: @Composable () -> Unit = {
        AndroidView(
            factory = { ctx ->
                (LayoutInflater.from(ctx).inflate(R.layout.vision_player_view, null, false) as PlayerView).apply {
                    player = exoPlayer
                    useController = false
                    playerViewRef = this
                }
            },
            update = { view ->
                if (playerViewRef !== view) playerViewRef = view
                if (view.player !== exoPlayer) view.player = exoPlayer
                view.setResizeMode(
                    when {
                        isInPip || isMiniState -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        resizeMode == NuvioResizeMode.Fill -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        resizeMode == NuvioResizeMode.Zoom -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    },
                )
            },
            onRelease = { view ->
                if (playerViewRef === view) playerViewRef = null
            },
            modifier = Modifier.fillMaxSize(),
        )
    }

    // Pure chrome-free video surface when in Android PiP mode
    if (isInPip) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            sharedPlayerView()
        }
        return
    }

    // Fullscreen landscape (only when expanded)
    if (isLandscape) {
        val landscapePartyPanelWidth = minOf(420.dp, configuration.screenWidthDp.dp * 0.45f)
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(Color.Black)
                    .graphicsLayer {
                        val pull = fullscreenPullDownAnim.value.coerceIn(0f, 1f)
                        if (pull > 0f) {
                            val s = 1f - pull * 0.08f
                            scaleX = s
                            scaleY = s
                            translationY = pull * 64.dp.toPx()
                            shape = RoundedCornerShape((pull * 18f).dp)
                            clip = true
                        } else {
                            scaleX = 1f
                            scaleY = 1f
                            translationY = 0f
                            clip = false
                        }
                    }
                .pointerInput(isLocked) {
                    detectTapGestures(
                        onPress = {
                            tryAwaitRelease()
                            if (holdSpeedActive) {
                                holdSpeedActive = false
                                host.setSpeed(preHoldSpeed)
                                gestureFeedback = null
                            }
                        },
                        onTap = {
                            controlsVisible = !controlsVisible
                            if (controlsVisible) bumpInteraction()
                        },
                        onDoubleTap = { offset ->
                            if (latestIsLocked.value) {
                                controlsVisible = true
                                bumpInteraction()
                                return@detectTapGestures
                            }
                            if (size.width > 0) {
                                val stepMs = AppSettingsStore.current.doubleTapSeekSec * 1000L
                                if (offset.x < size.width / 2f) seekBy(-stepMs) else seekBy(stepMs)
                            }
                        },
                        onLongPress = {
                            if (latestIsLocked.value) {
                                controlsVisible = true
                                bumpInteraction()
                            } else if (!latestIsLive.value && AppSettingsStore.current.holdTo2xSpeed) {
                                preHoldSpeed = latestSpeed.value
                                holdSpeedActive = true
                                exoPlayer.playbackParameters = PlaybackParameters(2.0f)
                                gestureFeedback = NuvioGestureFeedback.TextFeedback(
                                    message = "2x",
                                    secondary = "Speed",
                                    secondaryColor = latestPalette.value.accent,
                                )
                            }
                        },
                    )
                }
                .pointerInput(isLocked) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val w = size.width.toFloat().takeIf { it > 0f } ?: return@awaitEachGesture
                        val h = size.height.toFloat().takeIf { it > 0f } ?: return@awaitEachGesture
                        val edgePad = h * 0.16f
                        val inVertEdge = down.position.y < edgePad || down.position.y > h - edgePad
                        val allowSideSwipes = !inVertEdge && AppSettingsStore.current.fullscreenSwipeGestures
                        val isBrightnessSide = allowSideSwipes && down.position.x < w * 0.35f
                        val isVolumeSide = allowSideSwipes && down.position.x > w * 0.65f
                        val isCenterSwipe = !inVertEdge &&
                            down.position.x in (w * 0.35f)..(w * 0.65f)
                        val horizEdge = w * 0.08f
                        val inBackEdge = down.position.x < horizEdge || down.position.x > w - horizEdge

                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                        val startVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol
                        val startBright = activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f
                        var lastAppliedBright = startBright
                        var lastAppliedVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)

                        var totalDx = 0f
                        var totalDy = 0f
                        var pinchFactor = 1f
                        var pinchCommitted: Boolean? = null
                        var mode = 0
                        val basePos = latestPositionMs.value
                        var previewPos = basePos

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressedChanges = event.changes.filter { it.pressed }
                            if (pressedChanges.isEmpty()) break

                            // Two-finger YouTube-style pinch-to-zoom (Fit <-> Zoom to fill)
                            if (pressedChanges.size >= 2 && !latestIsLocked.value && !holdSpeedActive) {
                                mode = 5
                                val zoomDelta = event.calculateZoom()
                                if (zoomDelta != 1f) {
                                    pinchFactor = (pinchFactor * zoomDelta).coerceIn(0.75f, 1.6f)
                                    val visualScale = pinchFactor.coerceIn(0.90f, 1.24f)
                                    scope.launch { fullscreenPinchScale.snapTo(visualScale) }
                                    if (pinchFactor >= 1.12f && resizeMode != NuvioResizeMode.Zoom) {
                                        if (pinchCommitted != true) {
                                            pinchCommitted = true
                                            runCatching {
                                                view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            gestureFeedback = NuvioGestureFeedback.TextFeedback(message = "Zoom to fill")
                                            feedbackTick++
                                        }
                                    } else if (pinchFactor <= 0.88f && resizeMode != NuvioResizeMode.Fit) {
                                        if (pinchCommitted != false) {
                                            pinchCommitted = false
                                            runCatching {
                                                view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                                            }
                                            gestureFeedback = NuvioGestureFeedback.TextFeedback(message = "Original")
                                            feedbackTick++
                                        }
                                    }
                                }
                                event.changes.forEach { it.consume() }
                                continue
                            }

                            if (mode == 5) {
                                // Ignore remaining single-finger lift after a pinch gesture
                                event.changes.forEach { it.consume() }
                                continue
                            }

                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val delta = change.position - change.previousPosition
                            totalDx += delta.x
                            totalDy += delta.y
                            if (mode == 0) {
                                val slop = viewConfiguration.touchSlop
                                val horiz = !latestIsLocked.value && !holdSpeedActive && !inBackEdge &&
                                    abs(totalDx) > slop * 2.0f && abs(totalDx) > abs(totalDy) * 1.6f
                                val vert = !holdSpeedActive && abs(totalDy) > slop * 2.2f && abs(totalDy) > abs(totalDx) * 1.6f
                                mode = when {
                                    horiz && !latestIsLive.value -> 1
                                    vert && isCenterSwipe && totalDy > 0f -> 4
                                    vert && !latestIsLocked.value && isBrightnessSide -> 2
                                    vert && !latestIsLocked.value && isVolumeSide -> 3
                                    else -> 0
                                }
                                if (mode == 0) continue
                            }
                            when (mode) {
                                1 -> {
                                    val dur = latestDurationMs.value
                                    val sensSec = if (dur >= 3_600_000L) 120f else if (dur >= 1_800_000L) 90f else 60f
                                    val raw = basePos + ((totalDx / w) * sensSec * 1000f).roundToLong()
                                    previewPos = if (dur > 0L) raw.coerceIn(0L, dur) else raw.coerceAtLeast(0L)
                                    gestureFeedback = NuvioGestureFeedback.TextFeedback(
                                        formatPlayerTime(previewPos),
                                        formatSeekDelta(previewPos - basePos),
                                        latestPalette.value.accent,
                                    )
                                    feedbackTick++
                                }
                                2 -> {
                                    val next = (startBright + (-totalDy / h) * 1.25f).coerceIn(0.02f, 1f)
                                    if (abs(next - lastAppliedBright) >= 0.02f) {
                                        lastAppliedBright = next
                                        activity?.window?.let { win ->
                                            win.attributes = win.attributes.apply { screenBrightness = next }
                                        }
                                    }
                                    gestureFeedback = NuvioGestureFeedback.Brightness(next)
                                    feedbackTick++
                                }
                                3 -> {
                                    val next = (startVol + (-totalDy / h) * 1.25f).coerceIn(0f, 1f)
                                    val targetVol = (next * maxVol).roundToInt().coerceIn(0, maxVol)
                                    if (targetVol != lastAppliedVol) {
                                        lastAppliedVol = targetVol
                                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                    }
                                    gestureFeedback = NuvioGestureFeedback.Volume(next)
                                    feedbackTick++
                                }
                                4 -> {
                                    val progress = (totalDy / (h * 0.28f)).coerceIn(0f, 1f)
                                    scope.launch { fullscreenPullDownAnim.snapTo(progress) }
                                }
                            }
                            change.consume()
                        }
                        if (mode == 1 && !holdSpeedActive) host.seekTo(previewPos)
                        if (mode == 5) {
                            when (pinchCommitted) {
                                true -> {
                                    resizeMode = NuvioResizeMode.Zoom
                                    showTransientFeedback(NuvioGestureFeedback.TextFeedback(message = "Zoom to fill"))
                                }
                                false -> {
                                    resizeMode = NuvioResizeMode.Fit
                                    showTransientFeedback(NuvioGestureFeedback.TextFeedback(message = "Original"))
                                }
                                null -> Unit
                            }
                            scope.launch {
                                fullscreenPinchScale.animateTo(
                                    1f,
                                    spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
                                )
                            }
                        }
                        if (mode == 4) {
                            if (totalDy >= h * 0.16f) {
                                scope.launch {
                                    fullscreenPullDownAnim.animateTo(1f, tween(130))
                                    controlsVisible = true
                                    bumpInteraction()
                                    setFullscreen(false)
                                    fullscreenPullDownAnim.snapTo(0f)
                                }
                            } else {
                                scope.launch {
                                    fullscreenPullDownAnim.animateTo(
                                        0f,
                                        spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                                    )
                                }
                            }
                        }
                    }
                },
            ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .graphicsLayer {
                        val pinch = fullscreenPinchScale.value.coerceIn(0.88f, 1.35f)
                        scaleX = pinch
                        scaleY = pinch
                    },
            ) {
                sharedPlayerView()
            }
            NuvioPlayerGestureOverlay(feedback = gestureFeedback, horizontalPadding = 20.dp)
            val cutoutLeft = with(density) { WindowInsets.displayCutout.getLeft(this, LayoutDirection.Ltr).toDp() }
            val cutoutRight = with(density) { WindowInsets.displayCutout.getRight(this, LayoutDirection.Ltr).toDp() }
            val balancedCutoutX = maxOf(cutoutLeft, cutoutRight)
            val safeMod = Modifier.padding(start = balancedCutoutX, end = balancedCutoutX)
            if (isLocked) {
                NuvioLockedPlayerOverlay(
                    showOverlay = controlsVisible,
                    onUnlock = {
                        isLocked = false
                        controlsVisible = true
                        bumpInteraction()
                    },
                    modifier = safeMod,
                )
                if (host.bundle?.isLive != true) {
                    YouTubeEdgeProgressBar(
                        positionProvider = { scrubPosMs ?: host.positionMs },
                        durationMs = host.durationMs,
                        bufferedProvider = { host.bufferedMs },
                        sponsorSegments = if (appSettings.sponsorBlockEnabled) host.sponsorSegments else emptyList(),
                        chapters = host.chapters,
                        controlsVisible = controlsVisible,
                        interactive = false,
                        accentColor = palette.accent,
                        onScrubChange = {},
                        onScrubFinished = {},
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = balancedCutoutX, end = balancedCutoutX),
                    )
                }
            } else {
                NuvioPlayerControlsShell(
                    title = host.bundle?.title ?: currentItem.title,
                    subtitle = subtitleText,
                    qualityBadge = qualityBadge,
                    isLive = host.bundle?.isLive == true,
                    isPlaying = host.isPlaying,
                    isBuffering = host.isBuffering || host.isLoadingStream,
                    displayedPositionMs = scrubPosMs ?: host.positionMs,
                    durationMs = host.durationMs,
                    bufferedPositionMs = host.bufferedMs,
                    playbackSpeed = host.playbackSpeed,
                    resizeMode = resizeMode,
                    isLocked = isLocked,
                    isSaved = host.isSaved,
                    isFullscreen = true,
                    isDownloaded = completedDownloads.any { it.video.id == currentItem.id },
                    hasChapters = host.chapters.isNotEmpty(),
                    currentChapterTitle = currentChapterTitle,
                    hasNext = host.hasNext,
                    showRemainingTime = showRemainingTime,
                    showControls = controlsVisible,
                    onInteraction = ::bumpInteraction,
                    onBack = { setFullscreen(false) },
                    onLockToggle = {
                        isLocked = !isLocked
                        controlsVisible = true
                        bumpInteraction()
                    },
                    onTogglePlayback = { host.togglePlayback(); bumpInteraction() },
                    onSeekBack = { seekBy(-AppSettingsStore.current.doubleTapSeekSec * 1000L) },
                    onSeekForward = { seekBy(AppSettingsStore.current.doubleTapSeekSec * 1000L) },
                    onSkipPrevious = { host.skipPrevious() },
                    onSkipNext = { host.skipNext() },
                    onSettingsClick = { showPlayerSettingsSheet = true },
                    onPartyClick = {
                        val next = !showWatchPartySheet
                        if (next) showQueueSheet = false
                        showWatchPartySheet = next
                    },
                    partyActive = partyState.session != null,
                    onChaptersClick = { showChaptersSheet = true },
                    onQualityClick = { showQualitySheet = true },
                    onSpeedClick = { showSpeedSheet = true },
                    onDownloadClick = { showDownloadSheet = true },
                    onResizeClick = {
                        resizeMode = resizeMode.next()
                        showTransientFeedback(NuvioGestureFeedback.TextFeedback(message = resizeMode.label))
                    },
                    onQueueClick = {
                        val next = !showQueueSheet
                        if (next) showWatchPartySheet = false
                        showQueueSheet = next
                    },
                    onSaveClick = { host.toggleSaved() },
                    onFullscreenToggle = { setFullscreen(false) },
                    onRuntimeClick = { showRemainingTime = !showRemainingTime },
                    onScrubChange = { pos -> scrubPosMs = pos; bumpInteraction() },
                    onScrubFinished = { pos -> host.seekTo(pos); scrubPosMs = null; bumpInteraction() },
                    horizontalPadding = 20.dp,
                    contentSafeModifier = safeMod,
                )
            }
        }
            AnimatedVisibility(
                visible = showWatchPartySheet,
                enter = fadeIn(tween(160)) + expandHorizontally(
                    expandFrom = Alignment.End,
                    animationSpec = tween(220),
                ),
                exit = fadeOut(tween(120)) + shrinkHorizontally(
                    shrinkTowards = Alignment.End,
                    animationSpec = tween(180),
                ),
            ) {
                WatchPartyLandscapePanel(
                    state = partyState,
                    isConfigured = PartyRepository.isConfigured,
                    initialDisplayName = appSettings.partyDisplayName,
                    onDismiss = { showWatchPartySheet = false },
                    onCreate = { displayName ->
                        val cleanName = displayName.trim()
                        AppSettingsStore.update { it.copy(partyDisplayName = cleanName) }
                        scope.launch { PartyRepository.create(cleanName, currentItem, host) }
                    },
                    onJoin = { code, displayName ->
                        val cleanName = displayName.trim()
                        AppSettingsStore.update { it.copy(partyDisplayName = cleanName) }
                        scope.launch { PartyRepository.join(code, cleanName, host) }
                    },
                    onLeave = { scope.launch { PartyRepository.leave() } },
                    onSendMessage = { message ->
                        scope.launch { PartyRepository.sendChatMessage(message) }
                    },
                    onShare = { code ->
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Watch Party: ${currentItem.title}")
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Join my VISION Watch Party with code $code.\n${currentItem.title}\nhttps://youtu.be/${currentItem.id}",
                            )
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Watch Party"))
                    },
                    modifier = Modifier
                        .width(landscapePartyPanelWidth)
                        .fillMaxHeight(),
                )
            }
            AnimatedVisibility(
                visible = showQueueSheet && !showWatchPartySheet,
                enter = fadeIn(tween(160)) + expandHorizontally(
                    expandFrom = Alignment.End,
                    animationSpec = tween(220),
                ),
                exit = fadeOut(tween(120)) + shrinkHorizontally(
                    shrinkTowards = Alignment.End,
                    animationSpec = tween(180),
                ),
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp),
                    color = palette.surfaceSheet,
                    border = BorderStroke(0.75.dp, palette.borderDefault),
                    modifier = Modifier
                        .width(landscapePartyPanelWidth)
                        .fillMaxHeight(),
                ) {
                    QueueSheetPageContent(
                        host = host,
                        onBack = null,
                        onClose = { showQueueSheet = false },
                        fillHeight = true,
                        onPlaySelected = {},
                    )
                }
            }
        }
    } else {
        // Portrait unified morph layout (full player <-> YouTube floating rounded mini-player!)
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val screenW = maxWidth
            val screenH = maxHeight
            val rawStatusTop = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
            val immersiveTop = appSettings.immersivePortraitVideo
            val statusTop = if (immersiveTop) 0.dp else rawStatusTop
            val navBottom = with(density) { WindowInsets.navigationBars.getBottom(this).toDp() }

            val fullVideoW = screenW
            val fullVideoH = screenW * 9f / 16f
            val fullYPx = with(density) { statusTop.toPx() }
            val fullVideoHPx = with(density) { fullVideoH.toPx() }

            val miniBottomOffset = if (showNavbarBehindMini) MiniMarginBottomAboveNav else 16.dp
            val miniBaseX = if (miniDockRight.value) {
                screenW - MiniWidth - MiniMarginEnd
            } else {
                MiniMarginEnd
            }
            val miniBaseY = screenH - navBottom - miniBottomOffset - MiniHeight
            val miniBaseXPx = with(density) { miniBaseX.toPx() }
            val miniBaseYPx = with(density) { miniBaseY.toPx() }
            val miniScale = (MiniWidth.value / fullVideoW.value).coerceIn(0.2f, 1f)
            val miniRoundedShape = remember(miniScale) {
                RoundedCornerShape(MiniCornerRadius / miniScale)
            }
            val miniNativeShape = remember { RoundedCornerShape(MiniCornerRadius) }
            val collapseDistancePx = with(density) { (miniBaseY - statusTop).toPx().coerceAtLeast(220f) }

            // Smooth backdrop + Ambient Mode glow (draw-phase alpha — zero recomposition during morph!)
            if (showBgLayer) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = expandAnim.value.coerceIn(0f, 1f) }
                        .background(palette.background),
                ) {
                    if (appSettings.ambientMode && showAmbientLayer &&
                        !showLyricsPanel && !showCommentsSheet && !showDescriptionSheet
                    ) {
                        AmbientGlowLayer(
                            videoId = currentItem.id,
                            thumbnailUrl = currentItem.thumbnail,
                            playerView = playerViewRef,
                            isPlaying = host.isPlaying,
                            statusTop = statusTop,
                            videoHeight = fullVideoH,
                            backgroundColor = palette.background,
                            alphaProvider = { ((expandAnim.value - 0.72f) / 0.28f).coerceIn(0f, 1f) },
                        )
                    }
                }
            }

            // Portrait bottom area: pure draw-phase translationY + alpha (ZERO relayout during morph!)
            if (showDetailsLayer) {
                val detailsHeight = (screenH - statusTop - fullVideoH).coerceAtLeast(100.dp)
                val activeBottomPanel = when {
                    showLyricsPanel -> PlayerBottomPanel.LYRICS
                    showCommentsSheet -> PlayerBottomPanel.COMMENTS
                    showDescriptionSheet -> PlayerBottomPanel.DESCRIPTION
                    else -> PlayerBottomPanel.DETAILS
                }
                AnimatedContent(
                    targetState = activeBottomPanel,
                    transitionSpec = {
                        val isSlidePanel: (PlayerBottomPanel) -> Boolean = {
                            it == PlayerBottomPanel.LYRICS || it == PlayerBottomPanel.DESCRIPTION
                        }
                        val sheetEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                        when {
                            initialState == PlayerBottomPanel.DETAILS && isSlidePanel(targetState) -> {
                                (slideInVertically(tween(300, easing = sheetEase)) { it } togetherWith
                                    fadeOut(tween(1, delayMillis = 300))).apply {
                                    targetContentZIndex = 1f
                                }
                            }
                            isSlidePanel(initialState) && targetState == PlayerBottomPanel.DETAILS -> {
                                (fadeIn(tween(1)) togetherWith
                                    slideOutVertically(tween(260, easing = FastOutLinearInEasing)) { it }).apply {
                                    targetContentZIndex = -1f
                                }
                            }
                            else -> fadeIn() togetherWith fadeOut()
                        }
                    },
                    label = "player_bottom_panel",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(detailsHeight)
                        .graphicsLayer {
                            val e = expandAnim.value.coerceIn(0f, 1f)
                            val curScale = floatLerp(miniScale, 1f, e)
                            val curY = floatLerp(miniBaseYPx, fullYPx, e) + miniExtraY.value * (1f - e)
                            translationY = curY + fullVideoHPx * curScale
                            alpha = ((e - 0.35f) / 0.65f).coerceIn(0f, 1f)
                        }
                        .clipToBounds(),
                ) { bottomPanel ->
                    when (bottomPanel) {
                    PlayerBottomPanel.LYRICS -> SyncedLyricsPanel(
                        lyrics = lyricsResult,
                        isLoading = isLoadingLyrics,
                        positionMs = host.positionMs,
                        bottomPadding = navBottom + 16.dp,
                        onSeek = { targetMs -> host.seekTo(targetMs) },
                        onClose = { showLyricsPanel = false },
                    )
                    PlayerBottomPanel.DESCRIPTION -> {
                        val panelShape = RoundedCornerShape(topStart = 15.dp, topEnd = 15.dp)
                        VideoDescriptionPanelContent(
                            title = host.bundle?.title ?: currentItem.title,
                            author = host.bundle?.author?.ifBlank { currentItem.author } ?: currentItem.author,
                            views = host.bundle?.views ?: currentItem.views,
                            durationSec = host.bundle?.durationSec ?: currentItem.durationSec,
                            qualityLabel = if (host.bundle?.isLive == true) "LIVE" else qualityBadge.orEmpty(),
                            rawDescription = host.bundle?.description.orEmpty(),
                            isLoading = host.isLoadingStream && host.bundle == null,
                            bottomPadding = navBottom + 16.dp,
                            onClose = { showDescriptionSheet = false },
                            onSeek = { targetMs ->
                                showDescriptionSheet = false
                                host.seekTo(targetMs)
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(panelShape)
                                .background(palette.surfaceSheet),
                        )
                    }
                    PlayerBottomPanel.COMMENTS -> {
                        val panelShape = RoundedCornerShape(topStart = 15.dp, topEnd = 15.dp)
                        CommentsPanelContent(
                            videoId = currentItem.id,
                            bottomPadding = navBottom + 16.dp,
                            onClose = { showCommentsSheet = false },
                            onSeek = { targetMs ->
                                showCommentsSheet = false
                                host.seekTo(targetMs)
                            },
                            onOpenChannel = { ch ->
                                showCommentsSheet = false
                                host.minimize()
                                onOpenChannel(ch)
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(panelShape)
                                .background(palette.surfaceSheet),
                        )
                    }
                    PlayerBottomPanel.DETAILS -> {
                        LazyColumn(
                            state = portraitListState,
                            contentPadding = PaddingValues(bottom = navBottom + 24.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                    item {
                        Column(modifier = Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 8.dp)) {
                            // 1. Title + Quality badge + View count
                            AnimatedContent(
                                targetState = currentItem.id,
                                transitionSpec = {
                                    (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 8 }) togetherWith
                                        fadeOut(tween(140))
                                },
                                label = "player_title_transition",
                            ) { _ ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            showLyricsPanel = false
                                            showCommentsSheet = false
                                            showDescriptionSheet = true
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = host.bundle?.title ?: currentItem.title,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = RobotoCondensed,
                                            fontSize = 20.sp,
                                            lineHeight = 24.sp,
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        val inlineAuthor = host.bundle?.author?.ifBlank { currentItem.author } ?: currentItem.author
                                        if (inlineAuthor.isNotBlank()) {
                                            Text(
                                                text = inlineAuthor,
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .weight(1f, fill = false)
                                                    .clickable {
                                                        val chUrl = host.bundle?.uploaderUrl?.ifBlank { currentItem.uploaderUrl } ?: currentItem.uploaderUrl
                                                        val chAvatar = host.bundle?.uploaderAvatar?.ifBlank { currentItem.uploaderAvatar } ?: currentItem.uploaderAvatar
                                                        host.minimize()
                                                        onOpenChannel(ChannelNavRequest(name = inlineAuthor, url = chUrl, avatar = chAvatar))
                                                    },
                                            )
                                        }
                                        if (portraitMetaText.isNotBlank()) {
                                            Text(
                                                text = portraitMetaText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        if (qualityBadge != null || host.bundle?.isLive == true) {
                                            Text(
                                                text = if (host.bundle?.isLive == true) "LIVE" else qualityBadge.orEmpty(),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = if (host.bundle?.isLive == true) Color(0xFFEF4444) else palette.textMuted,
                                                maxLines = 1,
                                            )
                                        }
                                        Text(
                                            text = "more",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))

                            // Single compact YouTube-style row: Avatar + Subscribe on LEFT, borderless icons on RIGHT
                            AnimatedContent(
                                targetState = currentItem.id,
                                transitionSpec = {
                                    (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 8 }) togetherWith
                                        fadeOut(tween(140))
                                },
                                label = "player_channel_transition",
                            ) { _ ->
                                val chName = host.bundle?.author?.ifBlank { currentItem.author } ?: currentItem.author
                                val chUrl = host.bundle?.uploaderUrl?.ifBlank { currentItem.uploaderUrl } ?: currentItem.uploaderUrl
                                val chAvatar = host.bundle?.uploaderAvatar?.ifBlank { currentItem.uploaderAvatar } ?: currentItem.uploaderAvatar
                                val chSubs = host.bundle?.uploaderSubscribers ?: -1L
                                val chVerified = host.bundle?.uploaderVerified ?: false
                                var isSub by remember(currentItem.id, chUrl, chName, subscriptionsVersion) {
                                    mutableStateOf(TasteStore.isSubscribed(chUrl, chName))
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    // Left: Channel avatar + Subscribe button
                                    if (chName.isNotBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(palette.surfaceCard)
                                                .clickable {
                                                    host.minimize()
                                                    onOpenChannel(ChannelNavRequest(name = chName, url = chUrl, avatar = chAvatar))
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (chAvatar.isNotBlank()) {
                                                AsyncImage(
                                                    model = chAvatar,
                                                    contentDescription = chName,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Text(
                                                    chName.take(1).uppercase(),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = palette.textPrimary,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Box(contentAlignment = Alignment.Center) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(40.dp))
                                                    .background(if (isSub) palette.surfaceCard else palette.accent)
                                                    .border(
                                                        0.5.dp,
                                                        if (isSub) palette.borderStrong else Color.Transparent,
                                                        RoundedCornerShape(40.dp),
                                                    )
                                                    .clickable {
                                                        val nowSub = TasteStore.toggleSubscribe(
                                                            SubscribedChannel(
                                                                url = chUrl,
                                                                name = chName,
                                                                avatar = chAvatar,
                                                                subscriberCount = chSubs,
                                                                verified = chVerified,
                                                            )
                                                        )
                                                        isSub = nowSub
                                                        if (nowSub) subBurstKey++
                                                        onSubscriptionsChanged()
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 7.dp),
                                            ) {
                                                Text(
                                                    text = if (isSub) "Subscribed" else "Subscribe",
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = if (isSub) palette.textPrimary else palette.onAccent,
                                                    maxLines = 1,
                                                )
                                            }
                                            ConfettiBurst(
                                                burstKey = subBurstKey,
                                                accentColor = palette.accent,
                                                modifier = Modifier.matchParentSize(),
                                            )
                                        }
                                    }

                                    Spacer(Modifier.weight(1f))

                                    // Right: Clean borderless icons (Like, Dislike, Share, More)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        val wasLiked = host.reaction == 1
                                                        host.toggleLike()
                                                        if (!wasLiked) likeBurstKey++
                                                    },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = if (host.reaction == 1) VisionIcons.ThumbUpFilled else VisionIcons.ThumbUp,
                                                    contentDescription = "Like",
                                                    tint = if (host.reaction == 1) palette.accent else palette.textPrimary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            ConfettiBurst(
                                                burstKey = likeBurstKey,
                                                accentColor = palette.accent,
                                                modifier = Modifier.matchParentSize(),
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .clickable { host.toggleDislike() },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = if (host.reaction == -1) VisionIcons.ThumbDownFilled else VisionIcons.ThumbDown,
                                                contentDescription = "Dislike",
                                                tint = if (host.reaction == -1) palette.accent else palette.textPrimary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(Intent.EXTRA_SUBJECT, host.bundle?.title ?: currentItem.title)
                                                        putExtra(Intent.EXTRA_TEXT, "https://youtu.be/${currentItem.id}")
                                                    }
                                                    context.startActivity(Intent.createChooser(sendIntent, "Share video"))
                                                },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = VisionIcons.Share,
                                                contentDescription = "Share",
                                                tint = palette.textPrimary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(CircleShape)
                                                .clickable { showVideoMoreSheet = true },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = VisionIcons.MoreVertical,
                                                contentDescription = "More actions",
                                                tint = palette.textPrimary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. Sticky YouTube-style filter pills row pinned cleanly under video seam on scroll
                    stickyHeader(key = "related_pills_sticky") {
                        val pillShape = remember { RoundedCornerShape(NuvioRadius.lg) }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(palette.background)
                                .padding(top = 10.dp, bottom = 8.dp),
                        ) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                items(relatedChips, key = { it.id }) { chip ->
                                    val isSelected = chip.id == activeChip?.id
                                    val bgColor = if (isSelected) palette.overlaySelected else palette.surface
                                    val textColor = if (isSelected) palette.textPrimary else palette.textSecondary
                                    val borderColor = if (isSelected) palette.borderSelected else palette.borderDefault
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .clip(pillShape)
                                            .background(bgColor)
                                            .border(0.75.dp, borderColor, pillShape)
                                            .clickable {
                                                if (chip.id != selectedChipId) {
                                                    if (chip.kind != RelatedChipKind.ALL) {
                                                        chipFilteredVideos = null
                                                        isLoadingChipVideos = true
                                                    }
                                                    selectedChipId = chip.id
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = chip.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = textColor,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val isAllChipActive = activeChip == null || activeChip.kind == RelatedChipKind.ALL
                    val isLoadingRelated = displayedRelatedVideos.isEmpty() && (
                        isLoadingChipVideos ||
                            (!isAllChipActive && chipFilteredVideos == null) ||
                            (isAllChipActive && isLoadingWatchNext)
                        )
                    if (isLoadingRelated) {
                        item(key = "related_loading") {
                            SkeletonVideoFeedList(count = 2)
                        }
                    } else if (displayedRelatedVideos.isEmpty()) {
                        item(key = "related_empty") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "No videos found for this filter",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = displayedRelatedVideos,
                            key = { _, item -> "rel_${activeChip?.id ?: "all"}_${item.id}" },
                        ) { _, item ->
                            VideoFeedCard(
                                item = item,
                                onClick = {
                                    controlsVisible = false
                                    host.playRelated(item, fromList = displayedRelatedVideos)
                                },
                                onChannelClick = if (item.author.isNotBlank() || item.uploaderUrl.isNotBlank()) {
                                    {
                                        host.minimize()
                                        onOpenChannel(
                                            ChannelNavRequest(
                                                name = item.author,
                                                url = item.uploaderUrl,
                                                avatar = item.uploaderAvatar,
                                            ),
                                        )
                                    }
                                } else null,
                                onMoreClick = { onMoreClick(item) },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(180),
                                    placementSpec = null,
                                    fadeOutSpec = tween(120),
                                ),
                            )
                        }
                        if (isLoadingMoreRelated) {
                            item(key = "related_load_more") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        color = palette.accent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }
                        }
                    }
                }
            }
            }

            // THE SINGLE LIVE CONSTANT-SIZE GPU-SCALED VIDEO BOX
            // Pure GPU matrix transform (scaleX/scaleY + translationX/translationY) — ZERO TextureView resize!
            Box(
                modifier = Modifier
                    .width(fullVideoW)
                    .height(fullVideoH)
                    .graphicsLayer {
                        val e = expandAnim.value.coerceIn(0f, 1f)
                        val push = if (e >= 0.99f) fullscreenPushUpAnim.value.coerceIn(0f, 1f) else 0f
                        val pushScale = 1f + push * 0.045f
                        val curScale = floatLerp(miniScale, 1f, e) * pushScale
                        transformOrigin = TransformOrigin(0f, 0f)
                        scaleX = curScale
                        scaleY = curScale
                        translationX = floatLerp(miniBaseXPx, 0f, e) + miniExtraX.value * (1f - e) -
                            (size.width * (pushScale - 1f) / 2f)
                        translationY = floatLerp(miniBaseYPx, fullYPx, e) + miniExtraY.value * (1f - e) -
                            push * 34.dp.toPx()
                        shape = when {
                            e < 0.99f -> miniRoundedShape
                            push > 0f -> RoundedCornerShape((push * 12f).dp)
                            else -> RectangleShape
                        }
                        clip = e < 0.99f || push > 0f
                        shadowElevation = if (e < 0.96f) lerp(14.dp, 0.dp, e).toPx() else 0f
                    }
                    .background(Color.Black)
                    .pointerInput(isLocked, host.isMinimized) {
                        if (host.isMinimized) {
                            // Mini-player mode: tap to expand, drag freely across corners (or swipe down to close!)
                            detectTapGestures(
                                onTap = {
                                    controlsVisible = true
                                    bumpInteraction()
                                    host.expand()
                                },
                            )
                        } else {
                            detectTapGestures(
                                onPress = {
                                    tryAwaitRelease()
                                    if (holdSpeedActive) {
                                        holdSpeedActive = false
                                        host.setSpeed(preHoldSpeed)
                                        gestureFeedback = null
                                    }
                                },
                                onTap = {
                                    controlsVisible = !controlsVisible
                                    if (controlsVisible) bumpInteraction()
                                },
                                onDoubleTap = { offset ->
                                    if (latestIsLocked.value) {
                                        controlsVisible = true
                                        bumpInteraction()
                                        return@detectTapGestures
                                    }
                                    if (size.width > 0) {
                                        val stepMs = AppSettingsStore.current.doubleTapSeekSec * 1000L
                                        if (offset.x < size.width / 2f) seekBy(-stepMs) else seekBy(stepMs)
                                    }
                                },
                                onLongPress = {
                                    if (latestIsLocked.value) {
                                        controlsVisible = true
                                        bumpInteraction()
                                    } else if (!latestIsLive.value && AppSettingsStore.current.holdTo2xSpeed) {
                                        preHoldSpeed = latestSpeed.value
                                        holdSpeedActive = true
                                        exoPlayer.playbackParameters = PlaybackParameters(2.0f)
                                        gestureFeedback = NuvioGestureFeedback.TextFeedback(
                                            message = "2x",
                                            secondary = "Speed",
                                            secondaryColor = latestPalette.value.accent,
                                        )
                                    }
                                },
                            )
                        }
                    }
                    .pointerInput(host.isMinimized, isLocked) {
                        if (host.isMinimized) {
                            // Free-floating drag on the YouTube mini-player window!
                            val maxRightPx = with(density) { (screenW - MiniWidth - MiniMarginEnd * 2).toPx() }
                            val maxUpPx = with(density) { (miniBaseY - statusTop - 16.dp).toPx().coerceAtLeast(100f) }
                            val dismissDownPx = with(density) { 100.dp.toPx() }
                            detectDragGestures(
                                onDragEnd = {
                                    if (miniExtraY.value > dismissDownPx) {
                                        host.close()
                                    } else {
                                        // Snap horizontally to nearest edge like YouTube's new mini-player!
                                        val currentX = (if (miniDockRight.value) maxRightPx else 0f) + miniExtraX.value
                                        val dockRight = currentX > maxRightPx / 2f
                                        miniDockRight.value = dockRight
                                        scope.launch {
                                            miniExtraX.animateTo(
                                                0f,
                                                spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                                            )
                                        }
                                        val clampedY = miniExtraY.value.coerceIn(-maxUpPx, 0f)
                                        scope.launch {
                                            miniExtraY.animateTo(
                                                clampedY,
                                                spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                                            )
                                        }
                                    }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch {
                                        miniExtraX.snapTo(miniExtraX.value + dragAmount.x)
                                        miniExtraY.snapTo((miniExtraY.value + dragAmount.y).coerceIn(-maxUpPx, dismissDownPx * 1.6f))
                                    }
                                },
                            )
                        } else {
                            // Center swipes switch fullscreen; downward swipes elsewhere can still minimize.
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val w = size.width.toFloat().takeIf { it > 0f } ?: return@awaitEachGesture
                                val h = size.height.toFloat().takeIf { it > 0f } ?: return@awaitEachGesture
                                val horizEdge = w * 0.08f
                                val inBackEdge = down.position.x < horizEdge || down.position.x > w - horizEdge
                                val isCenterSwipe = down.position.x in (w * 0.2f)..(w * 0.8f)
                                var totalDx = 0f
                                var totalDy = 0f
                                var mode = 0 // 0=none, 1=seek, 2=collapse-morph, 3=fullscreen
                                val basePos = latestPositionMs.value
                                var previewPos = basePos

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) break
                                    val d = change.position - change.previousPosition
                                    totalDx += d.x
                                    totalDy += d.y
                                    if (mode == 0) {
                                        val slop = viewConfiguration.touchSlop
                                        val horiz = !isLocked && !holdSpeedActive && !inBackEdge &&
                                            abs(totalDx) > slop * 2f && abs(totalDx) > abs(totalDy) * 1.5f
                                        val vertDown = !isLocked && !holdSpeedActive && totalDy > slop * 1.6f &&
                                            abs(totalDy) > abs(totalDx) * 1.3f
                                        val vertUp = !holdSpeedActive && totalDy < -slop * 1.6f &&
                                            abs(totalDy) > abs(totalDx) * 1.3f
                                        mode = when {
                                            vertUp && isCenterSwipe -> 3
                                            vertDown -> 2
                                            horiz && !latestIsLive.value -> 1
                                            else -> 0
                                        }
                                        if (mode == 0) continue
                                    }
                                    when (mode) {
                                        1 -> {
                                            val dur = latestDurationMs.value
                                            val sensSec = if (dur >= 3_600_000L) 120f else if (dur >= 1_800_000L) 90f else 60f
                                            val raw = basePos + ((totalDx / w) * sensSec * 1000f).roundToLong()
                                            previewPos = if (dur > 0L) raw.coerceIn(0L, dur) else raw.coerceAtLeast(0L)
                                            gestureFeedback = NuvioGestureFeedback.TextFeedback(
                                                formatPlayerTime(previewPos),
                                                formatSeekDelta(previewPos - basePos),
                                                latestPalette.value.accent,
                                            )
                                            feedbackTick++
                                        }
                                        2 -> {
                                            val nextExpand = (1f - (totalDy / collapseDistancePx)).coerceIn(0f, 1f)
                                            scope.launch { expandAnim.snapTo(nextExpand) }
                                        }
                                        3 -> {
                                            val progress = (-totalDy / (h * 0.28f)).coerceIn(0f, 1f)
                                            scope.launch { fullscreenPushUpAnim.snapTo(progress) }
                                        }
                                    }
                                    change.consume()
                                }
                                when (mode) {
                                    1 -> if (!holdSpeedActive) host.seekTo(previewPos)
                                    2 -> {
                                        if (expandAnim.value < 0.78f) {
                                            controlsVisible = false
                                            host.minimize()
                                        } else {
                                            scope.launch {
                                                expandAnim.animateTo(
                                                    1f,
                                                    spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow),
                                                )
                                            }
                                        }
                                    }
                                    3 -> {
                                        if (totalDy <= -h * 0.16f && expandAnim.value > 0.9f) {
                                            scope.launch {
                                                fullscreenPushUpAnim.animateTo(1f, tween(120))
                                                controlsVisible = true
                                                bumpInteraction()
                                                setFullscreen(true)
                                                fullscreenPushUpAnim.snapTo(0f)
                                            }
                                        } else {
                                            scope.launch {
                                                fullscreenPushUpAnim.animateTo(
                                                    0f,
                                                    spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    },
            ) {
                sharedPlayerView()

                // Smooth crossfading thumbnail backdrop while switching videos (no frozen previous frame!)
                val showTransitionCover = (host.isVideoTransitioning || host.isLoadingStream) && host.errorMsg == null
                val coverThumbCandidates = remember(currentItem.id, currentItem.thumbnail) {
                    if (currentItem.id.length == 11) {
                        listOf(
                            "https://i.ytimg.com/vi/${currentItem.id}/maxresdefault.jpg",
                            "https://i.ytimg.com/vi/${currentItem.id}/sddefault.jpg",
                            currentItem.thumbnail,
                        ).distinct()
                    } else {
                        listOf(currentItem.thumbnail)
                    }
                }
                var coverThumbIdx by remember(coverThumbCandidates) { mutableIntStateOf(0) }
                val coverThumb = coverThumbCandidates.getOrElse(coverThumbIdx) { currentItem.thumbnail }
                AnimatedVisibility(
                    visible = showTransitionCover,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(320)),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                        AsyncImage(
                            model = coverThumb,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            onError = {
                                if (coverThumbIdx < coverThumbCandidates.lastIndex) coverThumbIdx++
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.32f)),
                        )
                        if (!controlsVisible || isLocked || !showFullControlsLayer) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.align(Alignment.Center).size(30.dp),
                            )
                        }
                    }
                }

                // Expanded portrait controls & gestures
                if (showFullControlsLayer) {
                    Box(
                        Modifier.fillMaxSize().graphicsLayer {
                            alpha = ((expandAnim.value - 0.65f) / 0.35f).coerceIn(0f, 1f)
                        },
                    ) {
                        NuvioPlayerGestureOverlay(feedback = gestureFeedback, horizontalPadding = 10.dp)
                        if (isLocked) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(if (immersiveTop) Modifier.padding(top = rawStatusTop) else Modifier),
                            ) {
                                NuvioLockedPlayerOverlay(
                                    showOverlay = controlsVisible,
                                    onUnlock = {
                                        isLocked = false
                                        controlsVisible = true
                                        bumpInteraction()
                                    },
                                )
                            }
                        } else {
                            NuvioPlayerControlsShell(
                                title = host.bundle?.title ?: currentItem.title,
                                subtitle = subtitleText,
                                qualityBadge = qualityBadge,
                                isLive = host.bundle?.isLive == true,
                                isPlaying = host.isPlaying,
                                isBuffering = host.isBuffering || host.isLoadingStream,
                                displayedPositionMs = scrubPosMs ?: host.positionMs,
                                durationMs = host.durationMs,
                                bufferedPositionMs = host.bufferedMs,
                                playbackSpeed = host.playbackSpeed,
                                resizeMode = resizeMode,
                                isLocked = isLocked,
                                isSaved = host.isSaved,
                                isFullscreen = false,
                                hasNext = host.hasNext,
                                showRemainingTime = showRemainingTime,
                                isDownloaded = completedDownloads.any { it.video.id == currentItem.id },
                                hasChapters = host.chapters.isNotEmpty(),
                                currentChapterTitle = currentChapterTitle,
                                showControls = controlsVisible,
                                onInteraction = ::bumpInteraction,
                                onBack = { requestMinimize() },
                                onLockToggle = {
                                    isLocked = !isLocked
                                    controlsVisible = true
                                    bumpInteraction()
                                },
                                onTogglePlayback = { host.togglePlayback(); bumpInteraction() },
                                onSeekBack = { seekBy(-AppSettingsStore.current.doubleTapSeekSec * 1000L) },
                                onSeekForward = { seekBy(AppSettingsStore.current.doubleTapSeekSec * 1000L) },
                                onSkipPrevious = { host.skipPrevious() },
                                onSkipNext = { host.skipNext() },
                                onSettingsClick = { showPlayerSettingsSheet = true },
                                onChaptersClick = { showChaptersSheet = true },
                                onQualityClick = { showQualitySheet = true },
                                onSpeedClick = { showSpeedSheet = true },
                                onDownloadClick = { showDownloadSheet = true },
                                onResizeClick = {
                                    resizeMode = resizeMode.next()
                                    showTransientFeedback(NuvioGestureFeedback.TextFeedback(message = resizeMode.label))
                                },
                                onQueueClick = { showQueueSheet = true },
                                onSaveClick = { host.toggleSaved() },
                                onFullscreenToggle = { setFullscreen(true) },
                                onRuntimeClick = { showRemainingTime = !showRemainingTime },
                                onScrubChange = { pos -> scrubPosMs = pos; bumpInteraction() },
                                onScrubFinished = { pos -> host.seekTo(pos); scrubPosMs = null; bumpInteraction() },
                                showTimeline = false,
                                horizontalPadding = 12.dp,
                                contentSafeModifier = if (immersiveTop) Modifier.padding(top = rawStatusTop) else Modifier,
                            )
                        }

                        host.errorMsg?.let { msg ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .background(Color(0xD9000000), RoundedCornerShape(12.dp))
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = msg,
                                    color = palette.danger,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(40.dp))
                                        .background(palette.accent)
                                        .clickable { host.retryCurrent() }
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = "Retry",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.onAccent,
                                    )
                                }
                            }
                        }

                        // Subtle floating SponsorBlock skip notice with one-tap Undo
                        host.sponsorNotice?.let { notice ->
                            if (!isInPip && !host.isMinimized) {
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 12.dp, bottom = 14.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Color(0xD9111111))
                                        .border(0.75.dp, palette.borderStrong, RoundedCornerShape(999.dp))
                                        .padding(start = 12.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Skipped ${notice.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        maxLines = 1,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(palette.accent)
                                            .clickable { host.undoSponsorSkip() }
                                            .padding(horizontal = 10.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            text = "Undo",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = palette.onAccent,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Crisp 1:1 native-DPI floating mini-player controls & border overlay (never distorted by GPU scale!)
            if (showMiniControlsLayer) {
                Box(
                    modifier = Modifier
                        .width(MiniWidth)
                        .height(MiniHeight)
                        .graphicsLayer {
                            val e = expandAnim.value.coerceIn(0f, 1f)
                            translationX = floatLerp(miniBaseXPx, 0f, e) + miniExtraX.value * (1f - e)
                            translationY = floatLerp(miniBaseYPx, fullYPx, e) + miniExtraY.value * (1f - e)
                            alpha = ((0.35f - e) / 0.35f).coerceIn(0f, 1f)
                        }
                        .clip(miniNativeShape)
                        .then(if (showMiniBorder) Modifier.border(1.dp, NuvioSurfaceEdge, miniNativeShape) else Modifier)
                        .background(Color.Black.copy(alpha = 0.22f)),
                ) {
                    // Centered circular Play/Pause
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.56f))
                            .clickable { host.togglePlayback() },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (host.isBuffering || host.isLoadingStream) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (host.isPlaying) VisionIcons.Pause else VisionIcons.Play,
                                contentDescription = if (host.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = host.isResumingFromSavedPosition &&
                            host.durationMs > 0L &&
                            host.positionMs < host.durationMs * 0.94f,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(7.dp),
                        enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { -it / 3 },
                        exit = fadeOut(tween(120)),
                    ) {
                        Text(
                            text = "CONTINUE WATCHING",
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.68f), RoundedCornerShape(999.dp))
                                .border(
                                    0.75.dp,
                                    Color.White.copy(alpha = 0.18f),
                                    RoundedCornerShape(999.dp),
                                )
                                .padding(horizontal = 7.dp, vertical = 4.dp),
                        )
                    }

                    // Top-right close X button
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .clickable { host.close() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = VisionIcons.Close,
                            contentDescription = "Close mini-player",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }

                    // Slim bottom progress line
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.5.dp)
                            .background(Color.White.copy(alpha = 0.25f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                    scaleX = if (host.durationMs > 0L) {
                                        (host.positionMs.toFloat() / host.durationMs.toFloat()).coerceIn(0f, 1f)
                                    } else 0f
                                }
                                .background(palette.accent),
                        )
                    }
                }
            }

            // Always-visible, interactive YouTube-style bottom-edge progress bar in portrait mode
            // Positioned via draw-phase translationY so morphing never triggers layout!
            if (showFullControlsLayer && host.bundle?.isLive != true) {
                YouTubeEdgeProgressBar(
                    positionProvider = { scrubPosMs ?: host.positionMs },
                    durationMs = host.durationMs,
                    bufferedProvider = { host.bufferedMs },
                    sponsorSegments = if (appSettings.sponsorBlockEnabled) host.sponsorSegments else emptyList(),
                    chapters = host.chapters,
                    controlsVisible = controlsVisible,
                    interactive = !isLocked,
                    accentColor = palette.accent,
                    onScrubChange = { pos ->
                        scrubPosMs = pos
                        bumpInteraction()
                    },
                    onScrubFinished = { pos ->
                        host.seekTo(pos)
                        scrubPosMs = null
                        bumpInteraction()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val e = expandAnim.value.coerceIn(0f, 1f)
                            val curScale = floatLerp(miniScale, 1f, e)
                            val curY = floatLerp(miniBaseYPx, fullYPx, e) + miniExtraY.value * (1f - e)
                            translationY = curY + fullVideoHPx * curScale - with(density) { 14.dp.toPx() }
                            alpha = ((e - 0.65f) / 0.35f).coerceIn(0f, 1f)
                        },
                )
            }
        }
    }

    if (showDescriptionSheet && isLandscape) {
        VideoDescriptionSheet(
            title = host.bundle?.title ?: currentItem.title,
            author = host.bundle?.author?.ifBlank { currentItem.author } ?: currentItem.author,
            views = host.bundle?.views ?: currentItem.views,
            durationSec = host.bundle?.durationSec ?: currentItem.durationSec,
            qualityLabel = if (host.bundle?.isLive == true) "LIVE" else qualityBadge.orEmpty(),
            rawDescription = host.bundle?.description.orEmpty(),
            isLoading = host.isLoadingStream && host.bundle == null,
            onDismiss = { showDescriptionSheet = false },
            onSeek = { targetMs -> host.seekTo(targetMs) },
        )
    }

    if (showVideoMoreSheet) {
        val inAnyPlaylist = tasteProfile.playlists.any { pl -> pl.videos.any { it.id == currentItem.id } }
        val isSavedAnywhere = host.isSaved || inAnyPlaylist
        val isDl = completedDownloads.any { it.video.id == currentItem.id }
        val activeDl = activeDownloads[currentItem.id]
        val moreMaxH = if (isLandscape) (configuration.screenHeightDp.dp - 28.dp).coerceAtLeast(180.dp) else 420.dp
        var morePage by remember { mutableStateOf(VideoMorePage.ROOT) }
        NuvioFloatingBottomSheet(
            onDismissRequest = {
                morePage = VideoMorePage.ROOT
                showVideoMoreSheet = false
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            BackHandler(enabled = morePage != VideoMorePage.ROOT) {
                morePage = VideoMorePage.ROOT
            }
            NuvioSheetPageTransition(
                targetState = morePage,
                depthOf = { if (it == VideoMorePage.ROOT) 0 else 1 },
            ) { page ->
                when (page) {
                    VideoMorePage.ROOT -> Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = moreMaxH)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        PlayerSettingsRow(
                            icon = if (isSavedAnywhere) VisionIcons.Check else VisionIcons.Bookmark,
                            label = if (isSavedAnywhere) "Saved to playlist" else "Save to playlist",
                            value = if (isSavedAnywhere) "Saved" else "",
                            accentValue = isSavedAnywhere,
                            onClick = { morePage = VideoMorePage.SAVE_PLAYLIST },
                        )
                        PlayerSettingsRow(
                            icon = VisionIcons.Comments,
                            label = "Comments",
                            value = "",
                            onClick = {
                                showVideoMoreSheet = false
                                showLyricsPanel = false
                                showDescriptionSheet = false
                                showCommentsSheet = true
                            },
                        )
                        PlayerSettingsRow(
                            icon = VisionIcons.Account,
                            label = "Watch Party",
                            value = partyState.session?.let { "Room ${it.room.code}" }.orEmpty(),
                            accentValue = partyState.session != null,
                            onClick = {
                                showVideoMoreSheet = false
                                showWatchPartySheet = true
                            },
                        )
                        if (appSettings.showLyricsButton) {
                            PlayerSettingsRow(
                                icon = VisionIcons.Lyrics,
                                label = "Lyrics",
                                value = if (showLyricsPanel) "Open" else "",
                                accentValue = showLyricsPanel,
                                onClick = {
                                    showVideoMoreSheet = false
                                    showCommentsSheet = false
                                    showDescriptionSheet = false
                                    likeBurstKey = 0
                                    subBurstKey = 0
                                    showLyricsPanel = true
                                },
                            )
                        }
                        if (host.bundle?.isLive != true) {
                            PlayerSettingsRow(
                                icon = if (isDl) VisionIcons.Check else VisionIcons.Download,
                                label = if (isDl) "Downloaded" else "Download",
                                value = when {
                                    activeDl != null && activeDl.error == null ->
                                        activeDl.progress?.let { "${(it * 100f).toInt()}%" } ?: "…"
                                    isDl -> "Offline"
                                    else -> ""
                                },
                                accentValue = isDl,
                                onClick = { morePage = VideoMorePage.DOWNLOAD },
                            )
                        }
                        if (host.chapters.isNotEmpty()) {
                            PlayerSettingsRow(
                                icon = VisionIcons.Chapters,
                                label = "Chapters",
                                value = "${host.chapters.size}",
                                onClick = {
                                    showVideoMoreSheet = false
                                    showChaptersSheet = true
                                },
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                    }

                    VideoMorePage.SAVE_PLAYLIST -> SaveToPlaylistSheetContent(
                        video = currentItem,
                        onDismiss = { showVideoMoreSheet = false },
                        onBack = { morePage = VideoMorePage.ROOT },
                    )

                    VideoMorePage.DOWNLOAD -> DownloadQualitySheetContent(
                        video = currentItem,
                        bundle = host.bundle,
                        onDismiss = { showVideoMoreSheet = false },
                        onBack = { morePage = VideoMorePage.ROOT },
                    )
                }
            }
        }
    }

    if (showSavePlaylistSheet) {
        SaveToPlaylistSheet(
            video = currentItem,
            onDismiss = { showSavePlaylistSheet = false },
        )
    }

    if (showWatchPartySheet && !isLandscape) {
        WatchPartySheet(
            state = partyState,
            isConfigured = PartyRepository.isConfigured,
            initialDisplayName = appSettings.partyDisplayName,
            onDismiss = { showWatchPartySheet = false },
            onCreate = { displayName ->
                val cleanName = displayName.trim()
                AppSettingsStore.update { it.copy(partyDisplayName = cleanName) }
                scope.launch { PartyRepository.create(cleanName, currentItem, host) }
            },
            onJoin = { code, displayName ->
                val cleanName = displayName.trim()
                AppSettingsStore.update { it.copy(partyDisplayName = cleanName) }
                scope.launch { PartyRepository.join(code, cleanName, host) }
            },
            onLeave = { scope.launch { PartyRepository.leave() } },
            onSendMessage = { message ->
                scope.launch { PartyRepository.sendChatMessage(message) }
            },
            onShare = { code ->
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Watch Party: ${currentItem.title}")
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Join my VISION Watch Party with code $code.\n${currentItem.title}\nhttps://youtu.be/${currentItem.id}",
                    )
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share Watch Party"))
            },
        )
    }

    if (showPlayerSettingsSheet) {
        val isDl = completedDownloads.any { it.video.id == currentItem.id }
        val activeDl = activeDownloads[currentItem.id]
        val sheetMaxH = if (isLandscape) (configuration.screenHeightDp.dp - 28.dp).coerceAtLeast(180.dp) else 460.dp
        var settingsPage by remember { mutableStateOf(PlayerSettingsPage.ROOT) }
        NuvioFloatingBottomSheet(
            onDismissRequest = {
                settingsPage = PlayerSettingsPage.ROOT
                showPlayerSettingsSheet = false
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            BackHandler(enabled = settingsPage != PlayerSettingsPage.ROOT) {
                settingsPage = PlayerSettingsPage.ROOT
            }
            NuvioSheetPageTransition(
                targetState = settingsPage,
                depthOf = { if (it == PlayerSettingsPage.ROOT) 0 else 1 },
            ) { page ->
                when (page) {
                    PlayerSettingsPage.ROOT -> Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = sheetMaxH)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Settings",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        )

                        // Group 1: Playback controls
                        PlayerSettingsRow(
                            icon = VisionIcons.Quality,
                            label = "Quality",
                            value = when {
                                host.isAutoQuality && host.activeAutoHeight > 0 -> "Auto · ${host.activeAutoHeight}p"
                                host.isAutoQuality -> "Auto"
                                else -> host.selectedQuality?.label ?: "Auto"
                            },
                            onClick = { settingsPage = PlayerSettingsPage.QUALITY },
                        )
                        PlayerSettingsRow(
                            icon = VisionIcons.Speed,
                            label = "Playback speed",
                            value = formatSpeedLabel(host.playbackSpeed),
                            onClick = { settingsPage = PlayerSettingsPage.SPEED },
                        )
                        if (host.bundle?.isLive != true) {
                            PlayerSettingsRow(
                                icon = if (isDl) VisionIcons.Check else VisionIcons.Download,
                                label = if (isDl) "Downloaded" else "Download",
                                value = when {
                                    activeDl != null && activeDl.error == null ->
                                        activeDl.progress?.let { "${(it * 100f).toInt()}%" } ?: "…"
                                    isDl -> "Offline"
                                    else -> ""
                                },
                                accentValue = isDl,
                                onClick = { settingsPage = PlayerSettingsPage.DOWNLOAD },
                            )
                        }
                        PlayerSettingsRow(
                            icon = VisionIcons.History,
                            label = "Sleep timer",
                            value = if (host.sleepTimerRemainingSec == 0) "Off" else host.sleepTimerLabel,
                            accentValue = host.sleepTimerRemainingSec != 0,
                            onClick = { settingsPage = PlayerSettingsPage.SLEEP_TIMER },
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .height(0.5.dp)
                                .background(NavbarGlassDivider),
                        )

                        // Group 2: Clean On/Off toggles (no heavy highlight slabs!)
                        PlayerSettingsToggleRow(
                            icon = VisionIcons.Palette,
                            label = "Ambient mode",
                            checked = appSettings.ambientMode,
                            onToggle = { AppSettingsStore.update { it.copy(ambientMode = !it.ambientMode) } },
                        )
                        PlayerSettingsToggleRow(
                            icon = VisionIcons.Feed,
                            label = "SponsorBlock",
                            checked = appSettings.sponsorBlockEnabled,
                            onToggle = { AppSettingsStore.update { it.copy(sponsorBlockEnabled = !it.sponsorBlockEnabled) } },
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .height(0.5.dp)
                                .background(NavbarGlassDivider),
                        )

                        // Group 3: Navigation
                        if (host.chapters.isNotEmpty()) {
                            PlayerSettingsRow(
                                icon = VisionIcons.Chapters,
                                label = "Chapters",
                                value = "${host.chapters.size}",
                                onClick = {
                                    showPlayerSettingsSheet = false
                                    showChaptersSheet = true
                                },
                            )
                        }
                        PlayerSettingsRow(
                            icon = VisionIcons.Playlist,
                            label = "Up Next queue",
                            value = "${host.queue.size}",
                            onClick = {
                                if (isLandscape) {
                                    showPlayerSettingsSheet = false
                                    showWatchPartySheet = false
                                    showQueueSheet = true
                                } else {
                                    settingsPage = PlayerSettingsPage.QUEUE
                                }
                            },
                        )
                        Spacer(Modifier.height(2.dp))
                    }

                    PlayerSettingsPage.QUALITY -> QualitySheetPageContent(
                        host = host,
                        currentPositionMs = { exoPlayer.currentPosition },
                        onBack = { settingsPage = PlayerSettingsPage.ROOT },
                        onSelected = { settingsPage = PlayerSettingsPage.ROOT },
                    )

                    PlayerSettingsPage.SPEED -> SpeedSheetPageContent(
                        host = host,
                        onBack = { settingsPage = PlayerSettingsPage.ROOT },
                        onSelected = { settingsPage = PlayerSettingsPage.ROOT },
                    )

                    PlayerSettingsPage.DOWNLOAD -> DownloadQualitySheetContent(
                        video = currentItem,
                        bundle = host.bundle,
                        onDismiss = { showPlayerSettingsSheet = false },
                        onBack = { settingsPage = PlayerSettingsPage.ROOT },
                    )

                    PlayerSettingsPage.SLEEP_TIMER -> SleepTimerSheetPageContent(
                        host = host,
                        onBack = { settingsPage = PlayerSettingsPage.ROOT },
                        onSelected = { settingsPage = PlayerSettingsPage.ROOT },
                    )

                    PlayerSettingsPage.QUEUE -> QueueSheetPageContent(
                        host = host,
                        onBack = { settingsPage = PlayerSettingsPage.ROOT },
                        onPlaySelected = {
                            settingsPage = PlayerSettingsPage.ROOT
                            showPlayerSettingsSheet = false
                        },
                    )
                }
            }
        }
    }

    if (showChaptersSheet && host.chapters.isNotEmpty()) {
        ChaptersSheet(
            chapters = host.chapters,
            positionMs = host.positionMs,
            onSelectChapter = { startMs -> host.seekTo(startMs) },
            onDismiss = { showChaptersSheet = false },
        )
    }

    if (showDownloadSheet) {
        DownloadQualitySheet(
            video = currentItem,
            bundle = host.bundle,
            onDismiss = { showDownloadSheet = false },
        )
    }

    if (showSleepTimerSheet) {
        NuvioFloatingBottomSheet(
            onDismissRequest = { showSleepTimerSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            SleepTimerSheetPageContent(
                host = host,
                onBack = null,
                onSelected = { showSleepTimerSheet = false },
            )
        }
    }

    if (showCommentsSheet && isLandscape) {
        CommentsBottomSheet(
            videoId = currentItem.id,
            onDismiss = { showCommentsSheet = false },
            onSeek = { targetMs -> host.seekTo(targetMs) },
            onOpenChannel = { ch ->
                showCommentsSheet = false
                host.minimize()
                onOpenChannel(ch)
            },
        )
    }

    if (showQualitySheet) {
        NuvioFloatingBottomSheet(
            onDismissRequest = { showQualitySheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            QualitySheetPageContent(
                host = host,
                currentPositionMs = { exoPlayer.currentPosition },
                onBack = null,
                onSelected = { showQualitySheet = false },
            )
        }
    }

    if (showSpeedSheet) {
        NuvioFloatingBottomSheet(
            onDismissRequest = { showSpeedSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            SpeedSheetPageContent(
                host = host,
                onBack = null,
                onSelected = { showSpeedSheet = false },
            )
        }
    }

    if (showQueueSheet && !isLandscape) {
        NuvioFloatingBottomSheet(
            onDismissRequest = { showQueueSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            QueueSheetPageContent(
                host = host,
                onBack = null,
                onPlaySelected = { showQueueSheet = false },
            )
        }
    }
}

@Composable
private fun SleepTimerSheetPageContent(
    host: PlayerHost,
    onBack: (() -> Unit)?,
    onSelected: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    val timerOptions = listOf(
        0 to "Off",
        10 to "10 minutes",
        15 to "15 minutes",
        30 to "30 minutes",
        45 to "45 minutes",
        60 to "60 minutes",
        -1 to "End of video",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 14.dp),
    ) {
        NuvioSheetPageHeader(
            title = "Sleep timer",
            onBack = onBack,
        )
        timerOptions.forEach { (mins, label) ->
            val isSelected = when (mins) {
                0 -> host.sleepTimerRemainingSec == 0
                -1 -> host.sleepTimerRemainingSec == -1
                else -> host.sleepTimerRemainingSec > 0 &&
                    ((host.sleepTimerRemainingSec + 59) / 60) == mins
            }
            NuvioSheetActionRow(
                title = label,
                selected = isSelected,
                onClick = {
                    host.setSleepTimerMinutes(mins)
                    onSelected()
                },
                trailingContent = if (isSelected) {
                    {
                        Icon(
                            imageVector = VisionIcons.Check,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else null,
            )
        }
    }
}

@Composable
private fun QualitySheetPageContent(
    host: PlayerHost,
    currentPositionMs: () -> Long,
    onBack: (() -> Unit)?,
    onSelected: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    val qualities = host.bundle?.qualities.orEmpty()
    Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 14.dp)) {
        NuvioSheetPageHeader(
            title = "Video Quality",
            onBack = onBack,
            icon = if (onBack == null) VisionIcons.Quality else null,
        )
        if (qualities.isEmpty()) {
            Text(
                text = if (host.bundle?.isLive == true) "Adaptive HLS (Live)" else "No selectable qualities",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textMuted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        } else {
            val autoActive = host.isAutoQuality
            NuvioSheetActionRow(
                title = if (autoActive && host.activeAutoHeight > 0) "Auto (${host.activeAutoHeight}p)" else "Auto",
                subtitle = "Adapts to your network speed",
                selected = autoActive,
                onClick = {
                    if (!autoActive) host.playAutoQuality(currentPositionMs())
                    onSelected()
                },
                trailingContent = if (autoActive) {
                    { Icon(VisionIcons.Check, null, tint = palette.accent, modifier = Modifier.size(20.dp)) }
                } else null,
            )
            qualities.forEach { opt ->
                val active = !host.isAutoQuality && host.selectedQuality?.label == opt.label
                val label = if (opt.codecHint.isNotBlank()) "${opt.label} · ${opt.codecHint.uppercase()}" else opt.label
                NuvioSheetActionRow(
                    title = label,
                    selected = active,
                    onClick = {
                        if (!active) host.playOption(opt, currentPositionMs(), useAbrAuto = false)
                        onSelected()
                    },
                    trailingContent = if (active) {
                        { Icon(VisionIcons.Check, null, tint = palette.accent, modifier = Modifier.size(20.dp)) }
                    } else null,
                )
            }
        }
    }
}

@Composable
private fun SpeedSheetPageContent(
    host: PlayerHost,
    onBack: (() -> Unit)?,
    onSelected: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    Column(modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 14.dp)) {
        NuvioSheetPageHeader(
            title = "Playback Speed",
            onBack = onBack,
            icon = if (onBack == null) VisionIcons.Speed else null,
        )
        SpeedOptions.forEach { spd ->
            val active = abs(host.playbackSpeed - spd) < 0.01f
            NuvioSheetActionRow(
                title = if (spd == 1.0f) "Normal (1x)" else formatSpeedLabel(spd),
                selected = active,
                onClick = {
                    host.setSpeed(spd)
                    onSelected()
                },
                trailingContent = if (active) {
                    { Icon(VisionIcons.Check, null, tint = palette.accent, modifier = Modifier.size(20.dp)) }
                } else null,
            )
        }
    }
}

@Composable
private fun QueueSheetPageContent(
    host: PlayerHost,
    onBack: (() -> Unit)?,
    onPlaySelected: () -> Unit,
    onClose: (() -> Unit)? = null,
    fillHeight: Boolean = false,
) {
    val palette = MaterialTheme.nuvioPalette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier.heightIn(max = 460.dp))
            .padding(top = 6.dp, bottom = 12.dp),
    ) {
        NuvioSheetPageHeader(
            title = "Up Next (${host.queue.size})",
            onBack = onBack,
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.surface)
                            .clickable { host.shuffleUpcomingQueue() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = VisionIcons.Shuffle,
                            contentDescription = "Shuffle upcoming",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (host.repeatMode != VisionRepeatMode.OFF) palette.accent.copy(alpha = 0.2f)
                                else palette.surface,
                            )
                            .clickable { host.cycleRepeatMode() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (host.repeatMode == VisionRepeatMode.ONE) VisionIcons.RepeatOne else VisionIcons.Repeat,
                            contentDescription = host.repeatMode.label,
                            tint = if (host.repeatMode != VisionRepeatMode.OFF) palette.accent else palette.textPrimary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    if (onClose != null) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onClose),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = VisionIcons.Close,
                                contentDescription = "Close queue",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            },
        )
        LazyColumn {
            itemsIndexed(host.queue, key = { idx, item -> "sheet_${idx}_${item.id}" }) { idx, item ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        QueueTrackRow(
                            item = item,
                            isPlaying = idx == host.currentIndex,
                            onClick = {
                                host.playAt(idx)
                                onPlaySelected()
                            },
                        )
                    }
                    if (host.queue.size > 1) {
                        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                            if (idx > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .clickable { host.moveQueueItem(idx, idx - 1) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = VisionIcons.ArrowUp,
                                        contentDescription = "Move up",
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                            if (idx < host.queue.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .clickable { host.moveQueueItem(idx, idx + 1) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = VisionIcons.ChevronDown,
                                        contentDescription = "Move down",
                                        tint = palette.textMuted,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable { host.removeFromQueue(idx) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = VisionIcons.Close,
                                contentDescription = "Remove from queue",
                                tint = palette.textMuted,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoDescriptionSheet(
    title: String,
    author: String,
    views: Long,
    durationSec: Long,
    qualityLabel: String,
    rawDescription: String,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onSeek: (Long) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun dismissSmoothly(after: (() -> Unit)? = null) {
        scope.launch {
            runCatching { sheetState.hide() }
            onDismiss()
            after?.invoke()
        }
    }

    NuvioFloatingBottomSheet(
        onDismissRequest = { onDismiss() },
        sheetState = sheetState,
    ) {
        VideoDescriptionPanelContent(
            title = title,
            author = author,
            views = views,
            durationSec = durationSec,
            qualityLabel = qualityLabel,
            rawDescription = rawDescription,
            isLoading = isLoading,
            bottomPadding = 12.dp,
            onClose = { dismissSmoothly() },
            onSeek = { ms -> dismissSmoothly { onSeek(ms) } },
            modifier = Modifier.fillMaxWidth().height(460.dp),
        )
    }
}

@Composable
private fun VideoDescriptionPanelContent(
    title: String,
    author: String,
    views: Long,
    durationSec: Long,
    qualityLabel: String,
    rawDescription: String,
    isLoading: Boolean,
    bottomPadding: Dp,
    onClose: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.nuvioPalette
    val context = LocalContext.current

    val plainDescription = remember(rawDescription) {
        if (rawDescription.isBlank()) ""
        else {
            runCatching {
                Html.fromHtml(rawDescription, Html.FROM_HTML_MODE_LEGACY).toString()
            }.getOrDefault(rawDescription).trim()
        }
    }

    val annotated = remember(plainDescription, palette.accent, palette.textPrimary) {
        buildAnnotatedString {
            append(plainDescription)
            val tsRe = Regex("""\b(?:(\d{1,2}):)?([0-5]?\d):([0-5]\d)\b""")
            val urlRe = Regex("""https?://[^\s<>"]+""")
            tsRe.findAll(plainDescription).forEach { m ->
                val h = m.groupValues[1].toLongOrNull() ?: 0L
                val min = m.groupValues[2].toLongOrNull() ?: 0L
                val sec = m.groupValues[3].toLongOrNull() ?: 0L
                val ms = (h * 3600L + min * 60L + sec) * 1000L
                addStyle(
                    SpanStyle(color = palette.accent, fontWeight = FontWeight.SemiBold),
                    m.range.first,
                    m.range.last + 1,
                )
                addStringAnnotation("TS", ms.toString(), m.range.first, m.range.last + 1)
            }
            urlRe.findAll(plainDescription).forEach { m ->
                addStyle(
                    SpanStyle(
                        color = palette.accent,
                        textDecoration = TextDecoration.Underline,
                    ),
                    m.range.first,
                    m.range.last + 1,
                )
                addStringAnnotation("URL", m.value, m.range.first, m.range.last + 1)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = bottomPadding),
    ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Description",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceCard)
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(VisionIcons.Close, "Close description", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = RobotoCondensed,
                    fontSize = 19.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = palette.textPrimary,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOfNotNull(
                    formatViews(views).takeIf { it.isNotBlank() },
                    if (durationSec > 0L) formatDuration(durationSec) else null,
                    qualityLabel.takeIf { it.isNotBlank() },
                    author.takeIf { it.isNotBlank() },
                ).forEach { chipText ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(NuvioRadius.lg))
                            .background(palette.surface)
                            .border(0.75.dp, palette.borderDefault, RoundedCornerShape(NuvioRadius.lg))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = chipText,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surface)
                    .border(0.75.dp, palette.borderDefault, RoundedCornerShape(14.dp))
                    .padding(14.dp),
            ) {
                when {
                    isLoading -> {
                        SkeletonDescriptionBlock()
                    }
                    plainDescription.isBlank() -> {
                        Text(
                            text = "No description available for this video.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                    else -> {
                        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            @Suppress("DEPRECATION")
                            ClickableText(
                                text = annotated,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = palette.textPrimary.copy(alpha = 0.9f),
                                    lineHeight = 21.sp,
                                ),
                                onClick = { offset ->
                                    annotated.getStringAnnotations("TS", offset, offset).firstOrNull()?.let { ann ->
                                        val ms = ann.item.toLongOrNull() ?: return@let
                                        onSeek(ms)
                                        return@ClickableText
                                    }
                                    annotated.getStringAnnotations("URL", offset, offset).firstOrNull()?.let { ann ->
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ann.item)))
                                        }
                                    }
                                },
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
    }
}

@Composable
private fun PlayerSettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accentValue: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(NuvioRadius.lg))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (value.isNotBlank()) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = if (accentValue) palette.accent else palette.textMuted,
                maxLines = 1,
            )
        }
        Icon(
            imageVector = VisionIcons.ChevronRight,
            contentDescription = null,
            tint = palette.textMuted,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun PlayerSettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(NuvioRadius.lg))
            .clickable(onClick = onToggle)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.textSecondary,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (checked) palette.accent else palette.surfaceCard)
                .border(0.5.dp, if (checked) palette.accent else palette.borderStrong, RoundedCornerShape(999.dp))
                .padding(horizontal = 10.dp, vertical = 3.dp),
        ) {
            Text(
                text = if (checked) "On" else "Off",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (checked) palette.onAccent else palette.textMuted,
            )
        }
    }
}

@Composable
private fun YouTubeEdgeProgressBar(
    positionProvider: () -> Long,
    durationMs: Long,
    bufferedProvider: () -> Long,
    sponsorSegments: List<com.nuvioyt.app.data.SponsorSegment>,
    chapters: List<com.nuvioyt.app.data.VideoChapter> = emptyList(),
    controlsVisible: Boolean,
    interactive: Boolean,
    accentColor: Color,
    onScrubChange: (Long) -> Unit,
    onScrubFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayedPositionMs = positionProvider()
    val bufferedPositionMs = bufferedProvider()
    var isDragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf(0f) }
    val latestDuration = rememberUpdatedState(durationMs)
    val latestOnChange = rememberUpdatedState(onScrubChange)
    val latestOnFinish = rememberUpdatedState(onScrubFinished)

    val expanded = controlsVisible || isDragging
    val trackHeight by animateDpAsState(
        targetValue = when {
            isDragging -> 4.dp
            controlsVisible -> 3.dp
            else -> 2.dp
        },
        animationSpec = tween(160),
        label = "yt_bar_h",
    )
    val thumbSize by animateDpAsState(
        targetValue = when {
            isDragging -> 15.dp
            controlsVisible -> 11.dp
            else -> 0.dp
        },
        animationSpec = tween(160),
        label = "yt_thumb_s",
    )

    val progressFrac = when {
        isDragging -> dragFrac.coerceIn(0f, 1f)
        durationMs > 0L -> (displayedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }
    val bufferedFrac = if (durationMs > 0L) {
        (bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .pointerInput(interactive, durationMs) {
                if (!interactive || durationMs <= 0L) return@pointerInput
                detectTapGestures { offset ->
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val frac = (offset.x / w).coerceIn(0f, 1f)
                    latestOnFinish.value((frac * latestDuration.value).roundToLong())
                }
            }
            .pointerInput(interactive, durationMs) {
                if (!interactive || durationMs <= 0L) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        isDragging = true
                        dragFrac = (offset.x / w).coerceIn(0f, 1f)
                        latestOnChange.value((dragFrac * latestDuration.value).roundToLong())
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        dragFrac = (change.position.x / w).coerceIn(0f, 1f)
                        latestOnChange.value((dragFrac * latestDuration.value).roundToLong())
                    },
                    onDragEnd = {
                        val target = (dragFrac * latestDuration.value).roundToLong()
                        isDragging = false
                        latestOnFinish.value(target)
                    },
                    onDragCancel = {
                        val target = (dragFrac * latestDuration.value).roundToLong()
                        isDragging = false
                        latestOnFinish.value(target)
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val barWidth = maxWidth
        // Unplayed track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(trackHeight)
                .background(Color.White.copy(alpha = if (expanded) 0.28f else 0.18f)),
        )
        // Buffered track
        if (bufferedFrac > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(bufferedFrac)
                    .height(trackHeight)
                    .background(Color.White.copy(alpha = 0.42f)),
            )
        }
        // Played progress track
        Box(
            modifier = Modifier
                .fillMaxWidth(progressFrac)
                .height(trackHeight)
                .background(accentColor),
        )
        // SponsorBlock segment markers on the timeline
        if (durationMs > 0L && sponsorSegments.isNotEmpty()) {
            sponsorSegments.forEach { seg ->
                val startFrac = (seg.startMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                val endFrac = (seg.endMs.toFloat() / durationMs.toFloat()).coerceIn(startFrac, 1f)
                val widthFrac = (endFrac - startFrac).coerceAtLeast(0.008f)
                val markerColor = when (seg.category) {
                    "sponsor" -> Color(0xFF00D400)
                    "selfpromo" -> Color(0xFFFFFF00)
                    "intro", "outro" -> Color(0xFF00FFFF)
                    "interaction" -> Color(0xFFCC00FF)
                    else -> Color(0xFFFF9900)
                }
                Box(
                    modifier = Modifier
                        .offset(x = barWidth * startFrac)
                        .width((barWidth * widthFrac).coerceAtLeast(3.dp))
                        .height(trackHeight)
                        .background(markerColor.copy(alpha = 0.85f)),
                )
            }
        }
        // Subtle dark chapter divider ticks along the timeline
        if (durationMs > 0L && chapters.size >= 2) {
            chapters.drop(1).forEach { ch ->
                val frac = (ch.startMs.toFloat() / durationMs.toFloat()).coerceIn(0.01f, 0.99f)
                Box(
                    modifier = Modifier
                        .offset(x = barWidth * frac)
                        .width(2.dp)
                        .height(trackHeight + 2.dp)
                        .background(Color.Black.copy(alpha = 0.85f)),
                )
            }
        }
        // Circular thumb centered vertically right on the track seam
        if (thumbSize > 0.dp) {
            val thumbOffset = (barWidth * progressFrac - thumbSize / 2f).coerceIn(0.dp, (barWidth - thumbSize).coerceAtLeast(0.dp))
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(thumbSize)
                    .shadow(2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(accentColor),
            )
        }
        // Floating preview timestamp pill above finger while scrubbing
        if (isDragging && durationMs > 0L) {
            val pillW = 54.dp
            val pillOffset = (barWidth * progressFrac - pillW / 2f).coerceIn(8.dp, (barWidth - pillW - 8.dp).coerceAtLeast(8.dp))
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = pillOffset, y = (-26).dp)
                    .width(pillW)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xE6000000))
                    .padding(vertical = 3.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = formatPlayerTime((progressFrac * durationMs).roundToLong()),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PlayerSquirclePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    val bg = if (active) palette.overlaySelected else palette.surface
    val borderColor = if (active) palette.borderSelected else palette.borderDefault
    val fg = if (active) palette.textPrimary else palette.textSecondary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(NuvioRadius.lg))
            .background(bg)
            .border(0.75.dp, borderColor, RoundedCornerShape(NuvioRadius.lg))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, null, tint = if (active) palette.accent else fg, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun QueueTrackRow(
    item: VideoItem,
    isPlaying: Boolean,
    onClick: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isPlaying) palette.overlayHover else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(120.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(NuvioRadius.md))
                .background(palette.surfaceCard),
        ) {
            val qThumb = remember(item.id, item.thumbnail) {
                if (item.id.length == 11) "https://i.ytimg.com/vi/${item.id}/hqdefault.jpg" else item.thumbnail
            }
            AsyncImage(
                model = qThumb,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(NuvioRadius.xs))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            ) {
                Text(formatDuration(item.durationSec), color = Color.White, fontSize = 10.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = if (isPlaying) palette.accent else palette.textPrimary,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isPlaying) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = if (isPlaying) "Now Playing · ${item.author}" else item.author,
                color = palette.textMuted,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SyncedLyricsPanel(
    lyrics: LyricsResult?,
    isLoading: Boolean,
    positionMs: Long,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onSeek: (Long) -> Unit,
    onClose: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    val listState = rememberLazyListState()

    val activeIdx = remember(lyrics, positionMs) {
        val synced = lyrics?.synced ?: return@remember -1
        var best = -1
        for (i in synced.indices) {
            if (synced[i].timeMs <= positionMs + 180L) best = i else break
        }
        best
    }

    LaunchedEffect(activeIdx) {
        if (activeIdx >= 0 && lyrics?.isSynced == true) {
            val smoothEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
            val layout = listState.layoutInfo
            val visible = layout.visibleItemsInfo.firstOrNull { it.index == activeIdx }
            if (visible != null && layout.viewportSize.height > 0) {
                // Glide active line smoothly to ~28% from top of the lyrics panel
                val anchor = (layout.viewportSize.height * 0.28f).toInt()
                val delta = (visible.offset - anchor).toFloat()
                if (abs(delta) > 4f) {
                    runCatching {
                        listState.animateScrollBy(
                            value = delta,
                            animationSpec = tween(durationMillis = 520, easing = smoothEase),
                        )
                    }
                }
            } else {
                val target = (activeIdx - 2).coerceAtLeast(0)
                runCatching { listState.animateScrollToItem(target) }
            }
        }
    }

    val panelShape = remember { RoundedCornerShape(topStart = 15.dp, topEnd = 15.dp) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(panelShape)
            .background(palette.surfaceSheet),
    ) {
        when {
                isLoading -> {
                    SkeletonLyricsBlock()
                }

                lyrics == null || lyrics.isEmpty -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "No lyrics found",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                        )
                        Text(
                            text = "LRCLIB didn't have a match for this video.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                        )
                    }
                }

                lyrics.isSynced -> {
                    val lineEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
                    val density = LocalDensity.current
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(
                                start = 20.dp,
                                end = 20.dp,
                                top = 28.dp,
                                bottom = bottomPadding + 140.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(lyrics.synced, key = { idx, line -> "${idx}_${line.timeMs}" }) { idx, line ->
                                val isCurrent = idx == activeIdx
                                val isPast = activeIdx >= 0 && idx < activeIdx
                                val scale by animateFloatAsState(
                                    targetValue = if (isCurrent) 1.0f else 0.89f,
                                    animationSpec = tween(durationMillis = 380, easing = lineEase),
                                    label = "lyric_scale_$idx",
                                )
                                val alpha by animateFloatAsState(
                                    targetValue = when {
                                        isCurrent -> 1.0f
                                        isPast -> 0.34f
                                        else -> 0.54f
                                    },
                                    animationSpec = tween(durationMillis = 360, easing = lineEase),
                                    label = "lyric_alpha_$idx",
                                )
                                val shiftX by animateFloatAsState(
                                    targetValue = if (isCurrent) with(density) { 4.dp.toPx() } else 0f,
                                    animationSpec = tween(durationMillis = 400, easing = lineEase),
                                    label = "lyric_shift_$idx",
                                )
                                val lineColor by animateColorAsState(
                                    targetValue = if (isCurrent) palette.textPrimary else palette.textMuted,
                                    animationSpec = tween(durationMillis = 360, easing = lineEase),
                                    label = "lyric_color_$idx",
                                )
                                Text(
                                    text = line.text,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 29.sp,
                                    ),
                                    color = lineColor,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                            transformOrigin = TransformOrigin(0f, 0.5f)
                                            translationX = shiftX
                                            this.alpha = alpha
                                        }
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSeek(line.timeMs) }
                                        .padding(vertical = 2.dp),
                                )
                            }
                        }

                        // Soft top & bottom gradient edge fades matching the unified sheet surface
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(palette.surfaceSheet, Color.Transparent),
                                    ),
                                ),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, palette.surfaceSheet),
                                    ),
                                ),
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 56.dp,
                            top = 20.dp,
                            bottom = bottomPadding + 20.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(lyrics.plain, key = { idx, _ -> "plain_$idx" }) { _, line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 17.sp,
                                    lineHeight = 25.sp,
                                ),
                                color = palette.textPrimary.copy(alpha = 0.9f),
                            )
                        }
                    }
                }
            }

        // Minimal floating close button blended into the same surface (no divided header bar)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 12.dp)
                .size(32.dp)
                .clip(CircleShape)
                .background(palette.surfaceSheet.copy(alpha = 0.85f))
                .border(0.5.dp, palette.borderDefault, CircleShape)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = VisionIcons.Close,
                contentDescription = "Close lyrics",
                tint = palette.textPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
