package com.nuvioyt.app.ui.screens

import com.nuvioyt.app.ui.components.VisionIcons

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

internal val NuvioPlayerAccent: Color
    @Composable
    get() = MaterialTheme.nuvioPalette.accent
internal val NuvioPlayerAccentBrush: Brush
    @Composable
    get() = Brush.horizontalGradient(
        colors = listOf(MaterialTheme.nuvioPalette.accent, MaterialTheme.nuvioPalette.accentStrong),
    )
internal val NuvioPlayerAccentVerticalBrush: Brush
    @Composable
    get() = Brush.verticalGradient(
        colors = listOf(MaterialTheme.nuvioPalette.accent, MaterialTheme.nuvioPalette.accentStrong),
    )

internal enum class NuvioResizeMode(val label: String) {
    Fit("Fit"),
    Fill("Fill"),
    Zoom("Zoom");

    fun next(): NuvioResizeMode = when (this) {
        Fit -> Fill
        Fill -> Zoom
        Zoom -> Fit
    }
}

internal sealed class NuvioGestureFeedback {
    data class Brightness(val level: Float) : NuvioGestureFeedback()
    data class Volume(val level: Float) : NuvioGestureFeedback()
    data class TextFeedback(
        val message: String,
        val secondary: String? = null,
        val secondaryColor: Color = Color.White,
    ) : NuvioGestureFeedback()
}

internal fun formatPlayerTime(positionMs: Long): String {
    val totalSeconds = (positionMs / 1000L).coerceAtLeast(0L)
    val seconds = totalSeconds % 60
    val minutes = (totalSeconds / 60) % 60
    val hours = totalSeconds / 3600
    return if (hours > 0) {
        "${hours}:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    } else {
        "${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
    }
}

internal fun formatPlayerRuntime(
    positionMs: Long,
    durationMs: Long,
    showRemaining: Boolean,
): String = if (showRemaining && durationMs > 0L) {
    val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)
    "−${formatPlayerTime(remainingMs)}"
} else if (durationMs > 0L) {
    "${formatPlayerTime(positionMs)} / ${formatPlayerTime(durationMs)}"
} else {
    formatPlayerTime(positionMs)
}

internal fun formatSpeedLabel(speed: Float): String {
    val normalized = speed.toString().trimEnd('0').trimEnd('.')
    return "${normalized}x"
}

internal fun formatSeekDelta(deltaMs: Long): String {
    val totalSec = (abs(deltaMs) / 1000L)
    val sign = if (deltaMs >= 0L) "+" else "−"
    return if (totalSec >= 60L) {
        val m = totalSec / 60L
        val s = totalSec % 60L
        "$sign${m}m ${s}s"
    } else {
        "$sign${totalSec}s"
    }
}

/**
 * Exact NuvioMobile modern player chrome (PlayerControlsShell + PlayerToolbar + CenterControls
 * + PlayerTimelineDetails + PlayerTimeline + PlayerControlActions).
 */
