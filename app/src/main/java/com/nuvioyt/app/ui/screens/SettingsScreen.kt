package com.nuvioyt.app.ui.screens

import com.nuvioyt.app.ui.components.VisionIcons

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvioyt.app.BuildConfig
import com.nuvioyt.app.data.AccentPreset
import com.nuvioyt.app.data.AppSettings
import com.nuvioyt.app.data.AppSettingsStore
import com.nuvioyt.app.data.AppUpdater
import com.nuvioyt.app.data.AutoplayMode
import com.nuvioyt.app.data.AutoplaySound
import com.nuvioyt.app.data.HomeTabs
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.UpdateState
import com.nuvioyt.app.data.YouTubeCookieStore
import com.nuvioyt.app.data.YouTubeEngine
import com.nuvioyt.app.ui.components.VisionWordmark
import com.nuvioyt.app.ui.nuvio.components.NuvioAlertDialog
import com.nuvioyt.app.ui.nuvio.components.NuvioChip
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import kotlin.math.abs

private enum class SettingsRoute(val title: String) {
    Root("Settings"),
    Appearance("Appearance"),
    HomeFeed("Home & Feed"),
    Playback("Playback"),
    Gestures("Controls & Gestures"),
    Data("Data & Taste"),
    About("About"),
    Faq("Frequently Asked Questions"),
    Terms("Terms & Conditions"),
    Privacy("Privacy Policy"),
    OpenSourceLicenses("Open Source Licenses"),
}

private val QualityChoices = listOf(
    2160 to "2160p",
    1440 to "1440p",
    1080 to "1080p",
    720 to "720p",
    480 to "480p",
    360 to "360p",
)

private val HomeTabChoices = HomeTabs.ALL
private val SpeedChoices = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
private val SeekStepChoices = listOf(5, 10, 15, 30)
private val HideDelayChoices = listOf(2500L to "2.5s", 3500L to "3.5s", 5000L to "5s")

/**
 * Verbatim NuvioMobile Settings hub:
 * - Default monochrome White palette with real JetBrainsSans font
 * - 24dp rounded surface cards (#1A1A1A) + 0.5dp borderSubtle
 * - 36dp rounded-square icon chips + indented hairline dividers
 * - NuvioChip (8dp radius) + NuvioAlertDialog (SurfaceEdge 28dp)
 */
