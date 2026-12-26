package com.nuvioyt.app.data

import java.util.Calendar
import kotlin.math.ln

/**
 * On-device zero-login recommendation engine for VISION.
 *
 * Design & concepts inspired by Flow Android Client's `FlowNeuroEngine`
 * (`NeuroDiscovery`, `FeedImpressionLedger`, topic maturity gating, and staleness rotation):
 * https://github.com/Flow-Tube/Flow
 *
 * Everything stays strictly on-device in `filesDir/taste.json` — zero Google login,
 * zero cookies, and zero external tracking servers.
 */
object LocalTasteEngine {
    const val IMPRESSION_RECOUNT_WINDOW_MS = 30L * 60L * 1000L // 30 min
    const val IMPRESSION_SUPPRESS_WINDOW_MS = 6L * 60L * 60L * 1000L // 6 hours
    private const val MAX_TOPICS = 120
    private const val MAX_IMPRESSIONS = 400

    /** Safe neutral starter queries before the local brain learns a user's interests. */
    private val STARTER_QUERIES = listOf(
        "music official video",
        "technology explained",
        "science documentary",
        "movies trailers new",
        "gaming highlights",
        "travel cinematic",
    )

    private val STOP_WORDS = setOf(
        "the", "and", "for", "with", "that", "this", "from", "your", "have", "what", "when", "where",
        "how", "why", "who", "are", "was", "were", "will", "into", "over", "under", "about", "after",
        "before", "more", "most", "best", "top", "new", "full", "live", "part", "episode", "official",
        "video", "audio", "music", "song", "songs", "feat", "ft", "lyrics", "lyric", "hd", "4k", "hq",
        "2024", "2025", "2026", "watch", "latest", "free", "out", "now", "all", "one", "two", "you",
        "our", "his", "her", "its", "they", "them", "been", "being", "can", "not", "but", "just",
        "like", "get", "got", "make", "made", "take", "very", "here", "there", "some", "any", "only",
        "channel", "subscribe", "status", "shorts", "short", "reel", "reels", "viral", "trending",
    )

    private enum class TopicMaturity(val minScore: Float) {
        EMERGING(0f),
        DEVELOPING(2.0f),
        ESTABLISHED(5.0f),
        CORE(10.0f),
    }

    private fun maturityOf(score: Float): TopicMaturity = when {
        score >= TopicMaturity.CORE.minScore -> TopicMaturity.CORE
        score >= TopicMaturity.ESTABLISHED.minScore -> TopicMaturity.ESTABLISHED
        score >= TopicMaturity.DEVELOPING.minScore -> TopicMaturity.DEVELOPING
        else -> TopicMaturity.EMERGING
    }

    /** 0 = Morning (5-11), 1 = Afternoon (12-16), 2 = Evening (17-21), 3 = Night (22-4). */
    fun currentDayPart(nowMs: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        return when (cal.get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> 0
            in 12..16 -> 1
            in 17..21 -> 2
            else -> 3
        }
    }

