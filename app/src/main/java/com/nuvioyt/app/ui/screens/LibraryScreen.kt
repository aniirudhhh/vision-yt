package com.nuvioyt.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nuvioyt.app.data.AppSettingsStore
import com.nuvioyt.app.data.ChannelNavRequest
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.ui.components.VideoFeedCard
import com.nuvioyt.app.ui.components.VideoListRow
import com.nuvioyt.app.ui.nuvio.components.NuvioChip
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette

@Composable
fun LibraryScreen(
    refreshToken: Int,
    onCleared: () -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onOpenChannel: (ChannelNavRequest) -> Unit = {},
) {
    val palette = MaterialTheme.nuvioPalette
    val settings by AppSettingsStore.state.collectAsState()
    var tab by remember { mutableIntStateOf(0) } // 0=History, 1=Saved, 2=Liked
    val profile = remember(refreshToken) { TasteStore.profile }
    val likedVideos = remember(refreshToken) {
        val byId = (profile.history + profile.saved).associateBy { it.id }
        profile.likedIds.mapNotNull { byId[it] }
    }
    val items = when (tab) {
        0 -> profile.history
        1 -> profile.saved
        else -> likedVideos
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
                text = "Library",
                style = MaterialTheme.typography.displayLarge,
                color = palette.textPrimary,
            )
            if (tab == 0 && profile.history.isNotEmpty()) {
                TextButton(onClick = {
                    TasteStore.clearHistory()
                    onCleared()
                }) {
                    Text(
                        text = "Clear",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.accent,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NuvioChip("History ${profile.history.size}", tab == 0, { tab = 0 }, compact = true)
            NuvioChip("Saved ${profile.saved.size}", tab == 1, { tab = 1 }, compact = true)
            NuvioChip("Liked ${likedVideos.size}", tab == 2, { tab = 2 }, compact = true)
        }

        Box(modifier = Modifier.fillMaxSize()) {
            if (items.isEmpty()) {
                Text(
                    text = when (tab) {
                        0 -> "No watch history yet"
                        1 -> "No saved videos yet"
                        else -> "No liked videos yet"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textMuted,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(top = 8.dp, bottom = 112.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(items, key = { it.id }) { item ->
                        val openCh = {
                            onOpenChannel(
                                ChannelNavRequest(
                                    name = item.author,
                                    url = item.uploaderUrl,
                                    avatar = item.uploaderAvatar,
                                )
                            )
                        }
                        if (settings.compactLibraryList) {
                            VideoListRow(item = item, onClick = { onPlayVideo(item) }, onChannelClick = openCh)
                        } else {
                            VideoFeedCard(item = item, onClick = { onPlayVideo(item) }, onChannelClick = openCh)
                        }
                    }
                }
            }
        }
    }
}
