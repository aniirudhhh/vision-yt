package com.nuvioyt.app.player

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.nuvioyt.app.MainActivity
import com.nuvioyt.app.R
import com.nuvioyt.app.data.QualityOption
import com.nuvioyt.app.data.StreamBundle
import com.nuvioyt.app.data.TasteStore
import com.nuvioyt.app.data.VideoItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Shared singleton bridge so MainActivity, PlayerHost, and PlaybackService (background audio,
 * system Control Panel / Media Output, Lock Screen, and Samsung One UI Now Bar) all share the
 * exact same ExoPlayer and MediaSession with zero reload when minimizing or backgrounding.
 */
object PlayerBridge {
    private const val TAG = "VisionMediaSession"
    private val shutdownScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    @Volatile
    private var exoPlayer: ExoPlayer? = null

    @Volatile
    private var shutdownJob: Job? = null

    @Volatile
    private var shutdownGeneration: Long = 0L

    @Volatile
    private var controllerFuture: ListenableFuture<MediaController>? = null

    @Volatile
    private var transitionWakeLock: PowerManager.WakeLock? = null

    fun acquireTransitionWakeLock(context: Context, timeoutMs: Long = 45_000L) {
        runCatching {
            val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            val wl = transitionWakeLock ?: pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "vision:track_transition",
            ).apply {
                setReferenceCounted(false)
            }.also { transitionWakeLock = it }
            if (!wl.isHeld) {
                wl.acquire(timeoutMs)
                Log.d(TAG, "Acquired transition wake lock (${timeoutMs}ms)")
            }
        }
    }

    fun releaseTransitionWakeLock() {
        runCatching {
            transitionWakeLock?.let { wl ->
                if (wl.isHeld) {
                    wl.release()
                    Log.d(TAG, "Released transition wake lock")
                }
            }
        }
    }

    @Volatile
    var isVideoActive: Boolean = false

    @Volatile
    var isTransitioningTrack: Boolean = false

    @Volatile
    var currentMetadata: MediaMetadata = MediaMetadata.EMPTY

    // Live UI session snapshot so if Android/One UI ever destroys & recreates MainActivity
    // while PlaybackService is still alive, PlayerHost seamlessly reattaches with zero reload.
    @Volatile
    var activeQueue: List<VideoItem> = emptyList()

    @Volatile
    var activeIndex: Int = 0

    @Volatile
    var activeBundle: StreamBundle? = null

    @Volatile
    var activeQuality: QualityOption? = null

    @Volatile
    var activeIsMinimized: Boolean = false

    @Volatile
    var activeIsSaved: Boolean = false

    @Volatile
    var activeReaction: Int = 0

    fun saveSnapshot(
        queue: List<VideoItem>,
        index: Int,
        bundle: StreamBundle?,
        quality: QualityOption?,
        isMinimized: Boolean,
        isSaved: Boolean,
        reaction: Int,
    ) {
        activeQueue = queue
        activeIndex = index
        activeBundle = bundle
        activeQuality = quality
        activeIsMinimized = isMinimized
        activeIsSaved = isSaved
        activeReaction = reaction
    }

    fun clearSnapshot() {
        activeQueue = emptyList()
        activeIndex = 0
        activeBundle = null
        activeQuality = null
        activeIsMinimized = false
        activeIsSaved = false
        activeReaction = 0
    }

    fun persistContinueWatchingIfPlaying() {
        val item = activeQueue.getOrNull(activeIndex) ?: return
        val player = exoPlayer ?: return
        val duration = player.duration.takeIf { it > 0L } ?: item.durationSec * 1000L
        if (item.isLive || duration <= 0L || !player.playWhenReady) return
        TasteStore.recordContinueWatching(
            item = item,
            posMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = duration,
        )
    }

    @Volatile
    var hasNextProvider: () -> Boolean = { false }

    @Volatile
    var hasPrevProvider: () -> Boolean = { false }

    @Volatile
    var onSkipNext: () -> Unit = {}

    @Volatile
    var onSkipPrevious: () -> Unit = {}

    @Volatile
    internal var activeService: PlaybackService? = null

    fun cancelPendingShutdown() {
        shutdownGeneration++
        shutdownJob?.cancel()
        shutdownJob = null
        activeService?.cancelPendingShutdown()
    }

    internal fun currentShutdownGeneration(): Long = shutdownGeneration

    internal fun nextShutdownGeneration(): Long = ++shutdownGeneration

    @OptIn(UnstableApi::class)
    fun getOrCreatePlayer(context: Context): ExoPlayer {
        cancelPendingShutdown()
        exoPlayer?.let { return it }
        synchronized(this) {
            exoPlayer?.let { return it }
            val appCtx = context.applicationContext
            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 45_000,
                    /* maxBufferMs = */ 120_000,
                    /* bufferForPlaybackMs = */ 2_000,
                    /* bufferForPlaybackAfterRebufferMs = */ 4_500,
                )
                .setBackBuffer(/* backBufferDurationMs = */ 15_000, /* retainBackBufferFromKeyframe = */ true)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()

            val audioAttrs = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()

            return ExoPlayer.Builder(appCtx)
                .setLoadControl(loadControl)
                .setSeekParameters(SeekParameters.CLOSEST_SYNC)
                .setAudioAttributes(audioAttrs, /* handleAudioFocus = */ true)
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .build()
                .apply {
                    volume = 1f
                    playWhenReady = true
                }
                .also { exoPlayer = it }
        }
    }

    fun isActivelyPlaying(): Boolean {
        val p = exoPlayer ?: return false
        return isVideoActive && (p.isPlaying || p.playWhenReady && p.playbackState == Player.STATE_BUFFERING)
    }

    fun ensureServiceStarted(context: Context) {
        val appCtx = context.applicationContext
        if (activeService == null) {
            val intent = Intent(appCtx, PlaybackService::class.java)
            runCatching { ContextCompat.startForegroundService(appCtx, intent) }
                .onFailure { err ->
                    Log.w(TAG, "startForegroundService failed, falling back to startService: ${err.message}")
                    runCatching { appCtx.startService(intent) }
                }
        }
        // Connect an official MediaController so Media3's MediaSessionService binds and keeps
        // the foreground media notification + Lock Screen + Samsung Now Bar live.
        if (controllerFuture == null) {
            runCatching {
                val token = SessionToken(appCtx, ComponentName(appCtx, PlaybackService::class.java))
                controllerFuture = MediaController.Builder(appCtx, token).buildAsync()
            }.onFailure { err ->
                Log.w(TAG, "MediaController connect failed: ${err.message}")
            }
        }
        activeService?.refreshNotification(forceForeground = false)
    }

    fun notifyMetadataUpdated(metadata: MediaMetadata) {
        currentMetadata = metadata
        activeService?.refreshNotification(forceForeground = false)
    }

    fun stopAndKillService(context: Context) {
        val appCtx = context.applicationContext
        persistContinueWatchingIfPlaying()
        val myGen = nextShutdownGeneration()
        val svc = activeService
        if (svc != null) {
            svc.stopAfterContinueWatchingSaved(myGen)
            return
        }

        shutdownJob?.cancel()
        shutdownJob = shutdownScope.launch {
            try {
                TasteStore.flushPersistence()
            } catch (error: Exception) {
                Log.w(TAG, "Continue Watching persistence failed during shutdown", error)
            }
            if (myGen != shutdownGeneration) {
                Log.d(TAG, "Aborted stale PlayerBridge shutdown (new Activity/player attached)")
                return@launch
            }
            releasePlayer()
            runCatching {
                appCtx.getSystemService(NotificationManager::class.java)?.cancel(PlaybackService.NOTIFICATION_ID)
            }
            appCtx.stopService(Intent(appCtx, PlaybackService::class.java))
        }
    }

    fun releasePlayer() {
        releaseTransitionWakeLock()
        controllerFuture?.let { future ->
            runCatching { MediaController.releaseFuture(future) }
        }
        controllerFuture = null
        currentMetadata = MediaMetadata.EMPTY
        isTransitioningTrack = false
        clearSnapshot()
        exoPlayer?.let {
            it.stop()
            it.clearMediaItems()
            it.release()
        }
        exoPlayer = null
        isVideoActive = false
    }
}

