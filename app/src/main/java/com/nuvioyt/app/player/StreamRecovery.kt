package com.nuvioyt.app.player

import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Classifies stream refusals and updates the client gate tracker:
 * - Diagnoses HTTP 403 directly from `expire=` and `pot=` on the refused googlevideo URL.
 * - Demotes attestation-gated clients for 30 min so subsequent videos skip walled clients.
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

@OptIn(UnstableApi::class)
class RefusedStreamHandler {
    fun onRefused(dataSpec: DataSpec, url: String) {
        val kind = ClientGateTracker.reportDenied(url)
        val fromClient = StreamDenialClassifier.clientOf(url)
        val itag = StreamDenialClassifier.itagOf(url)
        Log.w(
            "NuvioYTPlayer",
            "Refused stream ($kind, ${StreamDenialClassifier.describeExpiry(url)}) c=$fromClient itag=$itag byte=${dataSpec.position} — escalating to PlayerHost",
        )
    }
}

@OptIn(UnstableApi::class)
class RefusedStreamRetryDataSource(
    private val upstream: DataSource,
    private val handler: RefusedStreamHandler,
) : DataSource by upstream {
    override fun open(dataSpec: DataSpec): Long {
        return try {
            upstream.open(dataSpec)
        } catch (e: HttpDataSource.InvalidResponseCodeException) {
            if (e.responseCode != 403 && e.responseCode != 410) throw e
            runCatching { upstream.close() }
            val refusedUrl = e.dataSpec.uri.toString()
            handler.onRefused(e.dataSpec, refusedUrl)
            throw e
        }
    }

    class Factory(
        private val upstream: DataSource.Factory,
        private val handler: RefusedStreamHandler,
    ) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            RefusedStreamRetryDataSource(upstream.createDataSource(), handler)
    }
}
