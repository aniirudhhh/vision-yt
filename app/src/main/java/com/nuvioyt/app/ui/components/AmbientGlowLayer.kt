package com.nuvioyt.app.ui.components

import android.graphics.Bitmap
import android.view.TextureView
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.max
import kotlin.math.min

private const val SAMPLE_W = 32
private const val SAMPLE_H = 18
private const val SAMPLE_INTERVAL_MS = 800L
private const val COLOR_GLIDE_MS = 1450

private data class EdgePalette(
    val topLeft: Color = Color.Transparent,
    val topCenter: Color = Color.Transparent,
    val topRight: Color = Color.Transparent,
    val bottomLeft: Color = Color.Transparent,
    val bottomCenter: Color = Color.Transparent,
    val bottomRight: Color = Color.Transparent,
)

/**
 * Calm, YouTube-style bias-lighting Ambient Mode:
 * - Samples a tiny 32×18 frame from the live TextureView every ~800ms while playing
 *   (and once on video change/pause) — zero per-frame video shapes or rapid flashing.
 * - Averages 6 edge color zones (top/bottom × left/center/right) and gently glides them
 *   over 1.45s so scene cuts melt into a slow atmospheric aura.
 * - Hugs tightly around the video's top (status bar) and bottom (~115dp) edges, fading
 *   cleanly into AMOLED background before the related feed.
 */
@Composable
fun AmbientGlowLayer(
    videoId: String,
    thumbnailUrl: String,
    playerView: PlayerView?,
    isPlaying: Boolean,
    statusTop: Dp,
    videoHeight: Dp,
    backgroundColor: Color,
    alphaProvider: () -> Float,
    modifier: Modifier = Modifier,
) {
    val bottomGlowHeight = 118.dp
    val totalHeight = statusTop + videoHeight + bottomGlowHeight
    val density = LocalDensity.current
    val videoTopPx = with(density) { statusTop.toPx() }
    val videoBottomPx = with(density) { (statusTop + videoHeight).toPx() }

    val sampleBitmap = remember {
        Bitmap.createBitmap(SAMPLE_W, SAMPLE_H, Bitmap.Config.ARGB_8888)
    }
    var targetEdges by remember(videoId) { mutableStateOf(EdgePalette()) }
    var hasColor by remember(videoId) { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (!sampleBitmap.isRecycled) sampleBitmap.recycle()
        }
    }

    // Slow calm polling — zero wasted CPU/GPU and zero frantic flickering
    LaunchedEffect(videoId, isPlaying, playerView) {
        val pv = playerView ?: return@LaunchedEffect

        fun sampleOnce() {
            val tv = pv.videoSurfaceView as? TextureView ?: return
            if (!tv.isAvailable || tv.width <= 0 || tv.height <= 0 || sampleBitmap.isRecycled) return
            val copied = runCatching {
                tv.getBitmap(sampleBitmap)
                true
            }.getOrDefault(false)
            if (!copied) return
            val extracted = extractEdgePalette(sampleBitmap) ?: return
            targetEdges = extracted
            hasColor = true
        }

        if (!hasColor) {
            delay(180L)
        }
        sampleOnce()

        if (isPlaying) {
            while (isActive) {
                delay(SAMPLE_INTERVAL_MS)
                sampleOnce()
            }
        }
    }

    val glideSpec = remember { tween<Color>(durationMillis = COLOR_GLIDE_MS, easing = FastOutSlowInEasing) }
    val tl by animateColorAsState(targetEdges.topLeft, glideSpec, label = "amb_tl")
    val tc by animateColorAsState(targetEdges.topCenter, glideSpec, label = "amb_tc")
    val tr by animateColorAsState(targetEdges.topRight, glideSpec, label = "amb_tr")
    val bl by animateColorAsState(targetEdges.bottomLeft, glideSpec, label = "amb_bl")
    val bc by animateColorAsState(targetEdges.bottomCenter, glideSpec, label = "amb_bc")
    val br by animateColorAsState(targetEdges.bottomRight, glideSpec, label = "amb_br")

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeight)
            .clipToBounds()
            .graphicsLayer { alpha = alphaProvider().coerceIn(0f, 1f) },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val topY = videoTopPx.coerceIn(0f, h)
            val botY = videoBottomPx.coerceIn(topY, h)
            val topRadiusX = w * 0.48f
            val bottomRadiusX = w * 0.50f
            val bottomRadiusY = (h - botY).coerceAtLeast(1f) * 1.15f
            val topRadiusY = (topY + 40f).coerceAtLeast(60f)

            // Soft overlapping top-edge aura (status bar behind video top — balanced for overlapping circles)
            listOf(
                Offset(w * 0.14f, topY) to tl,
                Offset(w * 0.50f, topY) to tc,
                Offset(w * 0.86f, topY) to tr,
            ).forEach { (center, col) ->
                if (col.alpha > 0.01f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(col.copy(alpha = 0.34f), Color.Transparent),
                            center = center,
                            radius = max(topRadiusX, topRadiusY),
                        ),
                    )
                }
            }

            // Soft overlapping bottom-edge aura (hugs closely around video bottom)
            listOf(
                Offset(w * 0.14f, botY) to bl,
                Offset(w * 0.50f, botY) to bc,
                Offset(w * 0.86f, botY) to br,
            ).forEach { (center, col) ->
                if (col.alpha > 0.01f) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(col.copy(alpha = 0.56f), col.copy(alpha = 0.22f), Color.Transparent),
                            center = center,
                            radius = max(bottomRadiusX, bottomRadiusY),
                        ),
                    )
                }
            }
        }

        // Balanced vertical mask so top status bar and bottom edge glow match evenly
        val bottomEdgeStop = ((statusTop + videoHeight) / totalHeight).coerceIn(0.3f, 0.85f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to backgroundColor.copy(alpha = 0.38f),
                        (bottomEdgeStop - 0.04f).coerceAtLeast(0.1f) to Color.Transparent,
                        bottomEdgeStop to Color.Transparent,
                        (bottomEdgeStop + 0.14f).coerceAtMost(0.95f) to backgroundColor.copy(alpha = 0.28f),
                        1f to backgroundColor,
                    ),
                ),
        )
    }
}

