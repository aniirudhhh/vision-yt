package com.nuvioyt.app.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.StreamingService
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.kiosk.KioskInfo
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.VideoStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

const val YT_USER_AGENT =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"
private const val YT_MWEB_USER_AGENT =
    "Mozilla/5.0 (iPad; CPU OS 16_7_10 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/16.6 Mobile/15E148 Safari/604.1,gzip(gfe)"
private const val YT_ANDROID_USER_AGENT =
    "com.google.android.youtube/21.03.38 (Linux; U; Android 14) gzip"
private const val YT_IOS_USER_AGENT =
    "com.google.ios.youtube/21.03.1 (iPhone16,2; U; CPU iOS 18_2 like Mac OS X;)"
private const val YT_ANDROID_VR_USER_AGENT =
    "com.google.android.apps.youtube.vr.oculus/1.61.48 (Linux; U; Android 12; en_US; Oculus Quest 3; Build/SQ3A.220605.009.A1; Cronet/132.0.6808.3)"
private const val YT_VISIONOS_USER_AGENT =
    "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/18.0 Safari/605.1.15"
private const val YT_TV_EMBED_USER_AGENT =
    "Mozilla/5.0 (PlayStation; PlayStation 4/12.02) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/15.4 Safari/605.1.15"
private const val YT_TV_SIMPLY_USER_AGENT =
    "Mozilla/5.0 (PS4; Leanback Shell) Gecko/20100101 Firefox/65.0 LeanbackShell/01.00.01.75 Sony PS4/ (PS4, , no, CH)"

private val WEB_FAMILY_MEDIA_CLIENTS = setOf(
    "WEB", "MWEB", "WEB_REMIX", "WEB_CREATOR", "WEB_EMBEDDED_PLAYER",
    "TVHTML5", "TVHTML5_SIMPLY_EMBEDDED_PLAYER", "TVHTML5_SIMPLY",
)

private class OkHttpDownloader(private val client: OkHttpClient) : Downloader() {
    @Throws(IOException::class, ReCaptchaException::class)
    override fun execute(request: Request): Response {
        val builder = okhttp3.Request.Builder()
            .method(request.httpMethod(), request.dataToSend()?.toRequestBody())
            .url(request.url())
            .addHeader("User-Agent", YT_USER_AGENT)

        for ((k, values) in request.headers()) {
            builder.removeHeader(k)
            for (v in values) builder.addHeader(k, v)
        }

        val resp = client.newCall(builder.build()).execute()
        if (resp.code == 429) {
            resp.close()
            throw ReCaptchaException("reCaptcha Challenge requested", request.url())
        }
        val body = resp.body.string()
        return Response(resp.code, resp.message, resp.headers.toMultimap(), body, resp.request.url.toString())
    }
}

object YouTubeEngine {
    private const val TAG = "NuvioYTPlayer"
    private const val CACHE_TTL_MS = 90L * 1000L // 90s TTL (prevents stale signed googlevideo URLs expiring mid-playback)
    private const val MAX_CACHED_STREAMS = 32
    private const val BOT_BLOCK_COOLDOWN_MS = 5L * 60L * 1000L // 5m cooldown for inline autoplay after LOGIN_REQUIRED

    @Volatile
    private var botBlockUntilMs: Long = 0L

    fun isBotBlocked(): Boolean = System.currentTimeMillis() < botBlockUntilMs

    fun hasCachedStream(videoId: String): Boolean {
        val cached = streamCache[videoId] ?: return false
        return System.currentTimeMillis() - cached.cachedAtMs < CACHE_TTL_MS
    }

    /**
     * Detects YouTube's IP/bot-check LOGIN_REQUIRED error thrown by NewPipeExtractor
     * (SignInConfirmNotBotException) or InnerTube playability responses.
     */
    fun isBotBlockError(error: Throwable?): Boolean {
        var cur = error
        var depth = 0
        while (cur != null && depth < 5) {
            val name = cur.javaClass.simpleName
            val msg = cur.message.orEmpty()
            if (name.contains("SignInConfirmNotBot", ignoreCase = true) ||
                msg.contains("LOGIN_REQUIRED", ignoreCase = true) ||
                msg.contains("confirm that you're not a bot", ignoreCase = true) ||
                msg.contains("confirm you're not a bot", ignoreCase = true)
            ) {
                return true
            }
            cur = cur.cause
            depth++
        }
        return false
    }

    fun playbackErrorMessage(error: Throwable?): String {
        if (isBotBlockError(error)) {
            return "YouTube needs sign-in or verification. Connect your account, try another network, or retry later."
        }
        return error?.message ?: "Failed to load video"
    }

