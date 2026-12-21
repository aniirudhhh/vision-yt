package com.nuvioyt.app.player

import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import com.nuvioyt.app.data.StreamBundle
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Adapted from Flow's StreamDenialClassifier / ClientGateTracker / StreamSwapTable /
 * RefusedStreamRetryDataSource architecture:
 * - Diagnoses HTTP 403 directly from `expire=` and `pot=` on the refused googlevideo URL.
 * - Demotes attestation-gated clients for 30 min so subsequent videos skip walled clients.
 * - Silently swaps refused URLs in-place inside DataSource.open() using byte-identical
 *   (itag + lmt + clen) replacements so ExoPlayer NEVER sees the 403, tears down decoders,
 *   or stalls mid-playback.
 */
enum class StreamDenialKind {
    URL_EXPIRED,
    ATTESTATION_GATED,
    TOKEN_REJECTED,
    UNKNOWN,
}

object StreamDenialClassifier {
    private const val EXPIRY_GRACE_SECONDS = 30L

    fun classify(
        url: String?,
        nowSeconds: Long = System.currentTimeMillis() / 1000L,
    ): StreamDenialKind {
        val expire = queryParam(url, "expire")?.toLongOrNull() ?: return StreamDenialKind.UNKNOWN
        if (expire - nowSeconds <= EXPIRY_GRACE_SECONDS) return StreamDenialKind.URL_EXPIRED
        return if (queryParam(url, "pot").isNullOrEmpty()) {
            StreamDenialKind.ATTESTATION_GATED
        } else {
            StreamDenialKind.TOKEN_REJECTED
        }
    }

    fun clientOf(url: String?): String? = queryParam(url, "c")?.takeIf { it.isNotBlank() }?.uppercase()

    fun itagOf(url: String?): String? = queryParam(url, "itag")?.takeIf { it.isNotBlank() }

    fun describeExpiry(
        url: String?,
        nowSeconds: Long = System.currentTimeMillis() / 1000L,
    ): String {
        val expire = queryParam(url, "expire")?.toLongOrNull() ?: return "expire=absent"
        val rem = expire - nowSeconds
        return if (rem < 0) "expire=PASSED ${-rem}s ago" else "expire=valid ${rem}s left"
    }

    fun queryParam(url: String?, name: String): String? {
        if (url.isNullOrEmpty()) return null
        val qStart = url.indexOf('?')
        if (qStart < 0 || qStart == url.length - 1) return null
        val query = url.substring(qStart + 1).substringBefore('#')
        for (pair in query.split('&')) {
            if (pair.isEmpty()) continue
            val sep = pair.indexOf('=')
            val key = if (sep < 0) pair else pair.substring(0, sep)
            if (key != name) continue
            val raw = if (sep < 0) "" else pair.substring(sep + 1)
            return runCatching { URLDecoder.decode(raw, Charsets.UTF_8.name()) }.getOrDefault(raw)
        }
        return null
    }
}

object ClientGateTracker {
    private val TTL_MS = TimeUnit.MINUTES.toMillis(30)
    private val gatedUntilMs = ConcurrentHashMap<String, Long>()
    private val refusalStrikes = ConcurrentHashMap<String, Int>()

    fun reportDenied(url: String?): StreamDenialKind {
        val kind = StreamDenialClassifier.classify(url)
        val client = StreamDenialClassifier.clientOf(url)
        if (!client.isNullOrBlank()) {
            when (kind) {
                StreamDenialKind.ATTESTATION_GATED -> {
                    // Only soft-gate VISIONOS briefly if walled (fresh visitor often recovers it)
                    val ttl = if (client == "VISIONOS" || client == "ANDROID_VR") {
                        TimeUnit.MINUTES.toMillis(5)
                    } else TTL_MS
                    gatedUntilMs[client] = System.currentTimeMillis() + ttl
                }
                StreamDenialKind.TOKEN_REJECTED -> {
                    val strikes = refusalStrikes.merge(client, 1, Int::plus) ?: 1
                    if (strikes >= 2) {
                        refusalStrikes.remove(client)
                        gatedUntilMs[client] = System.currentTimeMillis() + TTL_MS
                    }
                }
                StreamDenialKind.URL_EXPIRED, StreamDenialKind.UNKNOWN -> Unit
            }
        }
        return kind
    }

