package com.nuvioyt.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.ui.nuvio.components.NuvioFloatingBottomSheet
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetActionRow
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetDivider
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette

/**
 * YouTube-style video options popup sheet styled as a Nuvio floating bottom sheet,
 * with direct feedback wiring into `LocalTasteEngine`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoOptionsSheet(
    item: VideoItem,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onPlayLast: () -> Unit,
    onSaveToPlaylist: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onInterested: () -> Unit,
    onNotInterested: () -> Unit,
    onDontRecommendChannel: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    val profile by TasteStore.profileFlow.collectAsState()
    val isSaved = profile.saved.any { it.id == item.id }

    NuvioFloatingBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 12.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    model = item.thumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 76.dp, height = 44.dp)
                        .clip(RoundedCornerShape(NuvioRadius.md))
                        .background(palette.surfaceCard),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (item.author.isNotBlank()) {
                        Text(
                            text = item.author,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            NuvioSheetDivider()
            Spacer(Modifier.height(4.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                NuvioSheetActionRow(
                    title = "Play next in queue",
                    icon = VisionIcons.PlayNext,
                    onClick = { onPlayNext(); onDismiss() },
                )
                NuvioSheetActionRow(
                    title = "Play last in queue",
                    icon = VisionIcons.PlayLast,
                    onClick = { onPlayLast(); onDismiss() },
                )
                NuvioSheetActionRow(
                    title = if (isSaved) "Remove from Watch Later" else "Save to Watch Later",
                    icon = if (isSaved) VisionIcons.Check else VisionIcons.History,
                    selected = isSaved,
                    onClick = {
                        TasteStore.toggleSaved(item)
                        onDismiss()
                    },
                )
                NuvioSheetActionRow(
                    title = "Save to playlist",
                    icon = VisionIcons.PlaylistAdd,
                    onClick = { onDismiss(); onSaveToPlaylist() },
                )
                if (!item.isLive) {
                    NuvioSheetActionRow(
                        title = "Download",
                        icon = VisionIcons.Download,
                        onClick = { onDismiss(); onDownload() },
                    )
                }
                NuvioSheetActionRow(
                    title = "Share",
                    icon = VisionIcons.Share,
                    onClick = { onShare(); onDismiss() },
                )

                Spacer(Modifier.height(4.dp))
                NuvioSheetDivider()
                Spacer(Modifier.height(4.dp))

                NuvioSheetActionRow(
                    title = "Interested",
                    subtitle = "Show more videos like this",
                    icon = VisionIcons.ThumbUp,
                    onClick = { onInterested(); onDismiss() },
                )
                NuvioSheetActionRow(
                    title = "Not interested",
                    subtitle = "Hide this video and tune feed",
                    icon = VisionIcons.NotInterested,
                    onClick = { onNotInterested(); onDismiss() },
                )
                if (item.author.isNotBlank()) {
                    NuvioSheetActionRow(
                        title = "Don't recommend channel",
                        subtitle = item.author,
                        icon = VisionIcons.BlockChannel,
                        iconTint = palette.danger,
                        onClick = { onDontRecommendChannel(); onDismiss() },
                    )
                }
            }
        }
    }
}
