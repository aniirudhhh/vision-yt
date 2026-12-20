package com.nuvioyt.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiParticle(
    val angleRad: Float,
    val speed: Float,
    val radius: Float,
    val isRect: Boolean,
    val color: Color,
    val spinDeg: Float,
)

/**
 * Crisp lightweight radial confetti burst (zero extra deps) designed to sit behind/around
 * Like and Subscribe buttons. Fires ONLY when `burstKey` increments (i.e. when toggled ON).
 */
@Composable
fun ConfettiBurst(
    burstKey: Int,
    accentColor: Color,
    modifier: Modifier = Modifier,
) {
    val progress = remember { Animatable(1f) }
    val particles = remember(burstKey, accentColor) {
        val rng = Random(burstKey * 7919 + 31)
        val palette = listOf(
            accentColor,
            Color(0xFFFFD166),
            Color(0xFFFF5E7E),
            Color(0xFF4CC9F0),
            Color(0xFF80ED99),
            Color.White,
        )
        List(18) { i ->
            val baseAngle = (i.toFloat() / 18f) * (2f * PI.toFloat())
            val jitter = (rng.nextFloat() - 0.5f) * 0.35f
            ConfettiParticle(
                angleRad = baseAngle + jitter,
                speed = 0.62f + rng.nextFloat() * 0.55f,
                radius = 2.4f + rng.nextFloat() * 2.2f,
                isRect = rng.nextBoolean(),
                color = palette[i % palette.size],
                spinDeg = (rng.nextFloat() - 0.5f) * 320f,
            )
        }
    }

    LaunchedEffect(burstKey) {
        if (burstKey > 0) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = LinearEasing),
            )
        }
    }

    val t = progress.value
    if (burstKey > 0 && t < 1f) {
        Canvas(modifier = modifier) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val maxDist = 46.dp.toPx()
            val eased = 1f - (1f - t) * (1f - t) * (1f - t) // smooth cubic ease-out
            val gravity = t * t * 14.dp.toPx()
            val alpha = (1f - t).coerceIn(0f, 1f)
            for (p in particles) {
                val dist = maxDist * p.speed * eased
                val x = cx + cos(p.angleRad) * dist
                val y = cy + sin(p.angleRad) * dist + gravity
                val c = p.color.copy(alpha = alpha)
                if (p.isRect) {
                    val w = p.radius.dp.toPx() * 1.45f
                    val h = p.radius.dp.toPx() * 0.7f
                    rotate(degrees = p.spinDeg * t, pivot = Offset(x, y)) {
                        drawRoundRect(
                            color = c,
                            topLeft = Offset(x - w / 2f, y - h / 2f),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(h / 2f, h / 2f),
                        )
                    }
                } else {
                    drawCircle(
                        color = c,
                        radius = (p.radius * 0.65f).dp.toPx(),
                        center = Offset(x, y),
                    )
                }
            }
        }
    }
}
