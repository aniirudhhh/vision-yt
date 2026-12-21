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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nuvioyt.app.BuildConfig
import com.nuvioyt.app.data.AppUpdater
import com.nuvioyt.app.data.UpdateRelease
import com.nuvioyt.app.data.UpdateState
import com.nuvioyt.app.ui.nuvio.components.NuvioFloatingBottomSheet
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateBottomSheet() {
    val visible by AppUpdater.sheetVisible.collectAsState()
    if (!visible) return

    val state by AppUpdater.state.collectAsState()
    val palette = MaterialTheme.nuvioPalette
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var waitingForInstallPermission by remember { mutableStateOf(false) }

    // If the user jumped to Android's "Install unknown apps" toggle, automatically resume
    // installation as soon as they return with permission granted.
    DisposableEffect(lifecycleOwner, state) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && waitingForInstallPermission) {
                val ready = state as? UpdateState.ReadyToInstall
                if (ready != null && AppUpdater.canInstallPackages(context)) {
                    waitingForInstallPermission = false
                    AppUpdater.launchInstaller(context, ready.apkFile)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val release: UpdateRelease? = when (val s = state) {
        is UpdateState.Available -> s.release
        is UpdateState.Downloading -> s.release
        is UpdateState.Verifying -> s.release
        is UpdateState.ReadyToInstall -> s.release
        is UpdateState.Error -> s.release
        else -> null
    }

    val headerTitle = when (state) {
        UpdateState.Checking -> "Checking for updates"
        is UpdateState.UpToDate -> "You're up to date"
        is UpdateState.Available -> "Update available"
        is UpdateState.Downloading -> "Downloading update"
        is UpdateState.Verifying -> "Verifying update"
        is UpdateState.ReadyToInstall -> "Ready to install"
        is UpdateState.Error -> "Update check failed"
        UpdateState.Idle -> "App updates"
    }

    val headerSubtitle = when (val s = state) {
        UpdateState.Checking -> "Current version v${BuildConfig.VERSION_NAME}"
        is UpdateState.UpToDate -> "VISION v${BuildConfig.VERSION_NAME} is the latest release"
        is UpdateState.Available -> {
            val size = formatMegabytes(s.release.apkSizeBytes)
            "v${BuildConfig.VERSION_NAME} → v${s.release.version}" + if (size != null) " · $size" else ""
        }
        is UpdateState.Downloading -> {
            val dl = formatMegabytes(s.downloadedBytes) ?: "0 MB"
            val total = formatMegabytes(s.totalBytes)
            if (total != null) "$dl / $total" else dl
        }
        is UpdateState.Verifying -> "Checking SHA-256 signature"
        is UpdateState.ReadyToInstall -> "VISION v${s.release.version} downloaded"
        is UpdateState.Error -> s.message
        UpdateState.Idle -> "Current version v${BuildConfig.VERSION_NAME}"
    }

    NuvioFloatingBottomSheet(
        onDismissRequest = { AppUpdater.dismissSheet() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(NuvioRadius.lg))
                        .background(
                            if (state is UpdateState.Error) {
                                palette.danger.copy(alpha = 0.14f)
                            } else {
                                palette.accent.copy(alpha = 0.14f)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    when (state) {
                        UpdateState.Checking, is UpdateState.Verifying -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = palette.accent,
                            )
                        }
                        is UpdateState.UpToDate -> {
                            Icon(
                                imageVector = VisionIcons.Check,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = VisionIcons.Download,
                                contentDescription = null,
                                tint = if (state is UpdateState.Error) palette.danger else palette.accent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = headerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state is UpdateState.Error) palette.danger else palette.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (release != null) {
                val cleanedNotes = remember(release.notes) { cleanReleaseNotes(release.notes) }
                if (cleanedNotes.isNotBlank() && state !is UpdateState.Downloading && state !is UpdateState.Verifying) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp),
                        shape = RoundedCornerShape(NuvioRadius.xl),
                        color = palette.surface,
                        border = BorderStroke(0.5.dp, palette.borderSubtle),
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "What's new in v${release.version}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.textPrimary,
                            )
                            Text(
                                text = cleanedNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary,
                            )
                        }
                    }
                }
            }

            when (val s = state) {
                is UpdateState.Downloading -> {
                    val rawFraction = if (s.totalBytes > 0L) {
                        (s.downloadedBytes.toFloat() / s.totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else null
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (rawFraction != null) {
                            val animatedProgress by animateFloatAsState(
                                targetValue = rawFraction,
                                animationSpec = tween(120),
                                label = "update_progress",
                            )
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp)),
                                color = palette.accent,
                                trackColor = palette.borderDefault,
                                strokeCap = StrokeCap.Round,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = s.release.apkName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${(rawFraction * 100f).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = palette.textPrimary,
                                )
                            }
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
                    }
                }
                is UpdateState.Verifying -> {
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
                is UpdateState.ReadyToInstall -> {
                    if (!AppUpdater.canInstallPackages(context)) {
                        Text(
                            text = "Allow VISION to install unknown apps once so updates can install directly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                        )
                    }
                }
                else -> Unit
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (val s = state) {
                    is UpdateState.Available -> {
                        Button(
                            onClick = { AppUpdater.dismissSheet() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(NuvioRadius.xl),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.overlayHover,
                                contentColor = palette.textPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                        ) {
                            Text("Later", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                        Button(
                            onClick = { AppUpdater.startDownload(s.release) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(NuvioRadius.xl),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                        ) {
                            Text("Update", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                    is UpdateState.Downloading, is UpdateState.Verifying -> {
                        Button(
                            onClick = { AppUpdater.cancelDownload() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(NuvioRadius.xl),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.overlayHover,
                                contentColor = palette.textPrimary,
                            ),
                        ) {
                            Text("Cancel", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                        Button(
                            onClick = { AppUpdater.dismissSheet() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(NuvioRadius.xl),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.surfaceCard,
                                contentColor = palette.textPrimary,
                            ),
                        ) {
                            Text("Hide", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                    is UpdateState.ReadyToInstall -> {
                        val canInstall = AppUpdater.canInstallPackages(context)
                        Button(
                            onClick = { AppUpdater.dismissSheet() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(NuvioRadius.xl),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.overlayHover,
                                contentColor = palette.textPrimary,
                            ),
                        ) {
                            Text("Later", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                if (canInstall) {
                                    waitingForInstallPermission = false
                                    AppUpdater.launchInstaller(context, s.apkFile)
                                } else {
                                    waitingForInstallPermission = true
                                    runCatching { context.startActivity(AppUpdater.installPermissionIntent(context)) }
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(NuvioRadius.xl),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                        ) {
                            Text(
                                text = if (canInstall) "Install" else "Allow install",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }
                    }
                    is UpdateState.Error -> {
                        Button(
                            onClick = { AppUpdater.dismissSheet() },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(NuvioRadius.xl),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.overlayHover,
                                contentColor = palette.textPrimary,
                            ),
                        ) {
                            Text("Close", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                        Button(
                            onClick = {
                                val r = s.release
                                if (r != null) {
                                    AppUpdater.startDownload(r)
                                } else {
                                    AppUpdater.checkForUpdates(manual = true)
                                }
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(NuvioRadius.xl),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                        ) {
                            Text("Retry", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                    UpdateState.Checking -> {
                        Button(
                            onClick = { AppUpdater.dismissSheet() },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(NuvioRadius.xl),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.overlayHover,
                                contentColor = palette.textPrimary,
                            ),
                        ) {
                            Text("Run in background", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                    else -> {
                        Button(
                            onClick = { AppUpdater.dismissSheet() },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            shape = RoundedCornerShape(NuvioRadius.xl),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                        ) {
                            Text("Done", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }
            }

            if (release != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (state is UpdateState.Available) {
                        Arrangement.SpaceBetween
                    } else {
                        Arrangement.Center
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (state is UpdateState.Available) {
                        Text(
                            text = "Skip v${release.version}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            modifier = Modifier
                                .clip(RoundedCornerShape(NuvioRadius.sm))
                                .clickable { AppUpdater.skipVersion(release.version) }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(NuvioRadius.sm))
                            .clickable { AppUpdater.openReleaseInBrowser(context, release.htmlUrl) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "View on GitHub",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                        )
                        Icon(
                            imageVector = VisionIcons.ExternalLink,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            } else {
                Spacer(Modifier.height(2.dp))
            }
        }
    }
}

private fun formatMegabytes(bytes: Long): String? {
    if (bytes <= 0L) return null
    val mb = bytes / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}

private fun cleanReleaseNotes(raw: String): String {
    if (raw.isBlank()) return ""
    val lines = raw.lineSequence()
        .map { it.trim() }
        .filterNot { it.startsWith("<!--") || it.contains("**Full Changelog**") }
        .map { line ->
            line
                .removePrefix("### ")
                .removePrefix("## ")
                .removePrefix("# ")
                .removePrefix("> ")
                .replace("**", "")
                .replace("`", "")
                .let { if (it.startsWith("- ") || it.startsWith("* ")) "• ${it.drop(2)}" else it }
        }
        .toList()
    return lines
        .joinToString("\n")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}
