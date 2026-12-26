package com.nuvioyt.app.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Request
import java.net.URLEncoder
import java.text.Normalizer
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

internal data class LyricsCandidate(
    val trackName: String,
    val artistName: String,
    val durationSec: Double,
    val syncedLyrics: String,
    val plainLyrics: String,
    val instrumental: Boolean = false,
)

internal data class LyricsQueryPlan(
    val primaryTrack: String,
    val artistHints: List<String>,
    val structuredPairs: List<Pair<String, String>>, // (trackName, artistName)
    val searchQueries: List<String>,
)

/**
 * High-accuracy zero-key synced lyrics client backed by LRCLIB (https://lrclib.net).
 *
 * Strategy:
 * 1. Parse YouTube titles conservatively (stripping noise brackets/suffixes without destroying
 *    real song words like "the", "in", "with", "from") and detect both "Artist - Track" and
 *    "Track | Movie | Artist" patterns.
 * 2. Query LRCLIB's exact `/api/get` when we have a strong (track, artist) pair, then structured
 *    `/api/search?track_name=&artist_name=`, then clean fallback `/api/search?q=`.
 * 3. Strictly score EVERY candidate on title token coverage, artist match (against both channel
 *    author and title segments for label channels like T-Series/VEVO), duration tolerance, and
 *    version-tag mismatch (instrumental/karaoke/remix/slowed/cover).
 * 4. Reject weak matches rather than showing random unrelated lyrics.
 */
object LyricsClient {
    private const val TAG = "VisionLyrics"
    private const val GET_BASE = "https://lrclib.net/api/get"
    private const val SEARCH_BASE = "https://lrclib.net/api/search"
    private val json = Json { ignoreUnknownKeys = true }
    private val cache = ConcurrentHashMap<String, LyricsResult>()

