package com.nuvioyt.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.nuvioyt.app.data.AppSettingsStore
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.data.formatDuration
import com.nuvioyt.app.data.formatViews
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette

@Composable
fun VideoFeedCard(
    item: VideoItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onChannelClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    durationOverride: String? = null,
    previewOverlay: (@Composable () -> Unit)? = null,
) {
    val palette = MaterialTheme.nuvioPalette
    val settings by AppSettingsStore.state.collectAsState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(NuvioRadius.lg))
                .background(palette.surface),
        ) {
            val candidates = remember(item.id, item.thumbnail) {
                if (item.id.length == 11) {
                    listOf(
                        "https://i.ytimg.com/vi/${item.id}/maxresdefault.jpg",
                        "https://i.ytimg.com/vi/${item.id}/sddefault.jpg",
                        item.thumbnail,
                    ).distinct()
                } else {
                    listOf(item.thumbnail)
                }
            }
            var candidateIdx by remember(candidates) { mutableIntStateOf(0) }
            val activeThumb = candidates.getOrElse(candidateIdx) { item.thumbnail }
            AsyncImage(
                model = activeThumb,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                onError = {
                    if (candidateIdx < candidates.lastIndex) {
                        candidateIdx++
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
            if (previewOverlay != null) {
                previewOverlay()
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(NuvioRadius.sm))
                    .background(Color.Black.copy(alpha = 0.78f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = when {
                        item.isLive -> "LIVE"
                        !durationOverride.isNullOrBlank() -> durationOverride
                        else -> formatDuration(item.durationSec)
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                    color = if (item.isLive) palette.danger else Color.White,
                )
            }
            val savedMs = TasteStore.getSavedPosition(item.id)
            if (!item.isLive && item.durationSec > 0L && savedMs >= 5_000L) {
                val frac = (savedMs.toFloat() / (item.durationSec * 1000f)).coerceIn(0.03f, 1f)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(Color.White.copy(alpha = 0.25f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(3.dp)
                            .background(palette.accent),
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            if (settings.showChannelAvatars && item.uploaderAvatar.isNotBlank()) {
                AsyncImage(
                    model = item.uploaderAvatar,
                    contentDescription = item.author,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceCard)
                        .then(if (onChannelClick != null) Modifier.clickable(onClick = onChannelClick) else Modifier),
                )
                Spacer(Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 20.sp,
                    ),
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = listOf(
                    item.author,
                    formatViews(item.views),
                    item.uploadedText,
                ).filter { it.isNotBlank() }.joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (onChannelClick != null) Modifier.clickable(onClick = onChannelClick) else Modifier,
                    )
                }
            }
            if (onMoreClick != null) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onMoreClick),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = VisionIcons.MoreVertical,
                        contentDescription = "More options",
                        tint = palette.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

/** Compact horizontal list row used in Library (easy scanning instead of huge full-width cards). */
@Composable
fun VideoListRow(
    item: VideoItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onChannelClick: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
) {
    val palette = MaterialTheme.nuvioPalette
    val candidates = remember(item.id, item.thumbnail) {
        if (item.id.length == 11) {
            listOf(
                "https://i.ytimg.com/vi/${item.id}/maxresdefault.jpg",
                "https://i.ytimg.com/vi/${item.id}/sddefault.jpg",
                item.thumbnail,
            ).distinct()
        } else {
            listOf(item.thumbnail)
        }
    }
    var candidateIdx by remember(candidates) { mutableIntStateOf(0) }
    val activeThumb = candidates.getOrElse(candidateIdx) { item.thumbnail }

    Row(
        modifier = modifier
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
                .background(palette.surface),
        ) {
            AsyncImage(
                model = activeThumb,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                onError = {
                    if (candidateIdx < candidates.lastIndex) candidateIdx++
                },
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.Black.copy(alpha = 0.80f))
                    .padding(horizontal = 5.dp, vertical = 1.dp),
            ) {
                Text(
                    text = if (item.isLive) "LIVE" else formatDuration(item.durationSec),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                    color = if (item.isLive) palette.danger else Color.White,
                )
            }
            val savedRowMs = TasteStore.getSavedPosition(item.id)
            if (!item.isLive && item.durationSec > 0L && savedRowMs >= 5_000L) {
                val frac = (savedRowMs.toFloat() / (item.durationSec * 1000f)).coerceIn(0.04f, 1f)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(Color.White.copy(alpha = 0.25f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac)
                            .height(2.5.dp)
                            .background(palette.accent),
                    )
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.sp,
                ),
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
                    modifier = if (onChannelClick != null) Modifier.clickable(onClick = onChannelClick) else Modifier,
                )
            }
            val meta = listOf(formatViews(item.views), item.uploadedText)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = palette.textMuted.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onMoreClick != null) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onMoreClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = VisionIcons.MoreVertical,
                    contentDescription = "More options",
                    tint = palette.textMuted,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}
