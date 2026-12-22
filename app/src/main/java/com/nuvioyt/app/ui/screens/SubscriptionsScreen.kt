package com.nuvioyt.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.nuvioyt.app.data.ChannelEngine
import com.nuvioyt.app.data.ChannelNavRequest
import com.nuvioyt.app.data.InnerTubeFeedClient
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.data.YouTubeCookieStore
import com.nuvioyt.app.ui.components.VideoFeedCard
import com.nuvioyt.app.ui.nuvio.components.NuvioChip
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import kotlinx.coroutines.launch

/**
 * Subscriptions screen combining:
 * - Horizontal row of locally subscribed channels (tap avatar -> Channel Profile)
 * - Merged latest uploads feed (Local subscriptions OR real YouTube FEsubscriptions when signed in)
 * - Pull-to-refresh + clean empty state
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsScreen(
    refreshToken: Int,
    onPlayVideo: (VideoItem) -> Unit,
    onOpenChannel: (ChannelNavRequest) -> Unit,
    onExploreClick: () -> Unit,
    onMoreClick: (VideoItem) -> Unit = {},
) {
    val palette = MaterialTheme.nuvioPalette
    val scope = rememberCoroutineScope()
    val ytConnected by YouTubeCookieStore.isConnected.collectAsState()
    val localChannels = remember(refreshToken) { TasteStore.profile.subscribedChannels }

    var sourceMode by remember(ytConnected, localChannels.isEmpty()) {
        mutableStateOf(if (localChannels.isEmpty() && ytConnected) "youtube" else "local")
    }
    var videos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }

    fun reload() {
        isLoading = true
        scope.launch {
            videos = when {
                sourceMode == "youtube" && ytConnected -> InnerTubeFeedClient.fetchSubscriptionsFeed()
                else -> ChannelEngine.loadLocalSubscriptionsFeed(localChannels)
            }
            isLoading = false
        }
    }

    LaunchedEffect(sourceMode, refreshToken, ytConnected, localChannels.size) {
        if (sourceMode == "local" && localChannels.isEmpty()) {
            videos = emptyList()
            isLoading = false
        } else {
            reload()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Subscriptions",
                style = MaterialTheme.typography.displayLarge,
                color = palette.textPrimary,
            )
        }

        // Source toggle chips when YouTube account is connected
        if (ytConnected) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NuvioChip(
                    label = "Local (${localChannels.size})",
                    selected = sourceMode == "local",
                    onClick = { sourceMode = "local" },
                    compact = true,
                )
                NuvioChip(
                    label = "YouTube",
                    selected = sourceMode == "youtube",
                    onClick = { sourceMode = "youtube" },
                    compact = true,
                )
            }
        }

        // Horizontal subscribed channels strip
        if (localChannels.isNotEmpty() && sourceMode == "local") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                localChannels.forEach { ch ->
                    Column(
                        modifier = Modifier
                            .width(64.dp)
                            .clickable {
                                onOpenChannel(ChannelNavRequest(name = ch.name, url = ch.url, avatar = ch.avatar))
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceCard)
                                .border(0.5.dp, palette.borderStrong, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (ch.avatar.isNotBlank()) {
                                AsyncImage(
                                    model = ch.avatar,
                                    contentDescription = ch.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Text(
                                    text = ch.name.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = ch.name,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        val refreshState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = isLoading && videos.isNotEmpty(),
            onRefresh = ::reload,
            state = refreshState,
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = refreshState,
                    isRefreshing = isLoading && videos.isNotEmpty(),
                    containerColor = palette.surfaceCard,
                    color = palette.accent,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            when {
                isLoading && videos.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = palette.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                    }
                }

                sourceMode == "local" && localChannels.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "No channels subscribed yet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Tap any channel avatar or name on Home, Search, or the Player to open its profile and subscribe locally.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(40.dp))
                                .background(palette.accent)
                                .clickable(onClick = onExploreClick)
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                        ) {
                            Text(
                                text = "Explore channels",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.onAccent,
                            )
                        }
                    }
                }

                videos.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No uploads found right now. Pull down to retry.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(top = 4.dp, bottom = 112.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(videos, key = { it.id }) { item ->
                            VideoFeedCard(
                                item = item,
                                onClick = { onPlayVideo(item) },
                                onChannelClick = {
                                    onOpenChannel(
                                        ChannelNavRequest(
                                            name = item.author,
                                            url = item.uploaderUrl,
                                            avatar = item.uploaderAvatar,
                                        )
                                    )
                                },
                                onMoreClick = { onMoreClick(item) },
                            )
                        }
                    }
                }
            }
        }
    }
}
