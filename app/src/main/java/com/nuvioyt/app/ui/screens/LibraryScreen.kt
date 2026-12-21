package com.nuvioyt.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvioyt.app.data.ActiveDownload
import com.nuvioyt.app.data.AppSettingsStore
import com.nuvioyt.app.data.ChannelNavRequest
import com.nuvioyt.app.data.DownloadEntry
import com.nuvioyt.app.data.DownloadStore
import com.nuvioyt.app.data.NetworkMonitor
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.ui.components.VideoFeedCard
import com.nuvioyt.app.ui.components.VideoListRow
import com.nuvioyt.app.ui.components.VisionIcons
import com.nuvioyt.app.ui.nuvio.components.NuvioChip
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette

@Composable
fun LibraryScreen(
    refreshToken: Int,
    openDownloadsToken: Int = 0,
    onCleared: () -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onOpenChannel: (ChannelNavRequest) -> Unit = {},
) {
    val palette = MaterialTheme.nuvioPalette
    val settings by AppSettingsStore.state.collectAsState()
    val isOnline by NetworkMonitor.isOnline.collectAsState()
    val completedDownloads by DownloadStore.completed.collectAsState()
    val activeDownloadsMap by DownloadStore.active.collectAsState()
    val activeDownloads = remember(activeDownloadsMap) { activeDownloadsMap.values.toList() }

    var tab by remember { mutableIntStateOf(if (openDownloadsToken > 0) 3 else 0) } // 0=History, 1=Saved, 2=Liked, 3=Downloads
    LaunchedEffect(openDownloadsToken) {
        if (openDownloadsToken > 0) tab = 3
    }
    val profile = remember(refreshToken) { TasteStore.profile }
    val likedVideos = remember(refreshToken) {
        val byId = (profile.history + profile.saved).associateBy { it.id }
        profile.likedIds.mapNotNull { byId[it] }
    }
    val items = when (tab) {
        0 -> profile.history
        1 -> profile.saved
        2 -> likedVideos
        else -> emptyList()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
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
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.displayLarge,
                    color = palette.textPrimary,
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
            if (tab == 0 && profile.history.isNotEmpty()) {
                TextButton(onClick = {
                    TasteStore.clearHistory()
                    onCleared()
                }) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accent,
                    )
                }
            } else if (tab == 3 && completedDownloads.isNotEmpty()) {
                Text(
                    text = DownloadStore.formatBytes(completedDownloads.sumOf { it.totalBytes }),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textMuted,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NuvioChip("History ${profile.history.size}", tab == 0, { tab = 0 }, compact = true)
            NuvioChip("Saved ${profile.saved.size}", tab == 1, { tab = 1 }, compact = true)
            NuvioChip("Liked ${likedVideos.size}", tab == 2, { tab = 2 }, compact = true)
            val dlCount = completedDownloads.size + activeDownloads.size
            NuvioChip("Downloads $dlCount", tab == 3, { tab = 3 }, compact = true)
        }

        Box(modifier = Modifier.fillMaxSize()) {
            if (tab == 3) {
                if (activeDownloads.isEmpty() && completedDownloads.isEmpty()) {
                    Text(
                        text = "No offline downloads yet",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                        modifier = Modifier.align(Alignment.Center),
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
            } else if (items.isEmpty()) {
                Text(
                    text = when (tab) {
                        0 -> "No watch history yet"
                        1 -> "No saved videos yet"
                        else -> "No liked videos yet"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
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
                            VideoListRow(item = item, onClick = { onPlayVideo(item) }, onChannelClick = openCh)
                        } else {
                            VideoFeedCard(item = item, onClick = { onPlayVideo(item) }, onChannelClick = openCh)
                        }
                    }
                }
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
