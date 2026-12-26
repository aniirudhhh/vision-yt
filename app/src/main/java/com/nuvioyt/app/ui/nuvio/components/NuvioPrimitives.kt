package com.nuvioyt.app.ui.nuvio.components

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.nuvioyt.app.ui.components.VisionIcons
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.NuvioSurfaceEdge
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val FloatingSheetShape = RoundedCornerShape(NuvioRadius.sheet)
internal val NavbarGlassBase = Color(0xFF1C1C1E)
internal val NavbarGlassDivider = Color.White.copy(alpha = 0.16f)
internal val NavbarGlassEdge = Brush.verticalGradient(
    listOf(Color.White.copy(alpha = 0.27f), Color.White.copy(alpha = 0.04f)),
)

val LocalHazeState = compositionLocalOf<HazeState?> { null }
val LocalSheetOverlayHost = compositionLocalOf<NuvioSheetOverlayHost?> { null }

internal class SheetOverlayEntry(
    val id: Any,
    val showDragHandle: Boolean,
    val useTranslucentGlass: Boolean,
    val modifier: Modifier,
    val onDismiss: State<() -> Unit>,
    val content: State<@Composable ColumnScope.() -> Unit>,
)

/**
 * Renders floating bottom sheets inside the same Compose window as `hazeSource` so real
 * frosted glass blur (`Haze`) works reliably on every Android version and OEM (including Samsung One UI).
 */
@Stable
class NuvioSheetOverlayHost {
    internal val entries = mutableStateListOf<SheetOverlayEntry>()

    internal fun attach(entry: SheetOverlayEntry) {
        val idx = entries.indexOfFirst { it.id === entry.id }
        if (idx >= 0) entries[idx] = entry else entries.add(entry)
    }

    internal fun detach(id: Any) {
        entries.removeAll { it.id === id }
    }
}

