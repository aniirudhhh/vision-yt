package com.nuvioyt.app.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class LyricLine(
    val timeMs: Long,
    val text: String,
)

data class LyricsResult(
    val trackName: String,
    val artistName: String,
    val synced: List<LyricLine>,
    val plain: List<String>,
) {
    val isSynced: Boolean get() = synced.isNotEmpty()
    val isEmpty: Boolean get() = synced.isEmpty() && plain.isEmpty()
}

/**
 * Open-source zero-key synced lyrics client backed by LRCLIB (https://lrclib.net).
 * LRCLIB uses strict AND matching on `?q=`, so we aggressively strip standalone YouTube noise
 * tokens (video/song/audio/full/official/hd/etc.) and try progressive shorter fallbacks.
 */
object LyricsClient {
    private const val TAG = "VisionLyrics"
    private const val BASE = "https://lrclib.net/api/search"
    private val json = Json { ignoreUnknownKeys = true }
    private val cache = ConcurrentHashMap<String, LyricsResult>()

    private val BRACKET_NOISE_RE = Regex("""(\[[^\]]*\]|\([^)]*\)|\{[^\}]*\}|#[^\s]+)""")
    private val STANDALONE_NOISE_RE = Regex(
        """\b(official|music|video|videos|audio|song|songs|full|new|latest|ultra|hd|uhd|4k|8k|hq|mv|lyrical|lyric|lyrics|dj|jhankar|beats?|with|original|version|cover|remastered|starring|feat|ft|prod|presents|release|viral|trending|bhojpuri|hindi|punjabi|bollywood|status|reel|reels|film|movie|from|by|in|on|at|the|t-series|zee|sony|saregama|yrf|tips|vevo|entertainment|records|label|studio|channel)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val LRC_LINE_RE = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?\](.*)""")

    suspend fun fetchLyrics(
        videoId: String,
        title: String,
        author: String,
        durationSec: Long,
    ): LyricsResult? = withContext(Dispatchers.IO) {
        cache[videoId]?.let { cached ->
            return@withContext if (cached.isEmpty) null else cached
        }

        val queries = buildCandidateQueries(title)
        if (queries.isEmpty()) return@withContext null

        var best: LyricsResult? = null
        var anyNetworkOk = false

        for (q in queries) {
            val outcome = runCatching { queryLrclib(q, durationSec) }
            val result = outcome.getOrNull()
            if (outcome.isSuccess) {
                anyNetworkOk = true
                Log.d(TAG, "Query '$q' -> ${when {
                    result == null -> "0 matches"
                    result.isSynced -> "SYNCED (${result.synced.size} lines) '${result.trackName}'"
                    else -> "PLAIN (${result.plain.size} lines) '${result.trackName}'"
                }}")
            } else {
                Log.w(TAG, "Query '$q' failed: ${outcome.exceptionOrNull()?.message}")
            }
            if (result != null && !result.isEmpty) {
                if (best == null || (!best.isSynced && result.isSynced)) {
                    best = result
                }
                if (result.isSynced) break
            }
        }

        // Only cache real network outcomes so transient offline errors can retry later
        if (anyNetworkOk) {
            cache[videoId] = best ?: LyricsResult("", "", emptyList(), emptyList())
        }
        best
    }

    private fun buildCandidateQueries(rawTitle: String): List<String> {
        val out = LinkedHashSet<String>()
        val parts = rawTitle.split(Regex("""[|｜•]"""))
            .map { cleanSegment(it) }
            .filter { it.length >= 2 }

        for (part in parts.take(2)) {
            out.add(part)
            // Also strip " - Artist/Movie" suffix if present
            val beforeDash = part.substringBefore(" - ").substringBefore(" – ").trim()
            if (beforeDash.length >= 2) out.add(beforeDash)
            val words = beforeDash.split(' ').filter { it.length >= 2 }
            if (words.size > 4) {
                out.add(words.take(4).joinToString(" "))
            }
            if (words.size > 3) {
                out.add(words.take(3).joinToString(" "))
            }
        }
        return out.toList().take(5)
    }

    private fun cleanSegment(segment: String): String =
        segment
            .replace(BRACKET_NOISE_RE, " ")
            .replace(STANDALONE_NOISE_RE, " ")
            .replace(Regex("""[!?,:;._"*`~\\/]+"""), " ")
            .replace(Regex("""\s+-\s+"""), " - ")
            .replace(Regex("""^\s*[-–—]+\s*|\s*[-–—]+\s*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun queryLrclib(query: String, durationSec: Long): LyricsResult? {
        val encoded = URLEncoder.encode(query.take(64), "UTF-8")
        val req = Request.Builder()
            .url("$BASE?q=$encoded")
            .header("User-Agent", "VISION-Android/0.1 (https://github.com)")
            .header("Accept", "application/json")
            .build()
        return YouTubeEngine.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "LRCLIB HTTP ${resp.code} for '$query'")
                return null
            }
            val arr = json.parseToJsonElement(resp.body.string()) as? JsonArray ?: return null
            val objects = arr.mapNotNull { it as? JsonObject }
            if (objects.isEmpty()) return null

            val ranked = objects.sortedWith(
                compareByDescending<JsonObject> {
                    !it["syncedLyrics"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()
                }.thenByDescending {
                    !it["plainLyrics"]?.jsonPrimitive?.contentOrNull.isNullOrBlank()
                }.thenBy {
                    val d = it["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                    if (durationSec > 0L && d > 0.0) abs(d - durationSec.toDouble()) else 999.0
                }
            )
            val pick = ranked.firstOrNull() ?: return null
            val trackName = pick["trackName"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val artistName = pick["artistName"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val syncedRaw = pick["syncedLyrics"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val plainRaw = pick["plainLyrics"]?.jsonPrimitive?.contentOrNull.orEmpty()

            val synced = parseLrc(syncedRaw)
            val plain = plainRaw.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (synced.isEmpty() && plain.isEmpty()) null
            else LyricsResult(trackName, artistName, synced, plain)
        }
    }

    private fun parseLrc(raw: String): List<LyricLine> {
        if (raw.isBlank()) return emptyList()
        val out = mutableListOf<LyricLine>()
        for (line in raw.lines()) {
            val match = LRC_LINE_RE.matchEntire(line.trim()) ?: continue
            val min = match.groupValues[1].toLongOrNull() ?: continue
            val sec = match.groupValues[2].toLongOrNull() ?: continue
            val fracStr = match.groupValues[3]
            val fracMs = when (fracStr.length) {
                3 -> fracStr.toLongOrNull() ?: 0L
                2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                else -> 0L
            }
            val text = match.groupValues[4].trim()
            val timeMs = min * 60_000L + sec * 1000L + fracMs
            if (text.isNotEmpty()) {
                out.add(LyricLine(timeMs, text))
            }
        }
        return out.sortedBy { it.timeMs }
    }
}