@Composable
fun SettingsScreen(
    refreshToken: Int,
    onDataChanged: () -> Unit,
    onOpenYouTubeLogin: () -> Unit = {},
    onFeedSourceChanged: () -> Unit = {},
    onClose: (() -> Unit)? = null,
) {
    val settings by AppSettingsStore.state.collectAsState()
    val ytConnected by YouTubeCookieStore.isConnected.collectAsState()
    val ytStatus by YouTubeCookieStore.lastStatus.collectAsState()
    val palette = MaterialTheme.nuvioPalette
    var route by remember { mutableStateOf(SettingsRoute.Root) }
    var cacheEpoch by remember { mutableIntStateOf(0) }

    BackHandler(enabled = route != SettingsRoute.Root || onClose != null) {
        if (route != SettingsRoute.Root) {
            route = SettingsRoute.Root
        } else {
            onClose?.invoke()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        AnimatedContent(
            targetState = route,
            transitionSpec = {
                val forward = targetState != SettingsRoute.Root
                if (forward) {
                    (slideInHorizontally { it / 6 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 8 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 8 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 6 } + fadeOut())
                }
            },
            label = "settings_route",
        ) { currentRoute ->
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (currentRoute != SettingsRoute.Root || onClose != null) {
                        Surface(
                            onClick = {
                                if (currentRoute != SettingsRoute.Root) {
                                    route = SettingsRoute.Root
                                } else {
                                    onClose?.invoke()
                                }
                            },
                            shape = RoundedCornerShape(NuvioRadius.lg),
                            color = palette.surface,
                            border = BorderStroke(0.5.dp, palette.borderSubtle),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = VisionIcons.ArrowBack,
                                    contentDescription = "Back",
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = currentRoute.title,
                        style = if (currentRoute == SettingsRoute.Root) {
                            MaterialTheme.typography.displayLarge
                        } else {
                            MaterialTheme.typography.headlineLarge
                        },
                        color = palette.textPrimary,
                    )
                }

                when (currentRoute) {
                    SettingsRoute.Root -> SettingsRootList(settings, ytConnected, onOpen = { route = it })
                    SettingsRoute.Appearance -> AppearanceSubPage(settings)
                    SettingsRoute.HomeFeed -> HomeFeedSubPage(
                        settings = settings,
                        ytConnected = ytConnected,
                        ytStatus = ytStatus,
                        onOpenYouTubeLogin = onOpenYouTubeLogin,
                        onFeedSourceChanged = onFeedSourceChanged,
                    )
                    SettingsRoute.Playback -> PlaybackSubPage(settings)
                    SettingsRoute.Gestures -> GesturesSubPage(settings)
                    SettingsRoute.Data -> DataSubPage(
                        refreshToken = refreshToken + cacheEpoch,
                        onClearHistory = {
                            TasteStore.clearHistory()
                            onDataChanged()
                            cacheEpoch++
                        },
                        onClearSearches = {
                            TasteStore.clearSearches()
                            onDataChanged()
                            cacheEpoch++
                        },
                        onClearCache = {
                            YouTubeEngine.clearStreamCache()
                            cacheEpoch++
                        },
                        onResetDefaults = {
                            AppSettingsStore.resetDefaults()
                            cacheEpoch++
                        },
                    )
                    SettingsRoute.About -> AboutSubPage()
                    SettingsRoute.Faq -> FrequentlyAskedQuestionsScreen()
                    SettingsRoute.Terms -> MarkdownDocumentScreen("legal/TERMS_AND_CONDITIONS.md")
                    SettingsRoute.Privacy -> MarkdownDocumentScreen("legal/PRIVACY_POLICY.md")
                    SettingsRoute.OpenSourceLicenses -> OpenSourceLicensesScreen()
                }
            }
        }
    }
}

