package com.nuvioyt.app.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.StreamingService
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import java.util.concurrent.ConcurrentHashMap

data class ChannelTabRef(
    val key: String,
    val label: String,
    val handler: ListLinkHandler,
)

data class ChannelProfileData(
    val url: String,
    val name: String,
    val avatar: String,
    val banner: String,
    val description: String,
    val subscriberCount: Long,
    val verified: Boolean,
    val tabs: List<ChannelTabRef>,
)

data class ChannelTabPage(
    val videos: List<VideoItem>,
    val playlists: List<ChannelPlaylistItem>,
    val nextPage: Page?,
    val isPlaylists: Boolean,
    val sortOptionPages: Map<String, Page> = emptyMap(),
)

data class RemotePlaylistData(
    val id: String,
    val url: String,
    val title: String,
    val author: String,
    val thumbnail: String,
    val streamCount: Long,
    val videos: List<VideoItem>,
)

data class ChannelSortOption(
    val label: String,
    val page: Page?,
)

/**
 * Fetches YouTube Channel profiles, section tabs (Videos, Shorts, Live, Playlists, Releases),
 * channel playlists, and merged Subscriptions feed via NewPipeExtractor (zero cookies required).
 */
object ChannelEngine {
    private const val TAG = "VisionChannel"
    private const val CACHE_TTL_MS = 10L * 60L * 1000L

    private val service: StreamingService by lazy {
        NewPipe.getService(ServiceList.YouTube.serviceId)
    }

    private data class CachedProfile(val data: ChannelProfileData, val atMs: Long)
    private data class CachedChannelViews(val views: Long?, val atMs: Long)
    private val profileCache = ConcurrentHashMap<String, CachedProfile>()
    private val channelViewsCache = ConcurrentHashMap<String, CachedChannelViews>()
    private val resolvedUrlCache = ConcurrentHashMap<String, String>()

    suspend fun resolveChannelUrl(name: String, hintUrl: String = ""): String? = withContext(Dispatchers.IO) {
        if (hintUrl.startsWith("https://www.youtube.com/") || hintUrl.startsWith("http")) {
            return@withContext hintUrl
        }
        val key = name.trim().lowercase()
        if (key.isBlank()) return@withContext null
        resolvedUrlCache[key]?.let { return@withContext it }

        val found = runCatching {
            val qh = service.searchQHFactory.fromQuery(name, listOf("channels"), null)
            val info = SearchInfo.getInfo(service, qh)
            val items = info.relatedItems.filterIsInstance<ChannelInfoItem>()
            items.firstOrNull { it.name.equals(name, ignoreCase = true) }?.url
                ?: items.firstOrNull()?.url
        }.getOrNull()
        if (!found.isNullOrBlank()) resolvedUrlCache[key] = found
        found
    }

    suspend fun loadChannelProfile(channelUrl: String): ChannelProfileData? = withContext(Dispatchers.IO) {
        profileCache[channelUrl]?.let { cached ->
            if (System.currentTimeMillis() - cached.atMs < CACHE_TTL_MS) return@withContext cached.data
        }
        runCatching {
            val info = ChannelInfo.getInfo(service, channelUrl)
            val tabs = info.tabs.mapNotNull { handler ->
                val raw = handler.contentFilters.firstOrNull().orEmpty().lowercase()
                val label = when {
                    raw.contains("video") -> "Videos"
                    raw.contains("short") -> "Shorts"
                    raw.contains("live") -> "Live"
                    raw.contains("playlist") -> "Playlists"
                    raw.contains("album") || raw.contains("release") -> "Releases"
                    raw.contains("podcast") -> "Podcasts"
                    raw.isNotBlank() -> raw.replaceFirstChar { it.uppercase() }
                    else -> return@mapNotNull null
                }
                ChannelTabRef(key = raw.ifBlank { label.lowercase() }, label = label, handler = handler)
            }.distinctBy { it.label }

            val data = ChannelProfileData(
                url = info.url ?: channelUrl,
                name = info.name.orEmpty(),
                avatar = info.avatars.maxByOrNull { it.width }?.url.orEmpty(),
                banner = info.banners.maxByOrNull { it.width }?.url.orEmpty(),
                description = info.description.orEmpty(),
                subscriberCount = info.subscriberCount,
                verified = info.isVerified,
                tabs = tabs,
            )
            profileCache[channelUrl] = CachedProfile(data, System.currentTimeMillis())
            Log.d(TAG, "Loaded channel '${data.name}' (${tabs.joinToString { it.label }})")
            data
        }.getOrElse { err ->
            Log.w(TAG, "Failed to load channel $channelUrl: ${err.message}")
            null
        }
    }

