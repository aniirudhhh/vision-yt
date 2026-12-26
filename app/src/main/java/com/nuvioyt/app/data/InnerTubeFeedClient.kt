package com.nuvioyt.app.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.io.IOException
import java.net.URI
import java.net.URISyntaxException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

@Serializable
data class HomeChip(
    val id: String,
    val label: String,
    val continuationToken: String? = null,
    val isAll: Boolean = false,
)

data class HomeFeedResult(
    val videos: List<VideoItem>,
    val chips: List<HomeChip>,
)

/**
 * Lightweight, read-only InnerTube browse client for personalized YouTube Home (`FEwhat_to_watch`)
 * and Subscriptions (`FEsubscriptions`) feeds using the user's optional WebView session cookies.
 *
 * Playback URLs NEVER use these cookies — streaming stays logged-out through YouTubeEngine.
 */
object InnerTubeFeedClient {
    private const val TAG = "VisionFeed"
    private const val ORIGIN = "https://www.youtube.com"
    private const val BROWSE_ENDPOINT = "https://www.youtube.com/youtubei/v1/browse"
    private const val DEFAULT_CLIENT_VERSION = "2.20250214.01.00"
    private const val CONFIG_TTL_MS = 6L * 60L * 60L * 1000L

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val json = Json { ignoreUnknownKeys = true }

    private data class WebClientConfig(
        val apiKey: String,
        val clientVersion: String,
        val fetchedAtMs: Long,
    )

    @Volatile
    private var cachedConfig: WebClientConfig? = null

    @Volatile
    private var lastContinuationToken: String? = null

    @Volatile
    private var seenHomeIds: Set<String> = emptySet()

    @Volatile
    private var lastHeroId: String? = null

    private val _homeChips = MutableStateFlow<List<HomeChip>>(emptyList())
    val homeChips: StateFlow<List<HomeChip>> = _homeChips.asStateFlow()

    private val homeChipCache = HashMap<String, Pair<Long, List<VideoItem>>>()
    private val chipContinuationTokens = HashMap<String, String>()
    private const val CHIP_CACHE_TTL_MS = 3L * 60L * 1000L

    fun setLastHeroId(id: String?) { lastHeroId = id }

    fun clearHomeChips() {
        _homeChips.value = emptyList()
        homeChipCache.clear()
        chipContinuationTokens.clear()
    }

    fun restoreHomeChips(chips: List<HomeChip>) {
        if (_homeChips.value != chips) {
            _homeChips.value = chips
            homeChipCache.clear()
        }
    }

