package com.nuvioyt.app.player

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.nuvioyt.app.MainActivity

/**
 * Shared singleton bridge so MainActivity (PiP check on Home press), PlayerHost, and
 * PlaybackService (background audio + lockscreen/notification controls) all share the exact
 * same ExoPlayer instance with zero reload when minimizing or backgrounding.
 */
object PlayerBridge {
    @Volatile
    private var exoPlayer: ExoPlayer? = null

    @Volatile
    var isVideoActive: Boolean = false

    @OptIn(UnstableApi::class)
    fun getOrCreatePlayer(context: Context): ExoPlayer {
        exoPlayer?.let { return it }
        synchronized(this) {
            exoPlayer?.let { return it }
            val appCtx = context.applicationContext
            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    /* minBufferMs = */ 45_000,
                    /* maxBufferMs = */ 120_000,
                    /* bufferForPlaybackMs = */ 1_000,
                    /* bufferForPlaybackAfterRebufferMs = */ 2_000,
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
        val intent = Intent(context.applicationContext, PlaybackService::class.java)
        runCatching { context.applicationContext.startService(intent) }
    }

    fun releasePlayer() {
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
 * Foreground MediaSessionService keeping audio alive when screen turns off or user leaves the app,
 * with system notification & Bluetooth/headset media controls.
 */
@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val player = PlayerBridge.getOrCreatePlayer(this)
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(openAppIntent)
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Stop playback & tear down the media session immediately when swiped from Recents
        // (Home press / screen off do NOT trigger onTaskRemoved, so background playback stays intact.)
        PlayerBridge.releasePlayer()
        mediaSession?.release()
        mediaSession = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        mediaSession?.release()
        mediaSession = null
        PlayerBridge.releasePlayer()
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }
}
