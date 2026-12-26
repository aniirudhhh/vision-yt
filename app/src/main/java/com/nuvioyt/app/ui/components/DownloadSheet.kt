package com.nuvioyt.app.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvioyt.app.data.DownloadStore
import com.nuvioyt.app.data.QualityOption
import com.nuvioyt.app.data.StreamBundle
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.ui.nuvio.components.NuvioFloatingBottomSheet
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetDivider
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetPageHeader
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadQualitySheet(
    video: VideoItem,
    bundle: StreamBundle?,
    onDismiss: () -> Unit,
) {
    NuvioFloatingBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        DownloadQualitySheetContent(
            video = video,
            bundle = bundle,
            onDismiss = onDismiss,
            onBack = null,
        )
    }
}

@Composable
fun DownloadQualitySheetContent(
    video: VideoItem,
    bundle: StreamBundle?,
    onDismiss: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val palette = MaterialTheme.nuvioPalette
    val completedList by DownloadStore.completed.collectAsState()
    val activeMap by DownloadStore.active.collectAsState()

    val existing = completedList.firstOrNull { it.video.id == video.id }
    val active = activeMap[video.id]
    val durationSec = bundle?.durationSec?.takeIf { it > 0L } ?: video.durationSec
    val qualities = bundle?.qualities.orEmpty()
    val audioSource = qualities.firstOrNull { it.audioUrl != null } ?: qualities.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (onBack != null) {
            NuvioSheetPageHeader(
                title = "Download",
                onBack = onBack,
                modifier = Modifier.padding(horizontal = 0.dp),
            )
        }
        // Header with thumbnail & title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsyncImage(
                    model = video.thumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 72.dp, height = 42.dp)
                        .clip(RoundedCornerShape(NuvioRadius.md))
                        .background(palette.surfaceCard),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = video.author.ifBlank { "Offline download" },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            NuvioSheetDivider(modifier = Modifier.padding(horizontal = 0.dp))

            when {
                active != null && active.error == null -> {
                    val raw = active.progress
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${active.statusText} · ${active.qualityLabel}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = if (raw != null) "${(raw * 100f).toInt()}%" else "…",
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.accent,
                            )
                        }
                        if (raw != null) {
                            val anim by animateFloatAsState(raw, tween(140), label = "dl_prog")
                            LinearProgressIndicator(
                                progress = { anim },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = palette.accent,
                                trackColor = palette.borderDefault,
                                strokeCap = StrokeCap.Round,
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = palette.accent,
                                trackColor = palette.borderDefault,
                                strokeCap = StrokeCap.Round,
                            )
                        }
                        Text(
                            text = "${DownloadStore.formatBytes(active.downloadedBytes)} / ${DownloadStore.formatBytes(active.totalBytes)}" +
                                if (active.bytesPerSec > 0L) " · ${DownloadStore.formatBytes(active.bytesPerSec)}/s" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { DownloadStore.cancelDownload(video.id) },
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                shape = RoundedCornerShape(NuvioRadius.xl),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.overlayHover,
                                    contentColor = palette.textPrimary,
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                            ) {
                                Text("Cancel", style = MaterialTheme.typography.labelLarge)
                            }
                            Button(
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                                shape = RoundedCornerShape(NuvioRadius.xl),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent,
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp),
                            ) {
                                Text("Hide", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                existing != null -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(NuvioRadius.xl),
                        color = palette.surface,
                        border = BorderStroke(0.5.dp, palette.borderSubtle),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(NuvioRadius.lg))
                                    .background(palette.accent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = VisionIcons.Check,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Saved offline",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = palette.textPrimary,
                                )
                                Text(
                                    text = "${existing.qualityLabel} · ${DownloadStore.formatBytes(existing.totalBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = {
                                DownloadStore.deleteDownload(video.id)
                                onDismiss()
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                            shape = RoundedCornerShape(NuvioRadius.xl),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.danger.copy(alpha = 0.18f),
                                contentColor = palette.danger,
                            ),
                        ) {
                            Text("Delete", style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                            shape = RoundedCornerShape(NuvioRadius.xl),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                        ) {
                            Text("Done", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                qualities.isEmpty() -> {
                    Text(
                        text = "Wait for stream info to finish loading before downloading.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }

                else -> {
                    if (active?.error != null) {
                        Text(
                            text = "Previous download failed: ${active.error}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.danger,
                        )
                    }
                    Text(
                        text = "Select quality (saved inside VISION)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.textMuted,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Audio-only option
                        if (audioSource != null) {
                            val est = DownloadStore.estimateAudioBytes(audioSource, durationSec)
                            val audioLabel = if (audioSource.audioDash?.mimeType?.contains("webm") == true) "Opus" else "M4A"
                            DownloadOptionRow(
                                label = "Audio only",
                                badge = audioLabel,
                                sizeText = DownloadStore.formatBytes(est),
                                onClick = {
                                    DownloadStore.enqueueDownload(video, audioSource, audioOnly = true, durationSec = durationSec)
                                },
                            )
                        }

                        // Video qualities (highest to lowest, distinct by height)
                        qualities
                            .distinctBy { it.height }
                            .sortedByDescending { it.height }
                            .forEach { opt: QualityOption ->
                                val est = DownloadStore.estimateBytes(opt, durationSec)
                                DownloadOptionRow(
                                    label = opt.label,
                                    badge = opt.codecHint.ifBlank { if (opt.isAdaptive) "DASH" else "MP4" },
                                    sizeText = DownloadStore.formatBytes(est),
                                    onClick = {
                                        DownloadStore.enqueueDownload(video, opt, audioOnly = false, durationSec = durationSec)
                                    },
                                )
                            }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun DownloadOptionRow(
    label: String,
    badge: String,
    sizeText: String,
    onClick: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NuvioRadius.xl))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(NuvioRadius.xl),
        color = palette.surface,
        border = BorderStroke(0.5.dp, palette.borderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(NuvioRadius.md))
                    .background(palette.accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = VisionIcons.Download,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = palette.textPrimary,
                )
                Text(
                    text = badge,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                )
            }
            Text(
                text = sizeText,
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary,
            )
        }
    }
}
