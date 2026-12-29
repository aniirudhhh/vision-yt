package com.nuvioyt.app.ui.screens

import com.nuvioyt.app.ui.components.VisionIcons

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import com.nuvioyt.app.ui.nuvio.components.NuvioChip
import com.nuvioyt.app.ui.nuvio.components.NuvioFloatingBottomSheet
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.nuvioyt.app.data.ChannelEngine
import com.nuvioyt.app.data.ChannelNavRequest
import com.nuvioyt.app.data.ChannelPlaylistItem
import com.nuvioyt.app.data.SearchFilter
import com.nuvioyt.app.data.SearchResultItem
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.data.YouTubeEngine
import com.nuvioyt.app.data.formatSubscribers
import com.nuvioyt.app.ui.components.SkeletonVideoFeedList
import com.nuvioyt.app.ui.components.SkeletonVideoListRows
import com.nuvioyt.app.ui.components.VideoFeedCard
import com.nuvioyt.app.ui.components.VideoListRow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.Page
import kotlin.math.abs

private val NuvioBg = Color.Black
private val NuvioSurfaceCard = Color(0xFF1A1A1A)
private val NuvioTextPrimary = Color(0xFFF5F7F8)
private val NuvioTextMuted = Color(0xFF969CA3)

/**
 * Clean monochrome Search screen with mixed results (videos, channels, playlists),
 * native filter chips, infinite lazy loading, and recent search history.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    feeds: TasteStore.FeedData? = null,
    focusRequestNonce: Int = 0,
    onPlayVideo: (VideoItem) -> Unit,
    onOpenChannel: (ChannelNavRequest) -> Unit = {},
    onMoreClick: (VideoItem) -> Unit = {},
) {
    val palette = MaterialTheme.nuvioPalette
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    var lastHandledFocusNonce by remember { mutableStateOf(focusRequestNonce) }
    LaunchedEffect(focusRequestNonce) {
        if (focusRequestNonce == lastHandledFocusNonce) return@LaunchedEffect
        lastHandledFocusNonce = focusRequestNonce
        runCatching {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }
    val openVideo: (VideoItem) -> Unit = { item ->
        focusManager.clearFocus()
        keyboardController?.hide()
        onPlayVideo(item)
    }

    var query by rememberSaveable { mutableStateOf("") }
    var submittedQuery by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedFilter by rememberSaveable { mutableStateOf(SearchFilter.ALL) }
    var lastRequestedQuery by rememberSaveable { mutableStateOf<String?>(null) }
    var lastRequestedFilter by rememberSaveable { mutableStateOf(SearchFilter.ALL) }
    var isSearchFocused by remember { mutableStateOf(false) }
    var isSearching by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<SearchResultItem>>(emptyList()) }
    var remoteSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var searchNextPage by remember { mutableStateOf<Page?>(null) }
    var cachedQuery by remember { mutableStateOf<String?>(null) }
    var filterPages by remember { mutableStateOf<Map<SearchFilter, YouTubeEngine.SearchPage>>(emptyMap()) }
    var recentSearches by remember { mutableStateOf(TasteStore.profile.searches) }
    val scope = rememberCoroutineScope()

    val showSuggestions = isSearchFocused && query.isNotBlank()
    val mergedSuggestions = remember(query, recentSearches, remoteSuggestions) {
        YouTubeEngine.mergeSearchSuggestions(
            query = query,
            recentSearches = recentSearches,
            remoteSuggestions = remoteSuggestions,
        )
    }

    var activePlaylist by remember { mutableStateOf<ChannelPlaylistItem?>(null) }
    var playlistVideos by remember { mutableStateOf<List<VideoItem>>(emptyList()) }
    var isLoadingPlaylist by remember { mutableStateOf(false) }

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

    // Load remote playlist preview sheet items when a playlist result is tapped.
    LaunchedEffect(activePlaylist?.url) {
        val pl = activePlaylist ?: return@LaunchedEffect
        playlistVideos = emptyList()
        isLoadingPlaylist = true
        try {
            playlistVideos = ChannelEngine.loadPlaylistVideos(pl.url)
        } finally {
            isLoadingPlaylist = false
        }
    }

    // Submit a query (from keyboard Search, voice search, suggestion, or recent search).
    fun submitSearch(rawQuery: String) {
        val normalized = rawQuery.trim()
        if (normalized.isBlank()) return
        val isNewQuery = lastRequestedQuery != normalized
        query = normalized
        if (isNewQuery) {
            selectedFilter = SearchFilter.ALL
            filterPages = emptyMap()
            cachedQuery = normalized
            results = emptyList()
            searchNextPage = null
            isLoadingMore = false
            isSearching = true
            lastRequestedFilter = SearchFilter.ALL
        }
        submittedQuery = normalized
        focusManager.clearFocus()
        keyboardController?.hide()
        scope.launch { runCatching { listState.scrollToItem(0) } }
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                submitSearch(spoken)
            }
        }
    }

    fun launchVoiceSearch() {
        focusManager.clearFocus()
        keyboardController?.hide()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a video, channel, or topic")
        }
        try {
            voiceSearchLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "Voice search is not available on this device", Toast.LENGTH_SHORT).show()
        }
    }

    // Switch filters without ever showing stale items from the previous tab.
    fun selectFilter(filter: SearchFilter) {
        if (filter == selectedFilter) return
        val normalized = submittedQuery?.trim().orEmpty()
        selectedFilter = filter
        isLoadingMore = false
        val cached = if (cachedQuery == normalized) filterPages[filter] else null
        if (cached != null) {
            results = cached.items
            searchNextPage = cached.nextPage
            lastRequestedQuery = normalized
            lastRequestedFilter = filter
            isSearching = false
        } else {
            results = emptyList()
            searchNextPage = null
            lastRequestedFilter = filter
            isSearching = normalized.isNotBlank()
        }
    }

    // Fetch live YouTube autocomplete suggestions while user types.
    LaunchedEffect(query, isSearchFocused) {
        val normalized = query.trim()
        if (!isSearchFocused || normalized.isBlank()) {
            return@LaunchedEffect
        }
        delay(180)
        remoteSuggestions = YouTubeEngine.searchSuggestions(normalized)
    }

    // Clear results when the search box is emptied.
    LaunchedEffect(query) {
        recentSearches = TasteStore.profile.searches
        if (query.isBlank()) {
            submittedQuery = null
            remoteSuggestions = emptyList()
            cachedQuery = null
            filterPages = emptyMap()
            lastRequestedQuery = null
            lastRequestedFilter = selectedFilter
            results = emptyList()
            searchNextPage = null
            isSearching = false
            isLoadingMore = false
            runCatching { listState.scrollToItem(0) }
        }
    }

    // Run search for submitted query; instant cached filter switches.
    LaunchedEffect(submittedQuery, selectedFilter) {
        val normalized = submittedQuery?.trim().orEmpty()
        if (normalized.isBlank()) return@LaunchedEffect
        val cached = if (cachedQuery == normalized) filterPages[selectedFilter] else null
        if (cached != null) {
            results = cached.items
            searchNextPage = cached.nextPage
            lastRequestedQuery = normalized
            lastRequestedFilter = selectedFilter
            isSearching = false
            isLoadingMore = false
            runCatching { listState.scrollToItem(0) }
            return@LaunchedEffect
        }
        if (cachedQuery != normalized) {
            filterPages = emptyMap()
            cachedQuery = normalized
        }
        // Clear old items immediately so switching filters/queries shows a clean skeleton, never stale results.
        results = emptyList()
        searchNextPage = null
        isLoadingMore = false
        isSearching = true
        lastRequestedQuery = normalized
        lastRequestedFilter = selectedFilter
        runCatching { listState.scrollToItem(0) }
        val page = YouTubeEngine.searchPage(normalized, selectedFilter, null)
        results = page.items
        searchNextPage = page.nextPage
        filterPages = filterPages + (selectedFilter to page)
        isSearching = false
        runCatching { listState.scrollToItem(0) }
        if (page.items.isNotEmpty()) {
            TasteStore.recordSearch(normalized)
            recentSearches = TasteStore.profile.searches
        }
    }

    // Infinite lazy loading as user scrolls near the end of search results.
    LaunchedEffect(lastRequestedQuery, lastRequestedFilter) {
        val activeQuery = lastRequestedQuery ?: return@LaunchedEffect
        val activeFilter = lastRequestedFilter
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            searchNextPage.takeIf {
                it != null &&
                    !isLoadingMore &&
                    !isSearching &&
                    !showSuggestions &&
                    info.totalItemsCount > 0 &&
                    last >= info.totalItemsCount - 3
            }
        }.collect { page ->
            if (page == null) return@collect
            isLoadingMore = true
            try {
                val more = YouTubeEngine.searchPage(activeQuery, activeFilter, page)
                if (submittedQuery?.trim() == activeQuery && selectedFilter == activeFilter) {
                    val merged = YouTubeEngine.mergeSearchResults(results, more.items)
                    val nextCursor = if (more.items.isNotEmpty() && merged.size > results.size) {
                        more.nextPage
                    } else {
                        null
                    }
                    results = merged
                    searchNextPage = nextCursor
                    if (cachedQuery == activeQuery) {
                        filterPages = filterPages + (activeFilter to YouTubeEngine.SearchPage(merged, nextCursor))
                    }
                }
            } finally {
                isLoadingMore = false
            }
        }
    }

    // Keep header + search input outside LazyColumn so inserting Recent searches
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
            Text(
                text = "Search",
                color = NuvioTextPrimary,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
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
                        onSearch = { submitSearch(query) },
                    ),
                    placeholder = {
                        Text(
                            text = "Search videos, channels...",
                            color = NuvioTextMuted,
                            fontSize = 16.sp,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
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

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.nuvioPalette.surface)
                        .border(0.5.dp, MaterialTheme.nuvioPalette.borderDefault, CircleShape)
                        .clickable { launchVoiceSearch() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = VisionIcons.Mic,
                        contentDescription = "Voice search",
                        tint = NuvioTextPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (!showSuggestions && !submittedQuery.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SearchFilter.entries.forEach { filter ->
                        NuvioChip(
                            label = filter.label,
                            selected = selectedFilter == filter,
                            onClick = { selectFilter(filter) },
                            compact = true,
                        )
                    }
                }
            }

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
                        val visibleRecents = if (isSearchFocused) recentSearches else recentSearches.take(8)
                        visibleRecents.forEach { recent ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { submitSearch(recent) }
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
            } else {
                item(key = "search_idle_hint") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 72.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = VisionIcons.Search,
                            contentDescription = null,
                            tint = NuvioTextMuted.copy(alpha = 0.65f),
                            modifier = Modifier.size(34.dp),
                        )
                        Text(
                            text = "Search videos, channels, or playlists",
                            color = NuvioTextMuted,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        } else if (showSuggestions) {
            if (mergedSuggestions.isNotEmpty()) {
                items(mergedSuggestions, key = { "sug_${it.text.lowercase()}" }) { suggestion ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { submitSearch(suggestion.text) }
                            .padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            imageVector = if (suggestion.isRecent) VisionIcons.History else VisionIcons.Search,
                            contentDescription = null,
                            tint = NuvioTextMuted,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = suggestion.text,
                            color = NuvioTextPrimary,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { query = suggestion.text },
                            modifier = Modifier.size(40.dp),
                        ) {
                            Icon(
                                imageVector = VisionIcons.ArrowUp,
                                contentDescription = "Insert suggestion",
                                tint = NuvioTextMuted,
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(-45f),
                            )
                        }
                    }
                }
            } else {
                item(key = "search_current_query_sug") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { submitSearch(query) }
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Icon(
                            imageVector = VisionIcons.Search,
                            contentDescription = null,
                            tint = NuvioTextMuted,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = "Search \"${query.trim()}\"",
                            color = NuvioTextPrimary,
                            fontSize = 15.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            val normalized = submittedQuery?.trim().orEmpty()
            val waiting = normalized.isNotBlank() &&
                (lastRequestedQuery != normalized || lastRequestedFilter != selectedFilter)
            when {
                normalized.isBlank() -> {
                    item(key = "search_unsubmitted_hint") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { submitSearch(query) }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Icon(
                                imageVector = VisionIcons.Search,
                                contentDescription = null,
                                tint = NuvioTextMuted,
                                modifier = Modifier.size(19.dp),
                            )
                            Text(
                                text = "Search \"${query.trim()}\"",
                                color = NuvioTextPrimary,
                                fontSize = 15.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                waiting || (isSearching && results.isEmpty()) -> {
                    item(key = "search_skeleton") {
                        SkeletonVideoFeedList(count = 3)
                    }
                }

                results.isEmpty() -> {
                    item(key = "search_empty") {
                        val emptyTitle = if (selectedFilter == SearchFilter.ALL) {
                            "No results found"
                        } else {
                            "No ${selectedFilter.label.lowercase()} found"
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 24.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(NuvioSurfaceCard)
                                .padding(horizontal = 24.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = emptyTitle,
                                color = NuvioTextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Try another keyword or filter.",
                                color = NuvioTextMuted,
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                else -> {
                    items(results, key = { it.key }) { result ->
                        when (result) {
                            is SearchResultItem.Video -> {
                                val item = result.video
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

                            is SearchResultItem.Channel -> {
                                SearchChannelRow(
                                    channel = result,
                                    onClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        onOpenChannel(
                                            ChannelNavRequest(
                                                name = result.name,
                                                url = result.url,
                                                avatar = result.avatar,
                                            )
                                        )
                                    },
                                )
                            }

                            is SearchResultItem.Playlist -> {
                                SearchPlaylistRow(
                                    result = result,
                                    onClick = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        activePlaylist = result.playlist
                                    },
                                )
                            }
                        }
                    }

                    if (isLoadingMore) {
                        item(key = "search_loading_more") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = palette.accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }

    // Remote playlist preview sheet matching ChannelScreen's playlist viewer.
    activePlaylist?.let { pl ->
        NuvioFloatingBottomSheet(
            onDismissRequest = { activePlaylist = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .padding(top = 6.dp, bottom = 12.dp),
            ) {
                Text(
                    text = pl.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                if (isLoadingPlaylist) {
                    SkeletonVideoListRows(count = 3, modifier = Modifier.padding(vertical = 6.dp))
                } else if (playlistVideos.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "No videos found in playlist",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                        )
                    }
                } else {
                    LazyColumn {
                        items(playlistVideos, key = { it.id }) { vid ->
                            VideoListRow(
                                item = vid,
                                onClick = {
                                    activePlaylist = null
                                    openVideo(vid)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchChannelRow(
    channel: SearchResultItem.Channel,
    onClick: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(palette.surfaceCard)
                .border(0.5.dp, palette.borderStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (channel.avatar.isNotBlank()) {
                AsyncImage(
                    model = channel.avatar,
                    contentDescription = channel.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = channel.name.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (channel.verified) {
                    Box(
                        modifier = Modifier
                            .size(15.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = VisionIcons.Check,
                            contentDescription = "Verified",
                            tint = palette.onAccent,
                            modifier = Modifier.size(10.dp),
                        )
                    }
                }
            }
            val meta = listOfNotNull(
                "Channel",
                formatSubscribers(channel.subscriberCount).takeIf { it.isNotBlank() },
                if (channel.streamCount > 0L) "${channel.streamCount} videos" else null,
            ).joinToString(" · ")
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (channel.description.isNotBlank()) {
                Text(
                    text = channel.description.trim(),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SearchPlaylistRow(
    result: SearchResultItem.Playlist,
    onClick: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    val playlist = result.playlist
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(136.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.surfaceCard),
        ) {
            if (playlist.thumbnail.isNotBlank()) {
                AsyncImage(
                    model = playlist.thumbnail,
                    contentDescription = playlist.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (playlist.streamCount > 0L) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.Black.copy(alpha = 0.82f))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = VisionIcons.Playlist,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = "${playlist.streamCount}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = Color.White,
                    )
                }
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold, lineHeight = 18.sp),
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = listOfNotNull(
                "Playlist",
                result.uploaderName.takeIf { it.isNotBlank() },
                if (playlist.streamCount > 0L) "${playlist.streamCount} videos" else null,
            ).joinToString(" · ")
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
