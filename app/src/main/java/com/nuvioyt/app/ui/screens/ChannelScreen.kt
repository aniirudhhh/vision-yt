package com.nuvioyt.app.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.nuvioyt.app.data.ChannelEngine
import com.nuvioyt.app.data.ChannelNavRequest
import com.nuvioyt.app.data.ChannelPlaylistItem
import com.nuvioyt.app.data.ChannelProfileData
import com.nuvioyt.app.data.ChannelSortOption
import com.nuvioyt.app.data.ChannelTabRef
import com.nuvioyt.app.data.SubscribedChannel
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.data.formatSubscribers
import com.nuvioyt.app.data.formatViews
import com.nuvioyt.app.ui.components.ConfettiBurst
import com.nuvioyt.app.ui.components.VideoListRow
import com.nuvioyt.app.ui.components.VisionIcons
import com.nuvioyt.app.ui.nuvio.components.NuvioChip
import com.nuvioyt.app.ui.nuvio.components.NuvioFloatingBottomSheet
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.NuvioSurfaceEdge
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.Page

/**
 * Full YouTube Channel Profile screen styled in NuvioMobile monochrome aesthetic:
 * - Full-bleed banner behind status bar with floating Back/Share buttons
 * - Overlapping 76dp avatar, name + verified check, subscriber count, expandable bio
 * - Monochrome Subscribe / Subscribed stadium pill (local zero-cookie store)
 * - Dynamic section tabs (Videos, Shorts, Live, Playlists, Releases + About)
 * - Paginated VideoListRow items + tappable Playlist sheet
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelScreen(
    request: ChannelNavRequest,
    onPlayVideo: (VideoItem) -> Unit,
    onSubscriptionsChanged: () -> Unit,
    onClose: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var profile by remember(request.url, request.name) { mutableStateOf<ChannelProfileData?>(null) }
    var isLoadingProfile by remember(request.url, request.name) { mutableStateOf(true) }
    var errorText by remember(request.url, request.name) { mutableStateOf<String?>(null) }

    var selectedTabIndex by remember(request.url, request.name) { mutableIntStateOf(0) }
    var tabVideos by remember(request.url, request.name) { mutableStateOf<List<VideoItem>>(emptyList()) }
    var tabPlaylists by remember(request.url, request.name) { mutableStateOf<List<ChannelPlaylistItem>>(emptyList()) }
    var tabNextPage by remember(request.url, request.name) { mutableStateOf<Page?>(null) }
    var tabSortOptionPages by remember(request.url, request.name) { mutableStateOf<Map<String, Page>>(emptyMap()) }
    var selectedSortLabel by remember(request.url, request.name) { mutableStateOf("Latest") }
    var isSortMenuExpanded by remember(request.url, request.name) { mutableStateOf(false) }
    var tabIsPlaylists by remember(request.url, request.name) { mutableStateOf(false) }
    var isLoadingTab by remember(request.url, request.name) { mutableStateOf(false) }
    var isLoadingMore by remember(request.url, request.name) { mutableStateOf(false) }
    var channelTotalViews by remember(request.url, request.name) { mutableStateOf<Long?>(null) }
    var channelTotalViewsLoaded by remember(request.url, request.name) { mutableStateOf(false) }
    var isLoadingChannelTotalViews by remember(request.url, request.name) { mutableStateOf(false) }

    var bioExpanded by remember(request.url, request.name) { mutableStateOf(false) }
    var subscribed by remember(request.url, request.name) {
        mutableStateOf(TasteStore.isSubscribed(request.url, request.name))
    }
    var subBurstKey by remember(request.url, request.name) { mutableIntStateOf(0) }

    var activePlaylist by remember { mutableStateOf<ChannelPlaylistItem?>(null) }
    var playlistVideos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var isLoadingPlaylist by remember { mutableStateOf(false) }

    BackHandler(onBack = onClose)

    LaunchedEffect(request.url, request.name) {
        isLoadingProfile = true
        errorText = null
        val url = ChannelEngine.resolveChannelUrl(request.name, request.url)
        if (url.isNullOrBlank()) {
            errorText = "Couldn't find channel"
            isLoadingProfile = false
            return@LaunchedEffect
        }
        val loaded = ChannelEngine.loadChannelProfile(url)
        if (loaded == null) {
            errorText = "Couldn't load channel"
            isLoadingProfile = false
            return@LaunchedEffect
        }
        profile = loaded
        subscribed = TasteStore.isSubscribed(loaded.url, loaded.name)
        isLoadingProfile = false
        selectedTabIndex = loaded.tabs.indexOfFirst { it.key.contains("video") }.takeIf { it >= 0 } ?: 0
    }

    val sectionLabels = remember(profile) {
        val base = profile?.tabs?.map { it.label }.orEmpty()
        if (base.isEmpty()) listOf("About") else base + "About"
    }
    val activeTabRef: ChannelTabRef? = remember(profile, selectedTabIndex) {
        profile?.tabs?.getOrNull(selectedTabIndex)
    }
    val isAboutTab = selectedTabIndex >= (profile?.tabs?.size ?: 0)
    LaunchedEffect(profile?.url, isAboutTab) {
        val channel = profile ?: return@LaunchedEffect
        if (!isAboutTab || channelTotalViewsLoaded) return@LaunchedEffect
        isLoadingChannelTotalViews = true
        try {
            channelTotalViews = ChannelEngine.loadChannelTotalViews(channel.url)
            channelTotalViewsLoaded = true
        } finally {
            isLoadingChannelTotalViews = false
        }
    }
    val channelSortOptions = remember(activeTabRef?.key, tabSortOptionPages) {
        if (activeTabRef?.key?.contains("video") == true) {
            ChannelEngine.sortOptions(tabSortOptionPages)
        } else {
            emptyList()
        }
    }

    LaunchedEffect(profile?.url, activeTabRef?.key) {
        val tab = activeTabRef ?: return@LaunchedEffect
        isLoadingTab = true
        tabVideos = emptyList()
        tabPlaylists = emptyList()
        tabNextPage = null
        tabSortOptionPages = emptyMap()
        selectedSortLabel = "Latest"
        isSortMenuExpanded = false
        val pageData = ChannelEngine.loadTab(tab, null)
        tabVideos = pageData.videos
        tabPlaylists = pageData.playlists
        tabNextPage = pageData.nextPage
        tabSortOptionPages = pageData.sortOptionPages
        tabIsPlaylists = pageData.isPlaylists
        isLoadingTab = false
    }

    fun selectSortOption(option: ChannelSortOption) {
        val tab = activeTabRef ?: return
        if (isLoadingTab || isLoadingMore) return
        if (option.label == selectedSortLabel) {
            isSortMenuExpanded = false
            return
        }
        selectedSortLabel = option.label
        isSortMenuExpanded = false
        isLoadingTab = true
        scope.launch {
            tabVideos = emptyList()
            tabPlaylists = emptyList()
            tabNextPage = null
            try {
                val pageData = if (option.page == null) {
                    ChannelEngine.loadTab(tab)
                } else {
                    ChannelEngine.loadTab(tab, option.page)
                }
                tabVideos = pageData.videos
                tabPlaylists = pageData.playlists
                tabNextPage = pageData.nextPage
                if (pageData.sortOptionPages.isNotEmpty()) {
                    tabSortOptionPages = pageData.sortOptionPages
                }
                tabIsPlaylists = pageData.isPlaylists
            } finally {
                isLoadingTab = false
            }
        }
    }

    LaunchedEffect(activeTabRef?.key, selectedSortLabel) {
        val tab = activeTabRef ?: return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            tabNextPage.takeIf {
                it != null && !isLoadingMore && !isLoadingTab && last >= info.totalItemsCount - 3
            }
        }.collect { page ->
            if (page == null) return@collect
            isLoadingMore = true
            try {
                val more = ChannelEngine.loadTab(tab, page)
                tabVideos = (tabVideos + more.videos).distinctBy { it.id }
                tabPlaylists = (tabPlaylists + more.playlists).distinctBy { it.url }
                tabNextPage = more.nextPage
            } finally {
                isLoadingMore = false
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 112.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "channel_header") {
                val p = profile
                val bannerUrl = p?.banner.orEmpty()
                val avatarUrl = p?.avatar?.ifBlank { request.avatar } ?: request.avatar
                val title = p?.name?.ifBlank { request.name } ?: request.name
                val subsText = p?.subscriberCount?.let(::formatSubscribers).orEmpty()

                Column(modifier = Modifier.fillMaxWidth()) {
                    // Full-bleed banner bleeding behind status bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp)
                            .background(palette.surfaceCard),
                    ) {
                        if (bannerUrl.isNotBlank()) {
                            AsyncImage(
                                model = bannerUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.56f),
                                            Color.Transparent,
                                            palette.background.copy(alpha = 0.85f),
                                        ),
                                    ),
                                ),
                        )
                    }

                    // Overlapping circular avatar + Subscribe pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(y = (-28).dp)
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceCard)
                                .border(3.dp, palette.background, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (avatarUrl.isNotBlank()) {
                                AsyncImage(
                                    model = avatarUrl,
                                    contentDescription = title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Text(
                                    text = title.take(1).uppercase(),
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = palette.textPrimary,
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            if (p != null) {
                                val subBg by animateColorAsState(
                                    targetValue = if (subscribed) palette.surfaceCard else palette.accent,
                                    label = "sub_bg",
                                )
                                val subFg by animateColorAsState(
                                    targetValue = if (subscribed) palette.textPrimary else palette.onAccent,
                                    label = "sub_fg",
                                )
                                Box(contentAlignment = Alignment.Center) {
                                    Surface(
                                        onClick = {
                                            val nowSub = TasteStore.toggleSubscribe(
                                                SubscribedChannel(
                                                    url = p.url,
                                                    name = p.name,
                                                    avatar = p.avatar,
                                                    subscriberCount = p.subscriberCount,
                                                    verified = p.verified,
                                                )
                                            )
                                            subscribed = nowSub
                                            if (nowSub) subBurstKey++
                                            onSubscriptionsChanged()
                                        },
                                        shape = RoundedCornerShape(40.dp),
                                        color = subBg,
                                        border = if (subscribed) BorderStroke(0.5.dp, palette.borderStrong) else null,
                                    ) {
                                        Text(
                                            text = if (subscribed) "Subscribed" else "Subscribe",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = subFg,
                                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                                        )
                                    }
                                    ConfettiBurst(
                                        burstKey = subBurstKey,
                                        accentColor = palette.accent,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(palette.surfaceCard)
                                        .border(0.5.dp, palette.borderStrong, CircleShape)
                                        .clickable {
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, p.name)
                                                putExtra(Intent.EXTRA_TEXT, p.url)
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share channel"))
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = VisionIcons.Share,
                                        contentDescription = "Share channel",
                                        tint = palette.textPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Channel name + verified check + subscribers + expandable description
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = (-16).dp)
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = palette.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (p?.verified == true) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = VisionIcons.Check,
                                        contentDescription = "Verified",
                                        tint = palette.onAccent,
                                        modifier = Modifier.size(12.dp),
                                    )
                                }
                            }
                        }
                        if (subsText.isNotBlank()) {
                            Text(
                                text = subsText,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted,
                            )
                        }
                        if (!p?.description.isNullOrBlank()) {
                            Text(
                                text = p.description.trim(),
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                color = palette.textSecondary,
                                maxLines = if (bioExpanded) 12 else 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .clickable { bioExpanded = !bioExpanded },
                            )
                        }
                    }
                }
            }

            if (isLoadingProfile) {
                item(key = "channel_loading") {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = palette.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                    }
                }
            } else if (errorText != null) {
                item(key = "channel_error") {
                    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                        Text(errorText.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                    }
                }
            } else {
                // Section tabs (Videos, Shorts, Live, Playlists, Releases, About)
                item(key = "channel_tabs") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        sectionLabels.forEachIndexed { idx, label ->
                            NuvioChip(
                                label = label,
                                selected = selectedTabIndex == idx,
                                onClick = { selectedTabIndex = idx },
                                compact = true,
                            )
                        }
                    }
                }

                if (channelSortOptions.size > 1) {
                    item(key = "channel_sort") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                        ) {
                            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                                NuvioChip(
                                    label = "Sort by: $selectedSortLabel",
                                    selected = true,
                                    onClick = { isSortMenuExpanded = true },
                                    compact = true,
                                )
                                val menuShape = RoundedCornerShape(NuvioRadius.lg)
                                DropdownMenu(
                                    expanded = isSortMenuExpanded,
                                    onDismissRequest = { isSortMenuExpanded = false },
                                    modifier = Modifier
                                        .clip(menuShape)
                                        .background(palette.surfaceDialog)
                                        .border(1.dp, NuvioSurfaceEdge, menuShape),
                                ) {
                                    channelSortOptions.forEach { option ->
                                        val isSelected = option.label == selectedSortLabel
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = option.label,
                                                    color = if (isSelected) palette.textPrimary else palette.textSecondary,
                                                    style = MaterialTheme.typography.labelMedium,
                                                )
                                            },
                                            trailingIcon = if (isSelected) {
                                                {
                                                    Icon(
                                                        imageVector = VisionIcons.Check,
                                                        contentDescription = "Selected",
                                                        tint = palette.accent,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                }
                                            } else {
                                                null
                                            },
                                            modifier = Modifier
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    if (isSelected) palette.overlaySelected else Color.Transparent,
                                                ),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                            onClick = { selectSortOption(option) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                when {
                    isAboutTab -> {
                        item(key = "channel_about") {
                            val p = profile
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(palette.surface)
                                    .border(0.5.dp, palette.borderSubtle, RoundedCornerShape(20.dp))
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text("About", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                Text(
                                    text = p?.description?.takeIf { it.isNotBlank() } ?: "No channel description.",
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                    color = palette.textSecondary,
                                )
                                if (p != null && p.subscriberCount >= 0L) {
                                    Text(
                                        text = formatSubscribers(p.subscriberCount),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted,
                                    )
                                }
                                if (isLoadingChannelTotalViews) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            color = palette.accent,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            "Loading total views",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted,
                                        )
                                    }
                                } else {
                                    channelTotalViews?.let { views ->
                                        Text(
                                            text = "Total views: ${formatViews(views)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted,
                                        )
                                    }
                                    if (channelTotalViewsLoaded && channelTotalViews == null) {
                                        Text(
                                            "Total views unavailable",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.textMuted,
                                        )
                                    }
                                }
                                if (!p?.url.isNullOrBlank()) {
                                    Text(
                                        text = p.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    isLoadingTab -> {
                        item(key = "tab_loading") {
                            Box(modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = palette.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(26.dp))
                            }
                        }
                    }

                    tabIsPlaylists -> {
                        if (tabPlaylists.isEmpty()) {
                            item(key = "pl_empty") {
                                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                                    Text("No playlists found", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                                }
                            }
                        } else {
                            items(tabPlaylists, key = { it.url }) { pl ->
                                ChannelPlaylistRow(
                                    playlist = pl,
                                    onClick = {
                                        activePlaylist = pl
                                        playlistVideos = emptyList()
                                        isLoadingPlaylist = true
                                        scope.launch {
                                            playlistVideos = ChannelEngine.loadPlaylistVideos(pl.url)
                                            isLoadingPlaylist = false
                                        }
                                    },
                                )
                            }
                        }
                    }

                    else -> {
                        if (tabVideos.isEmpty()) {
                            item(key = "vid_empty") {
                                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                                    Text("No videos in this section", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                                }
                            }
                        } else {
                            items(tabVideos, key = { "${activeTabRef?.key}_${it.id}" }) { vid ->
                                VideoListRow(
                                    item = vid,
                                    onClick = { onPlayVideo(vid) },
                                )
                            }
                        }
                    }
                }

                if (isLoadingMore) {
                    item(key = "loading_more") {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }

        // Floating frosted Back button overlaid cleanly on top of the banner
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.48f))
                .border(1.dp, NuvioSurfaceEdge, CircleShape)
                .clickable(onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = VisionIcons.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }

    // Playlist contents floating bottom sheet
    activePlaylist?.let { pl ->
        NuvioFloatingBottomSheet(
            onDismissRequest = { activePlaylist = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .padding(top = 6.dp, bottom = 12.dp),
            ) {
                Text(
                    text = pl.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                if (isLoadingPlaylist) {
                    Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = palette.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(26.dp))
                    }
                } else if (playlistVideos.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        Text("No videos found in playlist", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                    }
                } else {
                    LazyColumn {
                        items(playlistVideos, key = { it.id }) { vid ->
                            VideoListRow(
                                item = vid,
                                onClick = {
                                    activePlaylist = null
                                    onPlayVideo(vid)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelPlaylistRow(
    playlist: ChannelPlaylistItem,
    onClick: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(136.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.surfaceCard),
        ) {
            if (playlist.thumbnail.isNotBlank()) {
                AsyncImage(
                    model = playlist.thumbnail,
                    contentDescription = playlist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (playlist.streamCount > 0L) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.Black.copy(alpha = 0.82f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = VisionIcons.Playlist,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = "${playlist.streamCount}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = Color.White,
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, lineHeight = 18.sp),
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (playlist.streamCount > 0L) "Playlist · ${playlist.streamCount} videos" else "Playlist",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
            )
        }
    }
}