@Composable
fun NuvioSheetOverlayLayer(
    host: NuvioSheetOverlayHost,
    hazeState: HazeState?,
) {
    val active = host.entries.lastOrNull()
    var lastEntry by remember { mutableStateOf<SheetOverlayEntry?>(null) }
    if (active != null) lastEntry = active
    val palette = MaterialTheme.nuvioPalette
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val scope = rememberCoroutineScope()
    val dragOffsetY = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(0f) }
    var isDismissingByDrag by remember { mutableStateOf(false) }
    val dismissThresholdPx = with(LocalDensity.current) { 96.dp.toPx() }
    val dismissVelocityPx = with(LocalDensity.current) { 650.dp.toPx() }
    val dismissSlideDistancePx = with(LocalDensity.current) { 420.dp.toPx() }
    val extraBottomPadPx = with(LocalDensity.current) { 48.dp.toPx() }

    // Reset only when a NEW sheet opens — never snap back to 0 during exit animation!
    LaunchedEffect(active?.id) {
        if (active != null) {
            isDismissingByDrag = false
            dragOffsetY.snapTo(0f)
        }
    }

    fun settleDrag(velocityY: Float) {
        if (isDismissingByDrag) return
        val currentTarget = host.entries.lastOrNull()
        if (currentTarget != null && (dragOffsetY.value > dismissThresholdPx || velocityY > dismissVelocityPx)) {
            isDismissingByDrag = true
            scope.launch {
                val targetY = maxOf(sheetHeightPx + extraBottomPadPx, dismissSlideDistancePx)
                dragOffsetY.animateTo(
                    targetValue = targetY,
                    animationSpec = tween(durationMillis = 150, easing = FastOutLinearInEasing),
                )
                currentTarget.onDismiss.value.invoke()
            }
        } else {
            scope.launch { dragOffsetY.animateTo(0f, tween(180)) }
        }
    }

    val sheetNestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                // If user already pulled the sheet down, let upward drag pull it back smoothly first.
                if (available.y < 0f && dragOffsetY.value > 0f) {
                    val consumedY = available.y.coerceAtLeast(-dragOffsetY.value)
                    scope.launch { dragOffsetY.snapTo((dragOffsetY.value + consumedY).coerceAtLeast(0f)) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                // Inner list is at top and user is dragging down -> pull the sheet down.
                if (available.y > 0f) {
                    scope.launch { dragOffsetY.snapTo((dragOffsetY.value + available.y).coerceAtLeast(0f)) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffsetY.value > 0f) {
                    settleDrag(available.y)
                    return available
                }
                return Velocity.Zero
            }
        }
    }

    BackHandler(enabled = active != null) {
        active?.onDismiss?.value?.invoke()
    }

    AnimatedVisibility(
        visible = active != null,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(if (isDismissingByDrag) 100 else 160)),
    ) {
        val scrimInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Color.Black.copy(
                        alpha = if (lastEntry?.useTranslucentGlass == false) 0.50f else 0.34f,
                    ),
                )
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = { host.entries.lastOrNull()?.onDismiss?.value?.invoke() },
                ),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val current = lastEntry
            if (current != null) {
                val cardInteraction = remember { MutableInteractionSource() }
                Column(
                    modifier = current.modifier
                        .animateEnterExit(
                            enter = slideInVertically(tween(220)) { it / 2 },
                            exit = if (isDismissingByDrag) {
                                ExitTransition.None
                            } else {
                                slideOutVertically(tween(180, easing = FastOutLinearInEasing)) { it }
                            },
                        )
                        .navigationBarsPadding()
                        .imePadding()
                        .then(if (isLandscape) Modifier.widthIn(max = 390.dp) else Modifier.fillMaxWidth())
                        .padding(
                            horizontal = if (isLandscape) 12.dp else 10.dp,
                            vertical = if (isLandscape) 6.dp else 10.dp,
                        )
                        .onSizeChanged { sheetHeightPx = it.height.toFloat() }
                        .offset { IntOffset(0, dragOffsetY.value.roundToInt()) }
                        .nestedScroll(sheetNestedScroll)
                        .clip(FloatingSheetShape)
                        .then(
                            when {
                                !current.useTranslucentGlass ->
                                    Modifier.background(palette.surfaceSheet)
                                hazeState != null ->
                                    Modifier.hazeEffect(state = hazeState) {
                                        blurRadius = 26.dp
                                        backgroundColor = NavbarGlassBase
                                        tints = listOf(HazeTint(NavbarGlassBase.copy(alpha = 0.58f)))
                                        noiseFactor = 0f
                                    }
                                else ->
                                    Modifier.background(NavbarGlassBase.copy(alpha = 0.85f))
                            },
                        )
                        .then(
                            if (current.useTranslucentGlass) {
                                Modifier.border(0.75.dp, NavbarGlassEdge, FloatingSheetShape)
                            } else {
                                Modifier.border(0.75.dp, palette.borderDefault, FloatingSheetShape)
                            },
                        )
                        .draggable(
                            orientation = Orientation.Vertical,
                            state = rememberDraggableState { delta ->
                                scope.launch {
                                    dragOffsetY.snapTo((dragOffsetY.value + delta).coerceAtLeast(0f))
                                }
                            },
                            onDragStopped = { velocity -> settleDrag(velocity) },
                        )
                        .clickable(
                            interactionSource = cardInteraction,
                            indication = null,
                            onClick = {},
                        ),
                ) {
                    if (current.showDragHandle) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(top = 8.dp, bottom = 2.dp)
                                .size(width = 32.dp, height = 3.5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.borderStrong),
                        )
                    }
                    current.content.value.invoke(this)
                }
            }
        }
    }
}

/**
 * Floating modal bottom sheet rendered inside `NuvioSheetOverlayLayer` (with true frosted
 * Haze glass matching `FloatingNavigationBar`), falling back to `ModalBottomSheet` if no
 * overlay host is present in the composition.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuvioFloatingBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    modifier: Modifier = Modifier,
    showDragHandle: Boolean = true,
    useTranslucentGlass: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val host = LocalSheetOverlayHost.current
    if (host != null) {
        val id = remember { Any() }
        val currentOnDismiss = rememberUpdatedState(onDismissRequest)
        val currentContent = rememberUpdatedState(content)
        val entry = remember(id, showDragHandle, useTranslucentGlass, modifier) {
            SheetOverlayEntry(
                id = id,
                showDragHandle = showDragHandle,
                useTranslucentGlass = useTranslucentGlass,
                modifier = modifier,
                onDismiss = currentOnDismiss,
                content = currentContent,
            )
        }
        DisposableEffect(host, entry) {
            host.attach(entry)
            onDispose { host.detach(id) }
        }
        return
    }

    val palette = MaterialTheme.nuvioPalette
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        shape = RectangleShape,
        containerColor = Color.Transparent,
        contentColor = palette.textPrimary,
        scrimColor = palette.overlayScrim,
        dragHandle = null,
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            Column(
                modifier = modifier
                    .then(if (isLandscape) Modifier.widthIn(max = 390.dp) else Modifier.fillMaxWidth())
                    .padding(horizontal = if (isLandscape) 12.dp else 10.dp, vertical = if (isLandscape) 6.dp else 10.dp)
                    .clip(FloatingSheetShape)
                    .background(
                        if (useTranslucentGlass) NavbarGlassBase.copy(alpha = 0.85f)
                        else palette.surfaceSheet,
                    )
                    .then(
                        if (useTranslucentGlass) {
                            Modifier.border(0.75.dp, NavbarGlassEdge, FloatingSheetShape)
                        } else {
                            Modifier.border(0.75.dp, palette.borderDefault, FloatingSheetShape)
                        },
                    ),
            ) {
                if (showDragHandle) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 8.dp, bottom = 2.dp)
                            .size(width = 32.dp, height = 3.5.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.borderStrong),
                    )
                }
                content()
            }
        }
    }
}

/**
 * Horizontal page push/pop transition inside a single popup sheet card (iOS / Linear feel).
 * Forward (`depth` increases): incoming page slides in from right, outgoing slides left with parallax + fade.
 * Backward (`depth` decreases): previous page slides in from left, outgoing slides out right.
 * Card height smoothly resizes in sync via `SizeTransform`.
 */
