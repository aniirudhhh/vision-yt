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

/**
 * Fetches native 1:1 high-res album artwork (`=w1080-h1080-l90-rj`) from YouTube Music
 * for the Home Hero banner ONLY, while keeping the real official music video's videoId for playback.
 * Falls back cleanly to null when a video has no matching square song cover.
 */
object YouTubeMusicArt {
    private const val TAG = "VisionMusicArt"
    private const val ENDPOINT = "https://music.youtube.com/youtubei/v1/search?prettyPrint=false"
    // InnerTube filter params for YouTube Music "Songs" (guarantees 1:1 native cover art)
    private const val SONGS_FILTER_PARAMS = "EgWKAQIIAWoMEAMQBBAJEAoQBRAREBA%3D"
    private const val CLIENT_VERSION = "1.20250212.01.00"
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val json = Json { ignoreUnknownKeys = true }

    // Cache videoId -> coverUrl ("" means checked & no match)
    private val coverCache = ConcurrentHashMap<String, String>()

    private val NOISE_RE = Regex(
        """(\[[^\]]*]|\([^)]*\)|#[^\s]+|official\s*(music\s*)?(video|audio|song|lyric\s*video|hd|4k)|full\s*(video|song|audio|hd)|new\s*(bhojpuri\s*|hindi\s*|viral\s*)?(video\s*|song)?|latest\s*song|ultra\s*hd|4k|8k|hd|video\s*song|bhojpuri\s*song|hindi\s*song|dj\s*jhankar|jhankar\s*beats?|with\s*jhankar|lyrical|lyrics|feat\.?|ft\.?|t-series|zee\s*music)""",
        RegexOption.IGNORE_CASE,
    )
    private val STOP_WORDS = setOf(
        "the", "a", "an", "and", "or", "in", "of", "to", "for", "by", "on", "with", "ke", "ka", "ki", "se", "me", "song", "video", "official", "new",
    )
    private val NON_MUSIC_RE = Regex(
        """\b(bts|behind\s*the\s*scenes?|reel|reels|vlog|gaming|gameplay|bgmi|pubg|valorant|gta|minecraft|free\s*fire|scout|mortal|jonathan|dynamo|podcast|interview|unboxing|review|roast|prank|reaction|comedy|stand[- ]?up|news|highlight|highlights|cricket|ipl|match|live\s*stream|episode|ep\.?\s*\d+|explained|tutorial|coding|tips|setup)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val MUSIC_HINT_RE = Regex(
        """\b(song|music|audio|lyrical|lyrics|jhankar|qawwali|ghazal|bhajan|rap|remix|mashup|cover|official\s*(music\s*)?video|full\s*video\s*song|t-series|zee\s*music|sony\s*music|saregama|yrf|tips\s*official|speed\s*records|wave\s*music|vevo|arijit|pawan\s*singh|khesari|raushan\s*rohi|kumar\s*sanu|alka\s*yagnik|udit\s*narayan|sonu\s*nigam|shreya|neha\s*kakkar|atif|jubin|badshah|honey\s*singh)\b""",
        RegexOption.IGNORE_CASE,
    )

    suspend fun findSquareCover(item: VideoItem): String? = withContext(Dispatchers.IO) {
        coverCache[item.id]?.let { cached -> return@withContext cached.ifBlank { null } }

        val cleanTitle = cleanQuery(item.title)
        if (cleanTitle.length < 3) {
            coverCache[item.id] = ""
            return@withContext null
        }
        val query = if (item.author.isNotBlank() && !item.author.contains("music", ignoreCase = true) && cleanTitle.length < 30) {
            "$cleanTitle ${item.author.substringBefore("Official").substringBefore("-").trim()}"
        } else {
            cleanTitle
        }.take(64)

        val result = runCatching {
            val payload = buildJsonObject {
                put("query", query)
                put("params", SONGS_FILTER_PARAMS)
                put("context", buildJsonObject {
                    put("client", buildJsonObject {
                        put("clientName", "WEB_REMIX")
                        put("clientVersion", CLIENT_VERSION)
                        put("hl", "en")
                        put("gl", "IN")
                    })
                })
            }.toString()

            val req = Request.Builder()
                .url(ENDPOINT)
                .post(payload.toRequestBody(JSON_MEDIA))
                .header("User-Agent", YT_USER_AGENT)
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .header("X-YouTube-Client-Name", "67")
                .header("X-YouTube-Client-Version", CLIENT_VERSION)
                .build()

            YouTubeEngine.httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching null
                val root = json.parseToJsonElement(resp.body.string())
                val titleTokens = tokenize(cleanTitle)
                findMatchingSquareCover(root, titleTokens)
            }
        }.getOrNull()

        coverCache[item.id] = result.orEmpty()
        if (result != null) {
            Log.d(TAG, "Matched 1:1 cover for ${item.id} ('$cleanTitle') -> ${result.take(72)}...")
        }
        result
    }

    /**
     * Scans feed candidates preferring real music videos (skipping gaming/BTS/vlog/podcast reels)
     * so the Hero gets a genuine matching 1:1 album cover while keeping the real music videoId on Play.
     */
    suspend fun resolveHero(
        candidates: List<VideoItem>,
        maxAttempts: Int = 12,
    ): Pair<VideoItem, String?>? {
        if (candidates.isEmpty()) return null
        val lastHero = TasteStore.profile.lastHeroId
        val seenIds = TasteStore.profile.seenFeedIds.toSet()
        val musicCandidates = candidates
            .filter {
                it.durationSec in 60..600 &&
                    !NON_MUSIC_RE.containsMatchIn(it.title) &&
                    !NON_MUSIC_RE.containsMatchIn(it.author)
            }
            .sortedWith(
                compareByDescending<VideoItem> { it.id != lastHero }
                    .thenByDescending { it.id !in seenIds }
                    .thenByDescending {
                        MUSIC_HINT_RE.containsMatchIn(it.title) || MUSIC_HINT_RE.containsMatchIn(it.author)
                    }
            )
        // Prefer unseen music videos so every launch & refresh showcases a fresh 1:1 album cover
        val pool = musicCandidates.filter {
            MUSIC_HINT_RE.containsMatchIn(it.title) || MUSIC_HINT_RE.containsMatchIn(it.author)
        }.ifEmpty { emptyList() }
        val rotatedPool = pool.take(12).shuffled().sortedByDescending { it.id != lastHero }.take(maxAttempts)
        for (candidate in rotatedPool) {
            val cover = findSquareCover(candidate)
            if (cover != null) {
                TasteStore.recordHeroShown(candidate.id)
                return candidate to cover
            }
        }
        return candidates.first() to null
    }

    private fun findMatchingSquareCover(root: JsonElement, queryTokens: Set<String>): String? {
        val candidates = mutableListOf<Pair<String, String>>() // (songTitle, coverUrl)
        collectMusicItems(root, candidates)
        for ((songTitle, rawUrl) in candidates.take(5)) {
            val upgraded = upgradeToSquare1080(rawUrl) ?: continue
            val songTokens = tokenize(songTitle)
            if (queryTokens.isEmpty() || songTokens.isEmpty()) continue
            val overlap = queryTokens.count { it in songTokens }
            val ratio = overlap.toFloat() / queryTokens.size.toFloat()
            val minNeeded = if (queryTokens.size <= 1) 1 else 2
            if (overlap >= minNeeded && ratio >= 0.5f) {
                return upgraded
            }
        }
        return null
    }

    private fun collectMusicItems(node: JsonElement, out: MutableList<Pair<String, String>>) {
        if (out.size >= 8) return
        when (node) {
            is JsonObject -> {
                val mrl = node["musicResponsiveListItemRenderer"] as? JsonObject
                if (mrl != null) {
                    val thumbUrl = (mrl["thumbnail"]?.jsonObject
                        ?.get("musicThumbnailRenderer")?.jsonObject
                        ?.get("thumbnail")?.jsonObject
                        ?.get("thumbnails") as? JsonArray)
                        ?.lastOrNull()?.jsonObject?.get("url")?.jsonPrimitive?.contentOrNull
                    val title = mrl["flexColumns"]?.jsonArray?.firstOrNull()?.jsonObject
                        ?.get("musicResponsiveListItemFlexColumnRenderer")?.jsonObject
                        ?.get("text")?.jsonObject
                        ?.get("runs")?.jsonArray?.firstOrNull()?.jsonObject
                        ?.get("text")?.jsonPrimitive?.contentOrNull
                    if (!thumbUrl.isNullOrBlank() && !title.isNullOrBlank() && thumbUrl.contains("googleusercontent.com")) {
                        out.add(title to thumbUrl)
                    }
                    return
                }
                for ((_, v) in node) collectMusicItems(v, out)
            }
            is JsonArray -> {
                for (el in node) collectMusicItems(el, out)
            }
            else -> Unit
        }
    }

    private fun upgradeToSquare1080(url: String): String? {
        if (!url.contains("googleusercontent.com")) return null
        val match = Regex("""=w\d+-h\d+[^"'&\s]*""").find(url)
        return if (match != null) {
            url.replaceRange(match.range, "=w1080-h1080-l90-rj")
        } else {
            val base = url.substringBefore("=")
            if (base.contains("googleusercontent.com")) "$base=w1080-h1080-l90-rj" else null
        }
    }

    private fun cleanQuery(title: String): String {
        val primary = title
            .substringBefore("|")
            .substringBefore("｜")
            .replace(NOISE_RE, " ")
            .replace(Regex("""[!?,:;._\-–—]+"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return if (primary.length >= 3) primary else title.replace(NOISE_RE, " ").trim()
    }

    private fun tokenize(text: String): Set<String> =
        text.lowercase()
            .split(Regex("""[^a-z0-9\u0900-\u097F]+"""))
            .filter { it.length >= 2 && it !in STOP_WORDS }
            .toSet()
}
