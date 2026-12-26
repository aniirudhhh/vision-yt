package com.nuvioyt.app.ui.screens

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nuvioyt.app.ui.components.VisionWordmark
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.RobotoCondensed
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Month
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private const val MAX_ACTIVE_SPARKS = 180
private const val MAX_ACTIVE_ROCKETS = 6

/**
 * Returns the target New Year (e.g. `2027`) when today is inside the celebration window
 * (Dec 31 or Jan 1–3), or `null` on normal days.
 */
fun resolveNewYearGreetingYear(date: LocalDate = LocalDate.now()): Int? = when {
    date.month == Month.DECEMBER && date.dayOfMonth == 31 -> date.year + 1
    date.month == Month.JANUARY && date.dayOfMonth in 1..3 -> date.year
    else -> null
}

private class FireworkRocket(
    var x: Float,
    var y: Float,
    val targetY: Float,
    val vx: Float,
    var vy: Float,
    val color: Color,
    val trail: ArrayDeque<Offset> = ArrayDeque(10),
)

private class FireworkSpark(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val color: Color,
    val maxLife: Float,
    val size: Float,
    val isRing: Boolean = false,
    var life: Float = 0f,
    val trail: ArrayDeque<Offset> = ArrayDeque(6),
)

private class StarDust(
    var x: Float,
    var y: Float,
    val r: Float,
    val alpha: Float,
    val vy: Float,
)

/**
 * Full-screen Cinematic New Year Launch Reveal styled strictly in VISION's active theme palette:
 * - Lifecycle-aware display-rate Canvas physics (pauses cleanly when backgrounded or exiting)
 * - Bounded particle pools (zero unbounded memory growth)
 * - Rolling odometer year flip (`fromYear → targetYear`, multi-digit rollover safe)
 * - Subtle haptic ticks on the primary 3 bursts, real [VisionWordmark], and theme-native CTA
 */