@Composable
private fun SettingsRootList(
    settings: AppSettings,
    ytConnected: Boolean,
    onOpen: (SettingsRoute) -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    val uriHandler = LocalUriHandler.current
    val availableUpdate by AppUpdater.availableRelease.collectAsState()
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "look") {
            SettingsCard {
                SettingsNavRow(
                    title = "Appearance",
                    description = "Theme (${settings.preset.label}) and pure black",
                    icon = VisionIcons.Palette,
                    onClick = { onOpen(SettingsRoute.Appearance) },
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "Home & Feed",
                    description = if (ytConnected && settings.useCookieFeed) {
                        "YouTube feed connected · scrolling header"
                    } else {
                        "Default tab (${settings.defaultHomeTab}) and scrolling header"
                    },
                    icon = VisionIcons.Feed,
                    onClick = { onOpen(SettingsRoute.HomeFeed) },
                )
            }
        }

        item(key = "watch") {
            SettingsCard {
                SettingsNavRow(
                    title = "Playback",
                    description = "Quality (${settings.defaultQualityHeight}p), codec, speed and autoplay",
                    icon = VisionIcons.Play,
                    onClick = { onOpen(SettingsRoute.Playback) },
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "Controls & Gestures",
                    description = "Swipe brightness/volume, hold 2x and timing",
                    icon = VisionIcons.Touch,
                    onClick = { onOpen(SettingsRoute.Gestures) },
                )
            }
        }

        item(key = "system") {
            SettingsCard {
                SettingsNavRow(
                    title = "Data & Taste",
                    description = "History, searches, cache and reset",
                    icon = VisionIcons.Storage,
                    onClick = { onOpen(SettingsRoute.Data) },
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "About",
                    description = availableUpdate?.let { "Update v${it.version} available · Tap to view" }
                        ?: "Version ${BuildConfig.VERSION_NAME} and updates",
                    icon = if (availableUpdate != null) VisionIcons.Download else VisionIcons.Info,
                    onClick = { onOpen(SettingsRoute.About) },
                )
            }
        }

        item(key = "about_legal") {
            Column {
                SettingsSectionLabel("About & Legal")
                Spacer(Modifier.height(8.dp))
                SettingsCard {
                    SettingsNavRow(
                        title = "Frequently Asked Questions",
                        description = "Answers about VISION and its features",
                        icon = VisionIcons.Info,
                        onClick = { onOpen(SettingsRoute.Faq) },
                    )
                    SettingsDivider()
                    SettingsNavRow(
                        title = "Terms & Conditions",
                        description = "Usage terms and service limitations",
                        icon = VisionIcons.Info,
                        onClick = { onOpen(SettingsRoute.Terms) },
                    )
                    SettingsDivider()
                    SettingsNavRow(
                        title = "Privacy Policy",
                        description = "Data, storage and third-party services",
                        icon = VisionIcons.Info,
                        onClick = { onOpen(SettingsRoute.Privacy) },
                    )
                    SettingsDivider()
                    SettingsNavRow(
                        title = "Open Source Licenses",
                        description = "Project and third-party attributions",
                        icon = VisionIcons.Storage,
                        onClick = { onOpen(SettingsRoute.OpenSourceLicenses) },
                    )
                    SettingsDivider()
                    SettingsNavRow(
                        title = "GitHub Repository",
                        description = "Source code and project updates",
                        icon = VisionIcons.ExternalLink,
                        onClick = {
                            uriHandler.openUri("https://github.com/aniirudhhh/vision-yt")
                        },
                    )
                }
            }
        }

        item(key = "footer") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 24.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                VisionWordmark(fontSize = 20.sp, color = palette.textPrimary)
                Text(
                    text = if (ytConnected) {
                        "Version ${BuildConfig.VERSION_NAME} · YouTube feed connected"
                    } else {
                        "Version ${BuildConfig.VERSION_NAME} · On-device · No cookies"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSubPage(settings: AppSettings) {
    val palette = MaterialTheme.nuvioPalette
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            SettingsSectionLabel("Theme")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Matches NuvioMobile palettes. White is the default.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AccentPreset.entries.forEach { preset ->
                            val selected = preset.key == settings.accentKey
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(NuvioRadius.md))
                                    .background(if (selected) palette.overlaySelected else Color.Transparent)
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) preset.color.copy(alpha = 0.8f) else palette.borderStrong,
                                        shape = RoundedCornerShape(NuvioRadius.md),
                                    )
                                    .clickable {
                                        AppSettingsStore.update { it.copy(accentKey = preset.key) }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(preset.color),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = VisionIcons.Check,
                                            contentDescription = null,
                                            tint = preset.onAccentColor,
                                            modifier = Modifier.size(10.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.textPrimary else palette.textMuted,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("Display")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                SettingsSwitchRow(
                    title = "AMOLED pure black",
                    description = "Use #000000 background instead of dark neutral",
                    checked = settings.amoledBlack,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(amoledBlack = enabled) }
                    },
                )
                SettingsDividerFull()
                SettingsSwitchRow(
                    title = "Compact Library list",
                    description = "Show sleek horizontal rows instead of full-width cards",
                    checked = settings.compactLibraryList,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(compactLibraryList = enabled) }
                    },
                )
                SettingsDividerFull()
                SettingsSwitchRow(
                    title = "Show channel avatars",
                    description = "Display uploader profile icons on Home and Search cards",
                    checked = settings.showChannelAvatars,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(showChannelAvatars = enabled) }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeFeedSubPage(
    settings: AppSettings,
    ytConnected: Boolean,
    ytStatus: String?,
    onOpenYouTubeLogin: () -> Unit,
    onFeedSourceChanged: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    var showSignOutDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            SettingsSectionLabel("YouTube Account (Optional)")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                SettingsNavRow(
                    title = if (ytConnected) "Connected (Read-only feed)" else "Sign in with WebView",
                    description = when {
                        ytConnected && !ytStatus.isNullOrBlank() -> "$ytStatus · Tap to reconnect"
                        ytConnected -> "Cookies encrypted on-device · Tap to reconnect"
                        else -> "Use a secondary account to curate your Home feed"
                    },
                    icon = VisionIcons.Account,
                    onClick = onOpenYouTubeLogin,
                )
                if (ytConnected) {
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = "Use YouTube Home feed",
                        description = "Show personalized recommendations instead of local taste feed",
                        checked = settings.useCookieFeed,
                        onCheckedChange = { enabled ->
                            AppSettingsStore.update { it.copy(useCookieFeed = enabled) }
                            onFeedSourceChanged()
                        },
                    )
                    SettingsDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showSignOutDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Sign out & clear cookies",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = palette.danger,
                        )
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("Default tab")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Filter selected first when opening Home.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HomeTabChoices.forEach { tab ->
                            NuvioChip(
                                label = tab,
                                selected = settings.defaultHomeTab == tab,
                                onClick = {
                                    if (settings.defaultHomeTab != tab) {
                                        AppSettingsStore.update { it.copy(defaultHomeTab = tab) }
                                        onFeedSourceChanged()
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("Interests")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Used to personalize your zero-login For You feed on this device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        VISION_TOPIC_CATALOG.forEach { topic ->
                            val isSelected = topic in settings.preferredTopics
                            NuvioChip(
                                label = topic,
                                selected = isSelected,
                                onClick = {
                                    AppSettingsStore.update { current ->
                                        val updated = if (topic in current.preferredTopics) {
                                            current.preferredTopics - topic
                                        } else {
                                            current.preferredTopics + topic
                                        }
                                        current.copy(preferredTopics = updated, onboardingCompleted = true)
                                    }
                                    onFeedSourceChanged()
                                },
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("Hero & Filtering")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                SettingsSwitchRow(
                    title = "Square music Hero cover",
                    description = "Borrow native 1:1 album art from YouTube Music for the top Hero",
                    checked = settings.useSquareMusicHero,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(useSquareMusicHero = enabled) }
                    },
                )
                SettingsDividerFull()
                SettingsSwitchRow(
                    title = "Hide Shorts in Home feed",
                    description = "Filter out clips 60 seconds or shorter when syncing feed",
                    checked = settings.skipShortsInFeed,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(skipShortsInFeed = enabled) }
                        onFeedSourceChanged()
                    },
                )
            }
        }

        item {
            SettingsSectionLabel("Video Autoplay")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = settings.autoplayMode.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AutoplayMode.entries.forEach { mode ->
                            NuvioChip(
                                label = mode.label,
                                selected = settings.autoplayMode == mode,
                                onClick = { AppSettingsStore.update { it.copy(autoplayModeKey = mode.key) } },
                            )
                        }
                    }
                }
                SettingsDividerFull()
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Autoplay Sound",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = palette.textPrimary,
                    )
                    Text(
                        text = settings.autoplaySound.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AutoplaySound.entries.forEach { sound ->
                            NuvioChip(
                                label = sound.label,
                                selected = settings.autoplaySound == sound,
                                onClick = { AppSettingsStore.update { it.copy(autoplaySoundKey = sound.key) } },
                            )
                        }
                    }
                }
            }
        }

        item {
            SettingsSectionLabel("Scrolling")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                SettingsSwitchRow(
                    title = "Hide header on scroll",
                    description = "Slides away on scroll down and pulls back on scroll up",
                    checked = settings.collapseHeaderOnScroll,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(collapseHeaderOnScroll = enabled) }
                    },
                )
            }
        }
    }

    if (showSignOutDialog) {
        NuvioAlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = "Sign out of YouTube?",
            message = "This deletes your encrypted session cookies and switches Home back to the local recommendation engine.",
            confirmLabel = "Sign out",
            destructive = true,
            onConfirm = {
                showSignOutDialog = false
                YouTubeCookieStore.clearSession()
                onFeedSourceChanged()
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaybackSubPage(settings: AppSettings) {
    val palette = MaterialTheme.nuvioPalette
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            SettingsSectionLabel("Quality")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Preferred starting resolution.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QualityChoices.forEach { (height, label) ->
                            NuvioChip(
                                label = label,
                                selected = settings.defaultQualityHeight == height,
                                onClick = { AppSettingsStore.update { it.copy(defaultQualityHeight = height) } },
                            )
                        }
                    }
                }
                SettingsDividerFull()
                SettingsSwitchRow(
                    title = "Prefer H.264 codec",
                    description = "Fastest hardware decode and lower battery usage",
                    checked = settings.preferH264,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(preferH264 = enabled) }
                    },
                )
                SettingsDividerFull()
                SettingsSwitchRow(
                    title = "Ambient mode",
                    description = "Live edge-matched color glow behind the portrait player",
                    checked = settings.ambientMode,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(ambientMode = enabled) }
                    },
                )
                SettingsDividerFull()
                SettingsSwitchRow(
                    title = "Edge-to-edge portrait video",
                    description = "Extend video behind the status bar",
                    checked = settings.immersivePortraitVideo,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(immersivePortraitVideo = enabled) }
                    },
                )
                SettingsDividerFull()
                SettingsSwitchRow(
                    title = "Show Lyrics button",
                    description = "Synced LRC lyrics panel via open-source LRCLIB",
                    checked = settings.showLyricsButton,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(showLyricsButton = enabled) }
                    },
                )
            }
        }

        item {
            SettingsSectionLabel("SponsorBlock")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                SettingsSwitchRow(
                    title = "Enable SponsorBlock",
                    description = "Skip sponsors, intros, outros, and self-promo (hash-prefix privacy)",
                    checked = settings.sponsorBlockEnabled,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(sponsorBlockEnabled = enabled) }
                    },
                )
                SettingsDividerFull()
                SettingsSwitchRow(
                    title = "Auto-skip segments",
                    description = "Jump past sponsor segments automatically with an Undo pill",
                    checked = settings.sponsorBlockAutoSkip,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(sponsorBlockAutoSkip = enabled) }
                    },
                )
            }
        }

        item {
            SettingsSectionLabel("Speed and queue")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                SettingsSwitchRow(
                    title = "Autoplay Up Next radio",
                    description = "Continue into the next related track when playback ends",
                    checked = settings.autoplayRadio,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(autoplayRadio = enabled) }
                    },
                )
                SettingsDividerFull()
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Default playback speed",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = palette.textPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SpeedChoices.forEach { spd ->
                            NuvioChip(
                                label = formatSpeedLabel(spd),
                                selected = abs(settings.defaultSpeed - spd) < 0.01f,
                                onClick = { AppSettingsStore.update { it.copy(defaultSpeed = spd) } },
                            )
                        }
                    }
                }
                SettingsDividerFull()
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Double-tap seek step",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = palette.textPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SeekStepChoices.forEach { sec ->
                            NuvioChip(
                                label = "${sec}s",
                                selected = settings.doubleTapSeekSec == sec,
                                onClick = { AppSettingsStore.update { it.copy(doubleTapSeekSec = sec) } },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GesturesSubPage(settings: AppSettings) {
    val palette = MaterialTheme.nuvioPalette
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            SettingsSectionLabel("Gestures")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                SettingsSwitchRow(
                    title = "Brightness and volume swipes",
                    description = "Vertical edge swipes in fullscreen landscape",
                    checked = settings.fullscreenSwipeGestures,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(fullscreenSwipeGestures = enabled) }
                    },
                )
                SettingsDividerFull()
                SettingsSwitchRow(
                    title = "Hold for 2x speed",
                    description = "Long-press on video to speed up until released",
                    checked = settings.holdTo2xSpeed,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(holdTo2xSpeed = enabled) }
                    },
                )
            }
        }

        item {
            SettingsSectionLabel("Overlay")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Auto-hide controls after",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = palette.textPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HideDelayChoices.forEach { (ms, label) ->
                            NuvioChip(
                                label = label,
                                selected = settings.controlsHideMs == ms,
                                onClick = { AppSettingsStore.update { it.copy(controlsHideMs = ms) } },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DataSubPage(
    refreshToken: Int,
    onClearHistory: () -> Unit,
    onClearSearches: () -> Unit,
    onClearCache: () -> Unit,
    onResetDefaults: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    val settings by AppSettingsStore.state.collectAsState()
    val profile = remember(refreshToken) { TasteStore.profile }
    val cachedCount = remember(refreshToken) { YouTubeEngine.cachedStreamCount() }
    var confirmAction by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            SettingsSectionLabel("Storage")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatRow("Watch history", "${profile.history.size}")
                    StatRow("Saved videos", "${profile.saved.size}")
                    StatRow("Local playlists", "${profile.playlists.size}")
                    StatRow("Liked tracks", "${profile.likedIds.size}")
                    StatRow("Hidden channels", "${profile.blockedChannels.size}")
                    StatRow("Recent searches", "${profile.searches.size}")
                    StatRow("Cached streams", "$cachedCount")
                }
                SettingsDividerFull()
                SettingsSwitchRow(
                    title = "Save to Downloads",
                    description = if (settings.saveDownloadsToPublicStorage) {
                        "Saved in Downloads/VISION"
                    } else {
                        "In-app only"
                    },
                    checked = settings.saveDownloadsToPublicStorage,
                    onCheckedChange = { enabled ->
                        AppSettingsStore.update { it.copy(saveDownloadsToPublicStorage = enabled) }
                    },
                )
            }
        }

        item {
            SettingsSectionLabel("Actions")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                SettingsNavRow(
                    title = "Clear watch history",
                    description = "Also resets learned artist scoring",
                    icon = VisionIcons.History,
                    showChevron = false,
                    onClick = { confirmAction = "history" },
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "Clear search history",
                    description = "Removes recent search entries",
                    icon = VisionIcons.SearchOff,
                    showChevron = false,
                    onClick = { confirmAction = "searches" },
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "Clear stream cache",
                    description = "Forces fresh stream extraction on next play",
                    icon = VisionIcons.Reload,
                    showChevron = false,
                    onClick = onClearCache,
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "Clear hidden channels & feedback",
                    description = "Restore channels marked \"Don't recommend\"",
                    icon = VisionIcons.BlockChannel,
                    showChevron = false,
                    onClick = { TasteStore.clearBlockedChannels() },
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "Reset all settings",
                    description = "Restore default theme, feed and player settings",
                    icon = VisionIcons.Reload,
                    iconTint = palette.danger,
                    showChevron = false,
                    onClick = { confirmAction = "reset" },
                )
            }
        }
    }

    confirmAction?.let { action ->
        val (title, body, onConfirm) = when (action) {
            "history" -> Triple("Clear watch history?", "Removes watch history, searches and artist scoring.", onClearHistory)
            "searches" -> Triple("Clear search history?", "Removes all saved search queries.", onClearSearches)
            else -> Triple("Reset all settings?", "Restores theme, Home and Player defaults.", onResetDefaults)
        }
        NuvioAlertDialog(
            onDismissRequest = { confirmAction = null },
            title = title,
            message = body,
            confirmLabel = if (action == "reset") "Reset" else "Clear",
            destructive = action == "reset",
            onConfirm = {
                onConfirm()
                confirmAction = null
            },
        )
    }
}

