package com.nuvioyt.app.data

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer

internal data class ExportedDownload(
    val uri: Uri,
    val sizeBytes: Long,
)

/**
 * Exports completed downloads to the device's public `Downloads/VISION` folder as a single copy.
 *
 * - Uses `MediaStore.Downloads` on Android 10+ (API 29+) — no storage permissions required.
 * - Uses `MediaMuxer` for lossless MP4/H.264 + AAC/M4A merging (zero re-encoding).
 * - Never writes an incomplete/silent file for unmuxable adaptive streams; returns `null` so
 *   `DownloadStore` safely retains the private in-app copy instead.
 */
internal object PublicDownloadExporter {
    private const val TAG = "PublicDownloadExporter"
    private const val PUBLIC_SUBDIR = "VISION"
    private const val MUX_BUFFER_BYTES = 1 * 1024 * 1024

    fun sanitizeDownloadFileName(
        title: String,
        qualityLabel: String,
        extension: String,
    ): String {
        val cleanTitle = title
            .replace(Regex("[\\\\/:*?\"<>|\\p{Cntrl}]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(80)
            .trim()
            .ifBlank { "VISION_video" }
        val cleanQuality = qualityLabel
            .replace(Regex("[^A-Za-z0-9_-]"), "")
            .take(16)
        val stem = if (cleanQuality.isNotBlank()) "${cleanTitle} (${cleanQuality})" else cleanTitle
        val ext = extension.trimStart('.').lowercase().ifBlank { "mp4" }
        return "$stem.$ext"
    }

    fun exportToPublicDownloads(
        context: Context,
        title: String,
        qualityLabel: String,
        videoFile: File?,
        audioFile: File?,
        isAudioOnly: Boolean,
    ): ExportedDownload? {
        val appCtx = context.applicationContext
        var tempMuxed: File? = null
        try {
            val (sourceFile, mimeType, ext) = when {
                isAudioOnly && audioFile != null -> {
                    val ext = audioFile.extension.lowercase().ifBlank { "m4a" }
                    val mime = if (ext == "webm") "audio/webm" else "audio/mp4"
                    Triple(audioFile, mime, ext)
                }
                videoFile != null && audioFile == null -> {
                    val ext = videoFile.extension.lowercase().ifBlank { "mp4" }
                    val mime = if (ext == "webm") "video/webm" else "video/mp4"
                    Triple(videoFile, mime, ext)
                }
                videoFile != null && audioFile != null -> {
                    val canMuxMp4 = videoFile.extension.equals("mp4", ignoreCase = true) &&
                        audioFile.extension.equals("m4a", ignoreCase = true)
                    if (!canMuxMp4) {
                        Log.w(TAG, "Skipping single-copy public export for non-MP4 adaptive streams (${videoFile.extension}/${audioFile.extension})")
                        return null
                    }
                    val tmp = File(appCtx.cacheDir, "vision_mux_${System.currentTimeMillis()}.mp4")
                    tempMuxed = tmp
                    val muxedOk = runCatching { muxMp4(videoFile, audioFile, tmp) }
                        .onFailure { Log.w(TAG, "MP4 mux failed: ${it.message}") }
                        .getOrDefault(false)
                    if (!muxedOk || !tmp.exists() || tmp.length() <= 0L) {
                        return null
                    }
                    Triple(tmp, "video/mp4", "mp4")
                }
                else -> return null
            }

            val fileName = sanitizeDownloadFileName(title, qualityLabel, ext)
            val uri = writeToDownloadsFolder(appCtx, sourceFile, fileName, mimeType) ?: return null
            return ExportedDownload(uri = uri, sizeBytes = sourceFile.length().coerceAtLeast(0L))
        } catch (err: Exception) {
            Log.w(TAG, "Failed exporting download to public Downloads: ${err.message}", err)
            return null
        } finally {
            tempMuxed?.delete()
        }
    }

    fun publicFileExists(context: Context, uriString: String): Boolean {
        return runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                val path = uri.path ?: return false
                File(path).let { it.exists() && it.length() > 0L }
            } else {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    afd.length > 0L || afd.length == -1L
                } ?: false
            }
        }.getOrDefault(false)
    }

    fun deletePublicFile(context: Context, uriString: String): Boolean {
        return runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                val path = uri.path ?: return false
                File(path).delete()
            } else {
                context.contentResolver.delete(uri, null, null) > 0
            }
        }.getOrDefault(false)
    }

    private fun writeToDownloadsFolder(
        context: Context,
        source: File,
        fileName: String,
        mimeType: String,
    ): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$PUBLIC_SUBDIR")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(source).use { input -> input.copyTo(out, 128 * 1024) }
                } ?: throw IllegalStateException("Could not open MediaStore output stream")
                val done = ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
                Log.d(TAG, "Saved public download: $fileName -> $uri")
                uri
            } catch (err: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw err
            }
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                PUBLIC_SUBDIR,
            ).apply { mkdirs() }
            var target = File(dir, fileName)
            if (target.exists()) {
                val base = target.nameWithoutExtension
                val ext = target.extension
                target = File(dir, "${base}_${System.currentTimeMillis()}.$ext")
            }
            FileInputStream(source).use { input ->
                FileOutputStream(target).use { output -> input.copyTo(output, 128 * 1024) }
            }
            Log.d(TAG, "Saved legacy public download: ${target.absolutePath}")
            Uri.fromFile(target)
        }
    }

    private fun muxMp4(videoFile: File, audioFile: File, outputFile: File): Boolean {
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            audioExtractor.setDataSource(audioFile.absolutePath)

            val vTrackIdx = findTrackIndex(videoExtractor, "video/") ?: return false
            val aTrackIdx = findTrackIndex(audioExtractor, "audio/") ?: return false

            videoExtractor.selectTrack(vTrackIdx)
            audioExtractor.selectTrack(aTrackIdx)

            val vFormat = videoExtractor.getTrackFormat(vTrackIdx)
            val aFormat = audioExtractor.getTrackFormat(aTrackIdx)

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outV = muxer.addTrack(vFormat)
            val outA = muxer.addTrack(aFormat)
            muxer.start()

            val buffer = ByteBuffer.allocate(MUX_BUFFER_BYTES)
            val info = MediaCodec.BufferInfo()
            copyTrackSamples(videoExtractor, muxer, outV, buffer, info)
            copyTrackSamples(audioExtractor, muxer, outA, buffer, info)
            muxer.stop()
            return true
        } finally {
            runCatching { muxer?.release() }
            runCatching { videoExtractor.release() }
            runCatching { audioExtractor.release() }
        }
    }

    private fun findTrackIndex(extractor: MediaExtractor, mimePrefix: String): Int? {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith(mimePrefix)) return i
        }
        return null
    }

    private fun copyTrackSamples(
        extractor: MediaExtractor,
        muxer: MediaMuxer,
        outputTrack: Int,
        buffer: ByteBuffer,
        info: MediaCodec.BufferInfo,
    ) {
        while (true) {
            val size = extractor.readSampleData(buffer, 0)
            if (size < 0) break
            info.offset = 0
            info.size = size
            info.presentationTimeUs = extractor.sampleTime
            info.flags = if ((extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                MediaCodec.BUFFER_FLAG_KEY_FRAME
            } else {
                0
            }
            muxer.writeSampleData(outputTrack, buffer, info)
            extractor.advance()
        }
    }
}
