package com.nuvioyt.app.ui.nuvio.components

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.NuvioSurfaceEdge
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette

private val FloatingSheetShape = RoundedCornerShape(NuvioRadius.sheet)

/**
 * Verbatim port of NuvioMobile's NuvioModalBottomSheet:
 * Floating 10.dp inset, 28.dp rounded corners, 1.dp SurfaceEdge vertical hairline highlight,
 * slim 36x4 drag handle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NuvioFloatingBottomSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    modifier: Modifier = Modifier,
    showDragHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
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
                    .background(palette.surfaceSheet)
                    .border(1.dp, NuvioSurfaceEdge, FloatingSheetShape),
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
    val palette = MaterialTheme.nuvioPalette
    HorizontalDivider(
        modifier = modifier.padding(horizontal = 16.dp),
        thickness = 0.5.dp,
        color = palette.borderDefault,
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

