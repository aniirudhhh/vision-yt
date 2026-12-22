package com.nuvioyt.app.ui.screens

import com.nuvioyt.app.ui.components.VisionIcons

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import com.nuvioyt.app.ui.nuvio.components.NuvioFloatingBottomSheet
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetActionRow
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.nuvioyt.app.data.ChannelNavRequest
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.data.YouTubeEngine
import com.nuvioyt.app.data.formatDuration
import com.nuvioyt.app.ui.components.VideoFeedCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private val NuvioBg = Color.Black
private val NuvioSurfaceCard = Color(0xFF1A1A1A)
private val NuvioBorderDefault = Color(0xFF252A2A)
private val NuvioTextPrimary = Color(0xFFF5F7F8)
private val NuvioTextMuted = Color(0xFF969CA3)

private val DiscoverCatalogOptions = listOf(
    "for_you" to "For You",
    "bhojpuri" to "Bhojpuri Hits",
    "jhankar" to "90s Jhankar",
    "arijit" to "Arijit & Hindi",
    "trending" to "Trending",
)

private val DiscoverLengthOptions = listOf(
    "all" to "All Videos",
    "songs" to "Songs (< 8m)",
    "long" to "Long (8m+)",
)

/**
 * Pixel-faithful port of NuvioMobile's SearchScreen + SearchDiscoverContent + NuvioInputField
 * + NuvioDropdownChip, backed by on-device NewPipeExtractor & local TasteStore.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SearchScreen(
    feeds: TasteStore.FeedData?,
    onPlayVideo: (VideoItem) -> Unit,
    onOpenChannel: (ChannelNavRequest) -> Unit = {},
    onMoreClick: (VideoItem) -> Unit = {},
) {
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val openVideo: (VideoItem) -> Unit = { item ->
        focusManager.clearFocus()
        keyboardController?.hide()
        onPlayVideo(item)
    }

    var query by rememberSaveable { mutableStateOf("") }
    var lastRequestedQuery by rememberSaveable { mutableStateOf<String?>(null) }
    var isSearchFocused by remember { mutableStateOf(false) }
    var isSearching by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var recentSearches by remember { mutableStateOf(TasteStore.profile.searches) }
    val scope = rememberCoroutineScope()

    var selectedCatalogKey by rememberSaveable { mutableStateOf("for_you") }
    var selectedLengthKey by rememberSaveable { mutableStateOf("all") }

    val discoverInFocus by remember(query, listState) {
        derivedStateOf { query.isBlank() && listState.firstVisibleItemIndex > 0 }
    }
    val headerTitle = if (discoverInFocus) "Discover" else "Search"

    // Hide the soft keyboard only on a real user scroll drag (never on tap wobble,
    // adjustResize layout passes, or Recent Searches insertion).
    val keyboardHideOnScroll = remember(focusManager, keyboardController) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && abs(available.y) > 12f && isSearchFocused) {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
                return Offset.Zero
            }
        }
    }

    // Exact Nuvio 350ms debounced live search as you type + always reset list scroll to top.
    LaunchedEffect(query) {
        val normalized = query.trim()
        recentSearches = TasteStore.profile.searches
        if (normalized.isBlank()) {
            lastRequestedQuery = null
            results = emptyList()
            isSearching = false
            runCatching { listState.scrollToItem(0) }
            return@LaunchedEffect
        }
        delay(350)
        isSearching = true
        lastRequestedQuery = normalized
        runCatching { listState.scrollToItem(0) }
        val found = YouTubeEngine.searchVideos(normalized)
        results = found
        isSearching = false
        runCatching { listState.scrollToItem(0) }
        if (found.isNotEmpty()) {
            TasteStore.recordSearch(normalized)
            recentSearches = TasteStore.profile.searches
        }
    }

    val discoverItems = remember(feeds, selectedCatalogKey, selectedLengthKey) {
        val base = when (selectedCatalogKey) {
            "bhojpuri" -> feeds?.bhojpuri.orEmpty()
            "jhankar" -> feeds?.jhankar.orEmpty()
            "arijit" -> feeds?.arijit.orEmpty()
            "trending" -> feeds?.trending.orEmpty()
            else -> feeds?.forYou.orEmpty()
        }
        when (selectedLengthKey) {
            "songs" -> base.filter { it.durationSec in 1..480 }
            "long" -> base.filter { it.durationSec > 480 }
            else -> base
        }
    }
    val selectedCatalogLabel = DiscoverCatalogOptions.firstOrNull { it.first == selectedCatalogKey }?.second ?: "For You"
    val selectedLengthLabel = DiscoverLengthOptions.firstOrNull { it.first == selectedLengthKey }?.second ?: "All Videos"

    // Keep header + search input outside LazyColumn's stickyHeader so inserting Recent searches
    // or resizing for the IME never detaches the TextField's InputConnection.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NuvioBg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(NuvioBg)
                .statusBarsPadding(),
        ) {
            AnimatedContent(
                targetState = headerTitle,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "search_header_title",
            ) { currentTitle ->
                Text(
                    text = currentTitle,
                    color = NuvioTextPrimary,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
                )
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .onFocusChanged { state ->
                        val gained = state.isFocused && !isSearchFocused
                        isSearchFocused = state.isFocused
                        if (gained) {
                            keyboardController?.show()
                        }
                    },
                singleLine = true,
                shape = RoundedCornerShape(16.dp), // NuvioTokens.Radius.xl
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(
                    onSearch = {
                        val normalized = query.trim()
                        if (normalized.length >= 2) {
                            TasteStore.recordSearch(normalized)
                            recentSearches = TasteStore.profile.searches
                        }
                        scope.launch { runCatching { listState.scrollToItem(0) } }
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    },
                ),
                placeholder = {
                    Text(
                        text = "Search videos, songs, artists...",
                        color = NuvioTextMuted,
                        fontSize = 16.sp,
                    )
                },
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = NuvioTextPrimary,
                    textDirection = TextDirection.Content,
                ),
                trailingIcon = if (query.isNotBlank()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = VisionIcons.Close,
                                contentDescription = "Clear",
                                tint = NuvioTextMuted,
                            )
                        }
                    }
                } else {
                    null
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.nuvioPalette.borderSelected,
                    unfocusedBorderColor = MaterialTheme.nuvioPalette.borderDefault,
                    focusedContainerColor = MaterialTheme.nuvioPalette.surface,
                    unfocusedContainerColor = MaterialTheme.nuvioPalette.surface,
                    cursorColor = MaterialTheme.nuvioPalette.accent,
                ),
            )

            Spacer(Modifier.height(14.dp))
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 112.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .nestedScroll(keyboardHideOnScroll),
        ) {

        if (query.isBlank()) {
            // Nuvio-style Recent Searches section (always visible when non-empty so users can tap back instantly)
            if (recentSearches.isNotEmpty()) {
                item(key = "recent_searches") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Recent searches",
                                color = NuvioTextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Clear all",
                                color = NuvioTextMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        TasteStore.clearSearches()
                                        recentSearches = emptyList()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        val visibleRecents = if (isSearchFocused) recentSearches else recentSearches.take(5)
                        visibleRecents.forEach { recent ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        query = recent
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        scope.launch { runCatching { listState.scrollToItem(0) } }
                                    }
                                    .padding(start = 4.dp, end = 0.dp, top = 2.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = VisionIcons.History,
                                    contentDescription = null,
                                    tint = NuvioTextMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = recent,
                                    color = NuvioTextPrimary,
                                    fontSize = 15.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        TasteStore.removeSearch(recent)
                                        recentSearches = TasteStore.profile.searches
                                    },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = VisionIcons.Close,
                                        contentDescription = "Remove",
                                        tint = NuvioTextMuted,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                }
            }

            // Exact Nuvio Discover Header + Dropdown Chips + Context Label + 2-Column Grid
            item(key = "discover_header") {
                Text(
                    text = "Discover",
                    color = NuvioTextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
            }

            item(key = "discover_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    NuvioDropdownChip(
                        title = "Catalog",
                        label = selectedCatalogLabel,
                        selectedKey = selectedCatalogKey,
                        options = DiscoverCatalogOptions,
                        onSelected = { selectedCatalogKey = it },
                    )
                    NuvioDropdownChip(
                        title = "Length",
                        label = selectedLengthLabel,
                        selectedKey = selectedLengthKey,
                        options = DiscoverLengthOptions,
                        onSelected = { selectedLengthKey = it },
                    )
                }
            }

            item(key = "discover_context") {
                Text(
                    text = "YouTube · $selectedCatalogLabel · $selectedLengthLabel",
                    color = NuvioTextMuted,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                )
            }

            if (discoverItems.isEmpty()) {
                items(3) {
                    SkeletonGridRow()
                }
            } else {
                val rows = (discoverItems.size + 1) / 2
                items(count = rows, key = { "disc_row_$it" }) { rowIndex ->
                    val left = discoverItems[rowIndex * 2]
                    val right = discoverItems.getOrNull(rowIndex * 2 + 1)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DiscoverPosterCard(
                            item = left,
                            onClick = { openVideo(left) },
                            modifier = Modifier.weight(1f),
                        )
                        if (right != null) {
                            DiscoverPosterCard(
                                item = right,
                                onClick = { openVideo(right) },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            val normalized = query.trim()
            val waiting = lastRequestedQuery != normalized
            when {
                waiting || (isSearching && results.isEmpty()) -> {
                    items(3) { SkeletonListRow() }
                }

                results.isEmpty() -> {
                    item(key = "search_empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(NuvioSurfaceCard)
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "No results found",
                                color = NuvioTextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Try another song, artist, or keyword.",
                                color = NuvioTextMuted,
                                fontSize = 14.sp,
                            )
                        }
                    }
                }

                else -> {
                    items(results, key = { it.id }) { item ->
                        VideoFeedCard(
                            item = item,
                            onClick = { openVideo(item) },
                            onChannelClick = {
                                focusManager.clearFocus()
                                keyboardController?.hide()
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NuvioDropdownChip(
    title: String,
    label: String,
    selectedKey: String,
    options: List<Pair<String, String>>,
    onSelected: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(NuvioSurfaceCard)
            .clickable { open = true }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = NuvioTextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            imageVector = VisionIcons.ChevronDown,
            contentDescription = null,
            tint = NuvioTextMuted,
            modifier = Modifier.size(18.dp),
        )
    }

    if (open) {
        val palette = MaterialTheme.nuvioPalette
        NuvioFloatingBottomSheet(
            onDismissRequest = { open = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 14.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(options, key = { it.first }) { (key, optLabel) ->
                        val active = key == selectedKey
                        NuvioSheetActionRow(
                            title = optLabel,
                            selected = active,
                            onClick = {
                                onSelected(key)
                                scope.launch {
                                    sheetState.hide()
                                    open = false
                                }
                            },
                            trailingContent = if (active) {
                                {
                                    Icon(
                                        VisionIcons.Check,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            } else null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoverPosterCard(
    item: VideoItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .background(NuvioSurfaceCard),
        ) {
            val preferredUrl = remember(item.id, item.thumbnail) {
                if (item.id.length == 11 && item.thumbnail.contains("ytimg.com")) {
                    "https://i.ytimg.com/vi/${item.id}/maxresdefault.jpg"
                } else {
                    item.thumbnail
                }
            }
            var thumbUrl by remember(preferredUrl, item.thumbnail) { mutableStateOf(preferredUrl) }
            AsyncImage(
                model = thumbUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                onError = { if (thumbUrl != item.thumbnail) thumbUrl = item.thumbnail },
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xCC000000))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            ) {
                Text(
                    text = formatDuration(item.durationSec),
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.title,
            color = NuvioTextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 17.sp,
        )
        Text(
            text = item.author,
            color = NuvioTextMuted,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SkeletonGridRow() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(2) {
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NuvioSurfaceCard),
                )
                Spacer(Modifier.height(6.dp))
                Box(
                    Modifier
                        .fillMaxWidth(0.85f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(NuvioSurfaceCard),
                )
            }
        }
    }
}

@Composable
private fun SkeletonListRow() {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(NuvioSurfaceCard),
        )
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier
                .fillMaxWidth(0.75f)
                .height(14.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(NuvioSurfaceCard),
        )
    }
}
