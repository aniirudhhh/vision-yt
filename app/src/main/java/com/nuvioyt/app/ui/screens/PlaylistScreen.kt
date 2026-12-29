package com.nuvioyt.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvioyt.app.data.ChannelEngine
import com.nuvioyt.app.data.ChannelNavRequest
import com.nuvioyt.app.data.RemotePlaylistData
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.ui.components.VideoListRow
import com.nuvioyt.app.ui.components.VisionIcons
import com.nuvioyt.app.ui.nuvio.components.NuvioAlertDialog
import com.nuvioyt.app.ui.nuvio.components.NuvioFloatingBottomSheet
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette

/**
 * Dedicated full-screen local Playlist screen with hero summary, Play all, Shuffle,
 * Rename, Delete playlist, and per-video remove / options.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistScreen(
    playlistId: String,
    onPlayPlaylist: (List<VideoItem>, Int) -> Unit,
    onOpenChannel: (ChannelNavRequest) -> Unit,
    onMoreClick: (VideoItem) -> Unit,
    onClose: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    val profile by TasteStore.profileFlow.collectAsState()
    val playlist = remember(playlistId, profile.playlists) {
        profile.playlists.firstOrNull { it.id == playlistId }
    }

    var showRenameSheet by remember { mutableStateOf(false) }
    var renameDraft by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    BackHandler(onBack = onClose)

    if (playlist == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .statusBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Playlist not found", style = MaterialTheme.typography.titleMedium, color = palette.textMuted)
                Button(
                    onClick = onClose,
                    shape = RoundedCornerShape(NuvioRadius.xl),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.surface, contentColor = palette.textPrimary),
                ) {
                    Text("Back")
                }
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .navigationBarsPadding(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 112.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "pl_hero") {
                val cover = playlist.videos.firstOrNull()?.thumbnail
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp),
                ) {
                    if (!cover.isNullOrBlank()) {
                        AsyncImage(
                            model = cover,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(Modifier.fillMaxSize().background(palette.surfaceCard))
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to androidx.compose.ui.graphics.Color.Transparent,
                                    0.3f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.18f),
                                    1f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.94f),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "YOUR PLAYLIST",
                            style = MaterialTheme.typography.labelMedium,
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.75f),
                        )
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = androidx.compose.ui.graphics.Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${playlist.videos.size} video${if (playlist.videos.size == 1) "" else "s"} · Local playlist",
                            style = MaterialTheme.typography.bodyMedium,
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f),
                        )
                        if (playlist.videos.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = { onPlayPlaylist(playlist.videos, 0) },
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(NuvioRadius.xl),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent,
                                    ),
                                ) {
                                    Icon(VisionIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Play all", style = MaterialTheme.typography.labelLarge)
                                }
                                Button(
                                    onClick = { onPlayPlaylist(playlist.videos.shuffled(), 0) },
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(NuvioRadius.xl),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.46f),
                                        contentColor = androidx.compose.ui.graphics.Color.White,
                                    ),
                                ) {
                                    Icon(VisionIcons.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Shuffle", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            onClick = onClose,
                            shape = RoundedCornerShape(NuvioRadius.lg),
                            color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.38f),
                            border = BorderStroke(0.5.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = VisionIcons.ArrowBack,
                                    contentDescription = "Back",
                                    tint = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = androidx.compose.ui.graphics.Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            onClick = {
                                renameDraft = playlist.name
                                showRenameSheet = true
                            },
                            shape = RoundedCornerShape(NuvioRadius.lg),
                            color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.38f),
                            border = BorderStroke(0.5.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = VisionIcons.Edit,
                                    contentDescription = "Rename playlist",
                                    tint = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Surface(
                            onClick = { showDeleteConfirm = true },
                            shape = RoundedCornerShape(NuvioRadius.lg),
                            color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.38f),
                            border = BorderStroke(0.5.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = VisionIcons.Delete,
                                    contentDescription = "Delete playlist",
                                    tint = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (playlist.videos.isEmpty()) {
                item(key = "pl_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No videos yet. Tap Save or ⋮ on any video to add it here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                itemsIndexed(playlist.videos, key = { idx, item -> "plitem_${idx}_${item.id}" }) { idx, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            VideoListRow(
                                item = item,
                                onClick = { onPlayPlaylist(playlist.videos, idx) },
                                onChannelClick = {
                                    onOpenChannel(
                                        ChannelNavRequest(
                                            name = item.author,
                                            url = item.uploaderUrl,
                                            avatar = item.uploaderAvatar,
                                        )
                                    )
                                },
                                onMoreClick = { onMoreClick(item) },
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .clickable { TasteStore.toggleVideoInPlaylist(playlist.id, item) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = VisionIcons.Close,
                                contentDescription = "Remove from playlist",
                                tint = palette.textMuted,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showRenameSheet) {
        NuvioFloatingBottomSheet(
            onDismissRequest = { showRenameSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Rename playlist", style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { showRenameSheet = false },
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
                            TasteStore.renamePlaylist(playlist.id, renameDraft)
                            showRenameSheet = false
                        },
                        enabled = renameDraft.trim().isNotEmpty(),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(NuvioRadius.xl),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                    ) {
                        Text("Save", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        NuvioAlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = "Delete playlist?",
            message = "Delete \"${playlist.name}\" from your local library? Videos themselves won't be deleted.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                showDeleteConfirm = false
                TasteStore.deletePlaylist(playlist.id)
                onClose()
            },
        )
    }
}

/**
 * Full-screen remote YouTube playlist viewer opened from shared/clicked playlist links.
 */
