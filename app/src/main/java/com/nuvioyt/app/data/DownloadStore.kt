package com.nuvioyt.app.data

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

@Serializable
data class DownloadEntry(
    val video: VideoItem,
    val qualityLabel: String,
    val height: Int,
    val isAudioOnly: Boolean = false,
    val codecHint: String = "",
    val videoPath: String? = null,
    val audioPath: String? = null,
    val totalBytes: Long = 0L,
    val completedAtMs: Long = 0L,
    val publicUri: String? = null,
) {
    fun hasValidFiles(context: Context? = null): Boolean {
        if (publicUri != null) {
            return if (context != null) PublicDownloadExporter.publicFileExists(context, publicUri) else true
        }
        val vOk = videoPath == null || File(videoPath).let { it.exists() && it.length() > 0L }
        val aOk = audioPath == null || File(audioPath).let { it.exists() && it.length() > 0L }
        return vOk && aOk && (videoPath != null || audioPath != null)
    }
}

data class ActiveDownload(
    val video: VideoItem,
    val qualityLabel: String,
    val isAudioOnly: Boolean,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val bytesPerSec: Long = 0L,
    val statusText: String = "Downloading",
    val error: String? = null,
) {
    val progress: Float?
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else null
}

/**
 * Private in-app offline downloader for VISION.
 *
 * - Stores videos & audio privately under `filesDir/downloads/<videoId>/` so every codec
 *   (H.264, VP9, AV1, Opus, AAC) plays natively inside ExoPlayer with zero MediaMuxer issues.
 * - Uses `YouTubeEngine.mediaHttpClient` (matches UA to `?c=` client, never sends YouTube cookies).
 */
object DownloadStore {
    private const val TAG = "VisionDownloader"
    private const val INDEX_FILE = "downloads.json"
    private const val DOWNLOADS_DIR = "downloads"
    // Bounded parallel Range chunks bypass YouTube's single-stream playback-rate throttle
    // (~1–2 MB/s -> full CDN burst speed on Wi-Fi).
    private const val CHUNK_SIZE_BYTES = 2L * 1024L * 1024L // 2 MB
    private const val PARALLEL_WORKERS = 4
    private const val MIN_SIZE_FOR_CHUNKED = 2L * 1024L * 1024L

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var rootDir: File? = null
    private var indexFile: File? = null
    private var appContext: Context? = null
    private val initialization = CompletableDeferred<Unit>()

    private val jobs = ConcurrentHashMap<String, Job>()
    private val activeCalls = ConcurrentHashMap<String, MutableSet<Call>>()
    private val completedLock = Any()

    private val _completed = MutableStateFlow<List<DownloadEntry>>(emptyList())
    val completed: StateFlow<List<DownloadEntry>> = _completed.asStateFlow()

    private val _active = MutableStateFlow<Map<String, ActiveDownload>>(emptyMap())
    val active: StateFlow<Map<String, ActiveDownload>> = _active.asStateFlow()

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        val dir = File(ctx.filesDir, DOWNLOADS_DIR).apply { mkdirs() }
        val idx = File(ctx.filesDir, INDEX_FILE)
        rootDir = dir
        indexFile = idx