    private val BRACKET_NOISE_RE = Regex("""(\[[^\]]*\]|\([^)]*\)|\{[^\}]*\}|#[^\s]+)""")
    private val TAG_NOISE_RE = Regex(
        """\b(official\s+(music\s+|lyric(al)?\s+|video\s+|audio\s+)?(video|audio|lyric(al)?|visualizer|mv)?|full\s+(video\s+|audio\s+|hd\s+|4k\s+|8k\s+)?(song|video|audio)?|video\s+song|audio\s+song|music\s+video|lyric(al)?\s+(video|song)?|lyrical|lyrics|visualizer|hd\s+video|uhd|4k|8k|hd|hq|mv|jukebox|teaser|trailer|promo|status|whatsapp\s+status|shorts|reels?|ft\.?|feat\.?|featuring|starring|prod\.?\s+by|directed\s+by|music\s+by|presents?|release|latest\s+song|new\s+song)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val STANDALONE_LABEL_NOISE_RE = Regex(
        """\b(t-series|zee\s*music(\s*company)?|sony\s*music(\s*india)?(\s*vevo)?|saregama(\s*music)?|yrf|yash\s*raj\s*films|tips\s*(official|music)?|vevo|speed\s*records|desimusicfactory|white\s*hill\s*music|universal\s*music|warner\s*music|official|music\s*channel|records|entertainment|studios?|topic)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val GENERIC_CHANNEL_SUFFIX_RE = Regex(
        """(\s*-\s*topic|\s*vevo|\s*official(\s*channel)?|\s*music(\s*india|\s*company)?|\s*entertainment|\s*records|\s*films|\s*studios?)$""",
        RegexOption.IGNORE_CASE,
    )
    private val LABEL_CHANNEL_RE = Regex(
        """(t-series|zeemusic|zee\s*music|sonymusic|sony\s*music|saregama|yrf|tips|shemaroo|eros\s*now|speed\s*records|white\s*hill|jjust|panorama|ishtar|dharma|red\s*chillies|colors\s*tv|star\s*plus|set\s*india|netflix|amazon\s*prime|mx\s*player)""",
        RegexOption.IGNORE_CASE,
    )
    private val VERSION_MODIFIERS = listOf(
        "instrumental", "karaoke", "sped up", "slowed", "reverb",
        "lofi", "lo fi", "remix", "cover", "acoustic", "8d", "live", "unplugged", "mashup",
    )
    private val STOP_WORDS = setOf(
        "the", "a", "an", "of", "and", "or", "to", "in", "on", "at", "by", "for", "with", "from",
        "is", "it", "my", "me", "you", "your", "be", "la", "le", "de",
    )
    private val LRC_META_OFFSET_RE = Regex("""\[offset:\s*([+-]?\d+)\s*\]""", RegexOption.IGNORE_CASE)
    private val LRC_TAG_RE = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?\]""")
    private val LRC_META_LINE_RE = Regex("""^\[(ar|ti|al|au|length|by|offset|re|ve):.*\]$""", RegexOption.IGNORE_CASE)

    suspend fun fetchLyrics(
        videoId: String,
        title: String,
        author: String,
        durationSec: Long,
    ): LyricsResult? = withContext(Dispatchers.IO) {
        cache[videoId]?.let { cached ->
            return@withContext if (cached.isEmpty) null else cached
        }

        val plan = buildQueryPlan(title, author)
        if (plan.primaryTrack.isBlank() && plan.searchQueries.isEmpty()) {
            return@withContext null
        }

        val candidates = LinkedHashMap<String, LyricsCandidate>()
        var anyNetworkOk = false

        // 1. Exact `/api/get` lookup when we have a crisp (track, artist) pair + duration
        for ((track, artist) in plan.structuredPairs.take(2)) {
            if (track.length >= 2 && artist.length >= 2) {
                val res = runCatching { queryLrclibGet(track, artist, durationSec) }
                if (res.isSuccess) anyNetworkOk = true
                res.getOrNull()?.let { c ->
                    candidates[candidateKey(c)] = c
                }
            }
        }

        // Fast exit if `/api/get` already gave us a high-confidence synced match
        var bestScored = pickBestCandidate(title, author, durationSec, plan, candidates.values.toList())
        if (bestScored != null && bestScored.first.syncedLyrics.isNotBlank() && bestScored.second >= 95) {
            val built = toLyricsResult(bestScored.first)
            if (built != null) {
                cache[videoId] = built
                Log.d(TAG, "Exact GET match (${bestScored.second}): '${built.trackName}' - '${built.artistName}'")
                return@withContext built
            }
        }

        // 2. Structured `/api/search?track_name=&artist_name=`
        for ((track, artist) in plan.structuredPairs.take(2)) {
            if (track.length >= 2 && artist.length >= 2) {
                val res = runCatching { queryLrclibStructuredSearch(track, artist) }
                if (res.isSuccess) anyNetworkOk = true
                res.getOrNull().orEmpty().forEach { c ->
                    candidates.putIfAbsent(candidateKey(c), c)
                }
            }
        }

        bestScored = pickBestCandidate(title, author, durationSec, plan, candidates.values.toList())
        if (bestScored == null || bestScored.first.syncedLyrics.isBlank() || bestScored.second < 85) {
            // 3. Clean `/api/search?q=` fallback (max 3 focused queries)
            for (q in plan.searchQueries.take(3)) {
                val res = runCatching { queryLrclibSearch(q) }
                if (res.isSuccess) anyNetworkOk = true
                res.getOrNull().orEmpty().forEach { c ->
                    candidates.putIfAbsent(candidateKey(c), c)
                }
                bestScored = pickBestCandidate(title, author, durationSec, plan, candidates.values.toList())
                if (bestScored != null && bestScored.first.syncedLyrics.isNotBlank() && bestScored.second >= 90) {
                    break
                }
            }
        }

        val finalResult = bestScored?.let { (cand, score) ->
            Log.d(
                TAG,
                "Best match score=$score dur=${cand.durationSec.toInt()}s vs ${durationSec}s " +
                    "'${cand.trackName}' - '${cand.artistName}' (synced=${cand.syncedLyrics.isNotBlank()})",
            )
            toLyricsResult(cand)
        }

        if (finalResult == null && anyNetworkOk) {
            Log.d(TAG, "No confident lyrics match for '$title' by '$author' (${candidates.size} candidates rejected)")
        }

        // Only cache real network outcomes so transient offline errors can retry later
        if (anyNetworkOk) {
            cache[videoId] = finalResult ?: LyricsResult("", "", emptyList(), emptyList())
        }
        finalResult
    }

    internal fun buildQueryPlan(rawTitle: String, rawAuthor: String): LyricsQueryPlan {
        val cleanedAuthor = cleanAuthor(rawAuthor)
        val rawSegments = rawTitle.split(Regex("""[|｜•]"""))
            .map { cleanSegment(it) }
            .filter { it.length >= 2 }

        val structuredPairs = LinkedHashSet<Pair<String, String>>()
        val artistHints = LinkedHashSet<String>()
        if (cleanedAuthor.isNotBlank()) artistHints.add(cleanedAuthor)

        val firstSeg = rawSegments.firstOrNull().orEmpty()
        var primaryTrack = firstSeg

        // Detect "Artist - Track" or "Track - Artist" in the primary segment
        val dashParts = splitBySpacedDash(firstSeg)
        if (dashParts.size == 2) {
            val left = dashParts[0].trim()
            val right = dashParts[1].trim()
            val leftLooksLikeAuthor = cleanedAuthor.isNotBlank() && tokenOverlap(left, cleanedAuthor) >= 0.5
            val rightLooksLikeAuthor = cleanedAuthor.isNotBlank() && tokenOverlap(right, cleanedAuthor) >= 0.5
            when {
                leftLooksLikeAuthor -> {
                    primaryTrack = right
                    artistHints.add(left)
                    structuredPairs.add(right to left)
                }
                rightLooksLikeAuthor -> {
                    primaryTrack = left
                    artistHints.add(right)
                    structuredPairs.add(left to right)
                }
                else -> {
                    // Most YouTube titles use "Artist - Track" (including label channels)
                    structuredPairs.add(right to left)
                    structuredPairs.add(left to right)
                    primaryTrack = right
                    artistHints.add(left)
                    artistHints.add(right)
                }
            }
        } else if (dashParts.size >= 3) {
            // e.g. "Arijit Singh - Mareez - E - Ishq" -> left="Arijit Singh", rest="Mareez - E - Ishq"
            val first = dashParts.first().trim()
            val rest = dashParts.drop(1).joinToString(" - ").trim()
            if (first.split(' ').size <= 3 && rest.length >= 3) {
                structuredPairs.add(rest to first)
                structuredPairs.add(rest.replace(" - ", "-") to first)
                primaryTrack = rest
                artistHints.add(first)
            }
        }

        // Handle "Track | Movie | Artist" patterns (common on Indian label channels)
        if (primaryTrack.isNotBlank() && rawSegments.size >= 2) {
            for (seg in rawSegments.drop(1).take(3)) {
                val segArtists = seg.split(Regex("""[,&/]"""))
                    .map { it.trim() }
                    .filter { it.length in 3..32 && it.split(' ').size <= 4 }
                for (a in segArtists) {
                    artistHints.add(a)
                    structuredPairs.add(primaryTrack to a)
                }
            }
            if (cleanedAuthor.isNotBlank()) {
                structuredPairs.add(primaryTrack to cleanedAuthor)
            }
        } else if (primaryTrack.isNotBlank() && cleanedAuthor.isNotBlank()) {
            structuredPairs.add(primaryTrack to cleanedAuthor)
        }

        // Also handle cleaned first segment directly if it differs from primaryTrack
        val searchQueries = LinkedHashSet<String>()
        if (primaryTrack.length >= 2) searchQueries.add(primaryTrack)
        if (primaryTrack.contains(" - ")) {
            searchQueries.add(primaryTrack.replace(" - ", " "))
        }
        if (primaryTrack.length >= 2 && cleanedAuthor.isNotBlank() && !primaryTrack.contains(cleanedAuthor, ignoreCase = true)) {
            searchQueries.add("$primaryTrack $cleanedAuthor")
        }
        if (firstSeg.length >= 2 && firstSeg != primaryTrack) {
            searchQueries.add(firstSeg.replace(" - ", " "))
        }

        return LyricsQueryPlan(
            primaryTrack = primaryTrack,
            artistHints = artistHints.toList(),
            structuredPairs = structuredPairs.toList(),
            searchQueries = searchQueries.toList(),
        )
    }

    internal fun pickBestCandidate(
        videoTitle: String,
        videoAuthor: String,
        videoDurationSec: Long,
        plan: LyricsQueryPlan,
        candidates: List<LyricsCandidate>,
    ): Pair<LyricsCandidate, Int>? {
        var bestCand: LyricsCandidate? = null
        var bestScore = Int.MIN_VALUE
        for (c in candidates) {
            if (c.syncedLyrics.isBlank() && c.plainLyrics.isBlank()) continue
            val s = scoreCandidate(videoTitle, videoAuthor, videoDurationSec, plan, c)
            if (s > bestScore) {
                bestScore = s
                bestCand = c
            }
        }
        return if (bestCand != null && bestScore >= 55) bestCand to bestScore else null
    }

    internal fun scoreCandidate(
        videoTitle: String,
        videoAuthor: String,
        videoDurationSec: Long,
        plan: LyricsQueryPlan,
        candidate: LyricsCandidate,
    ): Int {
        val normVideoTitle = normalizeText(cleanSegment(videoTitle))
        val normTrack = normalizeText(candidate.trackName)
        if (normTrack.isBlank() || normVideoTitle.isBlank()) return -1000

        // 1. Title similarity (best match across parsed track hypotheses + full cleaned title)
        val titleHypotheses = buildList {
            if (plan.primaryTrack.isNotBlank()) add(normalizeText(plan.primaryTrack))
            if (plan.primaryTrack.contains(" - ")) add(normalizeText(plan.primaryTrack.replace(" - ", "")))
            plan.structuredPairs.forEach { (t, _) ->
                if (t.isNotBlank()) add(normalizeText(t))
            }
            add(normVideoTitle)
        }.filter { it.isNotBlank() }.distinct()

        val candTrackTokens = significantTokens(normTrack)
        if (candTrackTokens.isEmpty()) return -1000

        var bestTitleCoverage = 0.0
        var bestTitleF1 = 0.0
        var exactTrackMatch = false
        for (hyp in titleHypotheses) {
            val hypTokens = significantTokens(hyp)
            if (hypTokens.isEmpty()) continue
            val common = candTrackTokens.intersect(hypTokens).size.toDouble()
            val coverage = common / candTrackTokens.size.toDouble()
            val recall = common / hypTokens.size.toDouble()
            val f1 = if (coverage + recall > 0.0) 2.0 * coverage * recall / (coverage + recall) else 0.0
            if (coverage > bestTitleCoverage) bestTitleCoverage = coverage
            if (f1 > bestTitleF1) bestTitleF1 = f1
            if (normTrack == hyp || normTrack.replace(" ", "") == hyp.replace(" ", "")) {
                exactTrackMatch = true
            }
        }

        // Also check coverage directly against full cleaned title (so extra movie/actor names don't hurt)
        val fullTitleTokens = significantTokens(normVideoTitle)
        val fullCoverage = if (fullTitleTokens.isNotEmpty()) {
            candTrackTokens.intersect(fullTitleTokens).size.toDouble() / candTrackTokens.size.toDouble()
        } else {
            0.0
        }
        val effectiveCoverage = maxOf(bestTitleCoverage, fullCoverage)

        // HARD REJECT: candidate track name must substantially appear in the video title
        if (effectiveCoverage < 0.60) return -1000

        var score = (effectiveCoverage * 40.0 + bestTitleF1 * 30.0).toInt()
        if (exactTrackMatch) score += 20

        // 2. Artist matching (check both cleaned channel author AND artist hints inside video title)
        val cleanedAuthor = cleanAuthor(videoAuthor)
        val candArtistNorm = normalizeText(candidate.artistName)
        var artistMatched = false
        if (candArtistNorm.isNotBlank()) {
            val authorOverlap = if (cleanedAuthor.isNotBlank()) {
                tokenOverlap(candArtistNorm, cleanedAuthor)
            } else {
                0.0
            }
            val titleArtistOverlap = tokenOverlap(candArtistNorm, normVideoTitle)
            val hintOverlap = plan.artistHints.maxOfOrNull { tokenOverlap(candArtistNorm, it) } ?: 0.0
            val bestArtistOverlap = maxOf(authorOverlap, titleArtistOverlap, hintOverlap)
            when {
                bestArtistOverlap >= 0.75 -> {
                    score += 32
                    artistMatched = true
                }
                bestArtistOverlap >= 0.45 -> {
                    score += 18
                    artistMatched = true
                }
                cleanedAuthor.isNotBlank() && !LABEL_CHANNEL_RE.containsMatchIn(videoAuthor) && !exactTrackMatch -> {
                    // Non-label channel whose artist doesn't match at all is suspicious
                    score -= 18
                }
            }
        }

        // Require artist match OR near-exact title match so random single-word matches never pass
        if (!artistMatched && bestTitleF1 < 0.70 && !exactTrackMatch) {
            return -1000
        }

        // 3. Duration tolerance (critical to prevent matching wrong songs or tech vlogs!)
        if (videoDurationSec > 0L && candidate.durationSec > 0.0) {
            val diff = abs(candidate.durationSec - videoDurationSec.toDouble())
            val maxAllowed = if (artistMatched && exactTrackMatch) 75.0 else 45.0
            if (diff > maxAllowed) {
                return -1000
            }
            score += when {
                diff <= 3.0 -> 30
                diff <= 8.0 -> 22
                diff <= 18.0 -> 12
                diff <= 35.0 -> 4
                else -> -12
            }
        } else if (!artistMatched) {
            // Without duration we must be extra strict
            score -= 15
        }

        // 4. Version modifier consistency (avoid returning karaoke/instrumental/remix for studio songs)
        val rawTitleLower = videoTitle.lowercase()
        val candMetaLower = "${candidate.trackName} ${candidate.artistName}".lowercase()
        if (candidate.instrumental && !rawTitleLower.contains("instrumental") && !rawTitleLower.contains("karaoke")) {
            score -= 45
        }
        for (mod in VERSION_MODIFIERS) {
            val inVideo = rawTitleLower.contains(mod)
            val inCand = candMetaLower.contains(mod)
            if (inCand && !inVideo) {
                score -= 28
            } else if (inCand && inVideo) {
                score += 10
            }
        }

        // 5. Small tie-breaker for synced lyrics (never overrides accuracy!)
        if (candidate.syncedLyrics.isNotBlank()) score += 8

        return score
    }

    internal fun parseLrc(raw: String): List<LyricLine> {
        if (raw.isBlank()) return emptyList()
        var offsetMs = 0L
        val out = mutableListOf<LyricLine>()
        for (rawLine in raw.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            val offsetMatch = LRC_META_OFFSET_RE.matchEntire(line)
            if (offsetMatch != null) {
                offsetMs = offsetMatch.groupValues[1].toLongOrNull() ?: 0L
                continue
            }
            if (LRC_META_LINE_RE.matches(line)) continue

            val tags = LRC_TAG_RE.findAll(line).toList()
            if (tags.isEmpty()) continue
            val lastTagEnd = tags.last().range.last + 1
            val text = line.substring(lastTagEnd).trim()
            if (text.isEmpty()) continue

            for (tag in tags) {
                val min = tag.groupValues[1].toLongOrNull() ?: continue
                val sec = tag.groupValues[2].toLongOrNull() ?: continue
                val fracStr = tag.groupValues[3]
                val fracMs = when (fracStr.length) {
                    3 -> fracStr.toLongOrNull() ?: 0L
                    2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                    1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                    else -> 0L
                }
                val timeMs = (min * 60_000L + sec * 1000L + fracMs + offsetMs).coerceAtLeast(0L)
                out.add(LyricLine(timeMs, text))
            }
        }
        return out
            .sortedBy { it.timeMs }
            .distinctBy { it.timeMs to it.text }
    }

    private val TRAILING_SONG_RE = Regex("""\s+songs?$""", RegexOption.IGNORE_CASE)

    private fun cleanSegment(segment: String): String {
        val base = segment
            .replace(BRACKET_NOISE_RE, " ")
            .replace(TAG_NOISE_RE, " ")
            .replace(STANDALONE_LABEL_NOISE_RE, " ")
            .replace(Regex("""[!?,:;._"*`~\\/]+"""), " ")
            .replace(Regex("""\s+[-–—]\s+"""), " - ")
            .replace(Regex("""^\s*[-–—]+\s*|\s*[-–—]+\s*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        // Strip trailing "Song" only on 3+ word YouTube titles (e.g. "Tum Ho Toh Song")
        // so 2-word real titles like "Love Song" / "Earth Song" stay intact.
        return if (base.split(' ').size >= 3 && TRAILING_SONG_RE.containsMatchIn(base)) {
            base.replace(TRAILING_SONG_RE, "").trim()
        } else {
            base
        }
    }

    private fun cleanAuthor(rawAuthor: String): String {
        if (rawAuthor.isBlank()) return ""
        if (LABEL_CHANNEL_RE.containsMatchIn(rawAuthor)) return ""
        return rawAuthor
            .replace(GENERIC_CHANNEL_SUFFIX_RE, "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun splitBySpacedDash(text: String): List<String> =
        text.split(Regex("""\s+[-–—]\s+"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    private fun normalizeText(input: String): String {
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("""\p{M}+"""), "")
            .lowercase()
            .replace(Regex("""[^\p{L}\p{N}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun significantTokens(normalized: String): Set<String> {
        val all = normalized.split(' ').filter { it.length >= 2 }
        val filtered = all.filter { it !in STOP_WORDS }
        return (filtered.ifEmpty { all }).toSet()
    }

    private fun tokenOverlap(a: String, b: String): Double {
        val ta = significantTokens(normalizeText(a))
        val tb = significantTokens(normalizeText(b))
        if (ta.isEmpty() || tb.isEmpty()) return 0.0
        val common = ta.intersect(tb).size.toDouble()
        return common / minOf(ta.size, tb.size).toDouble()
    }

    private fun candidateKey(c: LyricsCandidate): String =
        "${normalizeText(c.trackName)}|${normalizeText(c.artistName)}|${c.durationSec.toInt()}"

    private fun parseCandidate(obj: JsonObject): LyricsCandidate? {
        val track = obj["trackName"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
        val artist = obj["artistName"]?.jsonPrimitive?.contentOrNull.orEmpty().trim()
        val duration = obj["duration"]?.jsonPrimitive?.doubleOrNull ?: 0.0
        val synced = obj["syncedLyrics"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val plain = obj["plainLyrics"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val instrumental = obj["instrumental"]?.jsonPrimitive?.booleanOrNull ?: false
        if (track.isBlank() || (synced.isBlank() && plain.isBlank())) return null
        return LyricsCandidate(track, artist, duration, synced, plain, instrumental)
    }

    private fun toLyricsResult(c: LyricsCandidate): LyricsResult? {
        val synced = parseLrc(c.syncedLyrics)
        val plain = c.plainLyrics.lines().map { it.trim() }.filter { it.isNotEmpty() }
        return if (synced.isEmpty() && plain.isEmpty()) null else LyricsResult(c.trackName, c.artistName, synced, plain)
    }

    private fun queryLrclibGet(track: String, artist: String, durationSec: Long): LyricsCandidate? {
        val tEnc = URLEncoder.encode(track.take(64), "UTF-8")
        val aEnc = URLEncoder.encode(artist.take(64), "UTF-8")
        val durParam = if (durationSec > 0L) "&duration=$durationSec" else ""
        val req = Request.Builder()
            .url("$GET_BASE?track_name=$tEnc&artist_name=$aEnc$durParam")
            .header("User-Agent", "VISION-Android/0.4 (https://github.com/aniirudhhh/vision-yt)")
            .header("Accept", "application/json")
            .build()
        return YouTubeEngine.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val obj = json.parseToJsonElement(resp.body.string()) as? JsonObject ?: return null
            parseCandidate(obj)
        }
    }

    private fun queryLrclibStructuredSearch(track: String, artist: String): List<LyricsCandidate> {
        val tEnc = URLEncoder.encode(track.take(64), "UTF-8")
        val aEnc = URLEncoder.encode(artist.take(64), "UTF-8")
        val req = Request.Builder()
            .url("$SEARCH_BASE?track_name=$tEnc&artist_name=$aEnc")
            .header("User-Agent", "VISION-Android/0.4 (https://github.com/aniirudhhh/vision-yt)")
            .header("Accept", "application/json")
            .build()
        return executeSearch(req)
    }

    private fun queryLrclibSearch(query: String): List<LyricsCandidate> {
        val encoded = URLEncoder.encode(query.take(64), "UTF-8")
        val req = Request.Builder()
            .url("$SEARCH_BASE?q=$encoded")
            .header("User-Agent", "VISION-Android/0.4 (https://github.com/aniirudhhh/vision-yt)")
            .header("Accept", "application/json")
            .build()
        return executeSearch(req)
    }

    private fun executeSearch(req: Request): List<LyricsCandidate> =
        YouTubeEngine.httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val arr = json.parseToJsonElement(resp.body.string()) as? JsonArray ?: return emptyList()
            arr.mapNotNull { it as? JsonObject }.mapNotNull(::parseCandidate)
        }
}
