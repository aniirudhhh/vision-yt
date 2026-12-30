package com.nuvioyt.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvioyt.app.data.ActiveDownload
import com.nuvioyt.app.data.AppSettingsStore
import com.nuvioyt.app.data.ChannelNavRequest
import com.nuvioyt.app.data.DownloadEntry
import com.nuvioyt.app.data.DownloadStore
import com.nuvioyt.app.data.LocalPlaylist
import com.nuvioyt.app.data.NetworkMonitor
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.ui.components.VideoFeedCard
import com.nuvioyt.app.ui.components.VideoListRow
import com.nuvioyt.app.ui.components.VideoOptionsOrigin
import com.nuvioyt.app.ui.components.VisionIcons
import com.nuvioyt.app.ui.nuvio.components.NuvioFloatingBottomSheet
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette

private data class LibrarySectionOption(
    val id: Int,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
)

private data class LibraryShortcut(
    val id: Int,
    val title: String,
    val subtitle: String,
    val thumbnail: String?,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    refreshToken: Int,
    openDownloadsToken: Int = 0,
    onCleared: () -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onPlayPlaylist: (List<VideoItem>, Int) -> Unit = { items, idx -> items.getOrNull(idx)?.let(onPlayVideo) },
    onOpenPlaylist: ((String) -> Unit)? = null,
    onOpenChannel: (ChannelNavRequest) -> Unit = {},
    onMoreClick: (VideoItem, VideoOptionsOrigin, String?) -> Unit = { _, _, _ -> },
) {
    val palette = MaterialTheme.nuvioPalette
    val settings by AppSettingsStore.state.collectAsState()
    val isOnline by NetworkMonitor.isOnline.collectAsState()
    val profile by TasteStore.profileFlow.collectAsState()
    val completedDownloads by DownloadStore.completed.collectAsState()
    val activeDownloadsMap by DownloadStore.active.collectAsState()
    val activeDownloads = remember(activeDownloadsMap) { activeDownloadsMap.values.toList() }

    var tab by remember {
        mutableIntStateOf(if (openDownloadsToken > 0 || !isOnline) 1 else -1)
    } // -1=Overview, 0=History, 1=Downloads, 2=Watch Later, 3=Liked, 4=Playlists
    var autoSwitchedOffline by remember { mutableStateOf(!isOnline && openDownloadsToken == 0) }
    var openedPlaylistId by remember { mutableStateOf<String?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    LaunchedEffect(openDownloadsToken) {
        if (openDownloadsToken > 0) {
            openedPlaylistId = null
            autoSwitchedOffline = false
            tab = 1
        }
    }

    LaunchedEffect(tab, openDownloadsToken) {
        if (tab == 1) DownloadStore.pruneMissingDownloads()
    }

    LaunchedEffect(isOnline) {
        if (!isOnline) {
            if (tab != 1) {
                openedPlaylistId = null
                tab = 1
                autoSwitchedOffline = true
            }
        } else if (autoSwitchedOffline) {
            tab = -1
            autoSwitchedOffline = false
        }
    }

    val likedVideos = remember(refreshToken, profile.likedIds, profile.history, profile.saved) {
        val byId = (profile.history + profile.saved).associateBy { it.id }
        profile.likedIds.mapNotNull { byId[it] }
    }
    val items = when (tab) {
        0 -> profile.history
        2 -> profile.saved
        3 -> likedVideos
        else -> emptyList()
    }
    val openedPlaylist = remember(openedPlaylistId, profile.playlists) {
        profile.playlists.firstOrNull { it.id == openedPlaylistId }
    }
    val downloadCount = completedDownloads.size + activeDownloads.size
    val sectionOptions = listOf(
        LibrarySectionOption(0, "History", "${profile.history.size} watched", VisionIcons.History),
        LibrarySectionOption(1, "Downloads", "$downloadCount saved offline", VisionIcons.Download),
        LibrarySectionOption(2, "Watch Later", "${profile.saved.size} videos", VisionIcons.Bookmark),
        LibrarySectionOption(3, "Liked videos", "${likedVideos.size} videos", VisionIcons.ThumbUp),
        LibrarySectionOption(4, "Playlists", "${profile.playlists.size} playlists", VisionIcons.Playlist),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        if (tab != -1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = {
                            tab = -1
                            openedPlaylistId = null
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surface,
                        contentColor = palette.textPrimary,
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = VisionIcons.ArrowBack,
                                contentDescription = "Back to Library",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Text(
                        text = if (tab == 4 && openedPlaylist != null) openedPlaylist.name
                        else sectionOptions.firstOrNull { it.id == tab }?.label ?: "Library",
                        style = MaterialTheme.typography.displayLarge,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!isOnline) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.surface)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = VisionIcons.WifiOff,
                                contentDescription = null,
                                tint = palette.textMuted,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                            )
                        }
                    }
                }
            }
        }

        if (tab == -1) {
            LibraryOverview(
                history = profile.history,
                downloads = completedDownloads,
                activeDownloads = activeDownloads,
                watchLater = profile.saved,
                likedVideos = likedVideos,
                playlists = profile.playlists,
                onPlayVideo = onPlayVideo,
                onOpenSection = { sectionId ->
                    tab = sectionId
                    autoSwitchedOffline = false
                    if (sectionId != 4) openedPlaylistId = null
                },
                modifier = Modifier.weight(1f),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 2.dp),
            ) {
                val metaText = when (tab) {
                    0 -> if (profile.history.isNotEmpty()) "${profile.history.size} watched" else null
                    1 -> if (completedDownloads.isNotEmpty()) {
                        "${DownloadStore.formatBytes(completedDownloads.sumOf { it.totalBytes })} downloaded"
                    } else null
                    2 -> if (profile.saved.isNotEmpty()) "${profile.saved.size} videos" else null
                    3 -> if (likedVideos.isNotEmpty()) "${likedVideos.size} liked" else null
                    4 -> if (openedPlaylist != null) {
                        "${openedPlaylist.videos.size} videos"
                    } else if (profile.playlists.isNotEmpty()) {
                        "${profile.playlists.size} playlists"
                    } else null
                    else -> null
                }
                val showAction = (tab == 0 && profile.history.isNotEmpty()) || tab == 4
                if (metaText != null || showAction) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 12.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = metaText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                        )
                        when {
                            tab == 0 && profile.history.isNotEmpty() -> {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            TasteStore.clearHistory()
                                            onCleared()
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            tab == 4 && openedPlaylist != null -> {
                                Text(
                                    text = "All playlists",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { openedPlaylistId = null }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                            tab == 4 -> {
                                Text(
                                    text = "+ New",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.accent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showCreatePlaylist = true }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when {
                        tab == 4 && openedPlaylist != null -> {
                            if (openedPlaylist.videos.isEmpty()) {
                                Text(
                                    text = "This playlist is empty",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 32.dp),
                                )
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(top = 8.dp, bottom = 112.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    item(key = "pl_play_all") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Button(
                                                onClick = { onPlayPlaylist(openedPlaylist.videos, 0) },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(NuvioRadius.xl),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = palette.accent,
                                                    contentColor = palette.onAccent,
                                                ),
                                            ) {
                                                Text("Play all", style = MaterialTheme.typography.labelLarge)
                                            }
                                            Button(
                                                onClick = { onPlayPlaylist(openedPlaylist.videos.shuffled(), 0) },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(NuvioRadius.xl),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = palette.overlayHover,
                                                    contentColor = palette.textPrimary,
                                                ),
                                            ) {
                                                Text("Shuffle", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                    items(openedPlaylist.videos, key = { "plv_${it.id}" }) { item ->
                                        val openCh = {
                                            onOpenChannel(
                                                ChannelNavRequest(
                                                    name = item.author,
                                                    url = item.uploaderUrl,
                                                    avatar = item.uploaderAvatar,
                                                )
                                            )
                                        }
                                        VideoListRow(
                                            item = item,
                                            onClick = {
                                                val idx = openedPlaylist.videos.indexOfFirst { v -> v.id == item.id }.coerceAtLeast(0)
                                                onPlayPlaylist(openedPlaylist.videos, idx)
                                            },
                                            onChannelClick = openCh,
                                            onMoreClick = {
                                                onMoreClick(item, VideoOptionsOrigin.PLAYLIST, openedPlaylist.id)
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        tab == 4 -> {
                            if (profile.playlists.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = "No local playlists yet",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textMuted,
                                        textAlign = TextAlign.Center,
                                    )
                                    Button(
                                        onClick = { showCreatePlaylist = true },
                                        shape = RoundedCornerShape(NuvioRadius.xl),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.accent,
                                            contentColor = palette.onAccent,
                                        ),
                                    ) {
                                        Text("Create playlist", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(profile.playlists, key = { "pl_${it.id}" }) { pl ->
                                        PlaylistSummaryRow(
                                            playlist = pl,
                                            onOpen = {
                                                if (onOpenPlaylist != null) onOpenPlaylist(pl.id)
                                                else openedPlaylistId = pl.id
                                            },
                                            onDelete = { TasteStore.deletePlaylist(pl.id) },
                                        )
                                    }
                                }
                            }
                        }

                        tab == 1 -> {
                            if (activeDownloads.isEmpty() && completedDownloads.isEmpty()) {
                                Text(
                                    text = "No offline downloads yet",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 32.dp),
                                )
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 112.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(activeDownloads, key = { "active_${it.video.id}" }) { dl ->
                                        ActiveDownloadRow(
                                            dl = dl,
                                            onCancel = { DownloadStore.cancelDownload(dl.video.id) },
                                            onDismissError = { DownloadStore.dismissFailed(dl.video.id) },
                                        )
                                    }
                                    items(completedDownloads, key = { "done_${it.video.id}" }) { entry ->
                                        CompletedDownloadRow(
                                            entry = entry,
                                            onPlay = { onPlayVideo(entry.video) },
                                            onDelete = { DownloadStore.deleteDownload(entry.video.id) },
                                        )
                                    }
                                }
                            }
                        }

                        items.isEmpty() -> {
                            Text(
                                text = when (tab) {
                                    0 -> "No watch history yet"
                                    2 -> "No videos in Watch Later yet"
                                    else -> "No liked videos yet"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 32.dp),
                            )
                        }

                        else -> {
                            val optionsOrigin = when (tab) {
                                0 -> VideoOptionsOrigin.HISTORY
                                2 -> VideoOptionsOrigin.SAVED
                                3 -> VideoOptionsOrigin.LIKED
                                else -> VideoOptionsOrigin.FEED
                            }
                            LazyColumn(
                                contentPadding = PaddingValues(top = 8.dp, bottom = 112.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(items, key = { it.id }) { item ->
                                    val openCh = {
                                        onOpenChannel(
                                            ChannelNavRequest(
                                                name = item.author,
                                                url = item.uploaderUrl,
                                                avatar = item.uploaderAvatar,
                                            )
                                        )
                                    }
                                    if (settings.compactLibraryList) {
                                        VideoListRow(
                                            item = item,
                                            onClick = { onPlayVideo(item) },
                                            onChannelClick = openCh,
                                            onMoreClick = { onMoreClick(item, optionsOrigin, null) },
                                        )
                                    } else {
                                        VideoFeedCard(
                                            item = item,
                                            onClick = { onPlayVideo(item) },
                                            onChannelClick = openCh,
                                            onMoreClick = { onMoreClick(item, optionsOrigin, null) },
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

    if (showCreatePlaylist) {
        NuvioFloatingBottomSheet(
            onDismissRequest = { showCreatePlaylist = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "New playlist",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("Playlist name", color = palette.textMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(NuvioRadius.lg),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.borderStrong,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary,
                        cursorColor = palette.accent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { showCreatePlaylist = false },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(NuvioRadius.xl),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.overlayHover,
                            contentColor = palette.textPrimary,
                        ),
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = {
                            if (TasteStore.createPlaylist(newPlaylistName) != null) {
                                newPlaylistName = ""
                                showCreatePlaylist = false
                            }
                        },
                        enabled = newPlaylistName.trim().isNotEmpty(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(NuvioRadius.xl),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                    ) {
                        Text("Create", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryOverview(
    history: List<VideoItem>,
    downloads: List<DownloadEntry>,
    activeDownloads: List<ActiveDownload>,
    watchLater: List<VideoItem>,
    likedVideos: List<VideoItem>,
    playlists: List<LocalPlaylist>,
    onPlayVideo: (VideoItem) -> Unit,
    onOpenSection: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.nuvioPalette
    val downloadCount = downloads.size + activeDownloads.size
    val shortcuts = listOf(
        LibraryShortcut(
            id = 1,
            title = "Downloads",
            subtitle = if (downloadCount == 0) "No offline downloads yet" else "$downloadCount saved offline",
            thumbnail = downloads.firstOrNull()?.video?.thumbnail ?: activeDownloads.firstOrNull()?.video?.thumbnail,
            icon = VisionIcons.Download,
        ),
        LibraryShortcut(
            id = 2,
            title = "Watch Later",
            subtitle = "${watchLater.size} videos",
            thumbnail = watchLater.firstOrNull()?.thumbnail,
            icon = VisionIcons.Bookmark,
        ),
        LibraryShortcut(
            id = 3,
            title = "Liked videos",
            subtitle = "${likedVideos.size} videos · Private",
            thumbnail = likedVideos.firstOrNull()?.thumbnail,
            icon = VisionIcons.ThumbUp,
        ),
        LibraryShortcut(
            id = 4,
            title = "Playlists",
            subtitle = "${playlists.size} playlists",
            thumbnail = playlists.firstOrNull()?.videos?.firstOrNull()?.thumbnail,
            icon = VisionIcons.Playlist,
        ),
    )

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "library_history_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp)
                    .clip(RoundedCornerShape(NuvioRadius.md))
                    .clickable { onOpenSection(0) }
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "History",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                )
                Icon(
                    imageVector = VisionIcons.ChevronRight,
                    contentDescription = "Open full history",
                    tint = palette.textMuted,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        item(key = "library_history_carousel") {
            if (history.isEmpty()) {
                Text(
                    text = "Your watched videos will show up here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                )
            } else {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(history.take(12), key = { "history_${it.id}" }) { item ->
                        LibraryHistoryCard(item = item, onClick = { onPlayVideo(item) })
                    }
                }
            }
        }

        item(key = "library_section_title") {
            Text(
                text = "Library",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = palette.textPrimary,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        item(key = "library_section_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                item(key = "library_chip_recents") {
                    LibrarySectionChip(
                        title = "Recents",
                        icon = VisionIcons.History,
                        onClick = { onOpenSection(0) },
                    )
                }
                items(shortcuts, key = { "library_chip_${it.id}" }) { shortcut ->
                    LibrarySectionChip(
                        title = if (shortcut.id == 1) "Downloaded" else shortcut.title,
                        icon = shortcut.icon,
                        onClick = { onOpenSection(shortcut.id) },
                    )
                }
            }
        }

        items(shortcuts, key = { "library_shortcut_${it.id}" }) { shortcut ->
            LibraryShortcutCard(
                shortcut = shortcut,
                onClick = { onOpenSection(shortcut.id) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
    }
}

@Composable
private fun LibraryHistoryCard(
    item: VideoItem,
    onClick: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    Surface(
        onClick = onClick,
        modifier = Modifier.width(172.dp),
        shape = RoundedCornerShape(NuvioRadius.xl),
        color = palette.surface,
        border = BorderStroke(0.5.dp, palette.borderSubtle),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            AsyncImage(
                model = item.thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .clip(RoundedCornerShape(NuvioRadius.md))
                    .background(palette.surfaceCard),
            )
            Spacer(Modifier.height(7.dp))
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = item.author,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun LibrarySectionChip(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = palette.surface,
        contentColor = palette.textPrimary,
        border = BorderStroke(0.5.dp, palette.borderSubtle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(icon, contentDescription = null, tint = palette.textMuted, modifier = Modifier.size(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LibraryShortcutCard(
    shortcut: LibraryShortcut,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.nuvioPalette
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NuvioRadius.xl),
        color = palette.surface,
        border = BorderStroke(0.5.dp, palette.borderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 104.dp, height = 62.dp)
                    .clip(RoundedCornerShape(NuvioRadius.md))
                    .background(palette.surfaceCard),
                contentAlignment = Alignment.Center,
            ) {
                if (!shortcut.thumbnail.isNullOrBlank()) {
                    AsyncImage(
                        model = shortcut.thumbnail,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = shortcut.icon,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = shortcut.title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = shortcut.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = VisionIcons.ChevronRight,
                contentDescription = null,
                tint = palette.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun PlaylistSummaryRow(
    playlist: LocalPlaylist,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    val thumb = playlist.videos.firstOrNull()?.thumbnail
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NuvioRadius.xl))
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(NuvioRadius.xl),
        color = palette.surface,
        border = BorderStroke(0.5.dp, palette.borderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 92.dp, height = 54.dp)
                    .clip(RoundedCornerShape(NuvioRadius.md))
                    .background(palette.surfaceCard),
                contentAlignment = Alignment.Center,
            ) {
                if (!thumb.isNullOrBlank()) {
                    AsyncImage(
                        model = thumb,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = VisionIcons.Playlist,
                        contentDescription = null,
                        tint = palette.textMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = playlist.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${playlist.videos.size} video(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.overlayHover)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = VisionIcons.Delete,
                    contentDescription = "Delete playlist",
                    tint = palette.textMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun ActiveDownloadRow(
    dl: ActiveDownload,
    onCancel: () -> Unit,
    onDismissError: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(NuvioRadius.xl),
        color = palette.surface,
        border = BorderStroke(0.5.dp, palette.borderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AsyncImage(
                    model = dl.video.thumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 76.dp, height = 44.dp)
                        .clip(RoundedCornerShape(NuvioRadius.md))
                        .background(palette.surfaceCard),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = dl.video.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (dl.error != null) {
                            "Failed: ${dl.error}"
                        } else {
                            "${dl.statusText} · ${dl.qualityLabel}" +
                                (dl.progress?.let { " · ${(it * 100f).toInt()}%" } ?: "") +
                                if (dl.bytesPerSec > 0L) " · ${DownloadStore.formatBytes(dl.bytesPerSec)}/s" else ""
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (dl.error != null) palette.danger else palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.overlayHover)
                        .clickable { if (dl.error != null) onDismissError() else onCancel() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = VisionIcons.Close,
                        contentDescription = "Cancel",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            if (dl.error == null) {
                val raw = dl.progress
                if (raw != null) {
                    val anim by animateFloatAsState(raw, tween(140), label = "lib_dl_prog")
                    LinearProgressIndicator(
                        progress = { anim },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = palette.accent,
                        trackColor = palette.borderDefault,
                        strokeCap = StrokeCap.Round,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = palette.accent,
                        trackColor = palette.borderDefault,
                        strokeCap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompletedDownloadRow(
    entry: DownloadEntry,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NuvioRadius.xl))
            .clickable(onClick = onPlay),
        shape = RoundedCornerShape(NuvioRadius.xl),
        color = palette.surface,
        border = BorderStroke(0.5.dp, palette.borderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AsyncImage(
                model = entry.video.thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 104.dp, height = 60.dp)
                    .clip(RoundedCornerShape(NuvioRadius.md))
                    .background(palette.surfaceCard),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = entry.video.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${entry.qualityLabel} · ${DownloadStore.formatBytes(entry.totalBytes)} · Offline",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.overlayHover)
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = VisionIcons.Close,
                    contentDescription = "Delete download",
                    tint = palette.textMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}