    fun isGated(clientName: String?): Boolean {
        val key = clientName?.takeIf { it.isNotBlank() }?.uppercase() ?: return false
        val until = gatedUntilMs[key] ?: return false
        if (System.currentTimeMillis() >= until) {
            gatedUntilMs.remove(key, until)
            return false
        }
        return true
    }

    fun gatedClients(): Set<String> {
        val now = System.currentTimeMillis()
        gatedUntilMs.entries.removeAll { it.value <= now }
        return gatedUntilMs.keys.toSet()
    }

    fun clear() {
        gatedUntilMs.clear()
        refusalStrikes.clear()
    }
}

data class StreamFile(
    val setId: String,
    val itag: String,
    val lastModified: Long?,
    val length: Long?,
) {
    fun matches(url: String): Boolean {
        if (StreamDenialClassifier.itagOf(url) != itag) return false
        val otherLmt = StreamDenialClassifier.queryParam(url, "lmt")?.toLongOrNull()
        val otherLen = StreamDenialClassifier.queryParam(url, "clen")?.toLongOrNull()
        if (lastModified != null && otherLmt != null && lastModified != otherLmt) return false
        if (length != null && otherLen != null && length != otherLen) return false
        return true
    }

    companion object {
        fun of(url: String?): StreamFile? {
            val setId = StreamDenialClassifier.queryParam(url, "id")?.takeIf { it.isNotBlank() } ?: return null
            val itag = StreamDenialClassifier.itagOf(url) ?: return null
            return StreamFile(
                setId = setId,
                itag = itag,
                lastModified = StreamDenialClassifier.queryParam(url, "lmt")?.toLongOrNull(),
                length = StreamDenialClassifier.queryParam(url, "clen")?.toLongOrNull(),
            )
        }
    }
}

class StreamSwapTable(private val maxSwapsPerVideo: Int = 3) {
    private val videoBySet = boundedMap<String, String>(64)
    private val swaps = boundedMap<SwapKey, String>(256)
    private val swapsByVideo = boundedMap<String, Int>(64)

    @Synchronized
    fun register(videoId: String, bundle: StreamBundle) {
        if (videoId.isBlank()) return
        collectUrls(bundle).forEach { url ->
            StreamFile.of(url)?.let { videoBySet[it.setId] = videoId }
        }
    }

    @Synchronized
    fun videoFor(url: String?): String? = StreamFile.of(url)?.let { videoBySet[it.setId] }

    @Synchronized
    fun hasSwapsLeft(videoId: String): Boolean = (swapsByVideo[videoId] ?: 0) < maxSwapsPerVideo

    @Synchronized
    fun rewrite(url: String): String? {
        var cur = url
        var hops = 0
        while (hops++ < maxSwapsPerVideo) {
            val f = StreamFile.of(cur) ?: break
            val next = swaps[SwapKey(f.setId, f.itag, f.lastModified)] ?: break
            if (!f.matches(next)) break
            cur = next
        }
        return cur.takeIf { it != url }
    }

    @Synchronized
    fun record(refusedUrl: String, freshBundle: StreamBundle): Boolean {
        if (rewrite(refusedUrl) != null) return true
        val refused = StreamFile.of(refusedUrl) ?: return false
        val videoId = videoBySet[refused.setId] ?: return false
        val used = swapsByVideo[videoId] ?: 0
        if (used >= maxSwapsPerVideo) return false

        val freshUrls = collectUrls(freshBundle)
        if (freshUrls.none { refused.matches(it) && it != refusedUrl }) return false

        freshUrls.forEach { newUrl ->
            val f = StreamFile.of(newUrl) ?: return@forEach
            swaps[SwapKey(refused.setId, f.itag, f.lastModified)] = newUrl
            videoBySet[f.setId] = videoId
        }
        swapsByVideo[videoId] = used + 1
        return true
    }

