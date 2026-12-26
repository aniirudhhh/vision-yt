package com.nuvioyt.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.ui.nuvio.components.NuvioFloatingBottomSheet
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetDivider
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetPageHeader
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette

/** Nuvio floating sheet to save a video into one or more local playlists (or create a new one). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaveToPlaylistSheet(
    video: VideoItem,
    onDismiss: () -> Unit,
) {
    NuvioFloatingBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        SaveToPlaylistSheetContent(
            video = video,
            onDismiss = onDismiss,
            onBack = null,
        )
    }
}

@Composable
fun SaveToPlaylistSheetContent(
    video: VideoItem,
    onDismiss: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val palette = MaterialTheme.nuvioPalette
    val profile by TasteStore.profileFlow.collectAsState()
    var creating by remember { mutableStateOf(profile.playlists.isEmpty()) }
    var newName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) {
            NuvioSheetPageHeader(
                title = "Save to playlist",
                onBack = onBack,
                modifier = Modifier.padding(horizontal = 0.dp),
                trailing = {
                    if (!creating) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { creating = true },
                            shape = RoundedCornerShape(999.dp),
                            color = palette.surface,
                            border = BorderStroke(0.5.dp, palette.borderStrong),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = VisionIcons.Plus,
                                    contentDescription = null,
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "New",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary,
                                )
                            }
                        }
                    }
                },
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Save to playlist",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                if (!creating) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable { creating = true },
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surface,
                        border = BorderStroke(0.5.dp, palette.borderStrong),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = VisionIcons.Plus,
                                contentDescription = null,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "New",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textPrimary,
                            )
                        }
                    }
                }
            }
        }

            if (creating) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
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
                        onClick = {
                            if (profile.playlists.isEmpty()) onDismiss() else creating = false
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        shape = RoundedCornerShape(NuvioRadius.xl),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.overlayHover,
                            contentColor = palette.textPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = {
                            if (TasteStore.createPlaylist(newName, initialVideo = video) != null) {
                                newName = ""
                                creating = false
                            }
                        },
                        enabled = newName.trim().isNotEmpty(),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                        shape = RoundedCornerShape(NuvioRadius.xl),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Text("Create & add", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (profile.playlists.isNotEmpty()) {
                NuvioSheetDivider(modifier = Modifier.padding(horizontal = 0.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(profile.playlists, key = { it.id }) { pl ->
                        val contains = pl.videos.any { it.id == video.id }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(NuvioRadius.xl))
                                .clickable { TasteStore.toggleVideoInPlaylist(pl.id, video) },
                            shape = RoundedCornerShape(NuvioRadius.xl),
                            color = if (contains) palette.overlaySelected else palette.surface,
                            border = BorderStroke(
                                0.75.dp,
                                if (contains) palette.borderSelected else palette.borderSubtle,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(NuvioRadius.md))
                                        .background(
                                            if (contains) palette.accent.copy(alpha = 0.18f) else palette.surfaceCard,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (contains) VisionIcons.Check else VisionIcons.Playlist,
                                        contentDescription = null,
                                        tint = if (contains) palette.accent else palette.textMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pl.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${pl.videos.size} video(s)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(2.dp))
    }
}