/**
 * Production Media3 MediaSessionService driving:
 * - Android Control Panel / Quick Settings media player
 * - Lock Screen controls with seek bar & high-res artwork
 * - Samsung One UI Now Bar live playback card
 * - Bluetooth / headset / car stereo Next & Previous controls
 * - Background audio when screen turns off or pressing Home
 * - Immediate stop & notification removal when swiped from Recents
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    companion object {
        private const val TAG = "VisionMediaSession"
        const val CHANNEL_ID = "vision_playback"
        internal const val NOTIFICATION_ID = 1001
    }

    private var mediaSession: MediaSession? = null
    private var isUpdatingNotification = false
    private var lastNotificationUpdateMs = 0L
    private val shutdownScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var shutdownJob: Job? = null

    internal fun cancelPendingShutdown() {
        shutdownJob?.cancel()
        shutdownJob = null
    }

    internal fun stopAfterContinueWatchingSaved(expectedGeneration: Long) {
        if (shutdownJob?.isActive == true) return
        shutdownJob = shutdownScope.launch {
            try {
                TasteStore.flushPersistence()
            } catch (error: Exception) {
                Log.w(TAG, "Continue Watching persistence failed during shutdown", error)
            }
            if (expectedGeneration != PlayerBridge.currentShutdownGeneration()) {
                Log.d(TAG, "Aborted stale PlaybackService shutdown (new Activity/player attached)")
                return@launch
            }
            PlayerBridge.activeService = null
            mediaSession?.let {
                runCatching { removeSession(it) }
                runCatching { it.release() }
            }
            mediaSession = null
            PlayerBridge.releasePlayer()
            runCatching {
                getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private inner class VisionSessionPlayer(player: Player) : ForwardingPlayer(player) {
        override fun getAvailableCommands(): Player.Commands {
            val base = super.getAvailableCommands().buildUpon()
                .add(Player.COMMAND_PLAY_PAUSE)
                .add(Player.COMMAND_STOP)
                .add(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                .add(Player.COMMAND_GET_CURRENT_MEDIA_ITEM)
                .add(Player.COMMAND_GET_METADATA)
                .add(Player.COMMAND_GET_TIMELINE)
                .add(Player.COMMAND_SEEK_TO_NEXT)
                .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            return base.build()
        }

        override fun isCommandAvailable(command: Int): Boolean {
            return when (command) {
                Player.COMMAND_SEEK_TO_NEXT,
                Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
                Player.COMMAND_SEEK_TO_PREVIOUS,
                Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
                Player.COMMAND_PLAY_PAUSE,
                Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                Player.COMMAND_GET_METADATA,
                Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
                -> true
                else -> super.isCommandAvailable(command)
            }
        }

        override fun hasNextMediaItem(): Boolean = PlayerBridge.hasNextProvider()

        override fun hasPreviousMediaItem(): Boolean = true

        override fun seekToNext() {
            if (PlayerBridge.hasNextProvider()) {
                PlayerBridge.onSkipNext()
            }
        }

        override fun seekToNextMediaItem() = seekToNext()

        override fun seekToPrevious() {
            if (currentPosition > 3_500L || !PlayerBridge.hasPrevProvider()) {
                seekTo(0L)
            } else {
                PlayerBridge.onSkipPrevious()
            }
        }

        override fun seekToPreviousMediaItem() = seekToPrevious()

        override fun getPlaybackState(): Int {
            val real = super.getPlaybackState()
            // Keep Media3's MediaNotificationManager in foreground during async track transitions
            // so it never demotes on STATE_ENDED/IDLE and later crashes with
            // ForegroundServiceStartNotAllowedException when the next track's artwork loads.
            return if (PlayerBridge.isTransitioningTrack &&
                (real == Player.STATE_ENDED || real == Player.STATE_IDLE)
            ) {
                Player.STATE_BUFFERING
            } else {
                real
            }
        }

        override fun getMediaMetadata(): MediaMetadata {
            val override = PlayerBridge.currentMetadata
            return if (override != MediaMetadata.EMPTY) override else super.getMediaMetadata()
        }
    }

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (PlayerBridge.isVideoActive) {
            val metadata = PlayerBridge.currentMetadata
            val title = metadata.title?.toString()?.takeIf { it.isNotBlank() }
                ?: getString(R.string.app_name)
            val artist = metadata.artist?.toString()?.takeIf { it.isNotBlank() }
                ?: getString(R.string.notification_channel_name)
            val notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_vision)
                .setContentTitle(title)
                .setContentText(artist)
                .setContentIntent(openAppIntent)
                .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setSilent(true)
                .build()
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        }

        val provider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setChannelName(R.string.notification_channel_name)
            .setNotificationId(NOTIFICATION_ID)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_stat_vision)
            }
        setMediaNotificationProvider(provider)

        val rawPlayer = PlayerBridge.getOrCreatePlayer(this)
        rawPlayer.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_ENDED -> {
                        if (PlayerBridge.hasNextProvider()) {
                            PlayerBridge.isTransitioningTrack = true
                            PlayerBridge.acquireTransitionWakeLock(this@PlaybackService)
                        }
                    }
                    Player.STATE_READY -> {
                        PlayerBridge.isTransitioningTrack = false
                        PlayerBridge.releaseTransitionWakeLock()
                    }
                }
            }
        })
        val sessionPlayer = VisionSessionPlayer(rawPlayer)

        val session = MediaSession.Builder(this, sessionPlayer)
            .setId("vision_main_session")
            .setSessionActivity(openAppIntent)
            .build()

        mediaSession = session
        setListener(object : Listener {
            override fun onForegroundServiceStartNotAllowedException() {
                Log.w(TAG, "Suppressed ForegroundServiceStartNotAllowedException while in background")
            }
        })
        // CRITICAL: explicitly register with MediaSessionService so MediaNotificationManager
        // promotes to foreground and drives Control Panel / Lock Screen / Samsung Now Bar!
        addSession(session)
        PlayerBridge.activeService = this
        Log.d(TAG, "PlaybackService created & session registered (id=${session.id})")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // NEVER call onUpdateNotification(session, true) from onStartCommand —
        // Media3's onUpdateNotification calls startForegroundService(), creating an infinite loop!
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        val stayFg = startInForegroundRequired || PlayerBridge.isTransitioningTrack
        try {
            super.onUpdateNotification(session, stayFg)
        } catch (err: Throwable) {
            Log.w(TAG, "onUpdateNotification($stayFg) blocked in background: ${err.message}")
        }
    }

    internal fun refreshNotification(forceForeground: Boolean) {
        val session = mediaSession ?: return
        val now = System.currentTimeMillis()
        if (isUpdatingNotification || (!forceForeground && now - lastNotificationUpdateMs < 250L)) return
        isUpdatingNotification = true
        lastNotificationUpdateMs = now
        try {
            onUpdateNotification(session, forceForeground || PlayerBridge.isTransitioningTrack)
            Log.d(TAG, "onUpdateNotification(fg=$forceForeground) title=${PlayerBridge.currentMetadata.title}")
        } catch (err: Throwable) {
            Log.w(TAG, "onUpdateNotification failed: ${err.message}")
        } finally {
            isUpdatingNotification = false
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            val existing = nm.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Active video and music playback controls"
                    setShowBadge(false)
                    lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Stop playback & tear down the media session immediately when swiped from Recents
        // (Home press / screen off do NOT trigger onTaskRemoved, so background playback & Now Bar stay intact.)
        PlayerBridge.persistContinueWatchingIfPlaying()
        stopAfterContinueWatchingSaved(PlayerBridge.nextShutdownGeneration())
    }

    override fun onDestroy() {
        shutdownScope.cancel()
        PlayerBridge.activeService = null
        mediaSession?.let {
            runCatching { removeSession(it) }
            runCatching { it.release() }
        }
        mediaSession = null
        PlayerBridge.releasePlayer()
        runCatching {
            getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
