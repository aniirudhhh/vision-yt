package com.nuvioyt.app

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nuvioyt.app.data.AppSettingsStore
import com.nuvioyt.app.data.AppUpdater
import com.nuvioyt.app.data.ChannelNavRequest
import com.nuvioyt.app.data.DownloadStore
import com.nuvioyt.app.data.InnerTubeFeedClient
import com.nuvioyt.app.data.NetworkMonitor
import com.nuvioyt.app.data.StreamBundle
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.data.YouTubeCookieStore
import com.nuvioyt.app.data.YouTubeDeepLink
import com.nuvioyt.app.data.YouTubeEngine
import com.nuvioyt.app.data.YouTubeLinkParser
import com.nuvioyt.app.data.party.PartyRepository
import com.nuvioyt.app.player.PlayerBridge
import com.nuvioyt.app.player.PlayerHost
import com.nuvioyt.app.ui.components.DownloadQualitySheet
import com.nuvioyt.app.ui.components.SaveToPlaylistSheet
import com.nuvioyt.app.ui.components.UpdateBottomSheet
import com.nuvioyt.app.ui.components.VideoOptionsSheet
import com.nuvioyt.app.ui.components.VideoOptionsOrigin
import com.nuvioyt.app.ui.components.VisionIcons
import com.nuvioyt.app.ui.nuvio.components.LocalHazeState
import com.nuvioyt.app.ui.nuvio.components.LocalSheetOverlayHost
import com.nuvioyt.app.ui.nuvio.components.NuvioFloatingBottomSheet
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetOverlayHost
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetOverlayLayer
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetActionRow
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetDivider
import com.nuvioyt.app.ui.nuvio.jelly.FloatingNavigationBar
import com.nuvioyt.app.ui.nuvio.jelly.FloatingNavigationItem
import com.nuvioyt.app.ui.nuvio.jelly.rememberNuvioNavBarScrollState
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.NuvioTheme
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import com.nuvioyt.app.ui.screens.ChannelScreen
import com.nuvioyt.app.ui.screens.HomeScreen
import com.nuvioyt.app.ui.screens.LibraryScreen
import com.nuvioyt.app.ui.screens.NewYearRevealScreen
import com.nuvioyt.app.ui.screens.PlayerScreen
import com.nuvioyt.app.ui.screens.PlaylistScreen
import com.nuvioyt.app.ui.screens.RemotePlaylistScreen
import com.nuvioyt.app.ui.screens.SearchScreen
import com.nuvioyt.app.ui.screens.SettingsScreen
import com.nuvioyt.app.ui.screens.SubscriptionsScreen
import com.nuvioyt.app.ui.screens.TopicPickerScreen
import com.nuvioyt.app.ui.screens.WatchPartySheet
import com.nuvioyt.app.ui.screens.YouTubeLoginScreen
import com.nuvioyt.app.ui.screens.resolveNewYearGreetingYear
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var isInPipState by mutableStateOf(false)
    private val pendingDeepLink = mutableStateOf<YouTubeDeepLink?>(null)

    private fun captureDeepLink(intent: Intent?) {
        if (intent == null) return
        val parsed = when (intent.action) {
            Intent.ACTION_VIEW -> YouTubeLinkParser.parseUri(intent.data)
            Intent.ACTION_SEND -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
                    ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()
                YouTubeLinkParser.parseFromText(sharedText)
            }
            else -> null
        }
        if (parsed != null) {
            pendingDeepLink.value = parsed
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureDeepLink(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        PlayerBridge.cancelPendingShutdown()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        captureDeepLink(intent)
        setContent {
            val settings by AppSettingsStore.state.collectAsState()
            NuvioTheme(preset = settings.preset, amoled = settings.amoledBlack) {
                NuvioYTAppRoot(
                    isInPip = isInPipState,
                    pendingDeepLink = pendingDeepLink.value,
                    onConsumeDeepLink = { pendingDeepLink.value = null },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        NetworkMonitor.refresh()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (PlayerBridge.isActivelyPlaying()) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            runCatching { enterPictureInPictureMode(params) }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipState = isInPictureInPictureMode
    }

    override fun onDestroy() {
        super.onDestroy()
        // If MainActivity is finishing (closed / swiped away) and not merely rotating,
        // stop background playback and remove the notification cleanly.
        if (isFinishing && !isChangingConfigurations) {
            PlayerBridge.stopAndKillService(applicationContext)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NuvioYTAppRoot(
    isInPip: Boolean,
    pendingDeepLink: YouTubeDeepLink? = null,
    onConsumeDeepLink: () -> Unit = {},
) {
    val context = LocalContext.current
    val palette = MaterialTheme.nuvioPalette
    var activeTab by remember { mutableIntStateOf(0) } // 0=Home, 1=Search, 2=Subs, 3=Library
    var searchFocusTrigger by remember { mutableIntStateOf(0) }
    var visitedTabs by remember { mutableStateOf(setOf(0)) }
    var showProfileModal by remember { mutableStateOf(false) }
    var showHomePartySheet by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showYouTubeLogin by remember { mutableStateOf(false) }
    var activeChannel by remember { mutableStateOf<ChannelNavRequest?>(null) }
    var lastRenderedChannel by remember { mutableStateOf<ChannelNavRequest?>(null) }
    if (activeChannel != null) lastRenderedChannel = activeChannel
    var activePlaylistId by remember { mutableStateOf<String?>(null) }
    var lastRenderedPlaylistId by remember { mutableStateOf<String?>(null) }
    if (activePlaylistId != null) lastRenderedPlaylistId = activePlaylistId
    var activeRemotePlaylistId by remember { mutableStateOf<String?>(null) }
    var lastRenderedRemotePlaylistId by remember { mutableStateOf<String?>(null) }
    if (activeRemotePlaylistId != null) lastRenderedRemotePlaylistId = activeRemotePlaylistId
    var homeScrollToTopToken by remember { mutableIntStateOf(0) }
    var optionsTarget by remember { mutableStateOf<VideoItem?>(null) }
    var optionsOrigin by remember { mutableStateOf(VideoOptionsOrigin.FEED) }
    var optionsPlaylistId by remember { mutableStateOf<String?>(null) }
    var playlistTarget by remember { mutableStateOf<VideoItem?>(null) }
    var downloadTarget by remember { mutableStateOf<VideoItem?>(null) }
    var downloadBundle by remember { mutableStateOf<StreamBundle?>(null) }
    var subscriptionsVersion by remember { mutableIntStateOf(0) }
    val ytConnected by YouTubeCookieStore.isConnected.collectAsState()
    val ytStatus by YouTubeCookieStore.lastStatus.collectAsState()
    val appSettings by AppSettingsStore.state.collectAsState()
    var showTopicPicker by remember { mutableStateOf(false) }
    var showNewYearReveal by remember { mutableStateOf(false) }
    var newYearDisplayYear by remember { mutableIntStateOf(resolveNewYearGreetingYear() ?: (java.time.LocalDate.now().year + 1)) }
    var feeds by remember { mutableStateOf<TasteStore.FeedData?>(null) }
    var pendingFreshFeed by remember { mutableStateOf<TasteStore.FeedData?>(null) }
    var feedRequestVersion by remember { mutableIntStateOf(0) }
    var isLoadingFeeds by remember { mutableStateOf(true) }
    var libraryRefreshToken by remember { mutableIntStateOf(0) }
    var openDownloadsToken by remember { mutableIntStateOf(0) }
    var didAutoJumpOffline by remember { mutableStateOf(false) }
    val isOnline by NetworkMonitor.isOnline.collectAsState()
    val completedDownloads by DownloadStore.completed.collectAsState()
    val playerExpandState = remember { mutableFloatStateOf(0f) }

    val hazeState = remember { HazeState() }
    val sheetHazeState = remember { HazeState() }
    val sheetOverlayHost = remember { NuvioSheetOverlayHost() }
    val navBarScrollState = rememberNuvioNavBarScrollState()
    val scope = rememberCoroutineScope()
    val partyState by PartyRepository.state.collectAsState()

    val playerHost = remember {
        PlayerHost(
            context = context.applicationContext,
            scope = scope,
            onLibraryChanged = { libraryRefreshToken++ },
        )
    }
    fun openVideoOptions(
        item: VideoItem,
        origin: VideoOptionsOrigin = VideoOptionsOrigin.FEED,
        playlistId: String? = null,
    ) {
        optionsTarget = item
        optionsOrigin = origin
        optionsPlaylistId = playlistId
    }
    val isTasteStoreInitialized by TasteStore.isInitialized.collectAsState()
    DisposableEffect(playerHost) {
        onDispose { playerHost.dispose() }
    }

    // Keep live progress ticking for full player + floating YouTube mini-player
    LaunchedEffect(playerHost.hasActiveVideo) {
        while (playerHost.hasActiveVideo) {
            playerHost.refreshProgress()
            delay(250L)
        }
        playerExpandState.floatValue = 0f
    }

    fun loadFeeds(isRefresh: Boolean = false, keepVisibleContent: Boolean = false) {
        val reqId = ++feedRequestVersion
        pendingFreshFeed = null
        if (!keepVisibleContent) isLoadingFeeds = true
        val activeTab = AppSettingsStore.current.defaultHomeTab
        scope.launch {
            val fresh = TasteStore.loadFeeds(isRefresh = isRefresh, tab = activeTab, emitChips = true)
            if (reqId != feedRequestVersion) return@launch
            if (fresh.forYou.isNotEmpty() || feeds?.forYou.isNullOrEmpty()) {
                InnerTubeFeedClient.restoreHomeChips(fresh.homeChips)
                feeds = fresh
            }
            isLoadingFeeds = false
        }
    }

    fun checkForStaleFeedUpdate() {
        val reqId = ++feedRequestVersion
        val activeTab = AppSettingsStore.current.defaultHomeTab
        scope.launch {
            val fresh = TasteStore.loadFeeds(isRefresh = false, tab = activeTab, emitChips = false)
            if (reqId != feedRequestVersion) return@launch
            val currentLeadIds = feeds?.forYou?.take(5)?.map { it.id }.orEmpty()
            val freshLeadIds = fresh.forYou.take(5).map { it.id }
            if (fresh.forYou.isNotEmpty() && freshLeadIds != currentLeadIds) {
                pendingFreshFeed = fresh
            }
        }
    }

    fun selectTab(index: Int) {
        // Smart one-handed Search:
        // 1st tap opens Search cleanly; re-tapping Search while already on Search opens the keyboard.
        val playerExpanded = playerHost.hasActiveVideo && !playerHost.isMinimized
        if (index == 1 && activeTab == 1 &&
            !playerExpanded && !showSettings && !showYouTubeLogin &&
            activeChannel == null && activePlaylistId == null && activeRemotePlaylistId == null
        ) {
            searchFocusTrigger += 1
        }
        visitedTabs = visitedTabs + index
        activeTab = index
        navBarScrollState.expand()
    }

    fun openDownloads() {
        openDownloadsToken++
        selectTab(3)
    }

    LaunchedEffect(Unit) {
        TasteStore.awaitInitialized()
        val cached = TasteStore.loadCachedFeed(AppSettingsStore.current.defaultHomeTab)
        val isBrandNewZeroLoginUser = !AppSettingsStore.current.onboardingCompleted &&
            !YouTubeCookieStore.isConnected.value &&
            TasteStore.profile.history.isEmpty() &&
            TasteStore.profile.searches.isEmpty() &&
            cached == null
        if (isBrandNewZeroLoginUser) {
            isLoadingFeeds = false
            if (pendingDeepLink == null) showTopicPicker = true
        } else {
            val greetingYear = runCatching { resolveNewYearGreetingYear() }.getOrNull()
            if (pendingDeepLink == null && greetingYear != null && AppSettingsStore.current.lastGreetingYear < greetingYear) {
                newYearDisplayYear = greetingYear
                showNewYearReveal = true
            }
            if (cached != null) {
                // Render the cached Home snapshot immediately and never overwrite visible items on launch.
                InnerTubeFeedClient.restoreHomeChips(cached.homeChips)
                feeds = cached
                isLoadingFeeds = false
                if (TasteStore.isFeedCacheStale(cached) && NetworkMonitor.isOnline.value) {
                    checkForStaleFeedUpdate()
                }
            } else {
                loadFeeds(isRefresh = false)
            }
        }
        if (!playerHost.hasActiveVideo && pendingDeepLink == null) {
            TasteStore.profile.continueWatching?.let { item ->
                playerHost.openVideo(item, startMinimized = true, startPaused = true)
            }
        }
        delay(650L)
        if (!NetworkMonitor.refresh() && !didAutoJumpOffline && DownloadStore.completed.value.isNotEmpty()) {
            didAutoJumpOffline = true
            openDownloads()
        }
        delay(1850L)
        if (NetworkMonitor.isOnline.value) {
            AppUpdater.checkForUpdates(manual = false)
        }
    }

    // Auto-reload Home feed when internet comes back and Home has nothing loaded yet
    LaunchedEffect(isOnline) {
        if (isOnline && !showTopicPicker && feeds?.forYou.isNullOrEmpty() && !isLoadingFeeds) {
            loadFeeds(isRefresh = true)
        }
    }

    // Request Android 13+ notification permission once so Control Panel, Lock Screen,
    // and Samsung One UI Now Bar playback controls work out of the box.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            if (granted && PlayerBridge.isVideoActive) {
                PlayerBridge.activeService?.refreshNotification(forceForeground = true)
            }
        },
    )
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                runCatching { notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            }
        }
    }

    // Wait for TasteStore init, then consume & dispatch on `scope` so clearing `pendingDeepLink`
    // never cancels opening or playback.
    LaunchedEffect(pendingDeepLink, isTasteStoreInitialized) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        if (!isTasteStoreInitialized) return@LaunchedEffect
        onConsumeDeepLink()
        scope.launch {
            showSettings = false
            showYouTubeLogin = false
            showProfileModal = false
            showHomePartySheet = false
            showTopicPicker = false
            showNewYearReveal = false
            optionsTarget = null
            playlistTarget = null
            downloadTarget = null
            activeChannel = null
            activePlaylistId = null
            activeRemotePlaylistId = null
            when (link) {
                is YouTubeDeepLink.Video -> {
                    playerHost.openVideo(
                        VideoItem(
                            id = link.videoId,
                            title = "",
                            author = "",
                            thumbnail = "https://i.ytimg.com/vi/${link.videoId}/hqdefault.jpg",
                        ),
                        startMinimized = false,
                        startPaused = false,
                    )
                }
                is YouTubeDeepLink.Playlist -> {
                    playerHost.minimize()
                    activeRemotePlaylistId = link.playlistId
                }
                is YouTubeDeepLink.Channel -> {
                    playerHost.minimize()
                    activeChannel = ChannelNavRequest(name = link.name, url = link.url)
                }
            }
        }
    }

    val isPlayerExpanded = playerHost.hasActiveVideo && (!playerHost.isMinimized || isInPip)
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(isPlayerExpanded, activeTab) {
        if (isPlayerExpanded || activeTab != 1) {
            focusManager.clearFocus()
            keyboardController?.hide()
        }
    }

    val showNavbar = !isInPip && !showSettings && !showYouTubeLogin && activeChannel == null && activePlaylistId == null && activeRemotePlaylistId == null && !isPlayerExpanded
    val hasOverlayOpen = showSettings || showYouTubeLogin || activeChannel != null || activePlaylistId != null || activeRemotePlaylistId != null || isPlayerExpanded

    CompositionLocalProvider(
        LocalHazeState provides hazeState,
        LocalSheetOverlayHost provides sheetOverlayHost,
    ) {
    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = sheetHazeState),
        ) {
        if (!isInPip) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(navBarScrollState.nestedScrollConnection)
                    .hazeSource(state = hazeState),
            ) {
                // Keep each visited tab alive in-place (zero GPU overdraw and zero touch bleed when hidden)
                // so switching tabs never refreshes Home, resets Hero art, or drops scroll/search state.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(if (hasOverlayOpen) Modifier.blockAllPointers() else Modifier),
                ) {
                    if (0 in visitedTabs) {
                        val isActive = activeTab == 0
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (isActive) 1f else 0f)
                                .drawWithContent { if (isActive) drawContent() }
                                .then(
                                    if (!isActive) Modifier.clearAndSetSemantics {}.blockAllPointers()
                                    else Modifier.consumeUnhandledTaps()
                                ),
                        ) {
                            HomeScreen(
                                feeds = feeds,
                                isLoading = isLoadingFeeds,
                                scrollToTopToken = homeScrollToTopToken,
                                isAutoplayEligible = isActive &&
                                    !isInPip &&
                                    !showSettings &&
                                    !showYouTubeLogin &&
                                    activeChannel == null &&
                                    activePlaylistId == null &&
                                    activeRemotePlaylistId == null &&
                                    !playerHost.hasActiveVideo,
                                onRefresh = { loadFeeds(isRefresh = true) },
                                onProfileClick = { showProfileModal = true },
                                onPlayVideo = { playerHost.openVideo(it) },
                                onOpenChannel = { activeChannel = it },
                                onMoreClick = { openVideoOptions(it) },
                            )
                            if (!isOnline) {
                                val hasHomeItems = !feeds?.forYou.isNullOrEmpty()
                                if (!hasHomeItems && !isLoadingFeeds) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(palette.background)
                                            .padding(horizontal = 28.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(56.dp)
                                                    .clip(RoundedCornerShape(NuvioRadius.xl))
                                                    .background(palette.surface)
                                                    .border(0.75.dp, palette.borderSubtle, RoundedCornerShape(NuvioRadius.xl)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = VisionIcons.WifiOff,
                                                    contentDescription = null,
                                                    tint = palette.textPrimary,
                                                    modifier = Modifier.size(26.dp),
                                                )
                                            }
                                            Text(
                                                text = "No internet connection",
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = palette.textPrimary,
                                            )
                                            Text(
                                                text = if (completedDownloads.isNotEmpty()) {
                                                    "You're offline. Watch your ${completedDownloads.size} saved download(s) or retry when connected."
                                                } else {
                                                    "You're offline. Check your Wi-Fi or mobile data and try again."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = palette.textMuted,
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            ) {
                                                Button(
                                                    onClick = {
                                                        if (NetworkMonitor.refresh()) {
                                                            loadFeeds(isRefresh = true)
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                                    shape = RoundedCornerShape(NuvioRadius.xl),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = palette.overlayHover,
                                                        contentColor = palette.textPrimary,
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                                ) {
                                                    Text("Retry", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                                }
                                                Button(
                                                    onClick = { openDownloads() },
                                                    modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                                    shape = RoundedCornerShape(NuvioRadius.xl),
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = palette.accent,
                                                        contentColor = palette.onAccent,
                                                    ),
                                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                                ) {
                                                    Text("Downloads", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .statusBarsPadding()
                                            .padding(top = 56.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { openDownloads() },
                                        shape = RoundedCornerShape(999.dp),
                                        color = palette.surface.copy(alpha = 0.94f),
                                        border = androidx.compose.foundation.BorderStroke(0.75.dp, palette.borderStrong),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        ) {
                                            Icon(
                                                imageVector = VisionIcons.WifiOff,
                                                contentDescription = null,
                                                tint = palette.textPrimary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = "No internet · Open Downloads",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = palette.textPrimary,
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            } else if (pendingFreshFeed != null && !isLoadingFeeds) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .statusBarsPadding()
                                        .padding(top = 56.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            pendingFreshFeed?.let { fresh ->
                                                InnerTubeFeedClient.restoreHomeChips(fresh.homeChips)
                                                TasteStore.persistFeedCache(fresh)
                                                feeds = fresh
                                                pendingFreshFeed = null
                                                homeScrollToTopToken++
                                            }
                                        },
                                    shape = RoundedCornerShape(999.dp),
                                    color = palette.surface.copy(alpha = 0.94f),
                                    border = androidx.compose.foundation.BorderStroke(0.75.dp, palette.borderStrong),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        Text(
                                            text = "New videos",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.textPrimary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (1 in visitedTabs) {
                        val isActive = activeTab == 1
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (isActive) 1f else 0f)
                                .drawWithContent { if (isActive) drawContent() }
                                .then(
                                    if (!isActive) Modifier.clearAndSetSemantics {}.blockAllPointers()
                                    else Modifier.consumeUnhandledTaps()
                                ),
                        ) {
                            SearchScreen(
                                feeds = feeds,
                                focusRequestNonce = searchFocusTrigger,
                                onPlayVideo = { playerHost.openVideo(it) },
                                onOpenChannel = { activeChannel = it },
                                onMoreClick = { openVideoOptions(it) },
                            )
                        }
                    }
                    if (2 in visitedTabs) {
                        val isActive = activeTab == 2
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (isActive) 1f else 0f)
                                .drawWithContent { if (isActive) drawContent() }
                                .then(
                                    if (!isActive) Modifier.clearAndSetSemantics {}.blockAllPointers()
                                    else Modifier.consumeUnhandledTaps()
                                ),
                        ) {
                            SubscriptionsScreen(
                                refreshToken = subscriptionsVersion,
                                onPlayVideo = { playerHost.openVideo(it) },
                                onOpenChannel = { activeChannel = it },
                                onExploreClick = { selectTab(1) },
                                onMoreClick = { openVideoOptions(it) },
                            )
                        }
                    }
                    if (3 in visitedTabs) {
                        val isActive = activeTab == 3
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(if (isActive) 1f else 0f)
                                .drawWithContent { if (isActive) drawContent() }
                                .then(
                                    if (!isActive) Modifier.clearAndSetSemantics {}.blockAllPointers()
                                    else Modifier.consumeUnhandledTaps()
                                ),
                        ) {
                            LibraryScreen(
                                refreshToken = libraryRefreshToken,
                                openDownloadsToken = openDownloadsToken,
                                onCleared = { libraryRefreshToken++ },
                                onPlayVideo = { playerHost.openVideo(it) },
                                onPlayPlaylist = { items, idx -> playerHost.openPlaylist(items, idx) },
                                onOpenPlaylist = { activePlaylistId = it },
                                onOpenChannel = { activeChannel = it },
                                onMoreClick = { item, origin, playlistId ->
                                    openVideoOptions(item, origin, playlistId)
                                },
                            )
                        }
                    }
                }
            }

            if (showNavbar) {
                FloatingNavigationBar(
                    items = listOf(
                        FloatingNavigationItem(
                            label = "Home",
                            icon = VisionIcons.Home,
                            selected = activeTab == 0,
                            onClick = {
                                if (activeTab == 0) {
                                    homeScrollToTopToken++
                                } else {
                                    selectTab(0)
                                }
                            },
                        ),
                        FloatingNavigationItem(
                            label = "Search",
                            icon = VisionIcons.Search,
                            selected = activeTab == 1,
                            onClick = { selectTab(1) },
                        ),
                        FloatingNavigationItem(
                            label = "Subs",
                            icon = VisionIcons.Feed,
                            selected = activeTab == 2,
                            onClick = { selectTab(2) },
                        ),
                        FloatingNavigationItem(
                            label = "Library",
                            icon = VisionIcons.Library,
                            selected = activeTab == 3,
                            onClick = { selectTab(3) },
                        ),
                    ),
                    scrollState = navBarScrollState,
                    hazeState = hazeState,
                    accentColor = palette.accent,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer {
                            alpha = if (playerHost.hasActiveVideo) {
                                (1f - playerExpandState.floatValue * 1.4f).coerceIn(0f, 1f)
                            } else 1f
                        },
                )
            }

            if (showProfileModal) {
                val profile = remember(libraryRefreshToken) { TasteStore.profile }
                NuvioFloatingBottomSheet(
                    onDismissRequest = { showProfileModal = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceCard)
                                    .border(0.5.dp, palette.borderStrong, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = VisionIcons.Profile,
                                    contentDescription = null,
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (ytConnected) "YouTube connected" else "Local profile",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = if (ytConnected && !ytStatus.isNullOrBlank()) {
                                        "$ytStatus · ${profile.history.size} watched"
                                    } else {
                                        "${profile.history.size} watched · ${profile.saved.size} saved · ${profile.likedIds.size} liked"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                )
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        NuvioSheetDivider()
                        Spacer(Modifier.height(4.dp))

                        NuvioSheetActionRow(
                            title = "Watch Party",
                            subtitle = partyState.session?.let { "Room ${it.room.code}" }
                                ?: "Join a room with its code",
                            icon = VisionIcons.Account,
                            showChevron = true,
                            onClick = {
                                showProfileModal = false
                                showHomePartySheet = true
                            },
                        )
                        NuvioSheetActionRow(
                            title = if (ytConnected) "Reconnect YouTube account" else "Connect YouTube account",
                            subtitle = if (ytConnected) {
                                "Refresh read-only cookies for your Home feed"
                            } else {
                                "Optional WebView login (use secondary account)"
                            },
                            icon = VisionIcons.Account,
                            showChevron = true,
                            onClick = {
                                showProfileModal = false
                                showYouTubeLogin = true
                            },
                        )
                        NuvioSheetActionRow(
                            title = "Settings",
                            subtitle = "Theme, playback, gestures and data",
                            icon = VisionIcons.Settings,
                            showChevron = true,
                            onClick = {
                                showProfileModal = false
                                showSettings = true
                            },
                        )
                    }
                }
            }

            if (showHomePartySheet) {
                WatchPartySheet(
                    state = partyState,
                    isConfigured = PartyRepository.isConfigured,
                    initialDisplayName = AppSettingsStore.current.partyDisplayName,
                    allowCreate = false,
                    onDismiss = { showHomePartySheet = false },
                    onCreate = {},
                    onJoin = { code, displayName ->
                        val cleanName = displayName.trim()
                        AppSettingsStore.update { it.copy(partyDisplayName = cleanName) }
                        scope.launch { PartyRepository.join(code, cleanName, playerHost) }
                    },
                    onLeave = { scope.launch { PartyRepository.leave() } },
                    onSendMessage = { message ->
                        scope.launch { PartyRepository.sendChatMessage(message) }
                    },
                    onShare = { code ->
                        val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_SUBJECT, "Watch Party")
                            putExtra(
                                android.content.Intent.EXTRA_TEXT,
                                "Join my VISION Watch Party with code $code.",
                            )
                        }
                        context.startActivity(android.content.Intent.createChooser(sendIntent, "Share Watch Party"))
                    },
                )
            }

            val navEasing = remember { CubicBezierEasing(0.2f, 0f, 0f, 1f) }
            AnimatedVisibility(
                visible = showSettings && !isPlayerExpanded && !showYouTubeLogin,
                enter = slideInHorizontally(tween(260, easing = navEasing)) { it / 5 } + fadeIn(tween(220)),
                exit = slideOutHorizontally(tween(220, easing = navEasing)) { it / 5 } + fadeOut(tween(180)),
            ) {
                SettingsScreen(
                    refreshToken = libraryRefreshToken,
                    onDataChanged = { libraryRefreshToken++ },
                    onOpenYouTubeLogin = { showYouTubeLogin = true },
                    onFeedSourceChanged = { loadFeeds(isRefresh = true) },
                    onClose = { showSettings = false },
                )
            }

            AnimatedVisibility(
                visible = showYouTubeLogin && !isPlayerExpanded,
                enter = slideInHorizontally(tween(260, easing = navEasing)) { it / 5 } + fadeIn(tween(220)),
                exit = slideOutHorizontally(tween(220, easing = navEasing)) { it / 5 } + fadeOut(tween(180)),
            ) {
                YouTubeLoginScreen(
                    onConnected = {
                        showYouTubeLogin = false
                        AppSettingsStore.update { it.copy(useCookieFeed = true) }
                        loadFeeds(isRefresh = false)
                    },
                    onClose = { showYouTubeLogin = false },
                )
            }
            AnimatedVisibility(
                visible = activeChannel != null && !isPlayerExpanded && !showSettings && !showYouTubeLogin,
                enter = slideInHorizontally(tween(300, easing = navEasing)) { (it * 0.35f).toInt() } + fadeIn(tween(240)),
                exit = slideOutHorizontally(tween(240, easing = navEasing)) { (it * 0.35f).toInt() } + fadeOut(tween(180)),
            ) {
                lastRenderedChannel?.let { req ->
                    ChannelScreen(
                        request = req,
                        onPlayVideo = { playerHost.openVideo(it) },
                        onSubscriptionsChanged = { subscriptionsVersion++ },
                        onClose = { activeChannel = null },
                    )
                }
            }
            AnimatedVisibility(
                visible = activePlaylistId != null && !isPlayerExpanded && !showSettings && !showYouTubeLogin && activeChannel == null,
                enter = slideInHorizontally(tween(300, easing = navEasing)) { (it * 0.35f).toInt() } + fadeIn(tween(240)),
                exit = slideOutHorizontally(tween(240, easing = navEasing)) { (it * 0.35f).toInt() } + fadeOut(tween(180)),
            ) {
                lastRenderedPlaylistId?.let { plId ->
                    PlaylistScreen(
                        playlistId = plId,
                        onPlayPlaylist = { items, idx -> playerHost.openPlaylist(items, idx) },
                        onOpenChannel = { activeChannel = it },
                        onMoreClick = { openVideoOptions(it) },
                        onClose = { activePlaylistId = null },
                    )
                }
            }
            AnimatedVisibility(
                visible = activeRemotePlaylistId != null && !isPlayerExpanded && !showSettings && !showYouTubeLogin && activeChannel == null && activePlaylistId == null,
                enter = slideInHorizontally(tween(300, easing = navEasing)) { (it * 0.35f).toInt() } + fadeIn(tween(240)),
                exit = slideOutHorizontally(tween(240, easing = navEasing)) { (it * 0.35f).toInt() } + fadeOut(tween(180)),
            ) {
                lastRenderedRemotePlaylistId?.let { plId ->
                    RemotePlaylistScreen(
                        playlistId = plId,
                        onPlayPlaylist = { items, idx -> playerHost.openPlaylist(items, idx) },
                        onOpenChannel = { activeChannel = it },
                        onMoreClick = { openVideoOptions(it) },
                        onClose = { activeRemotePlaylistId = null },
                    )
                }
            }
        }

        // Single unified live-video morph layer (full player <-> YouTube floating mini-player <-> PiP)
        if (playerHost.hasActiveVideo) {
            PlayerScreen(
                host = playerHost,
                isInPip = isInPip,
                showNavbarBehindMini = !showSettings && !showYouTubeLogin && activeChannel == null && activePlaylistId == null && activeRemotePlaylistId == null,
                subscriptionsVersion = subscriptionsVersion,
                onOpenChannel = { activeChannel = it },
                onSubscriptionsChanged = { subscriptionsVersion++ },
                onMoreClick = { openVideoOptions(it) },
                onExpandFractionChanged = { playerExpandState.floatValue = it },
            )
        }

        if (!isInPip) {
            optionsTarget?.let { target ->
                VideoOptionsSheet(
                    item = target,
                    origin = optionsOrigin,
                    playlistId = optionsPlaylistId,
                    onDismiss = { optionsTarget = null },
                    onPlayNext = { playerHost.playNextInQueue(target) },
                    onPlayLast = { playerHost.addLastInQueue(target) },
                    onSaveToPlaylist = { playlistTarget = target },
                    onDownload = {
                        downloadTarget = target
                        downloadBundle = if (playerHost.currentItem?.id == target.id) playerHost.bundle else null
                        if (downloadBundle == null) {
                            scope.launch {
                                val loaded = runCatching { YouTubeEngine.loadStreamData(target.id) }.getOrNull()
                                if (downloadTarget?.id == target.id) {
                                    downloadBundle = loaded
                                }
                            }
                        }
                    },
                    onShare = {
                        val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_SUBJECT, target.title)
                            putExtra(android.content.Intent.EXTRA_TEXT, "https://youtu.be/${target.id}")
                        }
                        runCatching {
                            context.startActivity(android.content.Intent.createChooser(sendIntent, "Share video"))
                        }
                    },
                    onInterested = { TasteStore.markInterested(target) },
                    onNotInterested = { TasteStore.markNotInterested(target) },
                    onDontRecommendChannel = { TasteStore.blockChannel(target.author) },
                )
            }

            playlistTarget?.let { target ->
                SaveToPlaylistSheet(
                    video = target,
                    onDismiss = { playlistTarget = null },
                )
            }

            downloadTarget?.let { target ->
                DownloadQualitySheet(
                    video = target,
                    bundle = downloadBundle,
                    onDismiss = {
                        downloadTarget = null
                        downloadBundle = null
                    },
                )
            }

            UpdateBottomSheet()
        }
        } // end sheetHazeState hazeSource layer

        if (!isInPip) {
            NuvioSheetOverlayLayer(
                host = sheetOverlayHost,
                hazeState = sheetHazeState,
            )
        }

        if (showTopicPicker && isTasteStoreInitialized && !isInPip) {
            TopicPickerScreen(
                initialSelected = appSettings.preferredTopics,
                onContinue = { picked ->
                    AppSettingsStore.update {
                        it.copy(
                            onboardingCompleted = true,
                            preferredTopics = picked,
                        )
                    }
                    showTopicPicker = false
                    loadFeeds(isRefresh = true)
                },
                onSkip = {
                    AppSettingsStore.update { it.copy(onboardingCompleted = true) }
                    showTopicPicker = false
                    loadFeeds(isRefresh = true)
                },
            )
        }

        if (showNewYearReveal && isTasteStoreInitialized && !isInPip) {
            NewYearRevealScreen(
                targetYear = newYearDisplayYear,
                onDismiss = {
                    AppSettingsStore.update { it.copy(lastGreetingYear = newYearDisplayYear) }
                    showNewYearReveal = false
                },
            )
        }

        if (!isTasteStoreInitialized) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background)
                    .clickable {},
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Loading your library…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                )
            }
        }
    }
    }
}

private fun Modifier.blockAllPointers(): Modifier =
    pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            }
        }
    }

@Composable
private fun Modifier.consumeUnhandledTaps(): Modifier =
    clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = {},
    )