@Composable
fun <T> NuvioSheetPageTransition(
    targetState: T,
    depthOf: (T) -> Int,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val easeOut = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    AnimatedContent(
        targetState = targetState,
        modifier = modifier.fillMaxWidth(),
        transitionSpec = {
            val forward = depthOf(targetState) >= depthOf(initialState)
            val enter = slideInHorizontally(
                animationSpec = tween(durationMillis = 240, easing = easeOut),
            ) { width -> if (forward) width else -width / 3 } +
                fadeIn(tween(durationMillis = 200))
            val exit = slideOutHorizontally(
                animationSpec = tween(durationMillis = 240, easing = easeOut),
            ) { width -> if (forward) -width / 3 else width } +
                fadeOut(tween(durationMillis = 160))
            (enter togetherWith exit).using(
                SizeTransform(clip = true) { _, _ ->
                    tween(durationMillis = 240, easing = easeOut)
                },
            )
        },
        label = "nuvio_sheet_page",
    ) { page ->
        content(page)
    }
}

/** Compact sub-page header with back arrow button inside a multi-step popup sheet. */
@Composable
fun NuvioSheetPageHeader(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val palette = MaterialTheme.nuvioPalette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (onBack != null) 10.dp else 18.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = VisionIcons.ArrowBack,
                    contentDescription = "Back",
                    tint = palette.textPrimary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = palette.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

/** Verbatim port of NuvioMobile's NuvioBottomSheetActionRow. */
@Composable
fun NuvioSheetActionRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    selected: Boolean = false,
    showChevron: Boolean = false,
    iconTint: Color? = null,
    trailingContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val palette = MaterialTheme.nuvioPalette
    val resolvedTint = iconTint ?: palette.accent
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(NuvioRadius.lg))
            .background(if (selected) palette.accent.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(NuvioRadius.md))
                    .background(resolvedTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedTint,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailingContent?.invoke(this)
        if (showChevron) {
            Icon(
                imageVector = com.nuvioyt.app.ui.components.VisionIcons.ChevronRight,
                contentDescription = null,
                tint = palette.textMuted,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun NuvioSheetDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 16.dp),
        thickness = 0.5.dp,
        color = NavbarGlassDivider,
    )
}

/** Verbatim port of NuvioMobile's Chip (RoundedCornerShape(8.dp), hairline border, quiet fill). */
@Composable
fun NuvioChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val palette = MaterialTheme.nuvioPalette
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(NuvioRadius.md),
        color = if (selected) palette.overlaySelected else Color.Transparent,
        contentColor = if (selected) palette.textPrimary else palette.textMuted,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) palette.borderSelected else palette.borderStrong,
        ),
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(
                horizontal = if (compact) 10.dp else 12.dp,
                vertical = if (compact) 5.dp else 8.dp,
            ),
            style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Verbatim port of NuvioMobile's DialogSurface + equal-width DialogButtons. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuvioAlertDialog(
    onDismissRequest: () -> Unit,
    title: String,
    message: String,
    confirmLabel: String,
    destructive: Boolean = false,
    onConfirm: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    BasicAlertDialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(NuvioRadius.dialog),
            color = palette.surfaceDialog,
            contentColor = palette.textPrimary,
            border = BorderStroke(1.dp, NuvioSurfaceEdge),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onDismissRequest,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(NuvioRadius.xl),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.overlayHover,
                            contentColor = palette.textPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    ) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                    Spacer(Modifier.width(0.dp))
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(NuvioRadius.xl),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (destructive) palette.danger else palette.accent,
                            contentColor = if (destructive) Color(0xFF111111) else palette.onAccent,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                    ) {
                        Text(confirmLabel, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