@Composable
fun NewYearRevealScreen(
    targetYear: Int = resolveNewYearGreetingYear() ?: (LocalDate.now().year + 1),
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.nuvioPalette
    val fromYear = targetYear - 1
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var isResumed by remember { mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            isResumed = when (event) {
                Lifecycle.Event.ON_RESUME -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> isResumed
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val exitAnim = remember { Animatable(0f) }
    val yearReelAnim = remember { Animatable(0f) }
    val greetingAnim = remember { Animatable(0f) }
    val ctaAnim = remember { Animatable(0f) }
    var expandDivider by remember { mutableStateOf(false) }
    val dividerWidth by animateDpAsState(
        targetValue = if (expandDivider) 136.dp else 0.dp,
        animationSpec = tween(durationMillis = 720, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "ny_divider",
    )

    var isExiting by remember { mutableStateOf(false) }
    fun dismissWithAnimation() {
        if (isExiting) return
        isExiting = true
        scope.launch {
            exitAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            )
            onDismiss()
        }
    }

    BackHandler { dismissWithAnimation() }

    // Canvas particle world state (strictly bounded)
    var canvasW by remember { mutableFloatStateOf(0f) }
    var canvasH by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableIntStateOf(0) }
    val rockets = remember { mutableListOf<FireworkRocket>() }
    val sparks = remember { mutableListOf<FireworkSpark>() }
    val dust = remember { mutableListOf<StarDust>() }
    val rng = remember { Random(System.nanoTime()) }

    fun pickPaletteColor(): Color = when (rng.nextInt(5)) {
        0 -> Color.White
        1 -> palette.textPrimary
        2 -> palette.textSecondary
        3 -> palette.accent
        else -> Color(0xFFD8DEE9)
    }

    fun launchRocket(xFrac: Float, targetYFrac: Float) {
        if (isExiting || !isResumed || canvasW <= 0f || canvasH <= 0f) return
        if (rockets.size >= MAX_ACTIVE_ROCKETS) return
        val speedFactor = (canvasH / 780f).coerceIn(0.85f, 1.45f)
        rockets.add(
            FireworkRocket(
                x = canvasW * xFrac,
                y = canvasH + 16f,
                targetY = canvasH * targetYFrac,
                vx = (rng.nextFloat() - 0.5f) * 32f,
                vy = -(520f + rng.nextFloat() * 110f) * speedFactor,
                color = pickPaletteColor(),
            ),
        )
    }

    fun spawnBurst(x: Float, y: Float, baseColor: Color, withHaptic: Boolean = false) {
        val room = (MAX_ACTIVE_SPARKS - sparks.size).coerceAtLeast(0)
        if (room <= 0) return
        val count = minOf(46, room - 1).coerceAtLeast(0)
        val velScale = (canvasW / 360f).coerceIn(0.9f, 1.35f)
        repeat(count) { i ->
            val angle = (2.0 * PI * i / count) + (rng.nextDouble() - 0.5) * 0.16
            val speed = (82f + rng.nextFloat() * 165f) * velScale
            sparks.add(
                FireworkSpark(
                    x = x,
                    y = y,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat(),
                    color = if (rng.nextFloat() < 0.42f) Color.White else baseColor,
                    maxLife = 1.45f + rng.nextFloat() * 0.9f,
                    size = 2.2f + rng.nextFloat() * 2.1f,
                ),
            )
        }
        sparks.add(
            FireworkSpark(
                x = x,
                y = y,
                vx = 0f,
                vy = 0f,
                color = baseColor,
                maxLife = 0.50f,
                size = 0f,
                isRing = true,
            ),
        )
        if (withHaptic && isResumed && !isExiting) {
            runCatching { view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
        }
    }

    // Display-rate physics loop — cleanly pauses when backgrounded or exiting
    LaunchedEffect(canvasW, canvasH, isResumed, isExiting) {
        if (canvasW <= 0f || canvasH <= 0f || !isResumed || isExiting) return@LaunchedEffect
        if (dust.isEmpty()) {
            repeat(28) {
                dust.add(
                    StarDust(
                        x = rng.nextFloat() * canvasW,
                        y = rng.nextFloat() * canvasH,
                        r = 1.1f + rng.nextFloat() * 1.9f,
                        alpha = 0.06f + rng.nextFloat() * 0.18f,
                        vy = -(10f + rng.nextFloat() * 14f),
                    ),
                )
            }
        }
        var prevNanos = 0L
        var burstCount = 0
        while (isActive) {
            withFrameNanos { nanos ->
                val dt = if (prevNanos == 0L) 0.016f else ((nanos - prevNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                prevNanos = nanos

                for (d in dust) {
                    d.y += d.vy * dt
                    if (d.y < -8f) {
                        d.y = canvasH + 8f
                        d.x = rng.nextFloat() * canvasW
                    }
                }

                val rIt = rockets.iterator()
                while (rIt.hasNext()) {
                    val r = rIt.next()
                    r.trail.addLast(Offset(r.x, r.y))
                    if (r.trail.size > 10) r.trail.removeFirst()
                    r.x += r.vx * dt
                    r.y += r.vy * dt
                    r.vy *= (0.986f.pow(dt * 60f))
                    if (r.y <= r.targetY || r.vy > -65f) {
                        spawnBurst(r.x, r.y, r.color, withHaptic = burstCount < 3)
                        burstCount++
                        rIt.remove()
                    }
                }

                val drag = 0.972f.pow(dt * 60f)
                val gravity = 62f * (canvasH / 780f).coerceIn(0.85f, 1.4f)
                val sIt = sparks.iterator()
                while (sIt.hasNext()) {
                    val s = sIt.next()
                    s.life += dt
                    if (s.life >= s.maxLife) {
                        sIt.remove()
                        continue
                    }
                    if (!s.isRing) {
                        s.trail.addLast(Offset(s.x, s.y))
                        if (s.trail.size > 5) s.trail.removeFirst()
                        s.vx *= drag
                        s.vy = s.vy * drag + gravity * dt
                        s.x += s.vx * dt
                        s.y += s.vy * dt
                    }
                }

                frameTick++
            }
        }
    }

    // One-time choreographed reveal timeline
    LaunchedEffect(Unit) {
        delay(550L)
        launchRocket(0.24f, 0.25f)
        launch {
            yearReelAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 980, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
            )
        }
        delay(620L)
        launchRocket(0.76f, 0.21f)
        expandDivider = true
        launch {
            greetingAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
            )
        }
        delay(680L)
        launchRocket(0.50f, 0.17f)
        delay(350L)
        ctaAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 560, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        )
    }

    // Calm ambient celebration bursts while visible in foreground
    LaunchedEffect(isResumed, isExiting) {
        if (!isResumed || isExiting) return@LaunchedEffect
        delay(3200L)
        while (isActive) {
            launchRocket(0.18f + rng.nextFloat() * 0.64f, 0.16f + rng.nextFloat() * 0.20f)
            delay(2800L + rng.nextLong(1400L))
        }
    }

    // Subtle breathing monochrome spotlight matching VISION's active theme
    val infinite = rememberInfiniteTransition(label = "ny_infinite")
    val breathAlpha by infinite.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.12f,
        animationSpec = infiniteRepeatable(tween(4400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ny_glow_a",
    )
    val breathX by infinite.animateFloat(
        initialValue = 0.44f,
        targetValue = 0.56f,
        animationSpec = infiniteRepeatable(tween(5800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "ny_glow_x",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val e = exitAnim.value
                alpha = 1f - e
                scaleX = 1f + e * 0.045f
                scaleY = 1f + e * 0.045f
            }
            .background(palette.background)
            .clickable(enabled = true, onClick = {}),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            @Suppress("UNUSED_EXPRESSION")
            frameTick
            if (canvasW != size.width || canvasH != size.height) {
                canvasW = size.width
                canvasH = size.height
            }

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.accent.copy(alpha = breathAlpha),
                        Color.White.copy(alpha = breathAlpha * 0.30f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * breathX, size.height * 0.28f),
                    radius = size.width * 0.90f,
                ),
            )

            for (d in dust) {
                drawCircle(
                    color = palette.textPrimary.copy(alpha = d.alpha),
                    radius = d.r,
                    center = Offset(d.x, d.y),
                )
            }

            for (r in rockets) {
                val tSize = r.trail.size
                for (i in 0 until tSize) {
                    val frac = (i + 1).toFloat() / tSize
                    drawCircle(
                        color = r.color.copy(alpha = frac * 0.65f),
                        radius = 2.6f * frac + 1f,
                        center = r.trail[i],
                    )
                }
            }

            for (s in sparks) {
                val progress = (s.life / s.maxLife).coerceIn(0f, 1f)
                val alpha = (1f - progress).pow(1.65f)
                if (s.isRing) {
                    val ringRadius = progress * (size.width * 0.22f)
                    drawCircle(
                        color = s.color.copy(alpha = alpha * 0.32f),
                        radius = ringRadius,
                        center = Offset(s.x, s.y),
                        style = Stroke(width = 2.2f),
                    )
                } else {
                    val tSize = s.trail.size
                    for (i in 1 until tSize) {
                        val frac = i.toFloat() / tSize
                        drawLine(
                            color = s.color.copy(alpha = alpha * frac * 0.72f),
                            start = s.trail[i - 1],
                            end = s.trail[i],
                            strokeWidth = s.size,
                            cap = StrokeCap.Round,
                        )
                    }
                    drawCircle(
                        color = s.color.copy(alpha = alpha),
                        radius = s.size * 0.9f,
                        center = Offset(s.x, s.y),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))

            VisionWordmark(fontSize = 20.sp, color = palette.textPrimary)

            Spacer(Modifier.height(32.dp))

            val fromStr = fromYear.toString()
            val toStr = targetYear.toString()
            val slotHeightDp = 96.dp
            val slotHeightPx = with(density) { slotHeightDp.toPx() }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                for (i in toStr.indices) {
                    val prevChar = fromStr.getOrNull(i) ?: ' '
                    val nextChar = toStr[i]
                    if (prevChar == nextChar) {
                        Text(
                            text = nextChar.toString(),
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = RobotoCondensed,
                                fontSize = 88.sp,
                                lineHeight = 96.sp,
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum",
                            ),
                            color = palette.textPrimary,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .height(slotHeightDp)
                                .clipToBounds(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = prevChar.toString(),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = RobotoCondensed,
                                    fontSize = 88.sp,
                                    lineHeight = 96.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = palette.textPrimary.copy(alpha = (1f - yearReelAnim.value * 0.65f).coerceIn(0f, 1f)),
                                modifier = Modifier.graphicsLayer {
                                    translationY = -yearReelAnim.value * slotHeightPx
                                },
                            )
                            Text(
                                text = nextChar.toString(),
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = RobotoCondensed,
                                    fontSize = 88.sp,
                                    lineHeight = 96.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = palette.textPrimary,
                                modifier = Modifier.graphicsLayer {
                                    translationY = (1f - yearReelAnim.value) * slotHeightPx
                                },
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .height(1.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(dividerWidth)
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, palette.accent.copy(alpha = 0.72f), Color.Transparent),
                            ),
                        ),
                )
            }

            Spacer(Modifier.height(20.dp))

            Column(
                modifier = Modifier.graphicsLayer {
                    val p = greetingAnim.value
                    alpha = p
                    translationY = (1f - p) * 24f
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Happy New Year",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = palette.textPrimary,
                )
                Text(
                    text = "Thanks for spending $fromYear with VISION.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.5.sp,
                        lineHeight = 22.sp,
                    ),
                    color = palette.textMuted,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.weight(1.15f))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
                    .graphicsLayer {
                        val p = ctaAnim.value
                        alpha = p
                        translationY = (1f - p) * 22f
                    }
                    .height(52.dp)
                    .clip(RoundedCornerShape(NuvioRadius.full))
                    .background(palette.accent)
                    .clickable(onClick = ::dismissWithAnimation),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Continue",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = palette.onAccent,
                )
            }
        }
    }
}