@Composable
internal fun NuvioPlayerControlsShell(
    title: String,
    subtitle: String,
    qualityBadge: String?,
    isLive: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    displayedPositionMs: Long,
    durationMs: Long,
    bufferedPositionMs: Long,
    playbackSpeed: Float,
    resizeMode: NuvioResizeMode,
    isLocked: Boolean,
    isSaved: Boolean,
    isDownloaded: Boolean = false,
    isFullscreen: Boolean,
    hasNext: Boolean,
    showRemainingTime: Boolean,
    showControls: Boolean,
    onInteraction: () -> Unit,
    onBack: () -> Unit,
    onLockToggle: () -> Unit,
    onTogglePlayback: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit,
    onSkipPrevious: () -> Unit = onSeekBack,
    onSkipNext: () -> Unit,
    onSettingsClick: (() -> Unit)? = null,
    onQualityClick: () -> Unit,
    onSpeedClick: () -> Unit,
    onDownloadClick: (() -> Unit)? = null,
    onResizeClick: () -> Unit,
    onQueueClick: () -> Unit,
    onSaveClick: () -> Unit,
    onFullscreenToggle: () -> Unit,
    onRuntimeClick: () -> Unit,
    onScrubChange: (Long) -> Unit,
    onScrubFinished: (Long) -> Unit,
    showTimeline: Boolean = true,
    horizontalPadding: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = showControls,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(220)),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Top gradient scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isFullscreen) 140.dp else 72.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent),
                        ),
                    ),
            )

            // Bottom gradient scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isFullscreen) 240.dp else 130.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.84f)),
                        ),
                    ),
            )

            // Minimal top toolbar (exact Nuvio modern toolbar: back on left in portrait, lock + close/back on right)
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (isFullscreen) horizontalPadding else 6.dp,
                        vertical = if (isFullscreen) 10.dp else 2.dp,
                    ),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isFullscreen) {
                    IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = VisionIcons.ChevronDown,
                            contentDescription = "Minimize player",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                if (isFullscreen) {
                    IconButton(
                        onClick = {
                            onInteraction()
                            onLockToggle()
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = if (isLocked) VisionIcons.Lock else VisionIcons.Unlock,
                            contentDescription = if (isLocked) "Unlock controls" else "Lock controls",
                            tint = if (isLocked) NuvioPlayerAccent else Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    if (onSettingsClick != null) {
                        IconButton(
                            onClick = {
                                onInteraction()
                                onSettingsClick()
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = VisionIcons.Settings,
                                contentDescription = "Player settings",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = VisionIcons.ArrowBack,
                            contentDescription = "Exit fullscreen",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                } else {
                    IconButton(
                        onClick = {
                            onInteraction()
                            onLockToggle()
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = if (isLocked) VisionIcons.Lock else VisionIcons.Unlock,
                            contentDescription = if (isLocked) "Unlock controls" else "Lock controls",
                            tint = if (isLocked) NuvioPlayerAccent else Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    if (onSettingsClick != null) {
                        IconButton(
                            onClick = {
                                onInteraction()
                                onSettingsClick()
                            },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                imageVector = VisionIcons.Settings,
                                contentDescription = "Player settings",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Center controls: Previous, Play/Pause (or buffering spinner), Next (double-tap sides still seeks ±10s)
            val centerGap = if (isFullscreen) 56.dp else 40.dp
            val playIconSize = if (isFullscreen) 46.dp else 36.dp
            val sideIconSize = if (isFullscreen) 32.dp else 26.dp
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = if (isFullscreen) 24.dp else 6.dp),
                horizontalArrangement = Arrangement.spacedBy(centerGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            onInteraction()
                            onSkipPrevious()
                        }
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = VisionIcons.Previous,
                        contentDescription = "Previous video",
                        tint = Color.White,
                        modifier = Modifier.size(sideIconSize),
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            onInteraction()
                            onTogglePlayback()
                        }
                        .padding(12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            color = NuvioPlayerAccent,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(playIconSize - 4.dp),
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) VisionIcons.Pause else VisionIcons.Play,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(playIconSize),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            onInteraction()
                            onSkipNext()
                        }
                        .padding(10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = VisionIcons.Next,
                        contentDescription = "Next video",
                        tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.4f),
                        modifier = Modifier.size(sideIconSize),
                    )
                }
            }

            // Bottom stack: Details (in fullscreen), sleek accent timeline, action icon row + runtime
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = horizontalPadding,
                        end = horizontalPadding,
                        bottom = if (isFullscreen) 12.dp else if (showTimeline) 4.dp else 8.dp,
                    ),
            ) {
                if (isFullscreen) {
                    Column(modifier = Modifier.padding(horizontal = 2.dp)) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (qualityBadge != null || isLive) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isLive) Color(0xFFDC2626) else Color.White.copy(alpha = 0.16f))
                                        .border(
                                            1.dp,
                                            if (isLive) Color.Transparent else Color.White.copy(alpha = 0.22f),
                                            RoundedCornerShape(6.dp),
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = if (isLive) "LIVE" else qualityBadge.orEmpty(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            Text(
                                text = subtitle,
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                }

                // Exact Nuvio sleek accent timeline (6dp -> 10dp on drag, no thumb)
                if (showTimeline && !isLive) {
                    NuvioPlayerTimeline(
                        displayedPositionMs = displayedPositionMs,
                        durationMs = durationMs,
                        bufferedPositionMs = bufferedPositionMs,
                        onScrubChange = onScrubChange,
                        onScrubFinished = {
                            onInteraction()
                            onScrubFinished(it)
                        },
                    )
                }

                // Bottom action row (left scrollable icons, right clickable runtime)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val scrollState = rememberScrollState()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .offset(x = (-10).dp)
                                .horizontalScroll(scrollState),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (hasNext) {
                                NuvioPlayerActionIcon(
                                    icon = VisionIcons.Next,
                                    description = "Next track",
                                    iconSize = if (isFullscreen) 32.dp else 26.dp,
                                    buttonSize = if (isFullscreen) 46.dp else 40.dp,
                                    onClick = {
                                        onInteraction()
                                        onSkipNext()
                                    },
                                )
                            }
                            NuvioPlayerActionIcon(
                                icon = VisionIcons.Quality,
                                description = "Quality",
                                iconSize = 22.dp,
                                buttonSize = if (isFullscreen) 46.dp else 40.dp,
                                onClick = {
                                    onInteraction()
                                    onQualityClick()
                                },
                            )
                            NuvioPlayerActionIcon(
                                icon = VisionIcons.Speed,
                                description = "Speed ${formatSpeedLabel(playbackSpeed)}",
                                iconSize = 22.dp,
                                buttonSize = if (isFullscreen) 46.dp else 40.dp,
                                tint = if (playbackSpeed != 1f) NuvioPlayerAccent else Color.White,
                                onClick = {
                                    onInteraction()
                                    onSpeedClick()
                                },
                            )
                            if (onDownloadClick != null && !isLive) {
                                NuvioPlayerActionIcon(
                                    icon = if (isDownloaded) VisionIcons.Check else VisionIcons.Download,
                                    description = if (isDownloaded) "Downloaded" else "Download",
                                    iconSize = 21.dp,
                                    buttonSize = if (isFullscreen) 46.dp else 40.dp,
                                    tint = if (isDownloaded) NuvioPlayerAccent else Color.White,
                                    onClick = {
                                        onInteraction()
                                        onDownloadClick()
                                    },
                                )
                            }
                            if (isFullscreen) {
                                NuvioPlayerActionIcon(
                                    icon = VisionIcons.AspectRatio,
                                    description = "Aspect ratio ${resizeMode.label}",
                                    iconSize = 22.dp,
                                    buttonSize = 46.dp,
                                    onClick = {
                                        onInteraction()
                                        onResizeClick()
                                    },
                                )
                                NuvioPlayerActionIcon(
                                    icon = VisionIcons.Playlist,
                                    description = "Up Next Queue",
                                    iconSize = 26.dp,
                                    buttonSize = 46.dp,
                                    onClick = {
                                        onInteraction()
                                        onQueueClick()
                                    },
                                )
                                NuvioPlayerActionIcon(
                                    icon = if (isSaved) VisionIcons.Heart else VisionIcons.Heart,
                                    description = if (isSaved) "Saved" else "Save",
                                    iconSize = 21.dp,
                                    buttonSize = 46.dp,
                                    tint = if (isSaved) NuvioPlayerAccent else Color.White,
                                    onClick = {
                                        onInteraction()
                                        onSaveClick()
                                    },
                                )
                            }
                        }

                        // Clickable runtime toggle (elapsed / duration <-> -remaining)
                        Box(
                            modifier = Modifier
                                .height(if (isFullscreen) 44.dp else 38.dp)
                                .widthIn(min = 44.dp)
                                .clickable(
                                    role = Role.Button,
                                    onClick = {
                                        onRuntimeClick()
                                        onInteraction()
                                    },
                                ),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            Text(
                                text = if (isLive) "LIVE" else formatPlayerRuntime(displayedPositionMs, durationMs, showRemainingTime),
                                color = Color.White.copy(alpha = 0.92f),
                                fontSize = if (isFullscreen) 13.sp else 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                            )
                        }

                        // Fullscreen rotate toggle button
                        NuvioPlayerActionIcon(
                            icon = if (isFullscreen) VisionIcons.FullscreenExit else VisionIcons.Fullscreen,
                            description = if (isFullscreen) "Exit fullscreen" else "Fullscreen",
                            iconSize = if (isFullscreen) 26.dp else 24.dp,
                            buttonSize = if (isFullscreen) 42.dp else 36.dp,
                            onClick = {
                                onInteraction()
                                onFullscreenToggle()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NuvioPlayerActionIcon(
    icon: ImageVector,
    description: String,
    iconSize: Dp,
    buttonSize: Dp,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick, modifier = Modifier.size(buttonSize)) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Exact NuvioMobile PlayerTimeline: flat sleek bar with no thumb, animates 6dp -> 10dp on drag,
 * buffered region + gradient active fill.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NuvioPlayerTimeline(
    displayedPositionMs: Long,
    durationMs: Long,
    bufferedPositionMs: Long,
    onScrubChange: (Long) -> Unit,
    onScrubFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val safeDuration = durationMs.coerceAtLeast(0L)
    val rangeEnd = safeDuration.coerceAtLeast(1L).toFloat()
    val bufferedFraction = (bufferedPositionMs.toFloat() / rangeEnd).coerceIn(0f, 1f)
    var scrubPosition by remember { mutableStateOf<Long?>(null) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isDragged by interactionSource.collectIsDraggedAsState()
    val isInteracting = enabled && safeDuration > 0L && (isPressed || isDragged)
    val trackThickness by animateDpAsState(
        targetValue = if (isInteracting) 10.dp else 5.dp,
        animationSpec = tween(durationMillis = if (isInteracting) 140 else 180),
        label = "nuvioTimelineThickness",
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        val currentValue = displayedPositionMs.coerceIn(0L, safeDuration).toFloat()
        val accent = NuvioPlayerAccent
        val accentBrush = NuvioPlayerAccentBrush
        Slider(
            value = currentValue,
            valueRange = 0f..rangeEnd,
            onValueChange = { value ->
                val pos = value.toLong().coerceIn(0L, safeDuration)
                scrubPosition = pos
                onScrubChange(pos)
            },
            onValueChangeFinished = {
                onScrubFinished((scrubPosition ?: displayedPositionMs).coerceIn(0L, safeDuration))
                scrubPosition = null
            },
            enabled = enabled && safeDuration > 0L,
            interactionSource = interactionSource,
            thumb = {},
            track = { state ->
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .drawBehind {
                            val trackHeight = trackThickness.toPx()
                            val trackOrigin = Offset(0f, 28.dp.toPx() - trackHeight / 2f)
                            val radius = CornerRadius(trackHeight / 2f)
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.28f),
                                topLeft = trackOrigin,
                                size = Size(size.width, trackHeight),
                                cornerRadius = radius,
                            )
                            drawRoundRect(
                                color = accent.copy(alpha = 0.36f),
                                topLeft = trackOrigin,
                                size = Size(size.width * bufferedFraction, trackHeight),
                                cornerRadius = radius,
                            )
                            val progress = (state.value / rangeEnd).coerceIn(0f, 1f)
                            if (progress > 0f) {
                                drawRoundRect(
                                    brush = accentBrush,
                                    topLeft = trackOrigin,
                                    size = Size(size.width * progress, trackHeight),
                                    cornerRadius = radius,
                                )
                            }
                        },
                )
            },
            modifier = modifier
                .fillMaxWidth()
                .height(22.dp)
                .wrapContentHeight(Alignment.Bottom, unbounded = true)
                .requiredHeight(40.dp)
                .semantics { contentDescription = "Seek position" },
        )
    }
}

/**
 * Exact NuvioMobile LockedPlayerOverlay: centered lock icon + "Tap to unlock" + disabled timeline.
 */
@Composable
internal fun NuvioLockedPlayerOverlay(
    displayedPositionMs: Long,
    durationMs: Long,
    bufferedPositionMs: Long,
    showRemainingTime: Boolean,
    showOverlay: Boolean,
    horizontalPadding: Dp = 20.dp,
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = showOverlay,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(220)),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f)),
                        ),
                    ),
            )
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.56f))
                        .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                        .clickable(onClick = onUnlock),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = VisionIcons.Lock,
                        contentDescription = "Unlock controls",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Tap to unlock",
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = 14.dp),
            ) {
                NuvioPlayerTimeline(
                    displayedPositionMs = displayedPositionMs,
                    durationMs = durationMs,
                    bufferedPositionMs = bufferedPositionMs,
                    onScrubChange = {},
                    onScrubFinished = {},
                    enabled = false,
                )
                Text(
                    text = formatPlayerRuntime(displayedPositionMs, durationMs, showRemainingTime),
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 12.5.sp,
                    modifier = Modifier.align(Alignment.End),
                )
            }
        }
    }
}

