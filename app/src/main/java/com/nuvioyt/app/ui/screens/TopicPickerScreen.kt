package com.nuvioyt.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvioyt.app.ui.components.VisionIcons
import com.nuvioyt.app.ui.components.VisionWordmark
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.RobotoCondensed
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette

/** Universal curated starter topics for zero-login discovery (inspired by Flow's onboarding catalog). */
val VISION_TOPIC_CATALOG = listOf(
    "Music",
    "Technology",
    "Gaming",
    "Movies",
    "Science",
    "Podcasts",
    "Sports",
    "Comedy",
    "Cooking",
    "Travel",
    "Fitness",
    "Anime",
    "News",
    "Design",
    "Cars",
    "Finance",
    "History",
    "DIY",
)

private enum class OnboardingStep { WELCOME, TOPICS }

/**
 * Calm, dark, monochrome two-step onboarding shown once to brand-new zero-login users:
 * 1. Minimal editorial Welcome screen with subtle breathing spotlight & 3 crisp pillars.
 * 2. Smooth horizontal slide into the one-time Topic Picker (always skippable).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TopicPickerScreen(
    initialSelected: List<String> = emptyList(),
    onContinue: (List<String>) -> Unit,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.nuvioPalette
    var step by remember { mutableStateOf(OnboardingStep.WELCOME) }
    var selected by remember { mutableStateOf(initialSelected.toSet()) }

    BackHandler(enabled = step == OnboardingStep.TOPICS) {
        step = OnboardingStep.WELCOME
    }

    // Subtle slow breathing spotlight behind the wordmark/headline
    val breatheTransition = rememberInfiniteTransition(label = "welcome_breathe")
    val glowAlpha by breatheTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.145f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "welcome_glow_alpha",
    )
    val glowShift by breatheTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.58f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "welcome_glow_shift",
    )

    // One-time subtle lift-in entrance
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entrance.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 560, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .clickable(enabled = true, onClick = {}) // prevent touch bleed to Home underneath
    ) {
        // Architectural monochrome spotlight + faint edge sheen
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = glowAlpha),
                        Color(0xFF8EA1B8).copy(alpha = glowAlpha * 0.38f),
                        Color.Transparent,
                    ),
                    center = Offset(x = w * glowShift, y = h * 0.16f),
                    radius = w * 0.92f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = glowAlpha * 0.32f),
                        Color.Transparent,
                    ),
                    center = Offset(x = w * 0.15f, y = h * 0.88f),
                    radius = w * 0.65f,
                ),
            )
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val ease = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                if (targetState == OnboardingStep.TOPICS) {
                    (slideInHorizontally(tween(300, easing = ease)) { it / 2 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(260, easing = ease)) { -it / 4 } + fadeOut(tween(150)))
                } else {
                    (slideInHorizontally(tween(300, easing = ease)) { -it / 2 } + fadeIn(tween(220))) togetherWith
                        (slideOutHorizontally(tween(260, easing = ease)) { it / 4 } + fadeOut(tween(150)))
                }
            },
            label = "onboarding_step",
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) { currentStep ->
            when (currentStep) {
                OnboardingStep.WELCOME -> {
                    WelcomeStepContent(
                        entrance = entrance.value,
                        onGetStarted = { step = OnboardingStep.TOPICS },
                        onSkip = onSkip,
                    )
                }

                OnboardingStep.TOPICS -> {
                    TopicSelectionContent(
                        selected = selected,
                        onToggle = { topic ->
                            selected = if (topic in selected) selected - topic else selected + topic
                        },
                        onBack = { step = OnboardingStep.WELCOME },
                        onContinue = {
                            if (selected.isNotEmpty()) {
                                onContinue(selected.toList())
                            } else {
                                onSkip()
                            }
                        },
                        onSkip = onSkip,
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingStepDots(
    activeIndex: Int,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.nuvioPalette
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(2) { idx ->
            val isActive = idx == activeIndex
            Box(
                modifier = Modifier
                    .height(4.dp)
                    .width(if (isActive) 20.dp else 6.dp)
                    .clip(CircleShape)
                    .background(if (isActive) palette.textPrimary else Color.White.copy(alpha = 0.22f)),
            )
        }
    }
}

@Composable
private fun WelcomeStepContent(
    entrance: Float,
    onGetStarted: () -> Unit,
    onSkip: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    val liftPx = 28f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        // Minimal top row: wordmark + step indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 24.dp)
                .graphicsLayer {
                    alpha = entrance
                    translationY = (1f - entrance) * (liftPx * 0.4f)
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            VisionWordmark(fontSize = 20.sp, color = palette.textPrimary)
            OnboardingStepDots(activeIndex = 0)
        }

        Spacer(Modifier.height(20.dp))

        // Scrollable middle section so text never clips on compact screens or large font scales
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(12.dp))

            // Editorial hero headline
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = entrance
                        translationY = (1f - entrance) * liftPx
                    },
            ) {
                Text(
                    text = "Watch without\nthe noise.",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = RobotoCondensed,
                        fontSize = 46.sp,
                        lineHeight = 46.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = palette.textPrimary,
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "A clean, private video player that stays on your device.",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 15.5.sp,
                        lineHeight = 23.sp,
                    ),
                    color = palette.textMuted,
                )
            }

            Spacer(Modifier.height(30.dp))

            // 3 hairline-separated monochrome pillars (honest, grounded copy)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = ((entrance - 0.15f) / 0.85f).coerceIn(0f, 1f)
                        alpha = p
                        translationY = (1f - p) * (liftPx * 1.1f)
                    },
            ) {
                WelcomePillarRow(
                    icon = VisionIcons.Lock,
                    title = "Private by default",
                    subtitle = "History, playlists, and feed learning stay on this device.",
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 52.dp)
                        .height(0.75.dp)
                        .background(Color.White.copy(alpha = 0.08f)),
                )
                WelcomePillarRow(
                    icon = VisionIcons.Play,
                    title = "Smooth playback",
                    subtitle = "Adaptive quality, calm ambient glow, and offline downloads.",
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 52.dp)
                        .height(0.75.dp)
                        .background(Color.White.copy(alpha = 0.08f)),
                )
                WelcomePillarRow(
                    icon = VisionIcons.Lyrics,
                    title = "Lyrics & Watch Party",
                    subtitle = "Studio-matched synced lyrics and shared viewing with friends.",
                )
            }

            Spacer(Modifier.height(18.dp))
        }

        // Primary CTA + subtle skip link
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 18.dp)
                .graphicsLayer {
                    val p = ((entrance - 0.25f) / 0.75f).coerceIn(0f, 1f)
                    alpha = p
                    translationY = (1f - p) * (liftPx * 0.8f)
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(NuvioRadius.full))
                    .background(palette.accent)
                    .clickable(onClick = onGetStarted)
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "Get started",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = palette.onAccent,
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = VisionIcons.ChevronRight,
                    contentDescription = null,
                    tint = palette.onAccent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(NuvioRadius.full))
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
            ) {
                Text(
                    text = "Skip setup",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textMuted,
                )
            }
        }
    }
}

@Composable
private fun WelcomePillarRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
) {
    val palette = MaterialTheme.nuvioPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Color.White.copy(alpha = 0.055f))
                .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.textPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = palette.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.5.sp,
                    lineHeight = 17.sp,
                ),
                color = palette.textMuted,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopicSelectionContent(
    selected: Set<String>,
    onToggle: (String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onSkip: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = VisionIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            OnboardingStepDots(activeIndex = 1)
        }

        Spacer(Modifier.height(26.dp))
        Text(
            text = "Pick a few\ninterests",
            style = MaterialTheme.typography.headlineLarge.copy(
                fontFamily = RobotoCondensed,
                fontSize = 38.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.4).sp,
            ),
            color = palette.textPrimary,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Your Home feed adapts privately on this device. Change these anytime in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textMuted,
        )
        Spacer(Modifier.height(24.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                VISION_TOPIC_CATALOG.forEach { topic ->
                    val isSelected = topic in selected
                    val bgColor by animateColorAsState(
                        targetValue = if (isSelected) palette.accent else Color.White.copy(alpha = 0.055f),
                        animationSpec = tween(160),
                        label = "topic_bg_$topic",
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (isSelected) palette.accent else Color.White.copy(alpha = 0.12f),
                        animationSpec = tween(160),
                        label = "topic_border_$topic",
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) palette.onAccent else palette.textPrimary,
                        animationSpec = tween(160),
                        label = "topic_text_$topic",
                    )
                    val shape = RoundedCornerShape(NuvioRadius.full)
                    Box(
                        modifier = Modifier
                            .clip(shape)
                            .background(bgColor)
                            .border(0.75.dp, borderColor, shape)
                            .clickable { onToggle(topic) }
                            .padding(horizontal = 18.dp, vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = topic,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = textColor,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 22.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(NuvioRadius.full))
                    .clickable(onClick = onSkip)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textMuted,
                )
            }

            val hasSelection = selected.isNotEmpty()
            val ctaBg = if (hasSelection) palette.accent else Color.White.copy(alpha = 0.08f)
            val ctaText = if (hasSelection) palette.onAccent else palette.textSecondary
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(NuvioRadius.full))
                    .background(ctaBg)
                    .border(
                        0.75.dp,
                        if (hasSelection) palette.accent else Color.White.copy(alpha = 0.16f),
                        RoundedCornerShape(NuvioRadius.full),
                    )
                    .clickable(onClick = onContinue)
                    .padding(horizontal = 24.dp, vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (hasSelection) "Start watching (${selected.size})" else "Use default mix",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = ctaText,
                )
            }
        }
    }
}
