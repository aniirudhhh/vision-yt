package com.nuvioyt.app.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

@Serializable
data class LocalPlaylist(
    val id: String,
    val name: String,
    val videos: List<VideoItem> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Serializable
data class TasteProfile(
    val history: List<VideoItem> = emptyList(),
    val saved: List<VideoItem> = emptyList(),
    val searches: List<String> = emptyList(),
    val artistScores: Map<String, Int> = emptyMap(),
    val likedIds: List<String> = emptyList(),
    val dislikedIds: List<String> = emptyList(),
    val seenFeedIds: List<String> = emptyList(),
    val lastHeroId: String? = null,
    val subscribedChannels: List<SubscribedChannel> = emptyList(),
    val watchPositions: Map<String, Long> = emptyMap(),
    val continueWatching: VideoItem? = null,
    // On-device recommendation brain (inspired by FlowNeuroEngine — Flow Android Client)
    val topicScores: Map<String, Float> = emptyMap(),
    val topicLastServedMs: Map<String, Long> = emptyMap(),
    val impressionTimestamps: Map<String, Long> = emptyMap(),
    val dayPartTopics: Map<String, List<String>> = emptyMap(),
    // v0.2.0: local playlists & user feed controls
    val playlists: List<LocalPlaylist> = emptyList(),
    val notInterestedIds: List<String> = emptyList(),
    val blockedChannels: List<String> = emptyList(),
)

/**
 * Local zero-cookie taste engine, watch history, and fast Home feed cache persisted on-device.
 * Default discovery is universal (no hardcoded regional or personal tastes).
 */
object TasteStore {
    private const val HOME_CACHE_FILE = "home_cache.json"
    private const val QUERY_TRENDING = "trending popular official video"
    private const val QUERY_MUSIC = "official music video"
    private const val QUERY_GAMING = "gaming highlights"
    private const val QUERY_PODCASTS = "podcast episode highlights"
    private const val QUERY_TECH = "technology review explained"

    private val SPAM_RE = Regex(
        """\b(mashup|jukebox|non[- ]?stop|playlist|compilation|full album|reels?\s*songs?|instagram.*songs?|all viral|\d+\s*hours?)\b""",
        RegexOption.IGNORE_CASE
    )

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = false }
    private val persistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val persistenceMutex = Mutex()
    private val persistenceRevision = AtomicLong()
    @Volatile
    private var pendingPersistence: Job? = null
    private var file: File? = null
    private var homeCacheFile: File? = null

    private val _profileFlow = MutableStateFlow(TasteProfile())
    val profileFlow: StateFlow<TasteProfile> = _profileFlow.asStateFlow()
    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    @Volatile
    var profile: TasteProfile = TasteProfile()
        private set

    fun init(context: Context) {
        val f = File(context.filesDir, "taste.json")
        file = f
        homeCacheFile = File(context.filesDir, HOME_CACHE_FILE)
        _isInitialized.value = false
        persistenceScope.launch {
            try {
                profile = try {
                    if (f.exists()) json.decodeFromString<TasteProfile>(f.readText()) else TasteProfile()
                } catch (error: Exception) {
                    Log.w("TasteStore", "Could not read local taste profile", error)
                    TasteProfile()
                }
                _profileFlow.value = profile
                InnerTubeFeedClient.markSeen(profile.seenFeedIds)
                InnerTubeFeedClient.setLastHeroId(profile.lastHeroId)
            } catch (error: Exception) {
                Log.e("TasteStore", "Could not initialize local taste profile", error)
            } finally {
                _isInitialized.value = true
            }
        }
    }

    suspend fun awaitInitialized() {
        _isInitialized.first { it }
    }

    private fun save() {
        _profileFlow.value = profile
        if (!_isInitialized.value) return
        val target = file ?: return
        val snapshot = profile
        val revision = persistenceRevision.incrementAndGet()
        pendingPersistence = persistenceScope.launch {
            persistenceMutex.withLock {
                if (revision != persistenceRevision.get()) return@withLock
                runCatching {
                    val temp = File(target.parentFile, "${target.name}.tmp")
                    temp.writeText(json.encodeToString(snapshot))
                    if (!temp.renameTo(target)) {
                        target.writeText(temp.readText())
                        temp.delete()
                    }
                }.onFailure { Log.e("TasteStore", "Could not persist local taste profile", it) }
            }
        }
    }

    suspend fun flushPersistence() {
        awaitInitialized()
        while (true) {
            val revision = persistenceRevision.get()
            pendingPersistence?.join()
            if (revision == persistenceRevision.get()) return
        }
    }

    fun recordPlay(item: VideoItem) {
        val newHistory = (listOf(item) + profile.history.filterNot { it.id == item.id }).take(100)
        profile = LocalTasteEngine.recordSignal(
            profile = profile.copy(history = newHistory),
            text = item.title,
            author = item.author,
            topicWeight = 1.5f,
            artistWeight = 2,
            recordDayPart = true,
        )
        save()
    }

    fun removeFromHistory(videoId: String) {
        if (profile.history.none { it.id == videoId }) return
        profile = profile.copy(history = profile.history.filterNot { it.id == videoId })
        if (profile.continueWatching?.id == videoId) {
            profile = profile.copy(
                continueWatching = null,
                watchPositions = profile.watchPositions - videoId,
            )
        }
        save()
    }

    fun recordContinueWatching(item: VideoItem, posMs: Long, durationMs: Long) {
        if (item.isLive || posMs < 5_000L || durationMs <= 0L ||
            posMs.toFloat() / durationMs.toFloat() >= 0.94f
        ) {
            clearContinueWatching(item.id)
            return
        }
        val updatedPositions = profile.watchPositions.toMutableMap()
        val previous = updatedPositions[item.id] ?: 0L
        if (kotlin.math.abs(previous - posMs) >= 3_000L) {
            updatedPositions[item.id] = posMs
        }
        val updated = profile.copy(
            watchPositions = updatedPositions,
            continueWatching = item,
        )
        if (updated != profile) {
            profile = updated
            save()
        }
    }

    fun clearContinueWatching(videoId: String? = null) {
        val current = profile.continueWatching ?: return
        if (videoId != null && current.id != videoId) return
        profile = profile.copy(
            continueWatching = null,
            watchPositions = profile.watchPositions - current.id,
        )
        save()
    }

    fun recordSearch(query: String) {
        val q = query.trim()
        if (q.length < 2) return
        val newSearches = (listOf(q) + profile.searches.filterNot { it.equals(q, true) }).take(15)
        profile = LocalTasteEngine.recordSignal(
            profile = profile.copy(searches = newSearches),
            text = q,
            topicWeight = 1.2f,
            recordDayPart = true,
        )
        save()
    }

    fun removeSearch(query: String) {
        val updated = profile.searches.filterNot { it.equals(query, true) }
        profile = profile.copy(searches = updated)
        save()
    }

    fun toggleSaved(item: VideoItem): Boolean {
        val exists = profile.saved.any { it.id == item.id }
        val updated = if (exists) profile.saved.filterNot { it.id == item.id } else listOf(item) + profile.saved
        profile = profile.copy(saved = updated.take(200))
        save()
        return !exists
    }

    fun isSaved(videoId: String): Boolean = profile.saved.any { it.id == videoId }

    fun isLiked(videoId: String): Boolean = videoId in profile.likedIds

    fun isDisliked(videoId: String): Boolean = videoId in profile.dislikedIds

    /** Returns new reaction: 1 = liked, -1 = disliked, 0 = none. */
    fun toggleLike(item: VideoItem): Int {
        val wasLiked = item.id in profile.likedIds
        val newLiked = if (wasLiked) {
            profile.likedIds.filterNot { it == item.id }
        } else {
            (listOf(item.id) + profile.likedIds.filterNot { it == item.id }).take(300)
        }
        val newDisliked = profile.dislikedIds.filterNot { it == item.id }
        profile = LocalTasteEngine.recordSignal(
            profile = profile.copy(likedIds = newLiked, dislikedIds = newDisliked),
            text = item.title,
            author = item.author,
            topicWeight = if (wasLiked) -2.5f else 3.0f,
            artistWeight = if (wasLiked) -3 else 3,
            recordDayPart = !wasLiked,
        )
        save()
        return if (wasLiked) 0 else 1
    }

    /** Returns new reaction: 1 = liked, -1 = disliked, 0 = none. */
    fun toggleDislike(item: VideoItem): Int {
        val wasDisliked = item.id in profile.dislikedIds
        val newDisliked = if (wasDisliked) {
            profile.dislikedIds.filterNot { it == item.id }
        } else {
            (listOf(item.id) + profile.dislikedIds.filterNot { it == item.id }).take(300)
        }
        val newLiked = profile.likedIds.filterNot { it == item.id }
        profile = LocalTasteEngine.recordSignal(
            profile = profile.copy(likedIds = newLiked, dislikedIds = newDisliked),
            text = item.title,
            author = item.author,
            topicWeight = if (wasDisliked) 1.5f else -2.5f,
            artistWeight = if (wasDisliked) 2 else -2,
        )
        save()
        return if (wasDisliked) 0 else -1
    }

    fun isSubscribed(url: String, name: String = ""): Boolean =
        profile.subscribedChannels.any {
            (url.isNotBlank() && it.url.equals(url, ignoreCase = true)) ||
                (name.isNotBlank() && it.name.equals(name, ignoreCase = true))
        }

    /** Returns true if now subscribed, false if unsubscribed. */
    fun toggleSubscribe(channel: SubscribedChannel): Boolean {
        val exists = isSubscribed(channel.url, channel.name)
        val updated = if (exists) {
            profile.subscribedChannels.filterNot {
                (channel.url.isNotBlank() && it.url.equals(channel.url, ignoreCase = true)) ||
                    (channel.name.isNotBlank() && it.name.equals(channel.name, ignoreCase = true))
            }
        } else {
            (listOf(channel.copy(subscribedAtMs = System.currentTimeMillis())) +
                profile.subscribedChannels.filterNot {
                    channel.url.isNotBlank() && it.url.equals(channel.url, ignoreCase = true)
                }).take(150)
        }
        profile = profile.copy(subscribedChannels = updated)
        save()
        return !exists
    }

    fun getSavedPosition(videoId: String): Long = profile.watchPositions[videoId] ?: 0L

    fun recordPosition(videoId: String, posMs: Long, durationMs: Long) {
        if (videoId.isBlank() || durationMs <= 0L) return
        val ratio = posMs.toFloat() / durationMs.toFloat()
        val updated = profile.watchPositions.toMutableMap()
        if (posMs < 5_000L || ratio >= 0.94f) {
            if (updated.remove(videoId) == null) return
        } else {
            val prev = updated[videoId] ?: 0L
            if (kotlin.math.abs(prev - posMs) < 3_000L) return
            updated[videoId] = posMs
            if (updated.size > 250) {
                val trimKey = updated.keys.firstOrNull()
                if (trimKey != null) updated.remove(trimKey)
            }
        }
        profile = profile.copy(watchPositions = updated)
        save()
    }

    fun recordHeroShown(videoId: String) {
        if (profile.lastHeroId == videoId) return
        profile = profile.copy(
            lastHeroId = videoId,
            seenFeedIds = (profile.seenFeedIds + videoId).distinct().takeLast(200),
        )
        InnerTubeFeedClient.setLastHeroId(videoId)
        save()
    }

    fun clearHistory() {
        profile = profile.copy(
            history = emptyList(),
            artistScores = emptyMap(),
            searches = emptyList(),
            topicScores = emptyMap(),
            topicLastServedMs = emptyMap(),
            impressionTimestamps = emptyMap(),
            dayPartTopics = emptyMap(),
        )
        save()
    }

    fun clearSearches() {
        profile = profile.copy(searches = emptyList())
        save()
    }

    // ---- Feed feedback controls (wired straight into LocalTasteEngine) ----

    fun markInterested(item: VideoItem) {
        val updatedNotInt = profile.notInterestedIds.filterNot { it == item.id }
        val updatedBlocked = if (item.author.isNotBlank()) {
            profile.blockedChannels.filterNot { it.equals(item.author, ignoreCase = true) }
        } else profile.blockedChannels
        profile = LocalTasteEngine.recordSignal(
            profile = profile.copy(notInterestedIds = updatedNotInt, blockedChannels = updatedBlocked),
            text = item.title,
            author = item.author,
            topicWeight = 3.5f,
            artistWeight = 4,
            recordDayPart = true,
        )
        save()
    }

    fun markNotInterested(item: VideoItem) {
        val updatedNotInt = (listOf(item.id) + profile.notInterestedIds.filterNot { it == item.id }).take(500)
        profile = LocalTasteEngine.recordSignal(
            profile = profile.copy(notInterestedIds = updatedNotInt),
            text = item.title,
            author = item.author,
            topicWeight = -3.0f,
            artistWeight = -2,
        )
        save()
    }

    fun blockChannel(channelName: String) {
        val clean = channelName.trim()
        if (clean.isBlank()) return
        if (profile.blockedChannels.any { it.equals(clean, ignoreCase = true) }) return
        val updated = (listOf(clean) + profile.blockedChannels).take(200)
        val newArtists = profile.artistScores.filterNot { it.key.equals(clean, ignoreCase = true) }
        profile = profile.copy(blockedChannels = updated, artistScores = newArtists)
        save()
    }

    fun unblockChannel(channelName: String) {
        profile = profile.copy(
            blockedChannels = profile.blockedChannels.filterNot { it.equals(channelName, ignoreCase = true) },
        )
        save()
    }

    fun clearBlockedChannels() {
        profile = profile.copy(blockedChannels = emptyList(), notInterestedIds = emptyList())
        save()
    }

    fun isHiddenVideo(item: VideoItem): Boolean {
        if (item.id in profile.notInterestedIds) return true
        if (item.author.isNotBlank() && profile.blockedChannels.any { it.equals(item.author, ignoreCase = true) }) return true
        return false
    }

    // ---- Local Playlists ----

    fun createPlaylist(name: String, initialVideo: VideoItem? = null): LocalPlaylist? {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return null
        val pl = LocalPlaylist(
            id = UUID.randomUUID().toString(),
            name = trimmed.take(48),
            videos = if (initialVideo != null) listOf(initialVideo) else emptyList(),
        )
        profile = profile.copy(playlists = listOf(pl) + profile.playlists)
        save()
        return pl
    }

    fun renamePlaylist(playlistId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        profile = profile.copy(
            playlists = profile.playlists.map {
                if (it.id == playlistId) it.copy(name = trimmed.take(48)) else it
            },
        )
        save()
    }

    fun deletePlaylist(playlistId: String) {
        profile = profile.copy(
            playlists = profile.playlists.filterNot { it.id == playlistId },
        )
        save()
    }

    fun removeVideoFromPlaylist(playlistId: String, videoId: String) {
        val updated = profile.playlists.map { playlist ->
            if (playlist.id == playlistId) {
                playlist.copy(videos = playlist.videos.filterNot { it.id == videoId })
            } else playlist
        }
        if (updated != profile.playlists) {
            profile = profile.copy(playlists = updated)
            save()
        }
    }

    /** Returns true if the video is now inside the playlist, false if removed. */
    fun toggleVideoInPlaylist(playlistId: String, item: VideoItem): Boolean {
        var added = false
        profile = profile.copy(
            playlists = profile.playlists.map { pl ->
                if (pl.id != playlistId) pl
                else {
                    val exists = pl.videos.any { it.id == item.id }
                    added = !exists
                    val nextVideos = if (exists) {
                        pl.videos.filterNot { it.id == item.id }
                    } else {
                        listOf(item) + pl.videos
                    }
                    pl.copy(videos = nextVideos.take(300))
                }
            },
        )
        save()
        return added
    }

    private fun clean(
        list: List<VideoItem>,
        skipShorts: Boolean = AppSettingsStore.current.skipShortsInFeed,
    ): List<VideoItem> = cleanCandidates(
        list = list,
        notInterestedIds = profile.notInterestedIds.toSet(),
        blockedChannels = profile.blockedChannels.map { it.lowercase() }.toSet(),
        skipShorts = skipShorts,
    )

    internal fun cleanCandidates(
        list: List<VideoItem>,
        notInterestedIds: Set<String> = emptySet(),
        blockedChannels: Set<String> = emptySet(),
        skipShorts: Boolean = true,
    ): List<VideoItem> {
        val seen = mutableSetOf<String>()
        return list.filter { item ->
            val norm = item.title.lowercase().replace(Regex("[^a-z0-9]"), "")
            !item.isLive &&
                item.id !in notInterestedIds &&
                (item.author.isBlank() || item.author.lowercase() !in blockedChannels) &&
                (!skipShorts || item.durationSec <= 0L || item.durationSec > 60L) &&
                !SPAM_RE.containsMatchIn(item.title) &&
                (norm.length < 6 || seen.add(norm))
        }
    }

    const val HOME_CACHE_FRESH_MS = 30L * 60L * 1000L

    @Serializable
    data class FeedData(
        val forYou: List<VideoItem> = emptyList(),
        val activeTab: String = HomeTabs.FOR_YOU,
        val fromYouTubeAccount: Boolean = false,
        val cachedAtMs: Long = 0L,
        val homeChips: List<HomeChip> = emptyList(),
        val heroVideoId: String? = null,
        val heroSquareArtUrl: String? = null,
    )

    fun isFeedCacheStale(
        data: FeedData?,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean =
        data == null ||
            data.forYou.isEmpty() ||
            data.cachedAtMs <= 0L ||
            (nowMs - data.cachedAtMs) >= HOME_CACHE_FRESH_MS

    fun resolveStableHero(
        data: FeedData?,
        useSquareMusicHero: Boolean,
    ): Pair<VideoItem, String?>? {
        val items = data?.forYou.orEmpty()
        if (items.isEmpty()) return null
        val lockedHero = data?.heroVideoId?.let { id -> items.firstOrNull { it.id == id } }
        val hero = lockedHero ?: items.first()
        val art = if (useSquareMusicHero && hero.id == data?.heroVideoId) data.heroSquareArtUrl else null
        return hero to art
    }

    private suspend fun finalizeFeedData(
        items: List<VideoItem>,
        activeTab: String,
        fromYouTubeAccount: Boolean,
        homeChips: List<HomeChip>,
        cachedAtMs: Long,
        persist: Boolean = true,
    ): FeedData {
        val heroResolved = if (items.isNotEmpty() && AppSettingsStore.current.useSquareMusicHero) {
            withTimeoutOrNull(2200L) {
                YouTubeMusicArt.resolveHero(items, maxAttempts = 5)
            }
        } else {
            null
        }
        val heroVideoId = heroResolved?.first?.id ?: items.firstOrNull()?.id
        val heroSquareArtUrl = heroResolved?.second
        return FeedData(
            forYou = items,
            activeTab = activeTab,
            fromYouTubeAccount = fromYouTubeAccount,
            cachedAtMs = cachedAtMs,
            homeChips = homeChips,
            heroVideoId = heroVideoId,
            heroSquareArtUrl = heroSquareArtUrl,
        ).also { if (persist) saveCachedFeed(it) }
    }

    private val INFINITE_FALLBACK_QUERIES = listOf(
        "music official video",
        "technology review explained",
        "science documentary",
        "movie trailer official",
        "gaming highlights",
        "travel cinematic 4k",
        "podcast episode highlights",
        "sports highlights",
    )

    private val CATEGORY_MORE_QUERIES = mapOf(
        HomeTabs.TRENDING to listOf("trending popular official video", "viral video today", "most viewed this week"),
        HomeTabs.MUSIC to listOf("official music video", "new pop songs official", "acoustic live session"),
        HomeTabs.GAMING to listOf("gaming highlights", "new game gameplay trailer", "esports highlights"),
        HomeTabs.PODCASTS to listOf("podcast episode highlights", "science podcast interview", "tech podcast discussion"),
        HomeTabs.TECH to listOf("technology review explained", "gadget teardown review", "programming engineering explained"),
    )

    suspend fun loadCachedFeed(tab: String = AppSettingsStore.current.defaultHomeTab): FeedData? =
        withContext(Dispatchers.IO) {
            val target = homeCacheFile ?: return@withContext null
            val normalizedTab = HomeTabs.normalize(tab)
            runCatching {
                if (!target.exists()) return@runCatching null
                val cached = json.decodeFromString<FeedData>(target.readText())
                if (cached.forYou.isNotEmpty() && HomeTabs.normalize(cached.activeTab) == normalizedTab) {
                    cached
                } else {
                    null
                }
            }.getOrNull()
        }

    private fun saveCachedFeed(data: FeedData) {
        if (data.forYou.isEmpty()) return
        val target = homeCacheFile ?: return
        persistenceScope.launch {
            runCatching {
                val tmp = File(target.parentFile, "${target.name}.tmp")
                tmp.writeText(json.encodeToString(data))
                if (target.exists() && !tmp.renameTo(target)) {
                    target.writeText(tmp.readText())
                    tmp.delete()
                } else if (!target.exists()) {
                    tmp.renameTo(target)
                }
            }.onFailure { err ->
                Log.w("TasteStore", "Could not persist Home feed cache", err)
            }
        }
    }

    /** Fetches the next infinite-scroll page for the active Home tab. */
    suspend fun loadMoreHomeVideos(
        existingIds: Set<String>,
        pageIndex: Int,
        tab: String = AppSettingsStore.current.defaultHomeTab,
    ): List<VideoItem> = withContext(Dispatchers.IO) {
        val normalizedTab = HomeTabs.normalize(tab)
        if (normalizedTab == HomeTabs.FOR_YOU) {
            val useAccountFeed = YouTubeCookieStore.isConnected.value && AppSettingsStore.current.useCookieFeed
            if (useAccountFeed) {
                val ytMore = InnerTubeFeedClient.loadMoreHomeFeed(existingIds)
                if (ytMore.isNotEmpty()) return@withContext ytMore
            }
            val (queries, updatedServed) = LocalTasteEngine.pickDiscoveryQueries(
                profile = profile,
                count = 1,
                pageIndex = pageIndex,
                preferredTopics = AppSettingsStore.current.preferredTopics,
            )
            profile = profile.copy(topicLastServedMs = updatedServed)
            val seedQuery = queries.firstOrNull()
                ?: INFINITE_FALLBACK_QUERIES[pageIndex % INFINITE_FALLBACK_QUERIES.size]
            val raw = clean(YouTubeEngine.searchVideos(seedQuery))
                .filterNot { it.id in existingIds }
            val ranked = LocalTasteEngine.rankCandidates(raw, profile)
            profile = LocalTasteEngine.recordImpressions(profile, ranked.take(12).map { it.id })
            save()
            return@withContext ranked
        }

        val pool = CATEGORY_MORE_QUERIES[normalizedTab] ?: INFINITE_FALLBACK_QUERIES
        val seedQuery = pool[(pageIndex + 1) % pool.size]
        clean(YouTubeEngine.searchVideos(seedQuery)).filterNot { it.id in existingIds }
    }

    private suspend fun fetchCategoryTab(tab: String): List<VideoItem> = when (tab) {
        HomeTabs.TRENDING -> clean(YouTubeEngine.searchVideos(QUERY_TRENDING))
        HomeTabs.MUSIC -> clean(YouTubeEngine.searchVideos(QUERY_MUSIC))
        HomeTabs.GAMING -> {
            val kiosk = clean(YouTubeEngine.loadKioskVideos("trending_gaming"))
            kiosk.ifEmpty { clean(YouTubeEngine.searchVideos(QUERY_GAMING)) }
        }
        HomeTabs.PODCASTS -> {
            val kiosk = clean(YouTubeEngine.loadKioskVideos("trending_podcasts_episodes"))
            kiosk.ifEmpty { clean(YouTubeEngine.searchVideos(QUERY_PODCASTS)) }
        }
        HomeTabs.TECH -> clean(YouTubeEngine.searchVideos(QUERY_TECH))
        else -> emptyList()
    }

    /**
     * Fast active-tab-only Home loader (1-2 requests instead of 8 parallel searches).
     * Persists the last non-empty result to `home_cache.json` for instant cold-start rendering.
     */
    suspend fun loadFeeds(
        isRefresh: Boolean = false,
        tab: String = AppSettingsStore.current.defaultHomeTab,
        emitChips: Boolean = true,
    ): FeedData = withContext(Dispatchers.IO) {
        val normalizedTab = HomeTabs.normalize(tab)
        val now = System.currentTimeMillis()
        if (normalizedTab != HomeTabs.FOR_YOU) {
            val items = fetchCategoryTab(normalizedTab).distinctBy { it.id }
            return@withContext finalizeFeedData(
                items = items,
                activeTab = normalizedTab,
                fromYouTubeAccount = false,
                homeChips = emptyList(),
                cachedAtMs = now,
                persist = emitChips,
            )
        }

        val useAccountFeed = YouTubeCookieStore.isConnected.value && AppSettingsStore.current.useCookieFeed
        if (useAccountFeed) {
            val ytResult = InnerTubeFeedClient.fetchHomeFeedWithChips(
                isRefresh = isRefresh,
                emitChips = emitChips,
            )
            if (ytResult.videos.isNotEmpty()) {
                profile = profile.copy(
                    seenFeedIds = (profile.seenFeedIds + ytResult.videos.take(15).map { it.id }).distinct().takeLast(200),
                )
                save()
                return@withContext finalizeFeedData(
                    items = ytResult.videos,
                    activeTab = HomeTabs.FOR_YOU,
                    fromYouTubeAccount = true,
                    homeChips = ytResult.chips,
                    cachedAtMs = now,
                    persist = emitChips,
                )
            }
        }

        // Zero-login fast path: 2 targeted discovery queries + up to 2 `/next` related-graph seeds
        // from recent watch history (inspired by Flow's multi-lane assembly).
        val (neuroQueries, updatedServed) = LocalTasteEngine.pickDiscoveryQueries(
            profile = profile,
            count = 2,
            pageIndex = 0,
            preferredTopics = AppSettingsStore.current.preferredTopics,
        )
        val relatedSeeds = profile.history.filter { it.id.length == 11 && !it.isLive }.take(2)
        val buckets = coroutineScope {
            val discoveryDeferred = neuroQueries.map { q ->
                async { clean(YouTubeEngine.searchVideos(q)) }
            }
            val relatedDeferred = relatedSeeds.map { seed ->
                async {
                    val payload = withTimeoutOrNull(4500L) {
                        runCatching {
                            RelatedVideosClient.fetchWatchNext(
                                videoId = seed.id,
                                author = seed.author,
                                title = seed.title,
                            )
                        }.getOrNull()
                    }
                    clean(payload?.videos.orEmpty())
                }
            }
            (relatedDeferred.awaitAll() + discoveryDeferred.awaitAll()).filter { it.isNotEmpty() }
        }

        val rawPool = mutableListOf<VideoItem>()
        val seenMix = mutableSetOf<String>()
        val maxLen = buckets.maxOfOrNull { it.size } ?: 0
        for (i in 0 until maxLen) {
            for (bucket in buckets) {
                val item = bucket.getOrNull(i) ?: continue
                if (seenMix.add(item.id)) rawPool.add(item)
            }
        }

        val recentIds = profile.history.take(8).map { it.id }.toSet()
        val ranked = LocalTasteEngine.rankCandidates(rawPool, profile)
        val sorted = ranked.sortedBy { if (it.id in recentIds) 1 else 0 }.take(30)
        val unseen = sorted.filterNot { it.id in profile.seenFeedIds }
        val seen = sorted.filter { it.id in profile.seenFeedIds }
        val finalList = (unseen + seen).distinctBy { it.id }

        profile = LocalTasteEngine.recordImpressions(
            profile.copy(
                topicLastServedMs = updatedServed,
                seenFeedIds = (profile.seenFeedIds + finalList.take(12).map { it.id }).distinct().takeLast(200),
            ),
            finalList.take(20).map { it.id },
        )
        save()

        finalizeFeedData(
            items = finalList,
            activeTab = HomeTabs.FOR_YOU,
            fromYouTubeAccount = false,
            homeChips = emptyList(),
            cachedAtMs = now,
            persist = emitChips,
        )
    }

    fun persistFeedCache(data: FeedData) = saveCachedFeed(data)
}