@Composable
private fun AboutSubPage() {
    val palette = MaterialTheme.nuvioPalette
    val context = LocalContext.current
    val updateState by AppUpdater.state.collectAsState()
    val availableUpdate by AppUpdater.availableRelease.collectAsState()
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item {
            SettingsCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    VisionWordmark(fontSize = 26.sp, color = palette.textPrimary)
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textMuted,
                    )
                }
            }
        }

        item {
            SettingsSectionLabel("Updates")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                val (updateTitle, updateDesc) = when (val s = updateState) {
                    UpdateState.Checking -> "Checking for updates..." to "Contacting GitHub Releases"
                    is UpdateState.Downloading -> "Downloading v${s.release.version}" to "Tap to view progress"
                    is UpdateState.Verifying -> "Verifying v${s.release.version}" to "Checking file signature"
                    is UpdateState.ReadyToInstall -> "Install v${s.release.version}" to "Update downloaded and ready"
                    is UpdateState.Available -> "Update to v${s.release.version}" to "New release available on GitHub"
                    is UpdateState.UpToDate -> "Check for updates" to "You're on the latest version"
                    is UpdateState.Error -> "Check for updates" to s.message
                    UpdateState.Idle -> {
                        val avail = availableUpdate
                        if (avail != null) {
                            "Update to v${avail.version}" to "New release available on GitHub"
                        } else {
                            "Check for updates" to "Pull latest release from GitHub"
                        }
                    }
                }
                SettingsNavRow(
                    title = updateTitle,
                    description = updateDesc,
                    icon = VisionIcons.Download,
                    onClick = {
                        when (updateState) {
                            is UpdateState.Downloading,
                            is UpdateState.Verifying,
                            is UpdateState.ReadyToInstall,
                            is UpdateState.Available,
                            -> AppUpdater.showSheet()
                            else -> AppUpdater.checkForUpdates(manual = true)
                        }
                    },
                )
                SettingsDivider()
                SettingsNavRow(
                    title = "GitHub releases",
                    description = "Browse APKs including unminified builds",
                    icon = VisionIcons.ExternalLink,
                    onClick = {
                        AppUpdater.openReleaseInBrowser(
                            context,
                            "https://github.com/aniirudhhh/vision-yt/releases",
                        )
                    },
                )
            }
        }

        item {
            SettingsSectionLabel("Engine")
            Spacer(Modifier.height(8.dp))
            SettingsCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatRow("Extractor", "NewPipeExtractor")
                    StatRow("Player", "Media3 ExoPlayer 1.9.2")
                    StatRow("Streaming", "In-memory DASH + OkHttp")
                    StatRow("Typeface", "JetBrains Sans")
                    StatRow("Storage", "Local JSON, no cookies")
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    val palette = MaterialTheme.nuvioPalette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = palette.surface,
        shape = RoundedCornerShape(NuvioRadius.xxl),
        border = BorderStroke(0.5.dp, palette.borderSubtle),
    ) {
        Column(content = content)
    }
}

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.nuvioPalette.textMuted,
        modifier = Modifier.padding(horizontal = 24.dp),
    )
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 66.dp),
        thickness = 0.5.dp,
        color = MaterialTheme.nuvioPalette.borderSubtle,
    )
}

@Composable
private fun SettingsDividerFull() {
    HorizontalDivider(
        thickness = 0.5.dp,
        color = MaterialTheme.nuvioPalette.borderSubtle,
    )
}

@Composable
private fun SettingsNavRow(
    title: String,
    description: String?,
    icon: ImageVector,
    iconTint: Color? = null,
    showChevron: Boolean = true,
    onClick: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    val resolvedTint = iconTint ?: palette.accent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(36.dp),
            color = resolvedTint.copy(alpha = 0.12f),
            shape = RoundedCornerShape(NuvioRadius.lg),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = palette.textPrimary,
            )
            if (!description.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                    modifier = Modifier.alpha(0.92f),
                )
            }
        }
        if (showChevron) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = VisionIcons.ChevronRight,
                contentDescription = null,
                tint = palette.textMuted.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = palette.textPrimary,
            )
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.textMuted,
                uncheckedTrackColor = palette.borderDefault,
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    val palette = MaterialTheme.nuvioPalette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = palette.textPrimary,
        )
    }
}
