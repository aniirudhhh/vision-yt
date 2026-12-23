package com.nuvioyt.app.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap

enum class RelatedChipKind {
    ALL,
    FROM_CHANNEL,
    RELATED,
    FOR_YOU,
    RECENT,
    TOPIC,
}

data class RelatedChip(
    val id: String,
    val label: String,
    val continuationToken: String? = null,
    val isDefault: Boolean = false,
    val kind: RelatedChipKind = RelatedChipKind.TOPIC,
)

data class WatchNextPayload(
    val chips: List<RelatedChip>,
    val videos: List<VideoItem>,
    val continuationToken: String? = null,
)

/**
 * Fetches YouTube watch-page Related Videos + dynamic filter chips (`All`, `From <Channel>`,
 * `Related`, `For you`, topic chips) via InnerTube `/youtubei/v1/next`.
 *
 * Uses optional cookies strictly for read-only metadata curation (never on googlevideo.com).
 * Falls back cleanly to smart local + search chips when YouTube omits `chipCloudRenderer`.
 */
object RelatedVideosClient {
    private const val TAG = "VisionRelated"
    private const val ORIGIN = "https://www.youtube.com"
    private const val NEXT_ENDPOINT = "https://www.youtube.com/youtubei/v1/next"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val json = Json { ignoreUnknownKeys = true }

    private val watchNextCache = ConcurrentHashMap<String, WatchNextPayload>()
    private val chipVideosCache = ConcurrentHashMap<String, List<VideoItem>>()