    suspend fun loadChannelTotalViews(channelUrl: String): Long? = withContext(Dispatchers.IO) {
        channelViewsCache[channelUrl]?.let { cached ->
            if (System.currentTimeMillis() - cached.atMs < CACHE_TTL_MS) return@withContext cached.views
        }
        val views = InnerTubeFeedClient.fetchPublicChannelTotalViews(channelUrl)
        channelViewsCache[channelUrl] = CachedChannelViews(views, System.currentTimeMillis())
        views
    }

    suspend fun loadTab(tab: ChannelTabRef, page: Page? = null): ChannelTabPage = withContext(Dispatchers.IO) {
        val isPlaylists = tab.key.contains("playlist") || tab.key.contains("album") || tab.key.contains("release")
        runCatching {
            if (page == null) {
                val info = ChannelTabInfo.getInfo(service, tab.handler)
                parseTabItems(info.relatedItems, info.nextPage, isPlaylists, info.sortOptionPages.orEmpty())
            } else {
                val more = ChannelTabInfo.getMoreItems(service, tab.handler, page)
                parseTabItems(more.items, more.nextPage, isPlaylists, more.sortOptionPages.orEmpty())
            }
        }.getOrElse { err ->
            Log.w(TAG, "Failed loading tab ${tab.label}: ${err.message}")
            ChannelTabPage(emptyList(), emptyList(), null, isPlaylists)
        }
    }

    fun sortOptions(sortOptionPages: Map<String, Page>): List<ChannelSortOption> {
        val options = sortOptionPages.entries
            .filter { (label, _) -> label.isNotBlank() && !label.equals("Latest", ignoreCase = true) }
            .sortedWith(
                compareBy<Map.Entry<String, Page>> {
                    when (it.key.lowercase()) {
                        "popular" -> 0
                        "oldest" -> 1
                        else -> 2
                    }
                }.thenBy { it.key },
            )
            .map { (label, page) -> ChannelSortOption(label.replaceFirstChar { it.uppercase() }, page) }
        return listOf(ChannelSortOption("Latest", null)) + options
    }

    private fun parseTabItems(
        items: List<Any>,
        nextPage: Page?,
        isPlaylists: Boolean,
        sortOptionPages: Map<String, Page> = emptyMap(),
    ): ChannelTabPage {
        val videos = mutableListOf<VideoItem>()
        val playlists = mutableListOf<ChannelPlaylistItem>()
        for (item in items) {
            when (item) {
                is StreamInfoItem -> item.toVideoItem()?.let(videos::add)
                is PlaylistInfoItem -> {
                    val url = item.url.orEmpty()
                    val name = item.name.orEmpty()
                    if (url.isNotBlank() && name.isNotBlank()) {
                        playlists.add(
                            ChannelPlaylistItem(
                                url = url,
                                name = name,
                                thumbnail = item.thumbnails.maxByOrNull { it.width }?.url.orEmpty(),
                                streamCount = item.streamCount,
                            )
                        )
                    }
                }
            }
        }
        return ChannelTabPage(
            videos = videos,
            playlists = playlists,
            nextPage = nextPage,
            isPlaylists = isPlaylists || (videos.isEmpty() && playlists.isNotEmpty()),
            sortOptionPages = sortOptionPages,
        )
    }