@Composable
fun RemotePlaylistScreen(
    playlistId: String,
    onPlayPlaylist: (List<VideoItem>, Int) -> Unit,
    onOpenChannel: (ChannelNavRequest) -> Unit,
    onMoreClick: (VideoItem) -> Unit,
    onClose: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    var playlist by remember(playlistId) { mutableStateOf<RemotePlaylistData?>(null) }
    var isLoading by remember(playlistId) { mutableStateOf(true) }

    BackHandler(onBack = onClose)

    LaunchedEffect(playlistId) {
        isLoading = true
        playlist = ChannelEngine.loadPlaylist(playlistId)
        isLoading = false
    }

    val loaded = playlist
    if (isLoading) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .statusBarsPadding(),
        ) {
            Surface(
                onClick = onClose,
                shape = RoundedCornerShape(NuvioRadius.lg),
                color = palette.surfaceCard,
                border = BorderStroke(0.5.dp, palette.borderStrong),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = VisionIcons.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            CircularProgressIndicator(
                color = palette.accent,
                modifier = Modifier.align(Alignment.Center).size(32.dp),
            )
        }
        return
    }

    if (loaded == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background)
                .statusBarsPadding(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(24.dp),
            ) {
                Text(
                    "Couldn't load playlist",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textMuted,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onClose,
                    shape = RoundedCornerShape(NuvioRadius.xl),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.surface,
                        contentColor = palette.textPrimary,
                    ),
                ) {
                    Text("Back")
                }
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .navigationBarsPadding(),
    ) {
        LazyColumn(
            contentPadding = PaddingValues(bottom = 112.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "remote_pl_hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(400.dp),
                ) {
                    if (loaded.thumbnail.isNotBlank()) {
                        AsyncImage(
                            model = loaded.thumbnail,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(Modifier.fillMaxSize().background(palette.surfaceCard))
                    }
                    Box(
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to androidx.compose.ui.graphics.Color.Transparent,
                                    0.3f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.18f),
                                    1f to androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.94f),
                                ),
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "YOUTUBE PLAYLIST",
                            style = MaterialTheme.typography.labelMedium,
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.75f),
                        )
                        Text(
                            text = loaded.title,
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = androidx.compose.ui.graphics.Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${loaded.author} · ${loaded.streamCount} video${if (loaded.streamCount == 1L) "" else "s"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (loaded.videos.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = { onPlayPlaylist(loaded.videos, 0) },
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(NuvioRadius.xl),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent,
                                    ),
                                ) {
                                    Icon(VisionIcons.Play, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Play all", style = MaterialTheme.typography.labelLarge)
                                }
                                Button(
                                    onClick = { onPlayPlaylist(loaded.videos.shuffled(), 0) },
                                    modifier = Modifier.weight(1f).height(46.dp),
                                    shape = RoundedCornerShape(NuvioRadius.xl),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.46f),
                                        contentColor = androidx.compose.ui.graphics.Color.White,
                                    ),
                                ) {
                                    Icon(VisionIcons.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Shuffle", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            onClick = onClose,
                            shape = RoundedCornerShape(NuvioRadius.lg),
                            color = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.38f),
                            border = BorderStroke(0.5.dp, androidx.compose.ui.graphics.Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = VisionIcons.ArrowBack,
                                    contentDescription = "Back",
                                    tint = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Text(
                            text = loaded.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = androidx.compose.ui.graphics.Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            if (loaded.videos.isEmpty()) {
                item(key = "remote_pl_empty") {
                    Text(
                        text = "This playlist has no playable videos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp),
                    )
                }
            } else {
                itemsIndexed(loaded.videos, key = { idx, v -> "${v.id}_$idx" }) { idx, video ->
                    VideoListRow(
                        item = video,
                        onClick = { onPlayPlaylist(loaded.videos, idx) },
                        onChannelClick = {
                            onOpenChannel(
                                ChannelNavRequest(
                                    name = video.author,
                                    url = video.uploaderUrl,
                                    avatar = video.uploaderAvatar,
                                ),
                            )
                        },
                        onMoreClick = { onMoreClick(video) },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
