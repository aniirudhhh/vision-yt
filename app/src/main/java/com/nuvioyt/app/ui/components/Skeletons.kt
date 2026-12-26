package com.nuvioyt.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette

/**
 * Single shared monochrome shimmer brush for skeleton placeholders.
 * Create once per loading container so sibling placeholders animate in sync
 * on a single InfiniteTransition.
 */
@Composable
fun rememberSkeletonBrush(): Brush {
    val base = MaterialTheme.nuvioPalette.surfaceCard
    val highlight = lerp(base, Color.White, 0.065f)
    val transition = rememberInfiniteTransition(label = "vision_skeleton_shimmer")
    val shift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1200f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1350, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "vision_skeleton_shift",
    )
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(x = shift - 400f, y = shift * 0.25f - 100f),
        end = Offset(x = shift + 200f, y = shift * 0.25f + 200f),
    )
}

/** Matches [VideoFeedCard] dimensions so content drops in without layout shift. */
@Composable
fun SkeletonVideoCard(
    brush: Brush,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(NuvioRadius.lg))
                .background(brush),
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(brush),
            )
            Spacer(Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(brush),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.52f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(brush),
                )
            }
        }
    }
}

/** Matches [VideoListRow] dimensions (used in playlist sheets and compact lists). */
@Composable
fun SkeletonVideoListRow(
    brush: Brush,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(136.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(brush),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(13.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(brush),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.65f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(brush),
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(brush),
            )
        }
    }
}

/** Renders a vertical stack of [SkeletonVideoCard]s sharing a single shimmer clock. */
@Composable
fun SkeletonVideoFeedList(
    count: Int = 3,
    modifier: Modifier = Modifier,
) {
    val brush = rememberSkeletonBrush()
    Column(modifier = modifier.fillMaxWidth()) {
        repeat(count) {
            SkeletonVideoCard(brush = brush)
        }
    }
}

/** Renders a vertical stack of [SkeletonVideoListRow]s sharing a single shimmer clock. */
@Composable
fun SkeletonVideoListRows(
    count: Int = 3,
    modifier: Modifier = Modifier,
) {
    val brush = rememberSkeletonBrush()
    Column(modifier = modifier.fillMaxWidth()) {
        repeat(count) {
            SkeletonVideoListRow(brush = brush)
        }
    }
}

/** Matches the cold-start Home layout (hero banner + chip row + feed cards). */
@Composable
fun SkeletonHomeFeed(
    heroHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.nuvioPalette
    val brush = rememberSkeletonBrush()
    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight)
                .background(brush),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, palette.background),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 26.dp)
                    .width(116.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(brush),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(52.dp, 68.dp, 76.dp, 64.dp, 84.dp).forEach { w ->
                Box(
                    modifier = Modifier
                        .width(w)
                        .height(34.dp)
                        .clip(RoundedCornerShape(NuvioRadius.lg))
                        .background(brush),
                )
            }
        }
        repeat(2) {
            SkeletonVideoCard(brush = brush)
        }
    }
}

/** Matches the Channel screen tabs + videos section below the already-rendered header. */
@Composable
fun SkeletonChannelContent(modifier: Modifier = Modifier) {
    val brush = rememberSkeletonBrush()
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(64.dp, 58.dp, 74.dp, 56.dp).forEach { w ->
                Box(
                    modifier = Modifier
                        .width(w)
                        .height(32.dp)
                        .clip(RoundedCornerShape(NuvioRadius.lg))
                        .background(brush),
                )
            }
        }
        repeat(2) {
            SkeletonVideoCard(brush = brush)
        }
    }
}

/** Matches comment rows inside the portrait Comments panel and landscape Comments sheet. */
@Composable
fun SkeletonCommentList(
    count: Int = 5,
    modifier: Modifier = Modifier,
) {
    val brush = rememberSkeletonBrush()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        val widths = listOf(0.92f, 0.78f, 0.86f, 0.68f, 0.82f)
        repeat(count) { idx ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(brush),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.38f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(brush),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(widths[idx % widths.size])
                            .height(12.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(brush),
                    )
                    if (idx % 2 == 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.56f)
                                .height(12.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(brush),
                        )
                    }
                }
            }
        }
    }
}

/** Matches staggered bold lines inside the headerless [SyncedLyricsPanel]. */
@Composable
fun SkeletonLyricsBlock(modifier: Modifier = Modifier) {
    val brush = rememberSkeletonBrush()
    val fractions = listOf(0.72f, 0.56f, 0.84f, 0.48f, 0.78f, 0.62f, 0.70f, 0.44f)
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        fractions.forEach { f ->
            Box(
                modifier = Modifier
                    .fillMaxWidth(f)
                    .height(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush),
            )
        }
    }
}

/** Compact multi-line skeleton for video description text loading. */
@Composable
fun SkeletonDescriptionBlock(modifier: Modifier = Modifier) {
    val brush = rememberSkeletonBrush()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        listOf(0.95f, 0.88f, 0.72f, 0.82f, 0.46f).forEach { f ->
            Box(
                modifier = Modifier
                    .fillMaxWidth(f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(brush),
            )
        }
    }
}