/** Extracts 6 averaged edge zone colors with subtle saturation lift and white-glare clamping. */
private fun extractEdgePalette(bitmap: Bitmap): EdgePalette? {
    val topYStart = 0
    val topYEnd = 5 // top ~28%
    val botYStart = 12 // bottom ~33%
    val botYEnd = SAMPLE_H

    fun avgZone(xStart: Int, xEnd: Int, yStart: Int, yEnd: Int): Triple<Float, Float, Float> {
        var rSum = 0f
        var gSum = 0f
        var bSum = 0f
        var count = 0
        for (y in yStart until yEnd) {
            for (x in xStart until xEnd) {
                val c = bitmap.getPixel(x, y)
                rSum += ((c shr 16) and 0xFF) / 255f
                gSum += ((c shr 8) and 0xFF) / 255f
                bSum += (c and 0xFF) / 255f
                count++
            }
        }
        return if (count > 0) Triple(rSum / count, gSum / count, bSum / count) else Triple(0f, 0f, 0f)
    }

    val tlRaw = avgZone(0, 11, topYStart, topYEnd)
    val tcRaw = avgZone(10, 22, topYStart, topYEnd)
    val trRaw = avgZone(21, SAMPLE_W, topYStart, topYEnd)
    val blRaw = avgZone(0, 11, botYStart, botYEnd)
    val bcRaw = avgZone(10, 22, botYStart, botYEnd)
    val brRaw = avgZone(21, SAMPLE_W, botYStart, botYEnd)

    // Ignore completely black intro/transition frames so glow stays calm instead of flashing dark
    val overallAvg = listOf(tlRaw, tcRaw, trRaw, blRaw, bcRaw, brRaw)
        .map { (it.first + it.second + it.third) / 3f }
        .average()
    if (overallAvg < 0.03) return null

    fun boostEdgeColor(rgb: Triple<Float, Float, Float>): Color {
        val (r0, g0, b0) = rgb
        val luma = 0.2126f * r0 + 0.7152f * g0 + 0.0722f * b0
        // Moderate saturation lift so color reads warmly against AMOLED black without neon glare
        val sat = 1.42f
        var r = luma + (r0 - luma) * sat
        var g = luma + (g0 - luma) * sat
        var b = luma + (b0 - luma) * sat
        // Gentle cap on very bright white frames so it stays cinematic and never blinds
        val peak = max(r, max(g, b))
        if (peak > 0.78f) {
            val scale = 0.78f / peak
            r *= scale
            g *= scale
            b *= scale
        }
        return Color(
            red = min(1f, max(0f, r)),
            green = min(1f, max(0f, g)),
            blue = min(1f, max(0f, b)),
            alpha = 1f,
        )
    }

    return EdgePalette(
        topLeft = boostEdgeColor(tlRaw),
        topCenter = boostEdgeColor(tcRaw),
        topRight = boostEdgeColor(trRaw),
        bottomLeft = boostEdgeColor(blRaw),
        bottomCenter = boostEdgeColor(bcRaw),
        bottomRight = boostEdgeColor(brRaw),
    )
}