    private fun collectUrls(bundle: StreamBundle): List<String> = buildList {
        bundle.qualities.forEach { q ->
            if (q.videoUrl.isNotBlank()) add(q.videoUrl)
            q.audioUrl?.takeIf { it.isNotBlank() }?.let(::add)
        }
    }.distinct()

    private data class SwapKey(val setId: String, val itag: String, val lastModified: Long?)

    private fun <K, V> boundedMap(limit: Int): MutableMap<K, V> =
        object : LinkedHashMap<K, V>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean = size > limit
        }
}

@OptIn(UnstableApi::class)
class RefusedStreamSwapper(
    private val table: StreamSwapTable,
    private val resolveFresh: suspend (videoId: String, kind: StreamDenialKind, refusedClient: String?) -> StreamBundle?,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<StreamBundle?>>()

    fun register(videoId: String, bundle: StreamBundle) = table.register(videoId, bundle)

    fun resolveDataSpec(dataSpec: DataSpec): DataSpec =
        table.rewrite(dataSpec.uri.toString())?.let { dataSpec.withUri(Uri.parse(it)) } ?: dataSpec

    fun onRefused(dataSpec: DataSpec, url: String): Boolean {
        if (table.rewrite(url) != null) return true
        val videoId = table.videoFor(url) ?: return false
        val kind = ClientGateTracker.reportDenied(url)
        val fromClient = StreamDenialClassifier.clientOf(url)
        val itag = StreamDenialClassifier.itagOf(url)
        if (!table.hasSwapsLeft(videoId)) {
            Log.w(TAG, "Swapper spent swaps for $videoId ($kind, c=$fromClient, itag=$itag)")
            return false
        }
        val fresh = runBlocking {
            withTimeoutOrNull(15_000L) {
                coalesce(videoId) { resolveFresh(videoId, kind, fromClient) }
            }
        }
        val swapped = fresh != null && table.record(url, fresh)
        Log.w(
            TAG,
            if (swapped) {
                "Silent swap $videoId ($kind, ${StreamDenialClassifier.describeExpiry(url)}) c=$fromClient->${fresh.sourceClient} itag=$itag byte=${dataSpec.position}"
            } else {
                "Silent swap missed $videoId ($kind, ${StreamDenialClassifier.describeExpiry(url)}) c=$fromClient itag=$itag — escalating to PlayerHost"
            },
        )
        return swapped
    }

    private suspend fun coalesce(videoId: String, block: suspend () -> StreamBundle?): StreamBundle? {
        val created = CompletableDeferred<StreamBundle?>()
        val existing = inFlight.putIfAbsent(videoId, created)
        if (existing != null) return existing.await()
        scope.launch {
            try {
                created.complete(block())
            } catch (t: Throwable) {
                created.complete(null)
            } finally {
                inFlight.remove(videoId, created)
            }
        }
        return created.await()
    }

    private companion object {
        const val TAG = "NuvioYTPlayer"
    }
}

@OptIn(UnstableApi::class)
class RefusedStreamRetryDataSource(
    private val upstream: DataSource,
    private val swapper: RefusedStreamSwapper,
) : DataSource by upstream {
    override fun open(dataSpec: DataSpec): Long {
        val resolved = swapper.resolveDataSpec(dataSpec)
        return try {
            upstream.open(resolved)
        } catch (e: HttpDataSource.InvalidResponseCodeException) {
            if (e.responseCode != 403 && e.responseCode != 410) throw e
            runCatching { upstream.close() }
            val refusedUrl = e.dataSpec.uri.toString()
            if (!swapper.onRefused(resolved, refusedUrl)) throw e
            val retried = swapper.resolveDataSpec(dataSpec)
            upstream.open(retried)
        }
    }

    class Factory(
        private val upstream: DataSource.Factory,
        private val swapper: RefusedStreamSwapper,
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            RefusedStreamRetryDataSource(upstream.createDataSource(), swapper)
    }
}