    private fun executeContinuationBrowse(
        token: String,
        cookies: String,
        authHeader: String,
        cfg: WebClientConfig,
    ): JsonObject? {
        val endpoint = if (cfg.apiKey.isNotBlank()) "$BROWSE_ENDPOINT?key=${cfg.apiKey}" else BROWSE_ENDPOINT
        val bodyJson = buildJsonObject {
            put("continuation", token)
            put("context", buildJsonObject {
                put("client", buildJsonObject {
                    put("clientName", "WEB")
                    put("clientVersion", cfg.clientVersion)
                    put("hl", "en")
                    put("gl", "IN")
                })
            })
        }.toString()
        val req = Request.Builder()
            .url(endpoint)
            .post(bodyJson.toRequestBody(JSON_MEDIA))
            .header("User-Agent", YT_USER_AGENT)
            .header("Cookie", cookies)
            .header("Authorization", authHeader)
            .header("Origin", ORIGIN)
            .header("Referer", "$ORIGIN/")
            .header("X-Origin", ORIGIN)
            .header("X-Youtube-Client-Name", "1")
            .header("X-Youtube-Client-Version", cfg.clientVersion)
            .header("Accept", "application/json")
            .build()
        return YouTubeEngine.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "Continuation browse HTTP ${resp.code}")
                return@use null
            }
            json.parseToJsonElement(resp.body.string()) as? JsonObject
        }
    }

    /** Loads the next infinite-scroll page of YouTube Home (`FEwhat_to_watch`). */
    suspend fun loadMoreHomeFeed(existingIds: Set<String>): List<VideoItem> = withContext(Dispatchers.IO) {
        if (!YouTubeCookieStore.isConnected.value) return@withContext emptyList()
        val startToken = lastContinuationToken?.takeIf { it.isNotBlank() } ?: return@withContext emptyList()
        val cookies = YouTubeCookieStore.cookieHeader()
        val authHeader = YouTubeCookieStore.buildSapisidAuthHeader(ORIGIN) ?: return@withContext emptyList()
        val cfg = fetchWebClientConfig(cookies)

        runCatching {
            val collected = LinkedHashMap<String, VideoItem>()
            var token: String? = startToken
            var pages = 0
            while (collected.size < 14 && pages < 2 && !token.isNullOrBlank()) {
                val root = executeContinuationBrowse(token, cookies, authHeader, cfg) ?: break
                val batch = LinkedHashMap<String, VideoItem>()
                collectVideos(root, batch)
                batch.values.filter { !it.isLive && it.id !in existingIds }.forEach {
                    collected.putIfAbsent(it.id, it)
                }
                token = findContinuationToken(root)
                pages++
            }
            lastContinuationToken = token
            val out = collected.values.toList()
            if (out.isNotEmpty()) {
                seenHomeIds = (seenHomeIds + out.map { it.id }).toList().takeLast(300).toSet()
            }
            Log.d(TAG, "Loaded ${out.size} more Home videos (pages=$pages, hasNext=${!token.isNullOrBlank()})")
            out
        }.getOrElse { err ->
            Log.w(TAG, "loadMoreHomeFeed failed: ${err.message}")
            emptyList()
        }
    }

    /** Loads the next infinite-scroll page for an active Home filter pill. */
    suspend fun loadMoreHomeChipFeed(chip: HomeChip, existingIds: Set<String>): List<VideoItem> =
        withContext(Dispatchers.IO) {
            if (!YouTubeCookieStore.isConnected.value) return@withContext emptyList()
            val startToken = chipContinuationTokens[chip.id]?.takeIf { it.isNotBlank() }
                ?: return@withContext emptyList()
            val cookies = YouTubeCookieStore.cookieHeader()
            val authHeader = YouTubeCookieStore.buildSapisidAuthHeader(ORIGIN) ?: return@withContext emptyList()
            val cfg = fetchWebClientConfig(cookies)

            runCatching {
                val collected = LinkedHashMap<String, VideoItem>()
                var token: String? = startToken
                var pages = 0
                while (collected.size < 12 && pages < 2 && !token.isNullOrBlank()) {
                    val root = executeContinuationBrowse(token, cookies, authHeader, cfg) ?: break
                    val batch = LinkedHashMap<String, VideoItem>()
                    collectVideos(root, batch)
                    batch.values.filter { !it.isLive && it.id !in existingIds }.forEach {
                        collected.putIfAbsent(it.id, it)
                    }
                    token = findContinuationToken(root)
                    pages++
                }
                if (!token.isNullOrBlank()) {
                    chipContinuationTokens[chip.id] = token
                } else {
                    chipContinuationTokens.remove(chip.id)
                }
                val out = collected.values.toList()
                Log.d(TAG, "Loaded ${out.size} more for Home chip '${chip.label}' (hasNext=${!token.isNullOrBlank()})")
                out
            }.getOrElse { err ->
                Log.w(TAG, "loadMoreHomeChipFeed '${chip.label}' failed: ${err.message}")
                emptyList()
            }
        }

    /** Fetches videos for a real YouTube Home `feedFilterChipBarRenderer` chip continuation token. */
    suspend fun fetchHomeChipFeed(chip: HomeChip): List<VideoItem> = withContext(Dispatchers.IO) {
        val token = chip.continuationToken?.takeIf { it.isNotBlank() } ?: return@withContext emptyList()
        if (!YouTubeCookieStore.isConnected.value) return@withContext emptyList()
        homeChipCache[chip.id]?.let { (ts, items) ->
            if (System.currentTimeMillis() - ts < CHIP_CACHE_TTL_MS && items.isNotEmpty()) {
                return@withContext items
            }
        }
        val cookies = YouTubeCookieStore.cookieHeader()
        val authHeader = YouTubeCookieStore.buildSapisidAuthHeader(ORIGIN) ?: return@withContext emptyList()
        val cfg = fetchWebClientConfig(cookies)
        val endpoint = if (cfg.apiKey.isNotBlank()) "$BROWSE_ENDPOINT?key=${cfg.apiKey}" else BROWSE_ENDPOINT

        fun runChip(cont: String): JsonObject? {
            val bodyJson = buildJsonObject {
                put("continuation", cont)
                put("context", buildJsonObject {
                    put("client", buildJsonObject {
                        put("clientName", "WEB")
                        put("clientVersion", cfg.clientVersion)
                        put("hl", "en")
                        put("gl", "IN")
                    })
                })
            }.toString()
            val req = Request.Builder()
                .url(endpoint)
                .post(bodyJson.toRequestBody(JSON_MEDIA))
                .header("User-Agent", YT_USER_AGENT)
                .header("Cookie", cookies)
                .header("Authorization", authHeader)
                .header("Origin", ORIGIN)
                .header("Referer", "$ORIGIN/")
                .header("X-Origin", ORIGIN)
                .header("X-Youtube-Client-Name", "1")
                .header("X-Youtube-Client-Version", cfg.clientVersion)
                .header("Accept", "application/json")
                .build()
            return YouTubeEngine.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "Home chip '${chip.label}' HTTP ${resp.code}")
                    return@use null
                }
                json.parseToJsonElement(resp.body.string()) as? JsonObject
            }
        }

        runCatching {
            val collected = LinkedHashMap<String, VideoItem>()
            val first = runChip(token) ?: return@withContext emptyList()
            collectVideos(first, collected)
            var next = findContinuationToken(first)
            if (collected.size < 25 && !next.isNullOrBlank()) {
                runChip(next)?.let { page2 ->
                    collectVideos(page2, collected)
                    next = findContinuationToken(page2)
                }
            }
            if (!next.isNullOrBlank()) {
                chipContinuationTokens[chip.id] = next
            } else {
                chipContinuationTokens.remove(chip.id)
            }
            val list = collected.values.filter { !it.isLive }.toList()
            Log.d(TAG, "Home chip '${chip.label}' fetched ${list.size} videos (hasNext=${!next.isNullOrBlank()})")
            if (list.isNotEmpty()) {
                homeChipCache[chip.id] = System.currentTimeMillis() to list
            }
            list
        }.getOrElse { err ->
            Log.w(TAG, "Home chip '${chip.label}' failed: ${err.message}")
            emptyList()
        }
    }

    private fun extractHomeChips(root: JsonObject): List<HomeChip> {
        val bar = findFeedFilterChipBar(root)
        if (bar == null) {
            Log.w(TAG, "No feedFilterChipBarRenderer/chipCloudRenderer found in Home response")
            return emptyList()
        }
        val chipsArr = (bar["contents"] as? JsonArray) ?: (bar["chips"] as? JsonArray)
        if (chipsArr == null) {
            Log.w(TAG, "Chip bar had neither 'contents' nor 'chips' (keys=${bar.keys})")
            return emptyList()
        }
        val out = ArrayList<HomeChip>()
        val seen = HashSet<String>()
        chipsArr.forEachIndexed { idx, el ->
            val r = (el as? JsonObject)?.get("chipCloudChipRenderer") as? JsonObject ?: return@forEachIndexed
            val label = readText(r["text"]).trim()
            if (label.isBlank() || label.equals("Custom feed", ignoreCase = true) || !seen.add(label.lowercase())) return@forEachIndexed
            val token = findContinuationToken(r["navigationEndpoint"])
            val isAll = label.equals("All", ignoreCase = true) || (idx == 0 && token.isNullOrBlank())
            if (!isAll && token.isNullOrBlank()) return@forEachIndexed
            out.add(
                HomeChip(
                    id = "home_${idx}_${label.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                    label = label,
                    continuationToken = token,
                    isAll = isAll,
                ),
            )
        }
        val ordered = out.firstOrNull { it.isAll }?.let { allChip ->
            listOf(allChip) + out.filterNot { it === allChip }
        } ?: out
        Log.d(TAG, "Parsed ${ordered.size} Home chips from ${chipsArr.size} raw entries")
        return ordered
    }

    private fun findFeedFilterChipBar(node: JsonElement): JsonObject? {
        return when (node) {
            is JsonObject -> {
                (node["feedFilterChipBarRenderer"] as? JsonObject)?.let { return it }
                (node["chipCloudRenderer"] as? JsonObject)?.let { return it }
                for ((k, v) in node) {
                    if (k == "videoRenderer" || k == "richItemRenderer") continue
                    findFeedFilterChipBar(v)?.let { return it }
                }
                null
            }
            is JsonArray -> {
                for (el in node) findFeedFilterChipBar(el)?.let { return it }
                null
            }
            else -> null
        }
    }

    fun markSeen(ids: Collection<String>) {
        seenHomeIds = (seenHomeIds + ids).toList().takeLast(200).toSet()
    }

    suspend fun fetchHomeFeed(isRefresh: Boolean = false): List<VideoItem> =
        fetchHomeFeedWithChips(isRefresh = isRefresh, emitChips = true).videos

    suspend fun fetchHomeFeedWithChips(
        isRefresh: Boolean = false,
        emitChips: Boolean = true,
    ): HomeFeedResult =
        fetchBrowseFeed(
            browseId = "FEwhat_to_watch",
            label = "Home",
            isRefresh = isRefresh,
            emitChips = emitChips,
        )

    suspend fun fetchSubscriptionsFeed(): List<VideoItem> =
        fetchBrowseFeed(
            browseId = "FEsubscriptions",
            label = "Subscriptions",
            isRefresh = false,
            emitChips = false,
        ).videos

    private suspend fun fetchBrowseFeed(
        browseId: String,
        label: String,
        isRefresh: Boolean,
        emitChips: Boolean = true,
    ): HomeFeedResult =
        withContext(Dispatchers.IO) {
            if (!YouTubeCookieStore.isConnected.value) return@withContext HomeFeedResult(emptyList(), emptyList())
            val cookies = YouTubeCookieStore.cookieHeader()
            val authHeader = YouTubeCookieStore.buildSapisidAuthHeader(ORIGIN)
            if (cookies.isBlank() || authHeader == null) {
                YouTubeCookieStore.setStatus("Session missing — please sign in again")
                return@withContext HomeFeedResult(emptyList(), emptyList())
            }

            val cfg = fetchWebClientConfig(cookies)
            val endpoint = if (cfg.apiKey.isNotBlank()) "$BROWSE_ENDPOINT?key=${cfg.apiKey}" else BROWSE_ENDPOINT

            // On refresh of Home, try using the previous continuation token first to deliver genuinely fresh videos!
            val startContinuation = if (isRefresh && browseId == "FEwhat_to_watch") lastContinuationToken else null

            fun executeBrowse(continuation: String?): JsonObject? {
                val bodyJson = buildJsonObject {
                    if (continuation != null) {
                        put("continuation", continuation)
                    } else {
                        put("browseId", browseId)
                    }
                    put("context", buildJsonObject {
                        put("client", buildJsonObject {
                            put("clientName", "WEB")
                            put("clientVersion", cfg.clientVersion)
                            put("hl", "en")
                            put("gl", "IN")
                        })
                    })
                }.toString()

                val request = Request.Builder()
                    .url(endpoint)
                    .post(bodyJson.toRequestBody(JSON_MEDIA))
                    .header("User-Agent", YT_USER_AGENT)
                    .header("Cookie", cookies)
                    .header("Authorization", authHeader)
                    .header("Origin", ORIGIN)
                    .header("Referer", "$ORIGIN/")
                    .header("X-Origin", ORIGIN)
                    .header("X-Youtube-Client-Name", "1")
                    .header("X-Youtube-Client-Version", cfg.clientVersion)
                    .header("Accept", "application/json")
                    .build()

                return YouTubeEngine.httpClient.newCall(request).execute().use { resp ->
                    if (resp.code == 401 || resp.code == 403) {
                        Log.w(TAG, "$label browse HTTP ${resp.code} — cookies expired")
                        YouTubeCookieStore.setStatus("Session expired — sign in again")
                        return null
                    }
                    if (!resp.isSuccessful) {
                        Log.w(TAG, "$label browse failed HTTP ${resp.code}")
                        YouTubeCookieStore.setStatus("Feed error (HTTP ${resp.code})")
                        return null
                    }
                    val root = json.parseToJsonElement(resp.body.string()) as? JsonObject ?: return null
                    val loggedOut = root["responseContext"]?.jsonObject
                        ?.get("mainAppWebResponseContext")?.jsonObject
                        ?.get("loggedOut")?.jsonPrimitive?.contentOrNull == "true"
                    if (loggedOut) {
                        Log.w(TAG, "$label browse returned loggedOut=true")
                        YouTubeCookieStore.setStatus("Signed out — sign in again")
                        return null
                    }
                    root
                }
            }

            runCatching {
                val collected = LinkedHashMap<String, VideoItem>()
                var root = executeBrowse(startContinuation)
                if (root == null && startContinuation != null) {
                    // Continuation expired — fall back to a fresh top-level browse
                    lastContinuationToken = null
                    root = executeBrowse(null)
                }
                if (root == null) return@withContext HomeFeedResult(emptyList(), emptyList())

                var resolvedChips = _homeChips.value
                collectVideos(root, collected)
                if (browseId == "FEwhat_to_watch" && (startContinuation == null || resolvedChips.isEmpty())) {
                    val extractedChips = extractHomeChips(root)
                    if (extractedChips.size >= 2) {
                        resolvedChips = extractedChips
                        if (emitChips) {
                            _homeChips.value = extractedChips
                            homeChipCache.clear()
                        }
                        Log.d(TAG, "Extracted ${extractedChips.size} real YouTube Home chips: ${extractedChips.joinToString { it.label }}")
                    }
                }
                var nextToken = findContinuationToken(root)

                // Follow up to 2 continuation pages so Home pulls deep fresh inventory (45–70 items)
                var pageCount = 1
                while (collected.size < 50 && pageCount < 3 && !nextToken.isNullOrBlank()) {
                    val page = executeBrowse(nextToken) ?: break
                    collectVideos(page, collected)
                    nextToken = findContinuationToken(page)
                    pageCount++
                }

                if (browseId == "FEwhat_to_watch") {
                    lastContinuationToken = nextToken
                }

                val rawItems = collected.values.filter { !it.isLive }.toList()
                val items = if (browseId == "FEwhat_to_watch" && rawItems.size > 4) {
                    // Always put unseen videos FIRST (both on launch and pull-to-refresh!)
                    val unseen = rawItems.filterNot { it.id in seenHomeIds }.shuffled()
                    val seen = rawItems.filter { it.id in seenHomeIds }.shuffled()
                    // Never lock the exact same video at position #0 twice in a row
                    val rotated = (unseen + seen).let { list ->
                        if (lastHeroId != null && list.firstOrNull()?.id == lastHeroId && list.size > 1) {
                            list.drop(1) + list.first()
                        } else list
                    }
                    rotated.take(45)
                } else {
                    rawItems.take(45)
                }
                if (browseId == "FEwhat_to_watch") {
                    // Remember the top batch across launches/refreshes via TasteStore
                    seenHomeIds = (seenHomeIds + items.take(20).map { it.id }).toList().takeLast(200).toSet()
                }
                Log.d(TAG, "Fetched ${items.size} items from YouTube $label feed (refresh=$isRefresh, pages=$pageCount, cont=${!nextToken.isNullOrBlank()})")
                if (items.isNotEmpty()) {
                    YouTubeCookieStore.setStatus("Synced · ${items.size} videos")
                }
                HomeFeedResult(
                    videos = items,
                    chips = if (browseId == "FEwhat_to_watch") resolvedChips else emptyList(),
                )
            }.getOrElse { err ->
                Log.w(TAG, "Failed to fetch $label feed: ${err.message}")
                YouTubeCookieStore.setStatus("Could not reach YouTube")
                HomeFeedResult(emptyList(), emptyList())
            }
        }

    internal fun parseVideos(node: JsonElement): List<VideoItem> {
        val out = LinkedHashMap<String, VideoItem>()
        collectVideos(node, out)
        return out.values.filter { !it.isLive }.toList()
    }

    internal fun findNextContinuation(node: JsonElement?): String? = findContinuationToken(node)

    internal suspend fun getClientConfig(cookies: String?): Pair<String, String> = withContext(Dispatchers.IO) {
        val cfg = fetchWebClientConfig(cookies.orEmpty())
        cfg.apiKey to cfg.clientVersion
    }

    internal suspend fun fetchPublicChannelTotalViews(channelUrl: String): Long? = withContext(Dispatchers.IO) {
        val aboutUrl = channelAboutUrl(channelUrl) ?: return@withContext null
        val request = Request.Builder()
            .url(aboutUrl)
            .header("User-Agent", YT_USER_AGENT)
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()
        try {
            YouTubeEngine.httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "Channel About request failed HTTP ${response.code}")
                    null
                } else {
                    parseChannelTotalViewsFromAboutHtml(response.body.string())
                }
            }
        } catch (err: IOException) {
            Log.w(TAG, "Channel About request failed: ${err.message}")
            null
        }
    }

    internal fun channelAboutUrl(channelUrl: String): String? {
        val uri = try {
            URI(channelUrl)
        } catch (_: URISyntaxException) {
            return null
        }
        if (uri.scheme?.lowercase() !in setOf("http", "https")) return null
        if (uri.host?.lowercase() !in setOf("youtube.com", "www.youtube.com", "m.youtube.com")) return null
        val path = uri.rawPath?.trimEnd('/')?.takeIf { it.isNotBlank() && it != "/" } ?: return null
        val channelPath = path.removeSuffix("/about").takeIf { it.isNotBlank() && it != "/" } ?: return null
        return "$ORIGIN$channelPath/about"
    }

    internal fun parseChannelTotalViewsFromAboutHtml(html: String): Long? {
        val assignment = Regex("""ytInitialData\s*=""").find(html) ?: return null
        val jsonStart = html.indexOf('{', assignment.range.last + 1)
        if (jsonStart < 0) return null
        val jsonEnd = findJsonObjectEnd(html, jsonStart) ?: return null
        val root = runCatching {
            json.parseToJsonElement(html.substring(jsonStart, jsonEnd + 1)) as? JsonObject
        }.getOrNull() ?: return null
        val viewText = findAboutChannelViewsText(root) ?: return null
        return parseViews(viewText).takeIf { it >= 0L }
    }

    private fun findJsonObjectEnd(text: String, start: Int): Int? {
        var depth = 0
        var inString = false
        var escaped = false
        for (index in start until text.length) {
            val char = text[index]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else {
                    when (char) {
                        '\\' -> escaped = true
                        '"' -> inString = false
                    }
                }
            } else {
                when (char) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) return index
                    }
                }
            }
        }
        return null
    }

    private fun findAboutChannelViewsText(node: JsonElement): String? {
        return when (node) {
            is JsonObject -> {
                val about = node["aboutChannelViewModel"] as? JsonObject
                val viewText = about?.get("viewCountText")?.jsonPrimitive?.contentOrNull
                if (!viewText.isNullOrBlank()) {
                    viewText
                } else {
                    node.values.firstNotNullOfOrNull(::findAboutChannelViewsText)
                }
            }
            is JsonArray -> node.firstNotNullOfOrNull(::findAboutChannelViewsText)
            else -> null
        }
    }

    private fun findContinuationToken(node: JsonElement?): String? {
        if (node == null) return null
        return when (node) {
            is JsonObject -> {
                val cc = node["continuationCommand"] as? JsonObject
                val token = cc?.get("token")?.jsonPrimitive?.contentOrNull
                if (!token.isNullOrBlank() && token.length > 20) return token
                for ((_, v) in node) {
                    val found = findContinuationToken(v)
                    if (found != null) return found
                }
                null
            }
            is JsonArray -> {
                for (el in node) {
                    val found = findContinuationToken(el)
                    if (found != null) return found
                }
                null
            }
            else -> null
        }
    }

    private fun fetchWebClientConfig(cookies: String): WebClientConfig {
        val existing = cachedConfig
        if (existing != null && System.currentTimeMillis() - existing.fetchedAtMs < CONFIG_TTL_MS) {
            return existing
        }
        val fetched = runCatching {
            val reqBuilder = Request.Builder()
                .url("$ORIGIN/?hl=en&gl=IN")
                .header("User-Agent", YT_USER_AGENT)
                .header("Accept-Language", "en-US,en;q=0.9")
            if (cookies.isNotBlank()) {
                reqBuilder.header("Cookie", cookies)
            }
            YouTubeEngine.httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val html = resp.body.string()
                val key = Regex(""""INNERTUBE_API_KEY"\s*:\s*"([^"]+)"""").find(html)?.groupValues?.get(1).orEmpty()
                val ver = Regex(""""INNERTUBE_CLIENT_VERSION"\s*:\s*"([^"]+)"""").find(html)?.groupValues?.get(1)
                    ?: DEFAULT_CLIENT_VERSION
                WebClientConfig(key, ver, System.currentTimeMillis())
            }
        }.getOrElse {
            WebClientConfig("", DEFAULT_CLIENT_VERSION, System.currentTimeMillis())
        }
        cachedConfig = fetched
        return fetched
    }

    private fun collectVideos(node: JsonElement, out: LinkedHashMap<String, VideoItem>) {
        when (node) {
            is JsonObject -> {
                val vr = node["videoRenderer"] as? JsonObject
                if (vr != null) {
                    parseVideoRenderer(vr)?.let { out.putIfAbsent(it.id, it) }
                }
                val cvr = node["compactVideoRenderer"] as? JsonObject
                if (cvr != null) {
                    parseVideoRenderer(cvr)?.let { out.putIfAbsent(it.id, it) }
                }
                val lockup = node["lockupViewModel"] as? JsonObject
                if (lockup != null) {
                    parseLockupViewModel(lockup)?.let { out.putIfAbsent(it.id, it) }
                }
                for ((k, v) in node) {
                    if (k == "videoRenderer" || k == "compactVideoRenderer" || k == "lockupViewModel") continue
                    if (k == "reelItemRenderer" || k == "shortsLockupViewModel" || k == "reelShelfRenderer") continue
                    collectVideos(v, out)
                }
            }
            is JsonArray -> {
                for (el in node) collectVideos(el, out)
            }
            else -> Unit
        }
    }

    private fun isMembersOnlyText(raw: String): Boolean {
        if (raw.isBlank()) return false
        return raw.contains("BADGE_STYLE_TYPE_MEMBERS_ONLY", ignoreCase = true) ||
            raw.contains("SPONSORSHIP_STAR", ignoreCase = true) ||
            raw.contains("MEMBERS_ONLY", ignoreCase = true) ||
            raw.contains("Members only", ignoreCase = true) ||
            raw.contains("Members-only", ignoreCase = true) ||
            raw.contains("Members first", ignoreCase = true)
    }

    private fun parseVideoRenderer(vr: JsonObject): VideoItem? {
        val id = vr["videoId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.length == 11 } ?: return null
        val title = readText(vr["title"]).ifBlank { return null }
        val author = readText(vr["ownerText"]).ifBlank { readText(vr["longBylineText"]) }.ifBlank { readText(vr["shortBylineText"]) }
        val lengthText = readText(vr["lengthText"])
        val badges = vr["badges"]?.toString().orEmpty()
        val overlays = vr["thumbnailOverlays"]?.toString().orEmpty()
        if (isMembersOnlyText(badges) || isMembersOnlyText(overlays)) return null
        val isLive = badges.contains("LIVE_NOW") ||
            overlays.contains("\"LIVE\"") ||
            lengthText.equals("LIVE", ignoreCase = true)
        if (isLive) return null
        val durationSec = parseDuration(lengthText)
        if (AppSettingsStore.current.skipShortsInFeed && durationSec in 1..60) {
            // Skip Shorts-length entries so Home stays crisp full-length videos & songs
            return null
        }
        val thumb = extractBestThumbnail(vr["thumbnail"])
            ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg"
        val avatar = extractBestThumbnail(
            vr["channelThumbnailSupportedRenderers"]?.jsonObject
                ?.get("channelThumbnailWithLinkRenderer")?.jsonObject
                ?.get("thumbnail")
        ).orEmpty()
        val channelBrowseId = vr["ownerText"]?.jsonObject?.get("runs")?.jsonArray
            ?.firstOrNull()?.jsonObject?.get("navigationEndpoint")?.jsonObject
            ?.get("browseEndpoint")?.jsonObject?.get("browseId")?.jsonPrimitive?.contentOrNull
            ?: vr["longBylineText"]?.jsonObject?.get("runs")?.jsonArray
                ?.firstOrNull()?.jsonObject?.get("navigationEndpoint")?.jsonObject
                ?.get("browseEndpoint")?.jsonObject?.get("browseId")?.jsonPrimitive?.contentOrNull
            ?: vr["channelThumbnailSupportedRenderers"]?.jsonObject
                ?.get("channelThumbnailWithLinkRenderer")?.jsonObject
                ?.get("navigationEndpoint")?.jsonObject
                ?.get("browseEndpoint")?.jsonObject?.get("browseId")?.jsonPrimitive?.contentOrNull
        val uploaderUrl = if (!channelBrowseId.isNullOrBlank()) {
            "https://www.youtube.com/channel/$channelBrowseId"
        } else ""
        val views = parseViews(readText(vr["viewCountText"]).ifBlank { readText(vr["shortViewCountText"]) })
        val uploadedText = readText(vr["publishedTimeText"])
        return VideoItem(
            id = id,
            title = title,
            author = author,
            thumbnail = thumb,
            uploaderAvatar = avatar,
            uploaderUrl = uploaderUrl,
            views = views,
            durationSec = durationSec,
            uploadedText = uploadedText,
            isLive = false,
        )
    }

    private fun parseLockupViewModel(lockup: JsonObject): VideoItem? {
        val id = lockup["contentId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.length == 11 } ?: return null
        val meta = lockup["metadata"]?.jsonObject?.get("lockupMetadataViewModel")?.jsonObject ?: return null
        val title = meta["title"]?.jsonObject?.get("content")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
            ?: return null
        val rows = meta["metadata"]?.jsonObject
            ?.get("contentMetadataViewModel")?.jsonObject
            ?.get("metadataRows")?.jsonArray
        var author = ""
        var viewsText = ""
        var uploaded = ""
        rows?.forEachIndexed { rowIdx, rowEl ->
            val parts = rowEl.jsonObject["metadataParts"]?.jsonArray ?: return@forEachIndexed
            if (rowIdx == 0) {
                author = parts.firstOrNull()?.jsonObject?.get("text")?.let(::readText).orEmpty()
            }
            parts.forEach { part ->
                val partObject = part.jsonObject
                val textElement = partObject["text"]
                val txt = textElement?.let(::readText).orEmpty()
                val accessibilityLabel = (textElement as? JsonObject)
                    ?.get("accessibilityLabel")?.jsonPrimitive?.contentOrNull.orEmpty()
                val iconName = partObject["leadingIcon"]?.jsonObject
                    ?.get("name")?.jsonPrimitive?.contentOrNull
                if (txt.contains("view", ignoreCase = true) ||
                    accessibilityLabel.contains("view", ignoreCase = true) ||
                    iconName == "PLAY_ARROW_OUTLINED"
                ) {
                    viewsText = txt.ifBlank { accessibilityLabel }
                } else if (txt.contains("ago", ignoreCase = true) || txt.contains("streamed", ignoreCase = true)) {
                    uploaded = txt
                }
            }
        }
        val imageObj = lockup["contentImage"]?.jsonObject
            ?.get("thumbnailViewModel")?.jsonObject
        val metaRaw = meta["metadata"]?.toString().orEmpty()
        val overlaysRaw = imageObj?.get("overlays")?.toString().orEmpty()
        if (isMembersOnlyText(metaRaw) || isMembersOnlyText(overlaysRaw)) return null
        val thumb = imageObj?.get("image")?.jsonObject?.get("sources")?.jsonArray
            ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
            ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg"
        val avatar = meta["image"]?.jsonObject
            ?.get("decoratedAvatarViewModel")?.jsonObject
            ?.get("avatar")?.jsonObject
            ?.get("avatarViewModel")?.jsonObject
            ?.get("image")?.jsonObject?.get("sources")?.jsonArray
            ?.firstOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull.orEmpty()
        val browseId = findBrowseId(meta["image"])
        val uploaderUrl = if (!browseId.isNullOrBlank() && browseId.startsWith("UC")) {
            "https://www.youtube.com/channel/$browseId"
        } else ""
        val durationText = findFirstBadgeText(imageObj?.get("overlays"))
        if (durationText.equals("LIVE", ignoreCase = true)) return null
        val durationSec = parseDuration(durationText)
        if (AppSettingsStore.current.skipShortsInFeed && durationSec in 1..60) return null
        val views = parseViews(viewsText)
        return VideoItem(
            id = id,
            title = title,
            author = author,
            thumbnail = thumb,
            uploaderAvatar = avatar,
            uploaderUrl = uploaderUrl,
            views = views,
            durationSec = durationSec,
            uploadedText = uploaded,
            isLive = false,
        )
    }

    private fun findBrowseId(node: JsonElement?): String? {
        if (node == null) return null
        return when (node) {
            is JsonObject -> {
                val id = node["browseEndpoint"]?.jsonObject?.get("browseId")?.jsonPrimitive?.contentOrNull
                if (!id.isNullOrBlank() && id.startsWith("UC")) return id
                for ((_, v) in node) {
                    val found = findBrowseId(v)
                    if (found != null) return found
                }
                null
            }
            is JsonArray -> {
                for (el in node) {
                    val found = findBrowseId(el)
                    if (found != null) return found
                }
                null
            }
            else -> null
        }
    }

    private fun findFirstBadgeText(node: JsonElement?): String {
        if (node == null) return ""
        return when (node) {
            is JsonObject -> {
                val t = node["thumbnailBadgeViewModel"]?.jsonObject?.get("text")?.jsonPrimitive?.contentOrNull
                if (!t.isNullOrBlank()) return t
                for ((_, v) in node) {
                    val found = findFirstBadgeText(v)
                    if (found.isNotBlank()) return found
                }
                ""
            }
            is JsonArray -> {
                for (el in node) {
                    val found = findFirstBadgeText(el)
                    if (found.isNotBlank()) return found
                }
                ""
            }
            else -> ""
        }
    }

    private fun readText(el: JsonElement?): String {
        val obj = el as? JsonObject ?: return ""
        obj["simpleText"]?.jsonPrimitive?.contentOrNull?.let { return it }
        obj["content"]?.jsonPrimitive?.contentOrNull?.let { return it }
        obj["accessibility"]?.jsonObject
            ?.get("accessibilityData")?.jsonObject
            ?.get("label")?.jsonPrimitive?.contentOrNull
            ?.takeIf { it.isNotBlank() }?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return ""
        return buildString {
            runs.forEach { r ->
                (r as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull?.let(::append)
            }
        }
    }

    private fun extractBestThumbnail(el: JsonElement?): String? {
        val list = (el as? JsonObject)?.get("thumbnails") as? JsonArray ?: return null
        return list.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
    }

    private fun parseDuration(text: String): Long {
        if (text.isBlank()) return 0L
        val parts = text.trim().split(':').mapNotNull { it.toLongOrNull() }
        return when (parts.size) {
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            2 -> parts[0] * 60 + parts[1]
            1 -> parts[0]
            else -> 0L
        }
    }

    private fun parseViews(text: String): Long {
        if (text.isBlank()) return -1L
        val clean = text.uppercase().replace(",", "").replace("VIEWS", "").replace("VIEW", "").trim()
        val match = Regex("""([0-9.]+)\s*([KMB])?""").find(clean) ?: return -1L
        val num = match.groupValues[1].toDoubleOrNull() ?: return -1L
        val mult = when (match.groupValues[2]) {
            "B" -> 1_000_000_000.0
            "M" -> 1_000_000.0
            "K" -> 1_000.0
            else -> 1.0
        }
        return (num * mult).toLong()
    }
}