    /** Extracts meaningful topic tokens from a video title or search query. */
    fun extractTopics(text: String): List<String> {
        if (text.isBlank()) return emptyList()
        return text
            .lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 4 && it !in STOP_WORDS && it.any(Char::isLetter) }
            .distinct()
            .take(6)
    }

    /** Applies a positive or negative signal (play, like, save, search, dislike) into the local profile. */
    fun recordSignal(
        profile: TasteProfile,
        text: String,
        author: String = "",
        topicWeight: Float,
        artistWeight: Int = 0,
        recordDayPart: Boolean = false,
        nowMs: Long = System.currentTimeMillis(),
    ): TasteProfile {
        val tokens = extractTopics(text)
        val newTopics = profile.topicScores.toMutableMap()
        for (tok in tokens) {
            val updated = ((newTopics[tok] ?: 0f) + topicWeight).coerceIn(0f, 50f)
            if (updated <= 0.1f) newTopics.remove(tok) else newTopics[tok] = updated
        }
        val trimmedTopics = if (newTopics.size > MAX_TOPICS) {
            newTopics.entries.sortedByDescending { it.value }.take(MAX_TOPICS).associate { it.key to it.value }
        } else newTopics

        val newArtists = profile.artistScores.toMutableMap()
        if (author.isNotBlank() && artistWeight != 0) {
            val next = ((newArtists[author] ?: 0) + artistWeight).coerceAtLeast(0)
            if (next == 0) newArtists.remove(author) else newArtists[author] = next
        }

        val newDayParts = if (recordDayPart && tokens.isNotEmpty()) {
            val bucket = currentDayPart(nowMs).toString()
            val cur = profile.dayPartTopics[bucket].orEmpty()
            val merged = (tokens + cur).distinct().take(24)
            profile.dayPartTopics.toMutableMap().apply { put(bucket, merged) }
        } else profile.dayPartTopics

        return profile.copy(
            topicScores = trimmedTopics,
            artistScores = newArtists,
            dayPartTopics = newDayParts,
        )
    }

    /** Records that the user saw these video IDs on Home (with 30-min recount window). */
    fun recordImpressions(
        profile: TasteProfile,
        ids: List<String>,
        nowMs: Long = System.currentTimeMillis(),
    ): TasteProfile {
        if (ids.isEmpty()) return profile
        val updated = profile.impressionTimestamps.toMutableMap()
        var changed = false
        for (id in ids.distinct()) {
            val last = updated[id]
            if (last == null || nowMs - last >= IMPRESSION_RECOUNT_WINDOW_MS) {
                updated[id] = nowMs
                changed = true
            }
        }
        if (!changed) return profile
        val trimmed = if (updated.size > MAX_IMPRESSIONS) {
            updated.entries.sortedByDescending { it.value }.take(MAX_IMPRESSIONS).associate { it.key to it.value }
        } else updated
        return profile.copy(impressionTimestamps = trimmed)
    }

    /**
     * Picks up to [count] diverse, natural YouTube search queries driven by:
     * 1. Staleness-rotated mature topics (DEVELOPING / ESTABLISHED / CORE)
     * 2. User's own current time-of-day topics
     * 3. Top watched / liked / subscribed channels
     * 4. Recent user searches
     * 5. User-picked onboarding topics (never recorded as learned)
     * 6. Neutral starter queries before anything is learned
     */
    fun pickDiscoveryQueries(
        profile: TasteProfile,
        count: Int = 4,
        pageIndex: Int = 0,
        nowMs: Long = System.currentTimeMillis(),
        preferredTopics: List<String> = emptyList(),
    ): Pair<List<String>, Map<String, Long>> {
        val chosen = linkedSetOf<String>()
        val updatedServed = profile.topicLastServedMs.toMutableMap()
        val dayKey = currentDayPart(nowMs).toString()
        val dayTopics = profile.dayPartTopics[dayKey].orEmpty().toSet()

        // 1. Mature topics ranked by score * staleness bonus (+ small time-of-day boost)
        val mature = profile.topicScores.entries
            .filter { maturityOf(it.value) != TopicMaturity.EMERGING }
            .sortedByDescending { (topic, score) ->
                val lastMs = updatedServed[topic] ?: 0L
                val hoursSince = ((nowMs - lastMs).coerceAtLeast(0L)) / 3_600_000.0
                val stalenessBoost = if (lastMs == 0L) 2.2 else (1.0 + ln(1.0 + hoursSince) * 0.45)
                val timeBoost = if (topic in dayTopics) 1.25 else 1.0
                score * stalenessBoost * timeBoost
            }

        for ((topic, _) in mature.drop(pageIndex % mature.size.coerceAtLeast(1))) {
            if (chosen.size >= (count - 1).coerceAtLeast(1)) break
            chosen.add(topic)
            updatedServed[topic] = nowMs
        }

        // 2. Top subscribed or high-affinity channels (rotated by pageIndex)
        val channels = (profile.subscribedChannels.map { it.name } +
            profile.artistScores.entries.sortedByDescending { it.value }.map { it.key })
            .filter { it.isNotBlank() }
            .distinct()
        if (channels.isNotEmpty() && chosen.size < count) {
            val ch = channels[pageIndex % channels.size]
            chosen.add(ch)
        }

        // 3. Recent user search query
        if (profile.searches.isNotEmpty() && chosen.size < count) {
            val s = profile.searches[pageIndex % profile.searches.size]
            if (s.length >= 2) chosen.add(s)
        }

        // 4. User-picked onboarding topics (rotated, never written to learned topicScores)
        val cleanPreferred = preferredTopics.map { it.trim() }.filter { it.length >= 2 }.distinct()
        if (cleanPreferred.isNotEmpty() && chosen.size < count) {
            var pIdx = pageIndex
            while (chosen.size < count && pIdx < pageIndex + cleanPreferred.size) {
                chosen.add(cleanPreferred[pIdx % cleanPreferred.size])
                pIdx++
            }
        }

        // 5. Fill remaining slots with neutral starter queries so Home is never empty
        var idx = pageIndex
        while (chosen.size < count && idx < pageIndex + STARTER_QUERIES.size) {
            chosen.add(STARTER_QUERIES[idx % STARTER_QUERIES.size])
            idx++
        }

        return chosen.toList() to updatedServed
    }

    /**
     * Ranks candidate videos locally using topic affinity, artist/subscription affinity,
     * time-of-day match, and anti-repetition penalties — while enforcing creator diversity
     * so no channel monopolizes back-to-back slots.
     */
    fun rankCandidates(
        candidates: List<VideoItem>,
        profile: TasteProfile,
        nowMs: Long = System.currentTimeMillis(),
    ): List<VideoItem> {
        if (candidates.isEmpty()) return emptyList()
        val disliked = profile.dislikedIds.toSet()
        val notInterested = profile.notInterestedIds.toSet()
        val blocked = profile.blockedChannels.map { it.lowercase() }.toSet()
        val recentHistory = profile.history.take(12).map { it.id }.toSet()
        val subscribedNames = profile.subscribedChannels.map { it.name.lowercase() }.toSet()
        val dayTopics = profile.dayPartTopics[currentDayPart(nowMs).toString()].orEmpty().toSet()

        val scored = candidates
            .distinctBy { it.id }
            .filterNot {
                it.id in disliked ||
                    it.id in notInterested ||
                    (it.author.isNotBlank() && it.author.lowercase() in blocked)
            }
            .map { item ->
                val tokens = extractTopics(item.title)
                var score = 0.0

                // Topic affinity (normalized so long titles don't unfairly dominate)
                if (tokens.isNotEmpty()) {
                    val topicSum = tokens.sumOf { (profile.topicScores[it] ?: 0f).toDouble() }
                    score += topicSum / tokens.size.coerceAtLeast(1)
                    if (tokens.any { it in dayTopics }) score += 2.0
                }

                // Artist / channel affinity + subscription boost
                val artistScore = profile.artistScores[item.author] ?: 0
                score += ln(1.0 + artistScore) * 3.0
                if (item.author.lowercase() in subscribedNames) score += 4.0

                // Popularity gentle tie-breaker
                if (item.views > 0L) {
                    score += ln(1.0 + item.views.toDouble() / 10_000.0) * 0.4
                }

                // Anti-repetition: suppress recently watched & recently shown cards
                if (item.id in recentHistory) score -= 18.0
                val lastShown = profile.impressionTimestamps[item.id]
                if (lastShown != null && (nowMs - lastShown) < IMPRESSION_SUPPRESS_WINDOW_MS) {
                    score -= 10.0
                }

                // Slight deterministic jitter so refreshes feel fresh even with identical scores
                score += ((item.id.hashCode() xor (nowMs / 300_000L).toInt()) and 0xFF) / 255.0 * 1.4

                item to score
            }
            .sortedByDescending { it.second }
            .map { it.first }

        // Creator diversity pass: avoid placing two videos from the same channel back-to-back
        val result = mutableListOf<VideoItem>()
        val deferred = mutableListOf<VideoItem>()
        for (item in scored) {
            val prevAuthor = result.lastOrNull()?.author
            if (prevAuthor != null && prevAuthor.isNotBlank() && prevAuthor.equals(item.author, ignoreCase = true)) {
                deferred.add(item)
            } else {
                result.add(item)
            }
        }
        result.addAll(deferred)
        return result
    }
}