    suspend fun fetchWatchNext(
        videoId: String,
        author: String,
        title: String,
    ): WatchNextPayload = withContext(Dispatchers.IO) {
        watchNextCache[videoId]?.let { return@withContext it }

        val cookies = if (YouTubeCookieStore.isConnected.value) YouTubeCookieStore.cookieHeader() else ""
        val authHeader = if (cookies.isNotBlank()) YouTubeCookieStore.buildSapisidAuthHeader(ORIGIN) else null
        val (apiKey, clientVersion) = InnerTubeFeedClient.getClientConfig(cookies)
        val endpoint = if (apiKey.isNotBlank()) "$NEXT_ENDPOINT?key=$apiKey&prettyPrint=false" else "$NEXT_ENDPOINT?prettyPrint=false"

        val bodyJson = buildJsonObject {
            put("videoId", videoId)
            put("context", buildJsonObject {
                put("client", buildJsonObject {
                    put("clientName", "WEB")
                    put("clientVersion", clientVersion)
                    put("hl", "en")
                    put("gl", "IN")
                })
            })
        }.toString()

        val result = runCatching {
            val req = buildNextRequest(endpoint, bodyJson, videoId, clientVersion, cookies, authHeader)
            YouTubeEngine.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    Log.w(TAG, "/next HTTP ${resp.code} for $videoId")
                    return@use null
                }
                val root = json.parseToJsonElement(resp.body.string()) as? JsonObject ?: return@use null
                val secondary = findSecondaryResults(root)
                val videos = (secondary ?: root).let { node ->
                    InnerTubeFeedClient.parseVideos(node).filter { it.id != videoId }
                }
                val extractedChips = extractChips(secondary ?: root, author)
                val chips = if (extractedChips.size >= 2) {
                    ensureAllChipFirst(extractedChips)
                } else {
                    buildFallbackChips(author, title)
                }
                Log.d(TAG, "WatchNext $videoId -> ${chips.size} chips (${chips.joinToString { it.label }}), ${videos.size} videos")
                WatchNextPayload(
                    chips = chips,
                    videos = videos,
                    continuationToken = findContinuationToken(findSecondaryResults(root)),
                )
            }
        }.getOrElse { err ->
            Log.w(TAG, "WatchNext failed for $videoId: ${err.message}")
            null
        } ?: WatchNextPayload(
            chips = buildFallbackChips(author, title),
            videos = emptyList(),
        )

        if (result.videos.isNotEmpty() || result.chips.size >= 2) {
            watchNextCache[videoId] = result
            if (watchNextCache.size > 24) {
                watchNextCache.keys.firstOrNull()?.let { watchNextCache.remove(it) }
            }
        }
        result
    }

    suspend fun fetchNextWatchNext(videoId: String, continuationToken: String): WatchNextPayload =
        withContext(Dispatchers.IO) {
            if (continuationToken.isBlank()) {
                return@withContext WatchNextPayload(emptyList(), emptyList())
            }
            val cookies = if (YouTubeCookieStore.isConnected.value) YouTubeCookieStore.cookieHeader() else ""
            val authHeader = if (cookies.isNotBlank()) YouTubeCookieStore.buildSapisidAuthHeader(ORIGIN) else null
            val (apiKey, clientVersion) = InnerTubeFeedClient.getClientConfig(cookies)
            val endpoint = if (apiKey.isNotBlank()) {
                "$NEXT_ENDPOINT?key=$apiKey&prettyPrint=false"
            } else {
                "$NEXT_ENDPOINT?prettyPrint=false"
            }
            val bodyJson = buildJsonObject {
                put("continuation", continuationToken)
                put("context", buildJsonObject {
                    put("client", buildJsonObject {
                        put("clientName", "WEB")
                        put("clientVersion", clientVersion)
                        put("hl", "en")
                        put("gl", "IN")
                    })
                })
            }.toString()
            runCatching {
                val request = buildNextRequest(endpoint, bodyJson, videoId, clientVersion, cookies, authHeader)
                YouTubeEngine.httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.w(TAG, "Watch-next continuation HTTP ${response.code} for $videoId")
                        return@use WatchNextPayload(emptyList(), emptyList())
                    }
                    val root = json.parseToJsonElement(response.body.string()) as? JsonObject
                        ?: return@use WatchNextPayload(emptyList(), emptyList())
                    WatchNextPayload(
                        chips = emptyList(),
                        videos = InnerTubeFeedClient.parseVideos(root).filter { it.id != videoId },
                        continuationToken = findContinuationToken(root),
                    )
                }
            }.getOrElse { error ->
                Log.w(TAG, "Watch-next continuation failed for $videoId: ${error.message}")
                WatchNextPayload(emptyList(), emptyList())
            }
        }

    suspend fun fetchChipVideos(
        videoId: String,
        chip: RelatedChip,
        author: String,
        title: String,
        allPool: List<VideoItem>,
    ): List<VideoItem> = withContext(Dispatchers.IO) {
        if (chip.kind == RelatedChipKind.ALL) {
            return@withContext allPool.filter { it.id != videoId }
        }
        val cacheKey = "${videoId}::${chip.id}"
        chipVideosCache[cacheKey]?.let { return@withContext it }

        val videos = mutableListOf<VideoItem>()

        // 1. Primary: real YouTube InnerTube continuation token from the chip
        val token = chip.continuationToken
        if (!token.isNullOrBlank()) {
            val cookies = if (YouTubeCookieStore.isConnected.value) YouTubeCookieStore.cookieHeader() else ""
            val authHeader = if (cookies.isNotBlank()) YouTubeCookieStore.buildSapisidAuthHeader(ORIGIN) else null
            val (apiKey, clientVersion) = InnerTubeFeedClient.getClientConfig(cookies)
            val endpoint = if (apiKey.isNotBlank()) "$NEXT_ENDPOINT?key=$apiKey&prettyPrint=false" else "$NEXT_ENDPOINT?prettyPrint=false"

            val bodyJson = buildJsonObject {
                put("continuation", token)
                put("context", buildJsonObject {
                    put("client", buildJsonObject {
                        put("clientName", "WEB")
                        put("clientVersion", clientVersion)
                        put("hl", "en")
                        put("gl", "IN")
                    })
                })
            }.toString()

            val fetched = runCatching {
                val req = buildNextRequest(endpoint, bodyJson, videoId, clientVersion, cookies, authHeader)
                YouTubeEngine.httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        Log.w(TAG, "Chip '${chip.label}' HTTP ${resp.code}")
                        return@use emptyList()
                    }
                    val root = json.parseToJsonElement(resp.body.string()) as? JsonObject ?: return@use emptyList()
                    InnerTubeFeedClient.parseVideos(root).filter { it.id != videoId }
                }
            }.getOrDefault(emptyList())
            Log.d(TAG, "Chip '${chip.label}' token fetched ${fetched.size} videos")
            videos.addAll(fetched)
        }

        // 2. Smart fallback when chip has no continuation token or YouTube returned empty
        if (videos.isEmpty()) {
            val fallback = when (chip.kind) {
                RelatedChipKind.FROM_CHANNEL -> {
                    val local = allPool.filter {
                        it.id != videoId && author.isNotBlank() && it.author.equals(author, ignoreCase = true)
                    }
                    if (local.size >= 6) {
                        local
                    } else {
                        val searched = if (author.isNotBlank()) {
                            YouTubeEngine.searchVideos(author).filter { it.id != videoId && !it.isLive }
                        } else emptyList()
                        (local + searched).distinctBy { it.id }
                    }
                }
                RelatedChipKind.FOR_YOU -> {
                    if (YouTubeCookieStore.isConnected.value) {
                        InnerTubeFeedClient.fetchHomeFeed(isRefresh = false)
                            .filter { it.id != videoId && !it.isLive }
                    } else {
                        allPool.filter { it.id != videoId }.shuffled()
                    }
                }
                RelatedChipKind.RECENT -> {
                    val q = extractTopicQuery(title, author)
                    val searched = if (q.isNotBlank()) {
                        YouTubeEngine.searchVideos("$q latest").filter { it.id != videoId && !it.isLive }
                    } else emptyList()
                    if (searched.isNotEmpty()) searched else allPool.filter { it.id != videoId }
                }
                RelatedChipKind.RELATED -> {
                    val q = extractTopicQuery(title, author)
                    val searched = if (q.isNotBlank()) {
                        YouTubeEngine.searchVideos(q).filter { it.id != videoId && !it.isLive }
                    } else emptyList()
                    (allPool.filter { it.id != videoId } + searched).distinctBy { it.id }
                }
                RelatedChipKind.TOPIC -> {
                    YouTubeEngine.searchVideos(chip.label).filter { it.id != videoId && !it.isLive }
                }
                RelatedChipKind.ALL -> allPool.filter { it.id != videoId }
            }
            videos.addAll(fallback)
        }

        val cleaned = videos.distinctBy { it.id }.take(25)
        if (cleaned.isNotEmpty()) {
            chipVideosCache[cacheKey] = cleaned
            if (chipVideosCache.size > 60) {
                chipVideosCache.keys.firstOrNull()?.let { chipVideosCache.remove(it) }
            }
        }
        cleaned
    }

    fun buildFallbackChips(author: String, title: String): List<RelatedChip> {
        val list = mutableListOf(
            RelatedChip(id = "all", label = "All", isDefault = true, kind = RelatedChipKind.ALL),
        )
        if (author.isNotBlank()) {
            val shortAuthor = if (author.length > 18) author.take(16).trimEnd() + "…" else author
            list.add(
                RelatedChip(
                    id = "from_channel",
                    label = "From $shortAuthor",
                    kind = RelatedChipKind.FROM_CHANNEL,
                ),
            )
        }
        list.add(RelatedChip(id = "related", label = "Related", kind = RelatedChipKind.RELATED))
        list.add(RelatedChip(id = "for_you", label = "For you", kind = RelatedChipKind.FOR_YOU))
        list.add(RelatedChip(id = "recent", label = "Recently uploaded", kind = RelatedChipKind.RECENT))
        val topic = extractTopicChipLabel(title, author)
        if (topic.isNotBlank()) {
            list.add(RelatedChip(id = "topic_$topic", label = topic, kind = RelatedChipKind.TOPIC))
        }
        return list
    }

    private fun buildNextRequest(
        endpoint: String,
        bodyJson: String,
        videoId: String,
        clientVersion: String,
        cookies: String,
        authHeader: String?,
    ): Request {
        val builder = Request.Builder()
            .url(endpoint)
            .post(bodyJson.toRequestBody(JSON_MEDIA))
            .header("User-Agent", YT_USER_AGENT)
            .header("Origin", ORIGIN)
            .header("Referer", "$ORIGIN/watch?v=$videoId")
            .header("X-Origin", ORIGIN)
            .header("X-Youtube-Client-Name", "1")
            .header("X-Youtube-Client-Version", clientVersion)
            .header("Accept", "application/json")
        if (cookies.isNotBlank() && authHeader != null) {
            builder.header("Cookie", cookies)
            builder.header("Authorization", authHeader)
        }
        return builder.build()
    }

    private fun findSecondaryResults(root: JsonObject): JsonObject? {
        return root["contents"]?.jsonObject
            ?.get("twoColumnWatchNextResults")?.jsonObject
            ?.get("secondaryResults")?.jsonObject
            ?.get("secondaryResults")?.jsonObject
    }

    private fun extractChips(node: JsonElement, author: String): List<RelatedChip> {
        val out = ArrayList<RelatedChip>()
        val seen = HashSet<String>()
        val chipCloud = findChipCloud(node) ?: return emptyList()
        val chipsArr = chipCloud["chips"] as? JsonArray ?: return emptyList()
        chipsArr.forEachIndexed { idx, el ->
            val renderer = (el as? JsonObject)?.get("chipCloudChipRenderer") as? JsonObject ?: return@forEachIndexed
            val label = readText(renderer["text"]).trim()
            if (label.isBlank() || !seen.add(label.lowercase())) return@forEachIndexed
            val isSelected = renderer["isSelected"]?.jsonPrimitive?.contentOrNull == "true"
            val token = findToken(renderer["navigationEndpoint"])
            val kind = classifyChipKind(label, author, isSelected && idx == 0)
            out.add(
                RelatedChip(
                    id = "yt_${idx}_${label.lowercase().replace(Regex("[^a-z0-9]+"), "_")}",
                    label = label,
                    continuationToken = token,
                    isDefault = kind == RelatedChipKind.ALL || (idx == 0 && isSelected),
                    kind = kind,
                ),
            )
        }
        return out
    }

    private fun findChipCloud(node: JsonElement): JsonObject? {
        return when (node) {
            is JsonObject -> {
                (node["chipCloudRenderer"] as? JsonObject)?.let { return it }
                for ((k, v) in node) {
                    if (k == "comments" || k == "engagementPanels") continue
                    val found = findChipCloud(v)
                    if (found != null) return found
                }
                null
            }
            is JsonArray -> {
                for (el in node) {
                    val found = findChipCloud(el)
                    if (found != null) return found
                }
                null
            }
            else -> null
        }
    }

    private fun findToken(node: JsonElement?): String? {
        if (node == null) return null
        return when (node) {
            is JsonObject -> {
                val t = node["continuationCommand"]?.jsonObject?.get("token")?.jsonPrimitive?.contentOrNull
                if (!t.isNullOrBlank()) return t
                for ((_, v) in node) {
                    val found = findToken(v)
                    if (found != null) return found
                }
                null
            }
            is JsonArray -> {
                for (el in node) {
                    val found = findToken(el)
                    if (found != null) return found
                }
                null
            }
            else -> null
        }
    }

    private fun findContinuationToken(node: JsonElement?): String? {
        if (node == null) return null
        return when (node) {
            is JsonObject -> {
                val token = (node["continuationCommand"] as? JsonObject)
                    ?.get("token")
                    ?.jsonPrimitive
                    ?.contentOrNull
                if (!token.isNullOrBlank()) return token
                for ((key, value) in node) {
                    if (key == "comments" || key == "engagementPanels") continue
                    val found = findContinuationToken(value)
                    if (found != null) return found
                }
                null
            }
            is JsonArray -> {
                for (value in node) {
                    val found = findContinuationToken(value)
                    if (found != null) return found
                }
                null
            }
            else -> null
        }
    }

    private fun classifyChipKind(label: String, author: String, isFirstSelected: Boolean): RelatedChipKind {
        val low = label.lowercase()
        return when {
            low == "all" || isFirstSelected -> RelatedChipKind.ALL
            low.startsWith("from ") || (author.isNotBlank() && low == author.lowercase()) -> RelatedChipKind.FROM_CHANNEL
            low == "related" -> RelatedChipKind.RELATED
            low == "for you" || low == "new to you" -> RelatedChipKind.FOR_YOU
            low.contains("recently uploaded") || low == "recent" -> RelatedChipKind.RECENT
            else -> RelatedChipKind.TOPIC
        }
    }

    private fun ensureAllChipFirst(chips: List<RelatedChip>): List<RelatedChip> {
        val allChip = chips.firstOrNull { it.kind == RelatedChipKind.ALL }
        return if (allChip != null) {
            listOf(allChip.copy(isDefault = true)) + chips.filterNot { it === allChip }
        } else {
            listOf(RelatedChip(id = "all", label = "All", isDefault = true, kind = RelatedChipKind.ALL)) + chips
        }
    }

    private fun extractTopicQuery(title: String, author: String): String {
        val clean = title
            .replace(Regex("""[|(\[][^\])]*[\])|]?"""), " ")
            .replace(Regex("""\b(official|video|audio|song|music|lyric|lyrics|full|hd|4k|mv)\b""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .split(" ")
            .take(4)
            .joinToString(" ")
        return listOf(clean, author).filter { it.isNotBlank() }.joinToString(" ").trim()
    }

    private fun extractTopicChipLabel(title: String, author: String): String {
        val low = title.lowercase()
        return when {
            low.contains("lofi") || low.contains("lo-fi") -> "Lo-fi"
            low.contains("mashup") || low.contains("jukebox") -> "Mixes"
            low.contains("podcast") -> "Podcasts"
            low.contains("live") -> "Live performances"
            low.contains("cover") -> "Covers"
            low.contains("remix") -> "Remixes"
            low.contains("official") && low.contains("song") -> "Music"
            author.isNotBlank() && low.contains("bhojpuri") -> "Bhojpuri music"
            low.contains("hindi") -> "Hindi music"
            else -> ""
        }
    }

    private fun readText(el: JsonElement?): String {
        val obj = el as? JsonObject ?: return ""
        obj["simpleText"]?.jsonPrimitive?.contentOrNull?.let { return it }
        val runs = obj["runs"] as? JsonArray ?: return ""
        return buildString {
            runs.forEach { r ->
                (r as? JsonObject)?.get("text")?.jsonPrimitive?.contentOrNull?.let(::append)
            }
        }
    }
}