    suspend fun loadPlaylistVideos(playlistUrl: String): List<VideoItem> = withContext(Dispatchers.IO) {
        runCatching {
            val info = PlaylistInfo.getInfo(service, playlistUrl)
            info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { it.toVideoItem() }
        }.getOrDefault(emptyList())
    }

    suspend fun loadPlaylist(playlistIdOrUrl: String): RemotePlaylistData? = withContext(Dispatchers.IO) {
        val url = if (playlistIdOrUrl.startsWith("http", ignoreCase = true)) {
            playlistIdOrUrl
        } else {
            "https://www.youtube.com/playlist?list=$playlistIdOrUrl"
        }
        runCatching {
            val info = PlaylistInfo.getInfo(service, url)
            val videos = info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { it.toVideoItem() }
            val thumb = info.thumbnails.maxByOrNull { it.width }?.url
                ?: videos.firstOrNull()?.thumbnail
                ?: ""
            RemotePlaylistData(
                id = playlistIdOrUrl,
                url = info.url ?: url,
                title = info.name.orEmpty().ifBlank { "Playlist" },
                author = info.uploaderName.orEmpty().ifBlank { "YouTube" },
                thumbnail = thumb,
                streamCount = info.streamCount.takeIf { it >= 0L } ?: videos.size.toLong(),
                videos = videos,
            )
        }.getOrElse { err ->
            Log.w(TAG, "Failed to load playlist $url: ${err.message}")
            null
        }
    }

    /**
     * Fetches the latest uploads from locally subscribed channels in parallel (up to 10 channels,
     * 8 videos each) and interleaves them nicely so one prolific channel doesn't drown the rest.
     */
    suspend fun loadLocalSubscriptionsFeed(channels: List<SubscribedChannel>): List<VideoItem> =
        withContext(Dispatchers.IO) {
            if (channels.isEmpty()) return@withContext emptyList()
            val buckets = coroutineScope {
                channels.take(10).map { ch ->
                    async {
                        runCatching {
                            val profile = loadChannelProfile(ch.url) ?: return@runCatching emptyList()
                            val videosTab = profile.tabs.firstOrNull { it.key.contains("video") }
                                ?: profile.tabs.firstOrNull()
                                ?: return@runCatching emptyList()
                            loadTab(videosTab).videos.take(8).map { v ->
                                v.copy(
                                    uploaderAvatar = v.uploaderAvatar.ifBlank { profile.avatar },
                                    uploaderUrl = v.uploaderUrl.ifBlank { profile.url },
                                )
                            }
                        }.getOrDefault(emptyList())
                    }
                }.awaitAll()
            }.filter { it.isNotEmpty() }

            val merged = mutableListOf<VideoItem>()
            val seen = mutableSetOf<String>()
            val maxLen = buckets.maxOfOrNull { it.size } ?: 0
            for (i in 0 until maxLen) {
                for (bucket in buckets) {
                    val item = bucket.getOrNull(i) ?: continue
                    if (seen.add(item.id)) merged.add(item)
                }
            }
            merged.take(60)
        }

    private fun StreamInfoItem.toVideoItem(): VideoItem? {
        val id = extractVideoId(url)
        if (id.isBlank()) return null
        val thumb = thumbnails.maxByOrNull { it.width }?.url
            ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg"
        val avatar = uploaderAvatars.maxByOrNull { it.width }?.url.orEmpty()
        return VideoItem(
            id = id,
            title = name ?: id,
            author = uploaderName.orEmpty(),
            thumbnail = thumb,
            uploaderAvatar = avatar,
            uploaderUrl = uploaderUrl.orEmpty(),
            views = viewCount,
            durationSec = duration.coerceAtLeast(0L),
            uploadedText = textualUploadDate.orEmpty(),
            isLive = streamType == StreamType.LIVE_STREAM,
        )
    }
}
