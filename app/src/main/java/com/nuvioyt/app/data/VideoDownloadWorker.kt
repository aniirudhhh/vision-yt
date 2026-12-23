package com.nuvioyt.app.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.nuvioyt.app.MainActivity
import com.nuvioyt.app.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

class VideoDownloadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun doWork(): Result {
        val videoId = inputData.getString(KEY_VIDEO_ID)
        val encodedVideo = inputData.getString(KEY_VIDEO)
        if (encodedVideo == null) {
            videoId?.let { DownloadStore.markFailed(it, "Invalid download request") }
            return Result.failure()
        }
        val video = runCatching { json.decodeFromString<VideoItem>(encodedVideo) }
            .getOrElse { error ->
                Log.e(TAG, "Invalid download request data", error)
                videoId?.let { DownloadStore.markFailed(it, "Invalid download request") }
                return Result.failure()
            }
        val height = inputData.getInt(KEY_HEIGHT, 0)
        val audioOnly = inputData.getBoolean(KEY_AUDIO_ONLY, false)
        val qualityLabel = inputData.getString(KEY_QUALITY_LABEL) ?: if (audioOnly) "Audio" else "${height}p"
        val durationSec = inputData.getLong(KEY_DURATION_SECONDS, video.durationSec)
        val id = foregroundNotificationId(video.id)

        var monitor: Job? = null
        val monitorScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            ensureNotificationChannel()
            setForeground(foregroundInfo(id, notification(video, "Preparing download", null, true)))
            monitor = monitorScope.launch {
                DownloadStore.active.collect { activeDownloads ->
                    val active = activeDownloads[video.id] ?: return@collect
                    setForeground(
                        foregroundInfo(
                            id,
                            notification(video, active.statusText, active.progress, true),
                        ),
                    )
                }
            }
            DownloadStore.awaitInitialized()
            val bundle = YouTubeEngine.loadStreamData(video.id)
            val option = if (audioOnly) {
                bundle.qualities.firstOrNull { it.audioUrl != null } ?: bundle.qualities.firstOrNull()
            } else {
                bundle.qualities.firstOrNull { it.height == height }
                    ?: bundle.qualities.filter { it.height <= height }.maxByOrNull { it.height }
            } ?: throw IllegalStateException("The selected download quality is no longer available")

            if (!DownloadStore.startDownload(video, option, audioOnly, durationSec)) {
                throw IllegalStateException("Download storage is not initialized")
            }
            val entry = DownloadStore.awaitDownload(video.id)
            if (entry != null) {
                postNotification(
                    id + 1,
                    notification(video, "Download complete · ${entry.qualityLabel}", 1f, false),
                )
                return Result.success()
            }

            val error = DownloadStore.active.value[video.id]?.error ?: "Download did not complete"
            if (runAttemptCount < MAX_RETRIES) {
                Log.w(TAG, "Download attempt $runAttemptCount failed for ${video.id}: $error")
                return Result.retry()
            }
            DownloadStore.markFailed(video.id, "$qualityLabel · $error")
            postNotification(id + 1, notification(video, "Download failed. Tap to retry.", null, false))
            return Result.failure()
        } catch (cancelled: CancellationException) {
            DownloadStore.cancelDownload(video.id)
            throw cancelled
        } catch (error: Exception) {
            Log.w(TAG, "Download worker failed for ${video.id}: ${error.message}", error)
            if (runAttemptCount < MAX_RETRIES) return Result.retry()
            DownloadStore.markFailed(video.id, "$qualityLabel · ${error.message ?: "Download failed"}")
            postNotification(
                id + 1,
                notification(video, "Download failed. Tap to retry.", null, false),
            )
            return Result.failure()
        } finally {
            monitor?.cancelAndJoin()
            monitorScope.cancel()
        }
    }

    private fun foregroundInfo(notificationId: Int, notification: android.app.Notification): ForegroundInfo =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ForegroundInfo(
                notificationId,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            ForegroundInfo(notificationId, notification)
        }

    private fun notification(
        video: VideoItem,
        status: String,
        progress: Float?,
        ongoing: Boolean,
    ): android.app.Notification {
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            video.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val percent = progress?.let { (it * 100).toInt().coerceIn(0, 100) }
        val builder = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_vision)
            .setContentTitle(video.title)
            .setContentText(if (percent == null) status else "$status · $percent%")
            .setOngoing(ongoing)
            .setOnlyAlertOnce(true)
            .setAutoCancel(!ongoing)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(pendingIntent)
        if (percent != null) {
            builder.setProgress(100, percent, false)
        } else if (ongoing) {
            builder.setProgress(100, 0, true)
        }
        return builder.build()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Downloads",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Download progress and completion"
                    setShowBadge(false)
                },
            )
        }
    }

    private fun postNotification(id: Int, notification: android.app.Notification) {
        try {
            NotificationManagerCompat.from(applicationContext).notify(id, notification)
        } catch (error: SecurityException) {
            Log.w(TAG, "Notification permission is unavailable", error)
        }
    }

    companion object {
        const val KEY_VIDEO = "video"
        const val KEY_VIDEO_ID = "video_id"
        const val KEY_QUALITY_LABEL = "quality_label"
        const val KEY_HEIGHT = "height"
        const val KEY_AUDIO_ONLY = "audio_only"
        const val KEY_DURATION_SECONDS = "duration_seconds"
        private const val TAG = "VideoDownloadWorker"
        private const val CHANNEL_ID = "download_progress"
        private const val MAX_RETRIES = 2

        fun workName(videoId: String): String = "download_$videoId"

        private fun foregroundNotificationId(videoId: String): Int =
            (videoId.hashCode() and 0x00FFFFFF) + 1000
    }
}