        scope.launch {
            try {
                val loaded = runCatching {
                    if (idx.exists()) json.decodeFromString<List<DownloadEntry>>(idx.readText()) else emptyList()
                }.getOrDefault(emptyList())
                val valid = loaded.filter { it.hasValidFiles(ctx) }
                _completed.value = valid.sortedByDescending { it.completedAtMs }
                if (valid.size != loaded.size) {
                    persist(valid)
                }
                // Remove leftover partial files from interrupted sessions
                dir.listFiles()?.forEach { sub ->
                    if (sub.isDirectory) {
                        sub.listFiles()?.forEach { f ->
                            if (f.name.endsWith(".part")) f.delete()
                        }
                    }
                }
            } finally {
                initialization.complete(Unit)
            }
        }
    }

    internal suspend fun awaitInitialized() {
        initialization.await()
    }

    fun getCompleted(videoId: String): DownloadEntry? {
        val ctx = appContext
        val entry = _completed.value.firstOrNull { it.video.id == videoId } ?: return null
        if (!entry.hasValidFiles(ctx)) {
            pruneMissingDownloads()
            return null
        }
        return entry
    }

    /** Removes Library entries whose underlying file was deleted from `Downloads/VISION/` or app storage. */
    fun pruneMissingDownloads() {
        val ctx = appContext ?: return
        scope.launch {
            synchronized(completedLock) {
                val cur = _completed.value
                val valid = cur.filter { it.hasValidFiles(ctx) }
                if (valid.size != cur.size) {
                    _completed.value = valid
                    persist(valid)
                }
            }
        }
    }

    fun isDownloaded(videoId: String): Boolean = getCompleted(videoId) != null

    fun totalDiskUsageBytes(): Long =
        _completed.value.sumOf { it.totalBytes }

    fun estimateBytes(option: QualityOption, durationSec: Long): Long {
        if (durationSec <= 0L) return 0L
        val vBps = option.videoDash?.bitrate?.takeIf { it > 0 } ?: when {
            option.height >= 2160 -> 14_000_000
            option.height >= 1440 -> 8_000_000
            option.height >= 1080 -> 3_500_000
            option.height >= 720 -> 1_800_000
            option.height >= 480 -> 900_000
            else -> 500_000
        }
        val aBps = if (option.audioUrl != null) {
            option.audioDash?.bitrate?.takeIf { it > 0 } ?: 128_000
        } else 0
        return ((vBps.toLong() + aBps.toLong()) * durationSec) / 8L
    }

    fun estimateAudioBytes(option: QualityOption?, durationSec: Long): Long {
        if (durationSec <= 0L) return 0L
        val aBps = option?.audioDash?.bitrate?.takeIf { it > 0 } ?: 128_000
        return (aBps.toLong() * durationSec) / 8L
    }

    fun enqueueDownload(
        video: VideoItem,
        option: QualityOption,
        audioOnly: Boolean,
        durationSec: Long,
    ) {
        val context = appContext
        if (context == null) {
            Log.e(TAG, "Cannot enqueue download before DownloadStore.init")
            return
        }
        val current = _active.value[video.id]
        if (current != null && current.error == null) return

        updateActive(
            video.id,
            ActiveDownload(
                video = video,
                qualityLabel = if (audioOnly) "Audio" else option.label,
                isAudioOnly = audioOnly,
                downloadedBytes = 0L,
                totalBytes = if (audioOnly) estimateAudioBytes(option, durationSec) else estimateBytes(option, durationSec),
                statusText = "Queued",
            ),
        )
        val request = OneTimeWorkRequestBuilder<VideoDownloadWorker>()
            .setInputData(
                Data.Builder()
                    .putString(VideoDownloadWorker.KEY_VIDEO_ID, video.id)
                    .putString(VideoDownloadWorker.KEY_VIDEO, json.encodeToString(video))
                    .putString(VideoDownloadWorker.KEY_QUALITY_LABEL, if (audioOnly) "Audio" else option.label)
                    .putInt(VideoDownloadWorker.KEY_HEIGHT, option.height)
                    .putBoolean(VideoDownloadWorker.KEY_AUDIO_ONLY, audioOnly)
                    .putLong(VideoDownloadWorker.KEY_DURATION_SECONDS, durationSec)
                    .build(),
            )
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()
        try {
            WorkManager.getInstance(context).enqueueUniqueWork(
                VideoDownloadWorker.workName(video.id),
                ExistingWorkPolicy.KEEP,
                request,
            )
        } catch (error: Exception) {
            Log.e(TAG, "Could not enqueue download for ${video.id}", error)
            updateActive(
                video.id,
                ActiveDownload(
                    video = video,
                    qualityLabel = if (audioOnly) "Audio" else option.label,
                    isAudioOnly = audioOnly,
                    downloadedBytes = 0L,
                    totalBytes = 0L,
                    statusText = "Failed",
                    error = error.message ?: "Could not queue download",
                ),
            )
        }
    }

    internal suspend fun awaitDownload(videoId: String): DownloadEntry? {
        _active.first { downloads ->
            val current = downloads[videoId]
            current == null || current.error != null
        }
        return getCompleted(videoId)
    }

    internal fun markFailed(videoId: String, error: String) {
        val active = _active.value[videoId] ?: return
        updateActive(videoId, active.copy(statusText = "Failed", error = error))
    }

    internal fun startDownload(
        video: VideoItem,
        option: QualityOption,
        audioOnly: Boolean,
        durationSec: Long,
    ): Boolean {
        val baseDir = rootDir ?: return false
        if (jobs[video.id]?.isActive == true) return true

        val estTotal = if (audioOnly) {
            estimateAudioBytes(option, durationSec)
        } else {
            estimateBytes(option, durationSec)
        }
        val qLabel = if (audioOnly) "Audio" else option.label

        updateActive(
            video.id,
            ActiveDownload(
                video = video,
                qualityLabel = qLabel,
                isAudioOnly = audioOnly,
                downloadedBytes = 0L,
                totalBytes = estTotal,
                statusText = "Starting…",
            ),
        )

        val job = scope.launch {
            val itemDir = File(baseDir, video.id.replace(Regex("[^A-Za-z0-9_-]"), "_")).apply { mkdirs() }
            try {
                // Remove old entry files before replacing
                itemDir.listFiles()?.forEach { it.delete() }

                var totalSize = 0L
                var videoFile: File? = null
                var audioFile: File? = null

                if (audioOnly) {
                    val aUrl = option.audioUrl ?: option.videoUrl
                    val aExt = guessExtension(option.audioDash?.mimeType, defaultExt = "m4a")
                    val target = File(itemDir, "audio.$aExt")
                    val actual = downloadStream(
                        videoId = video.id,
                        url = aUrl,
                        target = target,
                        baseDownloaded = 0L,
                        overallEstimate = estTotal,
                        statusLabel = "Downloading audio",
                    )
                    audioFile = target
                    totalSize = actual
                } else {
                    val vExt = guessExtension(option.videoDash?.mimeType, defaultExt = "mp4")
                    val vTarget = File(itemDir, "video.$vExt")
                    val vBytes = downloadStream(
                        videoId = video.id,
                        url = option.videoUrl,
                        target = vTarget,
                        baseDownloaded = 0L,
                        overallEstimate = estTotal,
                        statusLabel = if (option.audioUrl != null) "Downloading video" else "Downloading",
                    )
                    videoFile = vTarget
                    totalSize += vBytes

                    if (option.audioUrl != null) {
                        val aExt = guessExtension(option.audioDash?.mimeType, defaultExt = "m4a")
                        val aTarget = File(itemDir, "audio.$aExt")
                        val aBytes = downloadStream(
                            videoId = video.id,
                            url = option.audioUrl,
                            target = aTarget,
                            baseDownloaded = vBytes,
                            overallEstimate = maxOf(estTotal, vBytes + estimateAudioBytes(option, durationSec)),
                            statusLabel = "Downloading audio",
                        )
                        audioFile = aTarget
                        totalSize += aBytes
                    }
                }

                val exported = if (AppSettingsStore.current.saveDownloadsToPublicStorage) {
                    updateActive(
                        video.id,
                        ActiveDownload(
                            video = video,
                            qualityLabel = qLabel,
                            isAudioOnly = audioOnly,
                            downloadedBytes = totalSize,
                            totalBytes = totalSize,
                            statusText = "Saving to Downloads…",
                        ),
                    )
                    appContext?.let { ctx ->
                        PublicDownloadExporter.exportToPublicDownloads(
                            context = ctx,
                            title = video.title,
                            qualityLabel = qLabel,
                            videoFile = videoFile,
                            audioFile = audioFile,
                            isAudioOnly = audioOnly,
                        )
                    }
                } else {
                    null
                }

                // Single-copy storage: once exported to Downloads/VISION, delete the private staging copy immediately!
                if (exported != null) {
                    itemDir.deleteRecursively()
                }

                val entry = DownloadEntry(
                    video = video.copy(durationSec = if (durationSec > 0L) durationSec else video.durationSec),
                    qualityLabel = qLabel,
                    height = if (audioOnly) 0 else option.height,
                    isAudioOnly = audioOnly,
                    codecHint = if (audioOnly) {
                        if (option.audioDash?.mimeType?.contains("webm") == true) "Opus" else "AAC"
                    } else option.codecHint,
                    videoPath = if (exported == null) videoFile?.absolutePath else null,
                    audioPath = if (exported == null) audioFile?.absolutePath else null,
                    totalBytes = exported?.sizeBytes ?: totalSize,
                    completedAtMs = System.currentTimeMillis(),
                    publicUri = exported?.uri?.toString(),
                )
                synchronized(completedLock) {
                    val updated = listOf(entry) + _completed.value.filterNot { it.video.id == video.id }
                    _completed.value = updated
                    persist(updated)
                }
                removeActive(video.id)
                Log.d(TAG, "Downloaded ${video.id} ($qLabel, ${formatBytes(totalSize)})")
            } catch (e: CancellationException) {
                itemDir.deleteRecursively()
                removeActive(video.id)
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Download failed for ${video.id}: ${e.message}")
                runCatching {
                    io.sentry.Sentry.withScope { scope ->
                        scope.setTag("feature", "download")
                        scope.setExtra("video_id", video.id)
                        scope.setExtra("quality", qLabel)
                        io.sentry.Sentry.captureException(e)
                    }
                }
                itemDir.deleteRecursively()
                updateActive(
                    video.id,
                    ActiveDownload(
                        video = video,
                        qualityLabel = qLabel,
                        isAudioOnly = audioOnly,
                        downloadedBytes = 0L,
                        totalBytes = estTotal,
                        statusText = "Failed",
                        error = e.message ?: "Download failed",
                    ),
                )
            } finally {
                activeCalls.remove(video.id)
                jobs.remove(video.id)
            }
        }
        jobs[video.id] = job
        return true
    }

    fun cancelDownload(videoId: String) {
        appContext?.let { context ->
            runCatching {
                WorkManager.getInstance(context).cancelUniqueWork(VideoDownloadWorker.workName(videoId))
            }.onFailure { Log.w(TAG, "Could not cancel scheduled download for $videoId", it) }
        }
        activeCalls.remove(videoId)?.let { calls ->
            synchronized(calls) { calls.forEach { it.cancel() } }
        }
        jobs.remove(videoId)?.cancel()
        removeActive(videoId)
        val dir = rootDir ?: return
        runCatching {
            File(dir, videoId.replace(Regex("[^A-Za-z0-9_-]"), "_")).deleteRecursively()
        }
    }

    fun dismissFailed(videoId: String) {
        removeActive(videoId)
    }

    fun deleteDownload(videoId: String) {
        val removed = synchronized(completedLock) {
            val found = _completed.value.firstOrNull { it.video.id == videoId }
            _completed.value = _completed.value.filterNot { it.video.id == videoId }
            found
        }
        scope.launch {
            synchronized(completedLock) { persist(_completed.value) }
            val ctx = appContext
            if (ctx != null && removed?.publicUri != null) {
                PublicDownloadExporter.deletePublicFile(ctx, removed.publicUri)
            }
            val dir = rootDir ?: return@launch
            runCatching {
                File(dir, videoId.replace(Regex("[^A-Za-z0-9_-]"), "_")).deleteRecursively()
            }
        }
    }

    private suspend fun downloadStream(
        videoId: String,
        url: String,
        target: File,
        baseDownloaded: Long,
        overallEstimate: Long,
        statusLabel: String,
    ): Long {
        val temp = File(target.parentFile, "${target.name}.part")
        temp.delete()

        val callSet = activeCalls.computeIfAbsent(videoId) { mutableSetOf() }
        val totalLen = probeContentLength(url, callSet)

        val actualBytes = if (totalLen >= MIN_SIZE_FOR_CHUNKED) {
            downloadChunkedParallel(
                videoId = videoId,
                url = url,
                temp = temp,
                totalLen = totalLen,
                baseDownloaded = baseDownloaded,
                overallEstimate = maxOf(overallEstimate, baseDownloaded + totalLen),
                statusLabel = statusLabel,
                callSet = callSet,
            )
        } else {
            downloadSingleStream(
                videoId = videoId,
                url = url,
                temp = temp,
                baseDownloaded = baseDownloaded,
                overallEstimate = if (totalLen > 0L) maxOf(overallEstimate, baseDownloaded + totalLen) else overallEstimate,
                statusLabel = statusLabel,
                callSet = callSet,
            )
        }

        if (actualBytes <= 0L) {
            temp.delete()
            throw IOException("Empty stream")
        }
        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        return actualBytes
    }

    private fun probeContentLength(url: String, callSet: MutableSet<Call>): Long {
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("Accept-Encoding", "identity")
                .header("Range", "bytes=0-0")
                .build()
            val call = YouTubeEngine.mediaHttpClient.newCall(req)
            synchronized(callSet) { callSet.add(call) }
            try {
                call.execute().use { resp ->
                    val cr = resp.header("Content-Range")
                    if (!cr.isNullOrBlank() && cr.contains('/')) {
                        val total = cr.substringAfter('/').trim().toLongOrNull()
                        if (total != null && total > 0L) return total
                    }
                    if (resp.code == 200) {
                        resp.body.contentLength().takeIf { it > 0L } ?: -1L
                    } else -1L
                }
            } finally {
                synchronized(callSet) { callSet.remove(call) }
            }
        }.getOrDefault(-1L)
    }

    private suspend fun downloadChunkedParallel(
        videoId: String,
        url: String,
        temp: File,
        totalLen: Long,
        baseDownloaded: Long,
        overallEstimate: Long,
        statusLabel: String,
        callSet: MutableSet<Call>,
    ): Long {
        // Pre-allocate exact file size once so parallel workers write non-overlapping byte ranges cleanly
        RandomAccessFile(temp, "rw").use { it.setLength(totalLen) }

        val chunkCount = ((totalLen + CHUNK_SIZE_BYTES - 1L) / CHUNK_SIZE_BYTES).toInt()
        val nextChunk = AtomicInteger(0)
        val downloadedAtomic = AtomicLong(0L)
        val lastEmitMs = AtomicLong(SystemClock.elapsedRealtime())
        val lastSpeedBytes = AtomicLong(0L)
        val lastSpeedTimeMs = AtomicLong(SystemClock.elapsedRealtime())
        val currentSpeed = AtomicLong(0L)

        coroutineScope {
            val workers = (0 until minOf(PARALLEL_WORKERS, chunkCount)).map {
                async(Dispatchers.IO) {
                    val buf = ByteArray(128 * 1024)
                    while (true) {
                        if (jobs[videoId]?.isActive == false) throw CancellationException("Canceled")
                        val idx = nextChunk.getAndIncrement()
                        if (idx >= chunkCount) break
                        val start = idx * CHUNK_SIZE_BYTES
                        val end = minOf(start + CHUNK_SIZE_BYTES - 1L, totalLen - 1L)
                        var attempt = 0
                        var ok = false
                        var lastErr: Throwable? = null
                        while (attempt < 3 && !ok) {
                            attempt++
                            try {
                                val req = Request.Builder()
                                    .url(url)
                                    .header("Accept-Encoding", "identity")
                                    .header("Range", "bytes=$start-$end")
                                    .build()
                                val call = YouTubeEngine.mediaHttpClient.newCall(req)
                                synchronized(callSet) { callSet.add(call) }
                                try {
                                    call.execute().use { resp ->
                                        if (!resp.isSuccessful && resp.code != 206) {
                                            throw IOException("HTTP ${resp.code}")
                                        }
                                        RandomAccessFile(temp, "rw").use { raf ->
                                            raf.seek(start)
                                            var writtenForChunk = 0L
                                            val expectedLen = (end - start + 1L)
                                            resp.body.byteStream().use { input ->
                                                while (writtenForChunk < expectedLen) {
                                                    if (jobs[videoId]?.isActive == false) {
                                                        throw CancellationException("Canceled")
                                                    }
                                                    val toRead = minOf(buf.size.toLong(), expectedLen - writtenForChunk).toInt()
                                                    val n = input.read(buf, 0, toRead)
                                                    if (n == -1) break
                                                    raf.write(buf, 0, n)
                                                    writtenForChunk += n
                                                    val totalNow = downloadedAtomic.addAndGet(n.toLong())
                                                    val now = SystemClock.elapsedRealtime()
                                                    val prevEmit = lastEmitMs.get()
                                                    if (now - prevEmit >= 180L && lastEmitMs.compareAndSet(prevEmit, now)) {
                                                        val dt = (now - lastSpeedTimeMs.get()).coerceAtLeast(1L)
                                                        if (dt >= 400L) {
                                                            val db = totalNow - lastSpeedBytes.get()
                                                            currentSpeed.set((db * 1000L) / dt)
                                                            lastSpeedBytes.set(totalNow)
                                                            lastSpeedTimeMs.set(now)
                                                        }
                                                        _active.value[videoId]?.let { cur ->
                                                            updateActive(
                                                                videoId,
                                                                cur.copy(
                                                                    downloadedBytes = baseDownloaded + totalNow,
                                                                    totalBytes = overallEstimate,
                                                                    bytesPerSec = currentSpeed.get(),
                                                                    statusText = statusLabel,
                                                                    error = null,
                                                                ),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (writtenForChunk < expectedLen) {
                                                downloadedAtomic.addAndGet(-writtenForChunk)
                                                throw IOException("Incomplete chunk ($writtenForChunk/$expectedLen)")
                                            }
                                        }
                                    }
                                    ok = true
                                } finally {
                                    synchronized(callSet) { callSet.remove(call) }
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                lastErr = e
                                if (attempt >= 3) throw lastErr
                            }
                        }
                    }
                }
            }
            workers.awaitAll()
        }
        return totalLen
    }

    private fun downloadSingleStream(
        videoId: String,
        url: String,
        temp: File,
        baseDownloaded: Long,
        overallEstimate: Long,
        statusLabel: String,
        callSet: MutableSet<Call>,
    ): Long {
        val req = Request.Builder()
            .url(url)
            .header("Accept-Encoding", "identity")
            .build()

        val call = YouTubeEngine.mediaHttpClient.newCall(req)
        synchronized(callSet) { callSet.add(call) }

        try {
            call.execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IOException("HTTP ${resp.code}")
                }
                val body = resp.body
                val partLen = body.contentLength().takeIf { it > 0L } ?: 0L
                val combinedTotal = if (partLen > 0L) maxOf(overallEstimate, baseDownloaded + partLen) else overallEstimate
                val buffer = ByteArray(128 * 1024)
                var readTotal = 0L
                var lastEmit = 0L
                var lastSpeedBytes = 0L
                var lastSpeedTime = SystemClock.elapsedRealtime()
                var speed = 0L

                body.byteStream().use { input ->
                    FileOutputStream(temp).use { output ->
                        while (true) {
                            if (jobs[videoId]?.isActive == false) {
                                throw CancellationException("Canceled")
                            }
                            val n = input.read(buffer)
                            if (n == -1) break
                            output.write(buffer, 0, n)
                            readTotal += n
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastEmit >= 160L) {
                                lastEmit = now
                                val dt = (now - lastSpeedTime).coerceAtLeast(1L)
                                if (dt >= 400L) {
                                    speed = ((readTotal - lastSpeedBytes) * 1000L) / dt
                                    lastSpeedBytes = readTotal
                                    lastSpeedTime = now
                                }
                                _active.value[videoId]?.let { cur ->
                                    updateActive(
                                        videoId,
                                        cur.copy(
                                            downloadedBytes = baseDownloaded + readTotal,
                                            totalBytes = combinedTotal,
                                            bytesPerSec = speed,
                                            statusText = statusLabel,
                                            error = null,
                                        ),
                                    )
                                }
                            }
                        }
                        output.flush()
                    }
                }
                return readTotal
            }
        } finally {
            synchronized(callSet) { callSet.remove(call) }
        }
    }

    private fun updateActive(videoId: String, item: ActiveDownload) {
        _active.update { it + (videoId to item) }
    }

    private fun removeActive(videoId: String) {
        _active.update { it - videoId }
    }

    private fun persist(list: List<DownloadEntry>) {
        val idx = indexFile ?: return
        runCatching { idx.writeText(json.encodeToString(list)) }
            .onFailure { Log.e(TAG, "Could not persist download index", it) }
    }

    private fun guessExtension(mime: String?, defaultExt: String): String = when {
        mime == null -> defaultExt
        mime.contains("webm", ignoreCase = true) -> "webm"
        mime.contains("audio/mp4", ignoreCase = true) -> "m4a"
        mime.contains("video/mp4", ignoreCase = true) -> "mp4"
        else -> defaultExt
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb)
        }
    }
}
