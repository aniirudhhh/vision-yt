package com.nuvioyt.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil3.compose.AsyncImage
import com.nuvioyt.app.data.AppSettingsStore
import com.nuvioyt.app.data.ChannelNavRequest
import com.nuvioyt.app.data.HomeChip
import com.nuvioyt.app.data.InnerTubeFeedClient
import com.nuvioyt.app.data.NetworkMonitor
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.data.YouTubeMusicArt
import com.nuvioyt.app.data.formatDuration
import com.nuvioyt.app.player.FeedAutoplayPolicy
import com.nuvioyt.app.player.FeedPreviewController
import com.nuvioyt.app.player.VisibleFeedCard
import com.nuvioyt.app.ui.components.SmartCropResult
import com.nuvioyt.app.ui.components.SmartThumbnailAnalyzer
import com.nuvioyt.app.ui.components.VideoFeedCard
import com.nuvioyt.app.ui.components.VisionIcons
import com.nuvioyt.app.ui.components.VisionWordmark
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.NuvioSurfaceEdge
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette

/**
 * Clean Cinematic Home screen:
 * - Full-bleed edge-to-edge Hero thumbnail bleeding right behind the system status bar
 * - Floating VISI∞™ wordmark + frosted circular Profile button overlaid at top
 * - Ultra-clean Hero: NO title clutter, NO filter pills — just pure artwork + centered Play button
 * - NuvioMobile rubber-band HeroStretchOverscroll on pull-down
 * - Seamless vertical feed directly beneath the hero (thumbnail 1, thumbnail 2, ...)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    feeds: TasteStore.FeedData?,
    isLoading: Boolean,
    scrollToTopToken: Int = 0,
    isAutoplayEligible: Boolean = true,
    onRefresh: () -> Unit,
    onProfileClick: () -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onOpenChannel: (ChannelNavRequest) -> Unit = {},
    onMoreClick: (VideoItem) -> Unit = {},
) {
    val settings by AppSettingsStore.state.collectAsState()
    val tasteProfile by TasteStore.profileFlow.collectAsState()
    val networkType by NetworkMonitor.networkType.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val palette = MaterialTheme.nuvioPalette
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var dismissedContinueVideoId by remember { mutableStateOf<String?>(null) }

    val previewController = remember {
        FeedPreviewController(
            context = context.applicationContext,
            scope = scope,
            initialSound = AppSettingsStore.current.autoplaySound,
        )
    }

    val continueWatching = remember(tasteProfile.history, tasteProfile.watchPositions) {
        tasteProfile.history.firstOrNull { item ->
            val savedMs = tasteProfile.watchPositions[item.id] ?: 0L
            val durationMs = item.durationSec * 1000L
            !item.isLive &&
                durationMs > 0L &&
                savedMs >= 5_000L &&
                savedMs < durationMs - 10_000L &&
                savedMs.toFloat() / durationMs.toFloat() < 0.94f
        }
    }
    val continuePositionMs = continueWatching?.let { tasteProfile.watchPositions[it.id] ?: 0L } ?: 0L
    var isAppForeground by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isAppForeground = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isAppForeground = false
                    previewController.stop()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            previewController.release()
        }
    }

    LaunchedEffect(settings.autoplaySound) {
        previewController.applySoundPreference(settings.autoplaySound)
    }

    val canAutoplayNow = FeedAutoplayPolicy.canAutoplay(
        mode = settings.autoplayMode,
        network = networkType,
        isHomeActive = isAutoplayEligible,
        isAppForeground = isAppForeground,
        isFullPlayerActive = !isAutoplayEligible,
    )

    LaunchedEffect(canAutoplayNow) {
        if (!canAutoplayNow) {
            previewController.stop()
        }
    }

    LaunchedEffect(scrollToTopToken) {
        if (scrollToTopToken > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val videos = remember(feeds, settings.defaultHomeTab) {
        when (settings.defaultHomeTab) {
            "Bhojpuri" -> feeds?.bhojpuri.orEmpty()
            "90s Jhankar" -> feeds?.jhankar.orEmpty()
            "Arijit & Hindi" -> feeds?.arijit.orEmpty()
            "Trending" -> feeds?.trending.orEmpty()
            else -> feeds?.forYou.orEmpty()
        }
    }

    // Resolve the top 1:1 music cover only when the feed's lead video actually changes
    // (never re-runs or swaps artwork when navigating back to Home).
    val leadVideoId = videos.firstOrNull()?.id
    var resolvedHero by remember(leadVideoId, settings.useSquareMusicHero) {
        mutableStateOf<Pair<VideoItem, String?>?>(videos.firstOrNull()?.let { it to null })
    }
    LaunchedEffect(leadVideoId, settings.useSquareMusicHero) {
        if (videos.isNotEmpty() && settings.useSquareMusicHero) {
            resolvedHero = YouTubeMusicArt.resolveHero(videos)
        } else {
            resolvedHero = videos.firstOrNull()?.let { it to null }
        }
    }
    val heroVideo = resolvedHero?.first ?: videos.firstOrNull()
    val heroSquareArt = resolvedHero?.second

    // Dynamic YouTube Home filter pills (fetched directly from FEwhat_to_watch — zero hardcoded pills!)
    val homeChips by InnerTubeFeedClient.homeChips.collectAsState()
    var selectedChipId by remember { mutableStateOf<String?>(null) }
    var chipVideos by remember { mutableStateOf<List<VideoItem>?>(null) }
    var isLoadingChip by remember { mutableStateOf(false) }

    LaunchedEffect(homeChips) {
        if (homeChips.isEmpty()) {
            selectedChipId = null
            chipVideos = null
        } else if (selectedChipId == null || homeChips.none { it.id == selectedChipId }) {
            selectedChipId = homeChips.firstOrNull { it.isAll }?.id ?: homeChips.first().id
            chipVideos = null
        }
    }

    val activeChip = homeChips.firstOrNull { it.id == selectedChipId }
    var extraFeedVideos by remember(feeds) { mutableStateOf<List<VideoItem>>(emptyList()) }
    var extraChipVideos by remember(activeChip?.id, feeds) { mutableStateOf<List<VideoItem>>(emptyList()) }
    var isLoadingMore by remember(activeChip?.id, feeds) { mutableStateOf(false) }
    var pageIndex by remember(activeChip?.id, feeds) { mutableIntStateOf(0) }

    LaunchedEffect(activeChip?.id) {
        val chip = activeChip
        if (chip == null || chip.isAll) {
            chipVideos = null
            isLoadingChip = false
            return@LaunchedEffect
        }
        isLoadingChip = true
        val fetched = InnerTubeFeedClient.fetchHomeChipFeed(chip)
        if (selectedChipId == chip.id) {
            chipVideos = fetched
            isLoadingChip = false
        }
    }

    val baseFeedVideos = remember(videos, heroVideo?.id) {
        if (heroVideo == null) emptyList() else videos.filterNot { it.id == heroVideo.id }
    }
    val feedVideos = remember(
        activeChip?.id,
        chipVideos,
        baseFeedVideos,
        extraFeedVideos,
        extraChipVideos,
        heroVideo?.id,
        tasteProfile.notInterestedIds,
        tasteProfile.blockedChannels,
    ) {
        val raw = if (activeChip == null || activeChip.isAll) {
            (baseFeedVideos + extraFeedVideos).distinctBy { it.id }
        } else {
            (chipVideos.orEmpty() + extraChipVideos)
                .filterNot { it.id == heroVideo?.id }
                .distinctBy { it.id }
        }
        val notInt = tasteProfile.notInterestedIds.toSet()
        val blocked = tasteProfile.blockedChannels.map { it.lowercase() }.toSet()
        raw.filterNot {
            it.id in notInt || (it.author.isNotBlank() && it.author.lowercase() in blocked)
        }
    }

    // Track most-visible eligible feed card with a 400ms dwell debounce so fast scrolling never wastes bandwidth
    LaunchedEffect(canAutoplayNow, listState, feedVideos) {
        if (!canAutoplayNow || feedVideos.isEmpty()) {
            previewController.stop()
            return@LaunchedEffect
        }
        val byKey = feedVideos.associateBy { "${activeChip?.id ?: "all"}_${it.id}" }
        snapshotFlow {
            val info = listState.layoutInfo
            val vh = info.viewportEndOffset - info.viewportStartOffset
            val visibleCards = info.visibleItemsInfo.mapNotNull { itemInfo ->
                val vid = byKey[itemInfo.key as? String] ?: return@mapNotNull null
                if (vid.isLive) return@mapNotNull null
                VisibleFeedCard(
                    videoId = vid.id,
                    topPx = itemInfo.offset,
                    bottomPx = itemInfo.offset + itemInfo.size,
                )
            }
            FeedAutoplayPolicy.pickMostVisibleVideoId(visibleCards, vh)
        }
            .distinctUntilChanged()
            .collect { targetId ->
                if (targetId == null) {
                    previewController.stop()
                } else {
                    delay(400L)
                    if (!canAutoplayNow) {
                        previewController.stop()
                        return@collect
                    }
                    val item = feedVideos.firstOrNull { it.id == targetId }
                    if (item != null) {
                        previewController.playPreview(item)
                    } else {
                        previewController.stop()
                    }
                }
            }
    }

    // YouTube-style infinite scroll: automatically load the next continuation page near the bottom
    LaunchedEffect(listState, activeChip?.id, feeds) {
        snapshotFlow {
            val info = listState.layoutInfo
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            val total = info.totalItemsCount
            total > 4 && lastVisible >= total - 6
        }
            .distinctUntilChanged()
            .filter { it }
            .collect {
                if (isLoadingMore || isLoading || isLoadingChip) return@collect
                isLoadingMore = true
                val existingIds = buildSet {
                    heroVideo?.id?.let(::add)
                    feedVideos.forEach { add(it.id) }
                }
                val currentChip = activeChip
                val nextPage = pageIndex
                pageIndex++
                val more = if (currentChip != null && !currentChip.isAll) {
                    val chipMore = InnerTubeFeedClient.loadMoreHomeChipFeed(currentChip, existingIds)
                    if (chipMore.isNotEmpty()) chipMore
                    else TasteStore.loadMoreHomeVideos(existingIds, nextPage)
                } else {
                    TasteStore.loadMoreHomeVideos(existingIds, nextPage)
                }
                if (more.isNotEmpty()) {
                    if (currentChip != null && !currentChip.isAll) {
                        if (activeChip.id == currentChip.id) {
                            extraChipVideos = (extraChipVideos + more).distinctBy { it.id }
                        }
                    } else {
                        extraFeedVideos = (extraFeedVideos + more).distinctBy { it.id }
                    }
                }
                isLoadingMore = false
            }
    }

    // Collapsing floating top header once scrolled past the hero (like YouTube)
    var headerHeightPx by remember { mutableIntStateOf(0) }
    var headerOffsetPx by remember { mutableFloatStateOf(0f) }

    val pastHero by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 }
    }

    LaunchedEffect(pastHero) {
        if (!pastHero) headerOffsetPx = 0f
    }

    val headerScrollConnection = remember(settings.collapseHeaderOnScroll) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!settings.collapseHeaderOnScroll || headerHeightPx == 0) return Offset.Zero
                if (listState.firstVisibleItemIndex == 0 && available.y < 0f) {
                    // Stay pinned smoothly while still over the hero
                    return Offset.Zero
                }
                headerOffsetPx = (headerOffsetPx + available.y).coerceIn(-headerHeightPx.toFloat(), 0f)
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(listState.isScrollInProgress, headerHeightPx, pastHero) {
        if (!listState.isScrollInProgress && headerHeightPx > 0) {
            val target = if (!pastHero || headerOffsetPx > -headerHeightPx / 2f) {
                0f
            } else {
                -headerHeightPx.toFloat()
            }
            if (headerOffsetPx != target) {
                animate(
                    initialValue = headerOffsetPx,
                    targetValue = target,
                    animationSpec = tween(durationMillis = 160),
                ) { value, _ -> headerOffsetPx = value }
            }
        }
    }

    // Subtle dark backing fades in only after scrolling past the hero
    val headerBackdropAlpha by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) {
                0.92f
            } else {
                (listState.firstVisibleItemScrollOffset / with(density) { 260.dp.toPx() }).coerceIn(0f, 0.92f)
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        val heroHeight: Dp = (maxHeight * 0.50f).coerceIn(340.dp, 500.dp)

        if (isLoading && videos.isEmpty()) {
            CircularProgressIndicator(
                color = palette.accent,
                strokeWidth = 2.5.dp,
                modifier = Modifier.align(Alignment.Center).size(28.dp),
            )
        } else if (videos.isEmpty()) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Couldn't load videos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                )
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(NuvioRadius.lg))
                        .background(palette.accent)
                        .clickable(onClick = onRefresh)
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                ) {
                    Text(
                        "Retry",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.onAccent,
                    )
                }
            }
        } else {
            val refreshState = rememberPullToRefreshState()
            PullToRefreshBox(
                isRefreshing = isLoading && videos.isNotEmpty(),
                onRefresh = onRefresh,
                state = refreshState,
                indicator = {
                    PullToRefreshDefaults.Indicator(
                        state = refreshState,
                        isRefreshing = isLoading && videos.isNotEmpty(),
                        containerColor = palette.surfaceCard,
                        color = palette.accent,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 48.dp),
                    )
                },
                modifier = Modifier.fillMaxSize(),
            ) {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(bottom = 112.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(headerScrollConnection),
                ) {
                    // Full-bleed edge-to-edge Cinematic Hero bleeding straight behind status bar
                    if (heroVideo != null) {
                        item(key = "hero_${heroVideo.id}") {
                            CinematicHeroBanner(
                                item = heroVideo,
                                squareCoverUrl = heroSquareArt,
                                baseHeight = heroHeight,
                                fadeToColor = palette.background,
                                accentColor = palette.accent,
                                onAccentColor = palette.onAccent,
                                onPlay = { onPlayVideo(heroVideo) },
                            )
                        }
                    }

                    // Dynamic YouTube filter pills right below the Hero and above the first thumbnail
                    // (100% from YouTube FEwhat_to_watch — never hardcoded!)
                    if (homeChips.size >= 2) {
                        item(key = "home_dynamic_chips") {
                            val pillShape = remember { RoundedCornerShape(NuvioRadius.lg) }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 6.dp),
                            ) {
                                items(homeChips, key = { it.id }) { chip ->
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
                                            .clickable { selectedChipId = chip.id }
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

                    // Clean single vertical feed directly beneath the hero/pills (thumbnail 1, thumbnail 2, ...)
                    if (isLoadingChip && feedVideos.isEmpty()) {
                        item(key = "home_chip_loading") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = palette.accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    } else if (feedVideos.isEmpty() && activeChip != null && !activeChip.isAll) {
                        item(key = "home_chip_empty") {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "No videos for ${activeChip.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                )
                            }
                        }
                    } else {
                        items(feedVideos, key = { "${activeChip?.id ?: "all"}_${it.id}" }) { item ->
                            val isPreviewingThis = canAutoplayNow && previewController.activeVideoId == item.id
                            val liveTimestamp = if (isPreviewingThis && previewController.isFirstFrameRendered) {
                                FeedAutoplayPolicy.formatPreviewTimestamp(
                                    isPlaying = true,
                                    positionMs = previewController.previewPositionMs,
                                    durationMs = previewController.previewDurationMs,
                                    fallbackDurationSec = item.durationSec,
                                )
                            } else null
                            VideoFeedCard(
                                item = item,
                                durationOverride = liveTimestamp,
                                onClick = {
                                    previewController.stop()
                                    onPlayVideo(item)
                                },
                                onChannelClick = {
                                    previewController.stop()
                                    onOpenChannel(
                                        ChannelNavRequest(
                                            name = item.author,
                                            url = item.uploaderUrl,
                                            avatar = item.uploaderAvatar,
                                        )
                                    )
                                },
                                onMoreClick = { onMoreClick(item) },
                                previewOverlay = if (isPreviewingThis) {
                                    {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            AndroidView(
                                                factory = { ctx ->
                                                    PlayerView(ctx).apply {
                                                        useController = false
                                                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                                                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                                                        player = previewController.getOrCreatePlayer()
                                                    }
                                                },
                                                update = { view ->
                                                    val p = previewController.getOrCreatePlayer()
                                                    if (view.player !== p) view.player = p
                                                },
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .graphicsLayer {
                                                        alpha = if (previewController.isFirstFrameRendered) 1f else 0f
                                                    },
                                            )
                                            // Minimal Mute / Unmute speaker button (top-right, stops click from opening player)
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(8.dp)
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.Black.copy(alpha = 0.65f))
                                                    .clickable { previewController.toggleMute() },
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = if (previewController.isMuted) VisionIcons.VolumeOff else VisionIcons.VolumeOn,
                                                    contentDescription = if (previewController.isMuted) "Unmute preview" else "Mute preview",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            val durationMs = previewController.previewDurationMs
                                            var isSeeking by remember(item.id) { mutableStateOf(false) }
                                            var seekPositionMs by remember(item.id) { mutableLongStateOf(0L) }
                                            if (previewController.isFirstFrameRendered && durationMs > 0L) {
                                                val displayedPosition = if (isSeeking) {
                                                    seekPositionMs
                                                } else {
                                                    previewController.previewPositionMs
                                                }
                                                Slider(
                                                    value = (displayedPosition.toFloat() / durationMs.toFloat())
                                                        .coerceIn(0f, 1f),
                                                    onValueChange = { fraction ->
                                                        isSeeking = true
                                                        seekPositionMs = (fraction * durationMs)
                                                            .toLong()
                                                            .coerceIn(0L, durationMs)
                                                    },
                                                    onValueChangeFinished = {
                                                        if (isSeeking) previewController.seekTo(seekPositionMs)
                                                        isSeeking = false
                                                    },
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = Color.White,
                                                        activeTrackColor = palette.accent,
                                                        inactiveTrackColor = Color.White.copy(alpha = 0.42f),
                                                        activeTickColor = Color.Transparent,
                                                        inactiveTickColor = Color.Transparent,
                                                    ),
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 8.dp)
                                                        .height(28.dp),
                                                )
                                            }
                                        }
                                    }
                                } else null,
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(220),
                                    fadeOutSpec = tween(140),
                                ),
                            )
                        }
                        if (isLoadingMore) {
                            item(key = "home_load_more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 22.dp),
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

        // Floating overlay header (logo left, frosted circular profile icon right)
        // Bleeds over hero when at top; slides away cleanly on scroll down once past hero
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged { headerHeightPx = it.height }
                .graphicsLayer { translationY = headerOffsetPx }
                .background(palette.background.copy(alpha = headerBackdropAlpha))
                .statusBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                VisionWordmark(
                    fontSize = 20.sp,
                    color = Color.White,
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f))
                        .border(1.dp, NuvioSurfaceEdge, CircleShape)
                        .clickable(onClick = onProfileClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = VisionIcons.Profile,
                        contentDescription = "Profile and settings",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (isAutoplayEligible && continueWatching != null &&
            dismissedContinueVideoId != continueWatching.id
        ) {
            ContinueWatchingMiniPlayer(
                item = continueWatching,
                positionMs = continuePositionMs,
                onContinue = { onPlayVideo(continueWatching) },
                onDismiss = { dismissedContinueVideoId = continueWatching.id },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 92.dp),
            )
        }
    }
}

@Composable
private fun ContinueWatchingMiniPlayer(
    item: VideoItem,
    positionMs: Long,
    onContinue: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.nuvioPalette
    val shape = RoundedCornerShape(NuvioRadius.lg)
    val durationMs = item.durationSec * 1000L
    val progress = if (durationMs > 0L) {
        (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = palette.surfaceCard,
        border = androidx.compose.foundation.BorderStroke(0.75.dp, palette.borderStrong),
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .clickable(onClick = onContinue)
                    .padding(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AsyncImage(
                    model = item.thumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 72.dp, height = 48.dp)
                        .clip(RoundedCornerShape(NuvioRadius.md)),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "Continue watching",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        maxLines = 1,
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.borderDefault),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .height(3.dp)
                                    .background(palette.accent),
                            )
                        }
                        Text(
                            text = formatDuration(positionMs / 1000L),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            maxLines = 1,
                        )
                    }
                }
                Icon(
                    imageVector = VisionIcons.Play,
                    contentDescription = "Continue watching ${item.title}",
                    tint = palette.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = VisionIcons.Close,
                    contentDescription = "Dismiss continue watching",
                    tint = palette.textMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun CinematicHeroBanner(
    item: VideoItem,
    squareCoverUrl: String?,
    baseHeight: Dp,
    fadeToColor: Color,
    accentColor: Color,
    onAccentColor: Color,
    onPlay: () -> Unit,
) {
    val context = LocalContext.current
    // Prefer native 1:1 YouTube Music album cover (zero text/bars!) when matched;
    // otherwise fall back to sharp maxresdefault + face-aware framing.
    val hasSquareCover = !squareCoverUrl.isNullOrBlank()
    val highResUrl = remember(item.id, item.thumbnail, squareCoverUrl) {
        when {
            !squareCoverUrl.isNullOrBlank() -> squareCoverUrl
            item.id.length == 11 -> "https://i.ytimg.com/vi/${item.id}/maxresdefault.jpg"
            else -> item.thumbnail
        }
    }

    // Smart face-aware framing applies only when falling back to wide 16:9 artwork
    var heroCrop by remember(item.id, highResUrl, hasSquareCover) {
        mutableStateOf(if (hasSquareCover) SmartCropResult.NativeSquare else SmartThumbnailAnalyzer.cached(item.id))
    }
    LaunchedEffect(item.id, highResUrl, hasSquareCover) {
        if (!hasSquareCover && heroCrop == null) {
            heroCrop = SmartThumbnailAnalyzer.analyze(context, item.id, highResUrl)
        }
    }
    val heroAlignment = when (val c = heroCrop) {
        is SmartCropResult.FaceCrop -> BiasAlignment(c.biasX, c.biasY)
        else -> Alignment.Center
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(baseHeight)
            .clickable(onClick = onPlay),
    ) {
        // Fallback thumbnail underneath in case maxresdefault isn't uploaded for older videos
        AsyncImage(
            model = item.thumbnail,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = heroAlignment,
            modifier = Modifier.fillMaxSize(),
        )
        AsyncImage(
            model = highResUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            alignment = heroAlignment,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle top gradient scrim so status bar icons, logo & profile icon read cleanly
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.62f),
                            Color.Black.copy(alpha = 0.22f),
                            Color.Transparent,
                        ),
                    ),
                ),
        )

        // Smooth bottom gradient melting edge-to-edge hero into pure black vertical feed
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(baseHeight * 0.46f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            fadeToColor.copy(alpha = 0.55f),
                            fadeToColor,
                        ),
                    ),
                ),
        )

        // Clean centered Play pill button (compact, fully rounded stadium pill)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 26.dp)
                .height(42.dp)
                .clip(RoundedCornerShape(40.dp))
                .background(accentColor)
                .clickable(onClick = onPlay)
                .padding(horizontal = 26.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = VisionIcons.Play,
                contentDescription = null,
                tint = onAccentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Play",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = onAccentColor,
            )
        }
    }
}