    /** Shared HTTP/2 pooled client reused for NewPipe extraction. */
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val json = Json { ignoreUnknownKeys = true }
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    /**
     * Dedicated ExoPlayer media client for googlevideo.com chunk requests.
     * Exact parity with Flow's GoogleVideoRequestPolicy:
     * - `Accept-Encoding: identity` keeps byte-range math exact on GVS
     * - Browser CORS headers (`Origin`, `Referer`, `Sec-Fetch-*`) sent ONLY on web-family URLs
     * - Exact client-matched User-Agent for each signed URL's `?c=` parameter
     */
    val mediaHttpClient: OkHttpClient = httpClient.newBuilder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            val req = chain.request()
            val url = req.url
            val clientParam = url.queryParameter("c").orEmpty().uppercase()
            val ua = when {
                clientParam.startsWith("ANDROID_VR") -> YT_ANDROID_VR_USER_AGENT
                clientParam.startsWith("ANDROID") -> YT_ANDROID_USER_AGENT
                clientParam.startsWith("IOS") -> YT_IOS_USER_AGENT
                clientParam.startsWith("VISIONOS") -> YT_VISIONOS_USER_AGENT
                clientParam == "TVHTML5_SIMPLY" -> YT_TV_SIMPLY_USER_AGENT
                clientParam.startsWith("TV") -> YT_TV_EMBED_USER_AGENT
                clientParam == "MWEB" -> YT_MWEB_USER_AGENT
                else -> YT_USER_AGENT
            }
            val builder = req.newBuilder()
                .header("User-Agent", ua)
                .header("Accept", "*/*")
                .header("Accept-Language", "en-US,en;q=0.9")
            if (url.host.endsWith("googlevideo.com")) {
                builder.header("Accept-Encoding", "identity")
                val isWebFamily = clientParam.isEmpty() || clientParam in WEB_FAMILY_MEDIA_CLIENTS
                if (isWebFamily) {
                    builder.header("Origin", "https://www.youtube.com")
                    builder.header("Referer", "https://www.youtube.com/")
                    builder.header("Sec-Fetch-Dest", "empty")
                    builder.header("Sec-Fetch-Mode", "cors")
                    builder.header("Sec-Fetch-Site", "cross-site")
                } else {
                    builder.removeHeader("Origin")
                    builder.removeHeader("Referer")
                    builder.removeHeader("Sec-Fetch-Dest")
                    builder.removeHeader("Sec-Fetch-Mode")
                    builder.removeHeader("Sec-Fetch-Site")
                }
            }
            chain.proceed(builder.build())
        }
        .build()

    private data class CachedBundle(val bundle: StreamBundle, val cachedAtMs: Long)
    private val streamCache = ConcurrentHashMap<String, CachedBundle>()

    private fun cacheStream(videoId: String, bundle: StreamBundle) {
        val now = System.currentTimeMillis()
        streamCache[videoId] = CachedBundle(bundle, now)
        if (streamCache.size <= MAX_CACHED_STREAMS) return

        streamCache.entries.toList()
            .filter { now - it.value.cachedAtMs >= CACHE_TTL_MS }
            .forEach { streamCache.remove(it.key, it.value) }

        val excess = streamCache.size - MAX_CACHED_STREAMS
        if (excess > 0) {
            streamCache.entries.toList()
                .sortedBy { it.value.cachedAtMs }
                .take(excess)
                .forEach { streamCache.remove(it.key, it.value) }
        }
    }

    private val service: StreamingService by lazy {
        NewPipe.getService(ServiceList.YouTube.serviceId)
    }

    @Volatile
    private var initialized = false

    fun init() {
        if (initialized) return
        NewPipe.init(OkHttpDownloader(httpClient), Localization.DEFAULT)
        initialized = true
    }

    suspend fun searchVideos(query: String): List<VideoItem> = withContext(Dispatchers.IO) {
        runCatching {
            val qh = service.searchQHFactory.fromQuery(query, listOf("videos"), null)
            val info = SearchInfo.getInfo(service, qh)
            info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { it.toVideoItem() }
        }.getOrDefault(emptyList())
    }

    suspend fun loadKioskVideos(kioskId: String): List<VideoItem> = withContext(Dispatchers.IO) {
        runCatching {
            val handler = service.kioskList.getListLinkHandlerFactoryByType(kioskId).fromId(kioskId)
            val info = KioskInfo.getInfo(service, handler.url)
            info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { it.toVideoItem() }
        }.getOrElse { err ->
            Log.w(TAG, "Kiosk '$kioskId' failed: ${err.message}")
            emptyList()
        }
    }

    data class SearchPage(
        val items: List<SearchResultItem>,
        val nextPage: Page?,
    )

    data class SearchSuggestion(
        val text: String,
        val isRecent: Boolean,
    )

    suspend fun searchSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()
        runCatching {
            service.suggestionExtractor.suggestionList(trimmed)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        }.getOrElse { err ->
            Log.d(TAG, "Suggestions failed for '$trimmed': ${err.message}")
            emptyList()
        }
    }

    internal fun mergeSearchSuggestions(
        query: String,
        recentSearches: List<String>,
        remoteSuggestions: List<String>,
        maxRecent: Int = 3,
        limit: Int = 10,
    ): List<SearchSuggestion> {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || limit <= 0) return emptyList()
        val seen = LinkedHashSet<String>()
        val out = ArrayList<SearchSuggestion>(limit)
        if (maxRecent > 0) {
            for (recent in recentSearches) {
                if (out.size >= maxRecent || out.size >= limit) break
                val clean = recent.trim()
                if (clean.isNotEmpty() && clean.contains(trimmed, ignoreCase = true) && seen.add(clean.lowercase())) {
                    out.add(SearchSuggestion(clean, isRecent = true))
                }
            }
        }
        for (remote in remoteSuggestions) {
            if (out.size >= limit) break
            val clean = remote.trim()
            if (clean.isNotEmpty() && seen.add(clean.lowercase())) {
                out.add(SearchSuggestion(clean, isRecent = false))
            }
        }
        return out
    }

    suspend fun search(
        query: String,
        filter: SearchFilter = SearchFilter.ALL,
    ): List<SearchResultItem> = searchPage(query, filter, null).items

    suspend fun searchPage(
        query: String,
        filter: SearchFilter = SearchFilter.ALL,
        page: Page? = null,
    ): SearchPage = withContext(Dispatchers.IO) {
        runCatching {
            val qh = service.searchQHFactory.fromQuery(query, listOf(filter.contentFilter), null)
            val result = if (page == null) {
                val info = SearchInfo.getInfo(service, qh)
                val mapped = mapSearchItems(info.relatedItems, filter)
                SearchPage(mapped, info.nextPage)
            } else {
                val more = SearchInfo.getMoreItems(service, qh, page)
                val mapped = mapSearchItems(more.items, filter)
                SearchPage(mapped, more.nextPage)
            }
            val videos = result.items.count { it is SearchResultItem.Video }
            val channels = result.items.count { it is SearchResultItem.Channel }
            val playlists = result.items.count { it is SearchResultItem.Playlist }
            Log.d(
                TAG,
                "Search($filter, more=${page != null}) '$query' -> V=$videos C=$channels P=$playlists next=${result.nextPage != null}",
            )
            result
        }.getOrElse { err ->
            Log.w(TAG, "Search($filter, more=${page != null}) failed for '$query': ${err.message}")
            SearchPage(emptyList(), null)
        }
    }

    internal fun mergeSearchResults(
        existing: List<SearchResultItem>,
        incoming: List<SearchResultItem>,
    ): List<SearchResultItem> {
        if (incoming.isEmpty()) return existing
        if (existing.isEmpty()) return incoming.distinctBy { it.key }
        val seen = LinkedHashSet<String>(existing.size + incoming.size)
        val merged = ArrayList<SearchResultItem>(existing.size + incoming.size)
        for (item in existing) {
            if (seen.add(item.key)) merged.add(item)
        }
        for (item in incoming) {
            if (seen.add(item.key)) merged.add(item)
        }
        return merged
    }

    internal fun mapSearchItems(
        items: List<InfoItem>,
        filter: SearchFilter = SearchFilter.ALL,
    ): List<SearchResultItem> {
        val seenKeys = LinkedHashSet<String>()
        val results = mutableListOf<SearchResultItem>()
        for (item in items) {
            val mapped: SearchResultItem? = when (item) {
                is StreamInfoItem -> {
                    if (filter == SearchFilter.ALL || filter == SearchFilter.VIDEOS) {
                        item.toVideoItem()?.let(SearchResultItem::Video)
                    } else {
                        null
                    }
                }

                is ChannelInfoItem -> {
                    if (filter == SearchFilter.ALL || filter == SearchFilter.CHANNELS) {
                        val url = item.url.orEmpty()
                        val name = item.name.orEmpty()
                        if (url.isNotBlank() && name.isNotBlank()) {
                            SearchResultItem.Channel(
                                url = url,
                                name = name,
                                avatar = item.thumbnails.maxByOrNull { it.width }?.url.orEmpty(),
                                description = item.description.orEmpty(),
                                subscriberCount = item.subscriberCount,
                                streamCount = item.streamCount,
                                verified = item.isVerified,
                            )
                        } else {
                            null
                        }
                    } else {
                        null
                    }
                }

                is PlaylistInfoItem -> {
                    if (filter == SearchFilter.ALL || filter == SearchFilter.PLAYLISTS) {
                        val url = item.url.orEmpty()
                        val name = item.name.orEmpty()
                        if (url.isNotBlank() && name.isNotBlank()) {
                            SearchResultItem.Playlist(
                                playlist = ChannelPlaylistItem(
                                    url = url,
                                    name = name,
                                    thumbnail = item.thumbnails.maxByOrNull { it.width }?.url.orEmpty(),
                                    streamCount = item.streamCount,
                                ),
                                uploaderName = item.uploaderName.orEmpty(),
                                uploaderVerified = item.isUploaderVerified,
                            )
                        } else {
                            null
                        }
                    } else {
                        null
                    }
                }

                else -> null
            }
            if (mapped != null && seenKeys.add(mapped.key)) {
                results.add(mapped)
            }
        }
        return results
    }

    fun cachedStreamCount(): Int = streamCache.size

    fun clearStreamCache() {
        streamCache.clear()
    }

    suspend fun prefetchStreamData(videoId: String) {
        val cached = streamCache[videoId]
        if (cached != null && System.currentTimeMillis() - cached.cachedAtMs < CACHE_TTL_MS) return
        runCatching { loadStreamData(videoId) }
    }

    fun invalidateStream(videoId: String) {
        streamCache.remove(videoId)
    }

    suspend fun loadStreamData(
        videoId: String,
        forceRefresh: Boolean = false,
        excludeClients: Set<String> = emptySet(),
    ): StreamBundle =
        withContext(Dispatchers.IO) {
            val normalizedExcluded = excludeClients.map { it.uppercase() }.toSet()
            if (!forceRefresh && normalizedExcluded.isEmpty()) {
                val cached = streamCache[videoId]
                if (cached != null && System.currentTimeMillis() - cached.cachedAtMs < CACHE_TTL_MS) {
                    Log.d(TAG, "Cache hit for videoId=$videoId (${cached.bundle.sourceClient})")
                    return@withContext cached.bundle
                }
            }
            if (forceRefresh) {
                streamCache.remove(videoId)
            }

            // On recovery with excluded clients, try InnerTube client rotation FIRST.
            // If excludeClients is empty (attempt 1 on a stale URL), re-extract fresh VISIONOS first!
            val tryFallbackFirst = normalizedExcluded.isNotEmpty()
            if (tryFallbackFirst) {
                Log.d(TAG, "Client rotation for $videoId (excluding=$normalizedExcluded)")
                val rotated = fetchFallbackStreamBundle(videoId, normalizedExcluded)
                if (rotated != null && (rotated.qualities.isNotEmpty() || rotated.hlsUrl != null)) {
                    if (!rotated.isLive && rotated.qualities.isNotEmpty()) {
                        cacheStream(videoId, rotated)
                    }
                    return@withContext rotated
                }
            }

            val t0 = System.currentTimeMillis()
            val url = "https://www.youtube.com/watch?v=$videoId"
            val primaryResult = runCatching { StreamInfo.getInfo(service, url) }
            val info = primaryResult.getOrNull()
            if (info == null) {
                val primaryErr = primaryResult.exceptionOrNull()
                val botBlocked = isBotBlockError(primaryErr)
                if (botBlocked) {
                    botBlockUntilMs = System.currentTimeMillis() + BOT_BLOCK_COOLDOWN_MS
                }
                Log.w(
                    TAG,
                    "Primary NewPipe failed for $videoId (botBlocked=$botBlocked, msg=${primaryErr?.message}) — trying InnerTube fallback",
                )
                val fallback = fetchFallbackStreamBundle(
                    videoId = videoId,
                    excludeClients = emptySet(),
                    preferAuthenticated = botBlocked,
                )
                if (fallback != null) {
                    if (!fallback.isLive && fallback.qualities.isNotEmpty()) {
                        cacheStream(videoId, fallback)
                    }
                    return@withContext fallback
                }
                throw primaryErr ?: IOException("Stream unavailable")
            }
            botBlockUntilMs = 0L

            // Prefer ORIGINAL / default audio track (never DESCRIPTIVE or DUBBED!),
            // then MP4/AAC (itag 140 — guaranteed hardware decode & zero stall on Android),
            // then highest average bitrate.
            val audioCandidates = info.audioStreams.filter { !it.content.isNullOrBlank() }
            val bestAudio = audioCandidates
                .sortedWith(
                    compareByDescending<AudioStream> {
                        it.audioTrackType == AudioTrackType.ORIGINAL || it.audioTrackType == null
                    }.thenByDescending {
                        it.audioTrackType != AudioTrackType.DESCRIPTIVE &&
                            it.audioTrackType != AudioTrackType.DUBBED
                    }.thenByDescending {
                        val mime = it.format?.mimeType.orEmpty()
                        mime.contains("mp4") || it.codec?.startsWith("mp4a") == true
                    }.thenByDescending {
                        // Prefer standard 128kbps AAC (itag 140) over tiny/oversized anomalies
                        it.itag == 140
                    }.thenByDescending { it.averageBitrate }
                )
                .firstOrNull()

            val clientHint = bestAudio?.content?.let { u ->
                Regex("""[?&]c=([^&]+)""").find(u)?.groupValues?.get(1)
            } ?: "none"
            Log.d(
                TAG,
                "Extracted $videoId in ${System.currentTimeMillis() - t0}ms | c=$clientHint audio=${bestAudio?.let { "itag=${it.itag} type=${it.audioTrackType} mime=${it.format?.mimeType} codec=${it.codec} br=${it.averageBitrate} init=${it.initStart}-${it.initEnd} idx=${it.indexStart}-${it.indexEnd}" } ?: "NONE"}",
            )

            val audioDash = bestAudio?.toDashSegmentInfo()

            // Group by actual stream height so 2:1 (960p/1280p/1920p) & ultrawide Tech Review videos
            // never get dropped by exact 16:9 height matching!
            val options = mutableListOf<QualityOption>()

            if (bestAudio != null) {
                info.videoOnlyStreams
                    .filter { !it.content.isNullOrBlank() && it.height >= 240 }
                    .groupBy { it.height }
                    .entries
                    .sortedByDescending { it.key }
                    .take(8)
                    .forEach { (h, candidates) ->
                        val bestVideo = candidates
                            .sortedWith(
                                compareByDescending<VideoStream> {
                                    it.format?.mimeType?.contains("mp4") == true
                                }.thenByDescending {
                                    it.codec?.startsWith("avc1") == true
                                }.thenByDescending {
                                    it.initEnd > it.initStart && it.indexEnd > it.indexStart
                                }.thenByDescending { it.bitrate }
                            )
                            .firstOrNull()
                        if (bestVideo != null) {
                            val codecHint = when {
                                bestVideo.codec?.startsWith("avc1") == true -> "H.264"
                                bestVideo.codec?.startsWith("av01") == true -> "AV1"
                                bestVideo.codec?.startsWith("vp9") == true ||
                                    bestVideo.codec?.startsWith("vp09") == true -> "VP9"
                                else -> bestVideo.format?.suffix?.uppercase().orEmpty()
                            }
                            options.add(
                                QualityOption(
                                    label = "${h}p",
                                    height = h,
                                    videoUrl = bestVideo.content,
                                    audioUrl = bestAudio.content,
                                    isAdaptive = true,
                                    codecHint = codecHint,
                                    videoDash = bestVideo.toDashSegmentInfo(),
                                    audioDash = audioDash,
                                )
                            )
                        }
                    }
            }

            // Progressive muxed MP4 fallback (contains BOTH video + audio in a single file!)
            info.videoStreams
                .filter { !it.content.isNullOrBlank() && options.none { opt -> opt.height == it.height } }
                .sortedByDescending { it.height }
                .forEach { vs ->
                    options.add(
                        QualityOption(
                            label = "${vs.height}p (MP4)",
                            height = vs.height,
                            videoUrl = vs.content,
                            audioUrl = null,
                            isAdaptive = false,
                            codecHint = "MP4",
                        )
                    )
                }

            val thumb = info.thumbnails.maxByOrNull { it.width }?.url
                ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

            val related = info.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .mapNotNull { it.toVideoItem() }
                .filter { !it.isLive && it.id != videoId }

            val bundle = StreamBundle(
                videoId = info.id ?: videoId,
                title = info.name ?: videoId,
                author = info.uploaderName.orEmpty(),
                thumbnail = thumb,
                views = info.viewCount,
                durationSec = info.duration,
                description = info.description?.content.orEmpty(),
                isLive = info.streamType == StreamType.LIVE_STREAM,
                hlsUrl = info.hlsUrl?.takeIf { it.isNotBlank() },
                qualities = options,
                related = related,
                uploaderUrl = info.uploaderUrl.orEmpty(),
                uploaderAvatar = info.uploaderAvatars.maxByOrNull { it.width }?.url.orEmpty(),
                uploaderVerified = info.isUploaderVerified,
                uploaderSubscribers = info.uploaderSubscriberCount,
                sourceClient = clientHint.uppercase().ifBlank { "VISIONOS" },
                extractedAtMs = System.currentTimeMillis(),
            )

            // If NewPipe returned zero playable qualities for a VOD, try InnerTube player fallback too
            if (!bundle.isLive && bundle.qualities.isEmpty()) {
                Log.w(TAG, "NewPipe returned 0 qualities for $videoId — trying InnerTube fallback")
                val fallback = fetchFallbackStreamBundle(videoId, normalizedExcluded)
                if (fallback != null && (fallback.qualities.isNotEmpty() || fallback.hlsUrl != null)) {
                    if (fallback.qualities.isNotEmpty()) {
                        cacheStream(videoId, fallback)
                    }
                    return@withContext fallback
                }
            }

            // Only cache valid VOD bundles
            if (!bundle.isLive && bundle.qualities.isNotEmpty()) {
                cacheStream(videoId, bundle)
            }
            bundle
        }

    /**
     * Fallback InnerTube `/youtubei/v1/player` extractor for videos where NewPipeExtractor's
     * VISIONOS client throws UNPLAYABLE / "This video is not available".
     * Tries ANDROID_VR (direct un-ciphered MP4+AAC) -> IOS -> TVHTML5_SIMPLY_EMBEDDED_PLAYER.
     * Optionally sends user cookies ONLY to the player metadata endpoint (never to googlevideo.com).
     */
    private fun fetchFallbackStreamBundle(
        videoId: String,
        excludeClients: Set<String> = emptySet(),
        preferAuthenticated: Boolean = false,
    ): StreamBundle? {
        data class ClientSpec(
            val name: String,
            val version: String,
            val userAgent: String,
            val clientHeaderId: String,
            val useCookies: Boolean,
            val embed: Boolean = false,
        )
        val hasCookies = YouTubeCookieStore.isConnected.value &&
            YouTubeCookieStore.cookieHeader().isNotBlank()
        val anonClients = listOf(
            ClientSpec("ANDROID_VR", "1.61.48", YT_ANDROID_VR_USER_AGENT, "28", useCookies = false),
            ClientSpec("IOS", "21.03.1", YT_IOS_USER_AGENT, "5", useCookies = false),
            ClientSpec("ANDROID", "21.03.38", YT_ANDROID_USER_AGENT, "3", useCookies = false),
            ClientSpec("TVHTML5_SIMPLY", "1.1", YT_TV_SIMPLY_USER_AGENT, "75", useCookies = false),
        )
        val authClients = buildList {
            add(ClientSpec("TVHTML5_SIMPLY_EMBEDDED_PLAYER", "2.0", YT_TV_EMBED_USER_AGENT, "85", useCookies = hasCookies, embed = true))
            add(ClientSpec("WEB_EMBEDDED_PLAYER", "1.20250214.01.00", YT_USER_AGENT, "56", useCookies = hasCookies, embed = true))
            if (hasCookies) {
                add(ClientSpec("WEB", "2.20250214.01.00", YT_USER_AGENT, "1", useCookies = true))
                add(ClientSpec("MWEB", "2.20250214.01.00", YT_MWEB_USER_AGENT, "2", useCookies = true))
            }
        }
        val allClients = if (preferAuthenticated && hasCookies) {
            authClients + anonClients
        } else {
            anonClients + authClients
        }
        val clients = allClients.filterNot { spec ->
            spec.name.uppercase() in excludeClients
        }.ifEmpty { allClients }

        val diagnostics = mutableListOf<String>()
        for (spec in clients) {
            val bundle = runCatching {
                val payload = buildJsonObject {
                    put("videoId", videoId)
                    put("contentCheckOk", true)
                    put("racyCheckOk", true)
                    put("context", buildJsonObject {
                        put("client", buildJsonObject {
                            put("clientName", spec.name)
                            put("clientVersion", spec.version)
                            put("hl", "en")
                            put("gl", "IN")
                            if (spec.name == "ANDROID_VR") {
                                put("deviceMake", "Oculus")
                                put("deviceModel", "Quest 3")
                                put("osName", "Android")
                                put("osVersion", "12")
                                put("androidSdkVersion", 32)
                            } else if (spec.name == "ANDROID") {
                                put("deviceMake", "Google")
                                put("deviceModel", "Pixel 6 Pro")
                                put("osName", "Android")
                                put("osVersion", "14")
                                put("androidSdkVersion", 34)
                            } else if (spec.name == "IOS") {
                                put("osVersion", "18.2.22C152")
                            } else if (spec.name == "TVHTML5_SIMPLY") {
                                put("platform", "GAME_CONSOLE")
                                put("osName", "PlayStation 4")
                                put("deviceMake", "Sony")
                                put("deviceModel", "PS4")
                            }
                        })
                        if (spec.embed) {
                            put("thirdParty", buildJsonObject {
                                put("embedUrl", "https://www.youtube.com/")
                            })
                        }
                    })
                }.toString()

                val reqBuilder = okhttp3.Request.Builder()
                    .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
                    .post(payload.toRequestBody(JSON_MEDIA))
                    .header("User-Agent", spec.userAgent)
                    .header("X-YouTube-Client-Name", spec.clientHeaderId)
                    .header("X-YouTube-Client-Version", spec.version)
                    .header("Origin", "https://www.youtube.com")
                    .header("Referer", "https://www.youtube.com/watch?v=$videoId")

                // Cookies are sent ONLY to youtube.com/youtubei/v1/player — never to googlevideo.com
                if (spec.useCookies) {
                    reqBuilder.header("Cookie", YouTubeCookieStore.cookieHeader())
                    reqBuilder.header("X-Goog-AuthUser", "0")
                    YouTubeCookieStore.buildSapisidAuthHeader()?.let {
                        reqBuilder.header("Authorization", it)
                    }
                }

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val note = "${spec.name}(c=${spec.useCookies}):HTTP_${resp.code}"
                        diagnostics.add(note)
                        Log.w(TAG, "Fallback $note for $videoId")
                        return@runCatching null
                    }
                    val root = json.parseToJsonElement(resp.body.string()) as? JsonObject
                    if (root == null) {
                        diagnostics.add("${spec.name}(c=${spec.useCookies}):EMPTY_JSON")
                        return@runCatching null
                    }
                    val playability = root["playabilityStatus"]?.jsonObject
                    val status = playability?.get("status")?.jsonPrimitive?.contentOrNull
                    val reason = playability?.get("reason")?.jsonPrimitive?.contentOrNull?.take(60).orEmpty()
                    if (status != "OK") {
                        val note = "${spec.name}(c=${spec.useCookies}):${status ?: "NULL"}${if (reason.isNotBlank()) ":$reason" else ""}"
                        diagnostics.add(note)
                        Log.w(TAG, "Fallback $note for $videoId")
                        return@runCatching null
                    }
                    parsePlayerResponse(videoId, root, spec.name) ?: run {
                        diagnostics.add("${spec.name}(c=${spec.useCookies}):NO_DIRECT_URLS")
                        null
                    }
                }
            }.getOrElse { err ->
                diagnostics.add("${spec.name}(c=${spec.useCookies}):ERR_${err.javaClass.simpleName}")
                Log.w(TAG, "Fallback ${spec.name} threw: ${err.message}")
                null
            }
            if (bundle != null && (bundle.qualities.isNotEmpty() || bundle.hlsUrl != null)) {
                Log.d(TAG, "Fallback ${spec.name} (cookies=${spec.useCookies}) succeeded for $videoId with ${bundle.qualities.size} qualities")
                return bundle
            }
        }
        val summary = diagnostics.joinToString(" | ")
        Log.w(TAG, "All fallback clients failed for $videoId (hasCookies=$hasCookies, preferAuth=$preferAuthenticated): $summary")
        runCatching {
            val crumb = io.sentry.Breadcrumb().apply {
                category = "youtube.fallback"
                message = "All fallback clients failed for $videoId"
                level = io.sentry.SentryLevel.WARNING
                setData("has_cookies", hasCookies)
                setData("prefer_auth", preferAuthenticated)
                setData(
                    "fallback_trigger",
                    when {
                        preferAuthenticated -> "login_required"
                        excludeClients.isNotEmpty() -> "client_rotation"
                        else -> "primary_failure"
                    },
                )
                setData("client_attempt_count", diagnostics.size)
                setData("client_results", diagnostics.toList())
            }
            io.sentry.Sentry.addBreadcrumb(crumb)
        }
        return null
    }

    private fun parsePlayerResponse(videoId: String, root: JsonObject, clientName: String): StreamBundle? {
        val sd = root["streamingData"] as? JsonObject ?: return null
        val details = root["videoDetails"] as? JsonObject
        val title = details?.get("title")?.jsonPrimitive?.contentOrNull ?: videoId
        val author = details?.get("author")?.jsonPrimitive?.contentOrNull.orEmpty()
        val durationSec = details?.get("lengthSeconds")?.jsonPrimitive?.longOrNull ?: 0L
        val views = details?.get("viewCount")?.jsonPrimitive?.longOrNull ?: -1L
        val isLive = details?.get("isLive")?.jsonPrimitive?.contentOrNull == "true"
        val description = details?.get("shortDescription")?.jsonPrimitive?.contentOrNull.orEmpty()
        val thumb = (details?.get("thumbnail")?.jsonObject?.get("thumbnails") as? JsonArray)
            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
            ?: "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        val hlsUrl = sd["hlsManifestUrl"]?.jsonPrimitive?.contentOrNull

        val adaptive = (sd["adaptiveFormats"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
        val progressive = (sd["formats"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }

        fun parseMimeAndCodec(mimeFull: String): Pair<String, String> {
            val mime = mimeFull.substringBefore(';').trim()
            val codec = Regex("""codecs="([^"]+)"""").find(mimeFull)?.groupValues?.get(1).orEmpty()
            return mime to codec
        }

        fun toDash(fmt: JsonObject): DashSegmentInfo? {
            val url = fmt["url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
            val itag = fmt["itag"]?.jsonPrimitive?.intOrNull ?: 0
            val (mime, codec) = parseMimeAndCodec(fmt["mimeType"]?.jsonPrimitive?.contentOrNull.orEmpty())
            val initRange = fmt["initRange"] as? JsonObject
            val idxRange = fmt["indexRange"] as? JsonObject
            return DashSegmentInfo(
                url = url,
                itag = itag,
                mimeType = mime,
                codec = codec,
                bitrate = fmt["bitrate"]?.jsonPrimitive?.intOrNull ?: 0,
                initStart = initRange?.get("start")?.jsonPrimitive?.intOrNull ?: -1,
                initEnd = initRange?.get("end")?.jsonPrimitive?.intOrNull ?: -1,
                indexStart = idxRange?.get("start")?.jsonPrimitive?.intOrNull ?: -1,
                indexEnd = idxRange?.get("end")?.jsonPrimitive?.intOrNull ?: -1,
                width = fmt["width"]?.jsonPrimitive?.intOrNull ?: 0,
                height = fmt["height"]?.jsonPrimitive?.intOrNull ?: 0,
                fps = fmt["fps"]?.jsonPrimitive?.intOrNull ?: 0,
                sampleRate = fmt["audioSampleRate"]?.jsonPrimitive?.intOrNull ?: 44100,
            )
        }

        val audioDash = adaptive
            .filter {
                it["mimeType"]?.jsonPrimitive?.contentOrNull?.startsWith("audio/") == true &&
                    !it["url"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()
            }
            .mapNotNull(::toDash)
            .sortedWith(
                compareByDescending<DashSegmentInfo> { it.mimeType.contains("mp4") || it.codec.startsWith("mp4a") }
                    .thenByDescending { it.itag == 140 }
                    .thenByDescending { it.bitrate }
            )
            .firstOrNull()

        val options = mutableListOf<QualityOption>()
        val targets = listOf(2160, 1440, 1080, 720, 480, 360)
        if (audioDash != null) {
            val videos = adaptive
                .filter {
                    it["mimeType"]?.jsonPrimitive?.contentOrNull?.startsWith("video/") == true &&
                        !it["url"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()
                }
                .mapNotNull(::toDash)
            for (h in targets) {
                val bestV = videos
                    .filter { it.height == h }
                    .sortedWith(
                        compareByDescending<DashSegmentInfo> { it.mimeType.contains("mp4") }
                            .thenByDescending { it.codec.startsWith("avc1") }
                            .thenByDescending { it.hasValidRanges }
                            .thenByDescending { it.bitrate }
                    )
                    .firstOrNull() ?: continue
                val codecHint = when {
                    bestV.codec.startsWith("avc1") -> "H.264"
                    bestV.codec.startsWith("av01") -> "AV1"
                    bestV.codec.startsWith("vp9") || bestV.codec.startsWith("vp09") -> "VP9"
                    else -> "MP4"
                }
                options.add(
                    QualityOption(
                        label = "${h}p",
                        height = h,
                        videoUrl = bestV.url,
                        audioUrl = audioDash.url,
                        isAdaptive = true,
                        codecHint = codecHint,
                        videoDash = bestV,
                        audioDash = audioDash,
                    )
                )
            }
        }

        progressive
            .mapNotNull { fmt ->
                val url = fmt["url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val h = fmt["height"]?.jsonPrimitive?.intOrNull ?: 360
                h to url
            }
            .sortedByDescending { it.first }
            .forEach { (h, url) ->
                if (options.none { it.height == h }) {
                    options.add(
                        QualityOption(
                            label = "${h}p (MP4)",
                            height = h,
                            videoUrl = url,
                            audioUrl = null,
                            isAdaptive = false,
                            codecHint = "MP4",
                        )
                    )
                }
            }

        if (options.isEmpty() && hlsUrl == null) return null
        Log.d(TAG, "Parsed fallback ($clientName) for $videoId: ${options.size} qualities, audio=${audioDash?.itag}")
        return StreamBundle(
            videoId = videoId,
            title = title,
            author = author,
            thumbnail = thumb,
            views = views,
            durationSec = durationSec,
            description = description,
            isLive = isLive,
            hlsUrl = hlsUrl,
            qualities = options,
            related = emptyList(),
            sourceClient = clientName.uppercase(),
            extractedAtMs = System.currentTimeMillis(),
        )
    }

    /**
     * Generates a standards-compliant static on-demand DASH MPD XML right in memory so ExoPlayer
     * fetches crisp byte-range segments via sidx (zero throttling, instant startup, instant seek,
     * guaranteed A/V sync!). Supports single or multiple video representations for true ABR.
     */
    fun buildLocalDashMpd(
        durationSec: Long,
        video: DashSegmentInfo,
        audio: DashSegmentInfo,
    ): String = buildAdaptiveDashMpd(durationSec, listOf(video), audio)

    fun buildAdaptiveDashMpd(
        durationSec: Long,
        videoTracks: List<DashSegmentInfo>,
        audio: DashSegmentInfo,
    ): String {
        val dur = durationSec.coerceAtLeast(1L)
        val aUrl = xmlEscape(audio.url)
        val aMime = if (audio.mimeType.isNotBlank()) audio.mimeType else "audio/mp4"
        val aCodec = if (audio.codec.isNotBlank()) audio.codec else "mp4a.40.2"
        val aBw = audio.bitrate.coerceAtLeast(64_000)
        val sampleRate = audio.sampleRate.coerceAtLeast(44100)

        val primaryMime = videoTracks.firstOrNull()?.mimeType?.takeIf { it.isNotBlank() } ?: "video/mp4"
        val compatible = videoTracks
            .filter { (it.mimeType.ifBlank { primaryMime }) == primaryMime && it.hasValidRanges }
            .distinctBy { it.height }
            .sortedByDescending { it.height }
            .ifEmpty { videoTracks.take(1) }

        val videoReps = compatible.joinToString("\n") { video ->
            val vUrl = xmlEscape(video.url)
            val vCodec = if (video.codec.isNotBlank()) video.codec else "avc1.640028"
            val vBw = video.bitrate.coerceAtLeast(250_000)
            val fpsAttr = if (video.fps > 0) " frameRate=\"${video.fps}\"" else ""
            val wAttr = if (video.width > 0) " width=\"${video.width}\"" else ""
            val hAttr = if (video.height > 0) " height=\"${video.height}\"" else ""
            """      <Representation id="${video.itag}" codecs="${xmlEscape(vCodec)}" bandwidth="$vBw"$wAttr$hAttr$fpsAttr>
        <BaseURL>$vUrl</BaseURL>
        <SegmentBase indexRange="${video.indexStart}-${video.indexEnd}">
          <Initialization range="${video.initStart}-${video.initEnd}"/>
        </SegmentBase>
      </Representation>"""
        }

        return """<?xml version="1.0" encoding="UTF-8"?>
<MPD xmlns="urn:mpeg:dash:schema:mpd:2011" type="static" mediaPresentationDuration="PT${dur}S" minBufferTime="PT1.5S" profiles="urn:mpeg:dash:profile:isoff-on-demand:2011">
  <Period duration="PT${dur}S">
    <AdaptationSet id="0" mimeType="$primaryMime" subsegmentAlignment="true" subsegmentStartsWithSAP="1">
$videoReps
    </AdaptationSet>
    <AdaptationSet id="1" mimeType="$aMime" subsegmentAlignment="true" subsegmentStartsWithSAP="1">
      <Representation id="${audio.itag}" codecs="${xmlEscape(aCodec)}" bandwidth="$aBw" audioSamplingRate="$sampleRate">
        <BaseURL>$aUrl</BaseURL>
        <SegmentBase indexRange="${audio.indexStart}-${audio.indexEnd}">
          <Initialization range="${audio.initStart}-${audio.initEnd}"/>
        </SegmentBase>
      </Representation>
    </AdaptationSet>
  </Period>
</MPD>"""
    }

    /**
     * Selects valid adaptive video tracks sharing one DASH `mimeType` up to [maxHeight] so
     * ExoPlayer can switch resolutions seamlessly mid-playback using live bandwidth estimates.
     */
    internal fun selectAbrVideoTracks(
        qualities: List<QualityOption>,
        maxHeight: Int,
        preferH264: Boolean,
    ): List<DashSegmentInfo> {
        val candidates = qualities.mapNotNull { opt ->
            val v = opt.videoDash ?: return@mapNotNull null
            if (!opt.isAdaptive || !v.hasValidRanges || opt.height <= 0 || opt.height > maxHeight) {
                return@mapNotNull null
            }
            opt to v
        }
        if (candidates.isEmpty()) return emptyList()

        val byMime = candidates.groupBy { (_, v) -> v.mimeType.ifBlank { "video/mp4" } }
        val chosenGroup = if (preferH264) {
            byMime.entries.firstOrNull { (mime, list) ->
                mime == "video/mp4" && list.any { it.second.codec.startsWith("avc", ignoreCase = true) }
            }?.value?.filter { it.second.codec.startsWith("avc", ignoreCase = true) }
                ?.takeIf { it.isNotEmpty() }
                ?: byMime.values.maxByOrNull { it.map { p -> p.first.height }.distinct().size }
        } else {
            // Prefer modern lower-bitrate codecs (WebM/VP9) when available with multiple rungs
            byMime.entries.firstOrNull { (mime, list) ->
                mime == "video/webm" && list.map { it.first.height }.distinct().size >= 2
            }?.value ?: byMime.values.maxByOrNull { it.map { p -> p.first.height }.distinct().size }
        }.orEmpty()

        return chosenGroup
            .groupBy { it.first.height }
            .values
            .map { sameHeight ->
                sameHeight.minByOrNull { (_, v) -> if (v.bitrate > 0) v.bitrate else Int.MAX_VALUE }!!.second
            }
            .sortedByDescending { it.height }
    }

    private fun xmlEscape(value: String): String =
        value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")

    private fun VideoStream.toDashSegmentInfo(): DashSegmentInfo = DashSegmentInfo(
        url = content,
        itag = itag,
        mimeType = format?.mimeType ?: "video/mp4",
        codec = codec.orEmpty(),
        bitrate = if (bitrate > 0) bitrate else 0,
        initStart = initStart,
        initEnd = initEnd,
        indexStart = indexStart,
        indexEnd = indexEnd,
        width = width,
        height = height,
        fps = fps,
    )

    private fun AudioStream.toDashSegmentInfo(): DashSegmentInfo = DashSegmentInfo(
        url = content,
        itag = itag,
        mimeType = format?.mimeType ?: "audio/mp4",
        codec = codec.orEmpty(),
        bitrate = when {
            bitrate > 0 -> bitrate
            averageBitrate > 0 -> averageBitrate * 1000
            else -> 128_000
        },
        initStart = initStart,
        initEnd = initEnd,
        indexStart = indexStart,
        indexEnd = indexEnd,
        sampleRate = if (codec?.contains("opus", ignoreCase = true) == true ||
            format?.mimeType?.contains("webm", ignoreCase = true) == true
        ) 48000 else 44100,
    )

    private fun StreamInfoItem.toVideoItem(): VideoItem? {
        val id = extractVideoId(url)
        if (id.isBlank()) return null
        val thumb = thumbnails.maxByOrNull { it.width }?.url
            ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg"
        val avatar = uploaderAvatars.maxByOrNull { it.width }?.url.orEmpty()
        val live = streamType == StreamType.LIVE_STREAM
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
            isLive = live,
        )
    }
}