/**
 * Exact NuvioMobile PlayerGestureOverlay:
 * - Left vertical bar: Brightness (6dp wide, accent fill, % above)
 * - Right vertical bar: Volume (6dp wide, accent fill, % above)
 * - Top center: Seek preview / double-tap delta / hold-for-2x text with shadow
 */
@Composable
internal fun NuvioPlayerGestureOverlay(
    feedback: NuvioGestureFeedback?,
    horizontalPadding: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = feedback != null,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(180)),
        modifier = modifier.fillMaxSize(),
    ) {
        if (feedback == null) return@AnimatedVisibility
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                when (feedback) {
                    is NuvioGestureFeedback.Brightness, is NuvioGestureFeedback.Volume -> {
                        val isBrightness = feedback is NuvioGestureFeedback.Brightness
                        val level = (if (feedback is NuvioGestureFeedback.Brightness) feedback.level else (feedback as NuvioGestureFeedback.Volume).level)
                            .coerceIn(0f, 1f)
                        val animatedLevel by animateFloatAsState(level, tween(70), label = "nuvioGestureLevel")
                        val trackHeight = minOf(maxHeight / 3f, 108.dp)
                        val percent = (level * 100f).roundToInt()
                        val shadow = Shadow(Color.Black.copy(alpha = 0.85f), blurRadius = 8f)
                        Column(
                            modifier = Modifier
                                .align(if (isBrightness) Alignment.CenterStart else Alignment.CenterEnd)
                                .padding(horizontal = horizontalPadding + 10.dp)
                                .width(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = percent.toString(),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = androidx.compose.ui.text.TextStyle(shadow = shadow),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.wrapContentWidth(unbounded = true),
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .semantics {
                                        contentDescription = if (isBrightness) "Brightness" else "Volume"
                                        progressBarRangeInfo = ProgressBarRangeInfo(level, 0f..1f)
                                    }
                                    .width(6.dp)
                                    .height(trackHeight)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color.White.copy(alpha = 0.28f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .fillMaxHeight(animatedLevel)
                                        .background(NuvioPlayerAccentVerticalBrush),
                                )
                            }
                        }
                    }

                    is NuvioGestureFeedback.TextFeedback -> {
                        val shadow = Shadow(Color.Black.copy(alpha = 0.85f), blurRadius = 8f)
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 28.dp, start = 16.dp, end = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = feedback.message,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                style = androidx.compose.ui.text.TextStyle(shadow = shadow),
                            )
                            if (feedback.secondary != null) {
                                Text(
                                    text = feedback.secondary,
                                    color = feedback.secondaryColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = androidx.compose.ui.text.TextStyle(shadow = shadow),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
