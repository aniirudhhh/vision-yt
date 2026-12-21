package com.nuvioyt.app.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class SponsorSegment(
    val uuid: String,
    val category: String,
    val startMs: Long,
    val endMs: Long,
) {
    val label: String
        get() = when (category) {
            "sponsor" -> "sponsor"
            "selfpromo" -> "self-promo"
            "intro" -> "intro"
            "outro" -> "outro"
            "interaction" -> "reminder"
            "music_offtopic" -> "non-music"
            else -> "segment"
        }
}

/**
 * Privacy-preserving SponsorBlock client.
 *
 * Uses the hashed-prefix endpoint (`/api/skipSegments/{4-hex-prefix}`) so only the first
 * 4 hex chars of `SHA-256(videoId)` leave the device; matching happens locally.
 */
object SponsorBlockClient {
    private const val TAG = "VisionSponsorBlock"
    private const val BASE_URL = "https://sponsor.ajay.app/api/skipSegments"
    private const val CATEGORIES_QUERY =
        "categories=%5B%22sponsor%22%2C%22selfpromo%22%2C%22intro%22%2C%22outro%22%2C%22interaction%22%2C%22music_offtopic%22%5D"
    private const val MAX_CACHE_ENTRIES = 80

    private val json = Json { ignoreUnknownKeys = true }
    private val cache = ConcurrentHashMap<String, List<SponsorSegment>>()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .callTimeout(7, TimeUnit.SECONDS)
        .build()

    suspend fun getSegments(videoId: String): List<SponsorSegment> {
        if (videoId.isBlank()) return emptyList()
        cache[videoId]?.let { return it }

        return withContext(Dispatchers.IO) {
            val prefix = sha256Prefix(videoId)
            val url = "$BASE_URL/$prefix?$CATEGORIES_QUERY&actionType=skip"
            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()

            val segments = runCatching {
                client.newCall(request).execute().use { response ->
                    when {
                        response.code == 404 -> emptyList()
                        !response.isSuccessful -> {
                            Log.d(TAG, "SponsorBlock HTTP ${response.code} for $videoId")
                            emptyList()
                        }
                        else -> parseHashedResponse(response.body.string(), videoId)
                    }
                }
            }.onFailure { err ->
                Log.d(TAG, "SponsorBlock lookup skipped: ${err.message}")
            }.getOrDefault(emptyList())

            if (cache.size >= MAX_CACHE_ENTRIES) {
                cache.keys.firstOrNull()?.let { cache.remove(it) }
            }
            cache[videoId] = segments
            segments
        }
    }

    private fun parseHashedResponse(raw: String, videoId: String): List<SponsorSegment> {
        if (raw.isBlank()) return emptyList()
        val array = json.parseToJsonElement(raw).jsonArray
        val match = array.firstOrNull { el ->
            el.jsonObject["videoID"]?.jsonPrimitive?.contentOrNull == videoId
        }?.jsonObject ?: return emptyList()

        val rawSegments = match["segments"]?.jsonArray ?: return emptyList()
        return rawSegments.mapNotNull { el ->
            val obj = el.jsonObject
            val actionType = obj["actionType"]?.jsonPrimitive?.contentOrNull.orEmpty()
            if (actionType.isNotBlank() && actionType != "skip") return@mapNotNull null

            val bounds = obj["segment"]?.jsonArray ?: return@mapNotNull null
            if (bounds.size < 2) return@mapNotNull null
            val startSec = bounds[0].jsonPrimitive.doubleOrNull ?: return@mapNotNull null
            val endSec = bounds[1].jsonPrimitive.doubleOrNull ?: return@mapNotNull null
            if (endSec <= startSec + 0.5) return@mapNotNull null

            val category = obj["category"]?.jsonPrimitive?.contentOrNull ?: "sponsor"
            val uuid = obj["UUID"]?.jsonPrimitive?.contentOrNull
                ?: "${category}_${(startSec * 1000).toLong()}_${(endSec * 1000).toLong()}"

            SponsorSegment(
                uuid = uuid,
                category = category,
                startMs = (startSec * 1000.0).toLong().coerceAtLeast(0L),
                endMs = (endSec * 1000.0).toLong().coerceAtLeast(0L),
            )
        }.sortedBy { it.startMs }
    }

    private fun sha256Prefix(videoId: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(videoId.toByteArray(Charsets.UTF_8))
        return "%02x%02x".format(digest[0], digest[1])
    }
}
