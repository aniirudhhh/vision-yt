package com.nuvioyt.app.data.party

import android.os.SystemClock
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import com.nuvioyt.app.data.VideoItem
import com.nuvioyt.app.player.PlayerHost
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject

object PartyRepository {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val publishMutex = Mutex()
    private val _state = MutableStateFlow(PartyUiState())
    val state: StateFlow<PartyUiState> = _state.asStateFlow()
    val isConfigured: Boolean
        get() = PartySupabase.isConfigured

    private var activeHost: PlayerHost? = null
    private var channel: PartyChannel? = null
    private var playerListener: Player.Listener? = null
    private var heartbeatJob: Job? = null
    private var synchronizationJob: Job? = null
    private var publishJob: Job? = null
    private var serverClockOffsetMs = 0L
    private var serverClockInitialized = false
    private var lastGuestSeekAtElapsedMs = Long.MIN_VALUE
    private var lastGuestSeekSeq = -1L

    suspend fun create(displayName: String, video: VideoItem, host: PlayerHost) {
        if (!beginRequest()) return
        try {
            val name = validateName(displayName)
            validateVideo(video)
            val userId = PartySupabase.ensureAnonymousIdentity()
            val snapshot = PartyApi.create(
                displayName = name,
                videoId = video.id,
                title = video.title,
                author = video.author,
                thumbnail = video.thumbnail,
                durationMs = host.durationMs.coerceAtLeast(video.durationSec * 1000L),
                positionMs = host.exoPlayer.currentPosition.coerceAtLeast(0L),
                paused = !host.exoPlayer.playWhenReady,
                rate = host.exoPlayer.playbackParameters.speed,
            )
            startSession(snapshot, userId, host, name)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            failRequest(error)
        }
    }

    suspend fun join(code: String, displayName: String, host: PlayerHost) {
        if (!beginRequest()) return
        try {
            val name = validateName(displayName)
            val normalizedCode = code.uppercase(Locale.ROOT).filter {
                it in 'A'..'Z' || it in '0'..'9'
            }
            if (normalizedCode.length != PARTY_CODE_LENGTH) {
                throw PartyException("invalid_code", "Enter the six-character room code.")
            }
            val userId = PartySupabase.ensureAnonymousIdentity()
            val snapshot = PartyApi.join(normalizedCode, name)
            startSession(snapshot, userId, host, name)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            failRequest(error)
        }
    }

    suspend fun leave() {
        val session = _state.value.session ?: return
        _state.update { it.copy(busy = true, error = null) }
        var failureMessage: String? = null
        try {
            if (session.isHost) {
                PartyApi.end(session.room.id)
                channel?.sendEnded()
            } else {
                PartyApi.leave(session.room.id)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            failureMessage = error.message ?: "Could not leave the party remotely."
        }
        try {
            stopSession()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if (failureMessage == null) {
                failureMessage = error.message ?: "Could not disconnect from the party channel."
            }
        }
        _state.value = PartyUiState(error = failureMessage)
    }

    private suspend fun startSession(
        snapshot: PartySnapshot,
        userId: String,
        host: PlayerHost,
        displayName: String,
    ) {
        val room = snapshot.party ?: throw PartyException(snapshot.error ?: "party_not_found")
        val memberId = snapshot.memberId ?: userId
        stopSession()
        activeHost = host
        snapshot.serverTimeMs?.let(::observeServerClock)
        _state.value = PartyUiState(
            session = PartySession(
                room = room,
                memberId = memberId,
                members = snapshot.members,
            ),
        )
        installPlayerListener(host)

        val nextChannel = PartyChannel(room.id)
        channel = nextChannel
        nextChannel.open(
            scope = scope,
            onPlayback = ::receiveSnapshot,
            onRoster = ::receiveRoster,
            onEnded = ::receiveEnded,
            onConnectionChanged = ::setConnection,
        )
        synchronizationJob = scope.launch {
            while (isActive) {
                val active = _state.value.session ?: break
                if (!active.isHost) synchronizeGuest(host, active.room)
                delay(SYNC_INTERVAL_MS)
            }
        }
        heartbeatJob = scope.launch {
            heartbeat(displayName)
            while (isActive) {
                delay(HEARTBEAT_INTERVAL_MS)
                heartbeat(displayName)
            }
        }
        if (_state.value.session?.isHost == true) schedulePublish()
        scope.launch {
            if (nextChannel.waitUntilConnected() && _state.value.session?.room?.id == room.id) {
                nextChannel.sendRoster(encodeSnapshot(snapshot))
            }
        }
    }

    private fun installPlayerListener(host: PlayerHost) {
        removePlayerListener()
        val listener = object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = schedulePublish()

            override fun onIsPlayingChanged(isPlaying: Boolean) = schedulePublish()

            override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) =
                schedulePublish()

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (reason != Player.DISCONTINUITY_REASON_AUTO_TRANSITION) schedulePublish()
            }

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) =
                schedulePublish()
        }
        playerListener = listener
        host.exoPlayer.addListener(listener)
    }

    private fun schedulePublish() {
        if (_state.value.session?.isHost != true) return
        publishJob?.cancel()
        publishJob = scope.launch {
            delay(PUBLISH_DEBOUNCE_MS)
            try {
                publishCurrentPlayback()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _state.update { it.copy(error = error.message ?: "Playback sync could not be sent.") }
            }
        }
    }

    private suspend fun publishCurrentPlayback() {
        publishMutex.withLock {
            val session = _state.value.session ?: return
            if (!session.isHost) return
            val host = activeHost ?: return
            val video = host.currentItem ?: return
            validateVideo(video)
            val snapshot = PartyApi.updatePlayback(
                partyId = session.room.id,
                videoId = video.id,
                title = host.bundle?.title?.ifBlank { video.title } ?: video.title,
                author = host.bundle?.author?.ifBlank { video.author } ?: video.author,
                thumbnail = video.thumbnail,
                durationMs = host.durationMs.coerceAtLeast(video.durationSec * 1000L),
                positionMs = host.exoPlayer.currentPosition.coerceAtLeast(0L),
                paused = !host.exoPlayer.playWhenReady,
                rate = host.exoPlayer.playbackParameters.speed,
            )
            acceptSnapshot(snapshot)
            channel?.sendPlayback(encodeSnapshot(snapshot))
        }
    }

    private suspend fun heartbeat(displayName: String) {
        val session = _state.value.session ?: return
        try {
            val snapshot = PartyApi.heartbeat(session.room.id, displayName)
            val membersChanged = snapshot.members != _state.value.session?.members
            acceptSnapshot(snapshot)
            if (membersChanged) channel?.sendRoster(encodeSnapshot(snapshot))
            if (_state.value.error != null) _state.update { it.copy(error = null) }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if (error is PartyException && error.code in TERMINAL_PARTY_ERRORS) {
                val message = if (error.code == "party_ended" || error.code == "party_not_found") {
                    "The host left or ended the party. Your video will continue without sync."
                } else {
                    error.message
                }
                scope.launch {
                    stopSession()
                    _state.value = PartyUiState(error = message)
                }
                return
            }
            _state.update { it.copy(error = error.message ?: "Party connection interrupted.") }
        }
    }

    private fun receiveSnapshot(payload: JsonObject) {
        val snapshot = try {
            PartyApi.json.decodeFromJsonElement(PartySnapshot.serializer(), payload)
        } catch (error: Exception) {
            _state.update { it.copy(error = "Received an invalid party update.") }
            return
        }
        acceptSnapshot(snapshot)
    }

    private fun receiveRoster(payload: JsonObject) {
        val snapshot = try {
            PartyApi.json.decodeFromJsonElement(PartySnapshot.serializer(), payload)
        } catch (error: Exception) {
            _state.update { it.copy(error = "Received an invalid member update.") }
            return
        }
        val current = _state.value.session ?: return
        if (snapshot.party?.id != current.room.id) return
        _state.update { state ->
            state.copy(session = state.session?.copy(members = snapshot.members))
        }
    }

    private fun acceptSnapshot(snapshot: PartySnapshot) {
        val incoming = snapshot.party ?: return
        val current = _state.value.session ?: return
        if (incoming.id != current.room.id || incoming.seq < current.room.seq) return
        if (incoming.seq > current.room.seq) {
            snapshot.serverTimeMs?.let(::observeServerClock)
        }
        _state.update {
            it.copy(
                session = current.copy(
                    room = incoming,
                    members = snapshot.members,
                ),
                error = null,
            )
        }
    }

    private fun observeServerClock(serverTimeMs: Long) {
        val observedOffset = serverTimeMs - SystemClock.elapsedRealtime()
        serverClockOffsetMs = if (serverClockInitialized) {
            val correction = ((observedOffset - serverClockOffsetMs) * CLOCK_OFFSET_SMOOTHING).toLong()
            serverClockOffsetMs + correction
        } else {
            observedOffset
        }
        serverClockInitialized = true
    }

    private fun setConnection(connected: Boolean) {
        _state.update { current ->
            current.copy(session = current.session?.copy(connected = connected))
        }
    }

    private fun receiveEnded() {
        scope.launch {
            stopSession()
            _state.value = PartyUiState(
                error = "The host ended the party. Your video will continue without sync.",
            )
        }
    }

    private suspend fun synchronizeGuest(host: PlayerHost, room: PartyRoom) {
        if (room.videoId.length != YOUTUBE_ID_LENGTH) return
        if (host.currentItem?.id != room.videoId) {
            host.openVideo(
                item = VideoItem(
                    id = room.videoId,
                    title = room.title,
                    author = room.author,
                    thumbnail = room.thumbnail,
                    durationSec = room.durationMs / 1000L,
                ),
                startPaused = true,
            )
            return
        }
        val player = host.exoPlayer
        if (room.paused) {
            if (player.playWhenReady) player.pause()
        } else if (!player.playWhenReady) {
            host.togglePlayback()
        }
        if (host.isLoadingStream || player.playbackState != Player.STATE_READY ||
            (!room.paused && !player.isPlaying)
        ) return

        val expectedPosition = expectedPosition(room).let { position ->
            if (host.durationMs > 0L) position.coerceIn(0L, host.durationMs) else position
        }
        val currentPosition = player.currentPosition.coerceAtLeast(0L)
        val nowElapsedMs = SystemClock.elapsedRealtime()
        val canSeek = room.seq != lastGuestSeekSeq ||
            lastGuestSeekAtElapsedMs == Long.MIN_VALUE ||
            nowElapsedMs - lastGuestSeekAtElapsedMs >= SEEK_COOLDOWN_MS
        when (
            val correction = guestPlaybackCorrection(
                expectedPositionMs = expectedPosition,
                currentPositionMs = currentPosition,
                hostRate = room.rate,
                currentRate = player.playbackParameters.speed,
                paused = room.paused,
                canSeek = canSeek,
            )
        ) {
            is GuestPlaybackCorrection.Seek -> {
                host.seekTo(correction.positionMs)
                lastGuestSeekAtElapsedMs = nowElapsedMs
                lastGuestSeekSeq = room.seq
            }
            is GuestPlaybackCorrection.SetRate -> setSpeedIfChanged(host, correction.rate)
        }
    }

    private fun expectedPosition(room: PartyRoom): Long {
        if (room.paused) return room.positionMs
        val serverNow = SystemClock.elapsedRealtime() + serverClockOffsetMs
        val elapsed = (serverNow - room.stateAtMs).coerceAtLeast(0L)
        return room.positionMs + (elapsed * room.rate).toLong()
    }

    private fun setSpeedIfChanged(host: PlayerHost, speed: Float) {
        if (kotlin.math.abs(host.exoPlayer.playbackParameters.speed - speed) > RATE_EPSILON) {
            host.setSpeed(speed)
        }
    }

    private suspend fun stopSession() {
        val currentSession = _state.value.session
        val currentHost = activeHost
        heartbeatJob?.cancel()
        synchronizationJob?.cancel()
        publishJob?.cancel()
        heartbeatJob = null
        synchronizationJob = null
        publishJob = null
        if (currentSession != null && !currentSession.isHost && currentHost != null) {
            setSpeedIfChanged(currentHost, currentSession.room.rate)
        }
        removePlayerListener()
        activeHost = null
        serverClockOffsetMs = 0L
        serverClockInitialized = false
        lastGuestSeekAtElapsedMs = Long.MIN_VALUE
        lastGuestSeekSeq = -1L
        val previousChannel = channel
        channel = null
        previousChannel?.close()
    }

    private fun removePlayerListener() {
        val host = activeHost
        val listener = playerListener
        if (host != null && listener != null) host.exoPlayer.removeListener(listener)
        playerListener = null
    }

    private fun beginRequest(): Boolean {
        if (!isConfigured) {
            _state.update {
                it.copy(
                    busy = false,
                    error = "Supabase is not configured. Add its URL and publishable key to local.properties.",
                )
            }
            return false
        }
        if (_state.value.session != null) {
            _state.update { it.copy(error = "Leave the current party before joining another.") }
            return false
        }
        _state.value = _state.value.copy(busy = true, error = null)
        return true
    }

    private fun failRequest(error: Exception) {
        _state.update {
            it.copy(
                busy = false,
                error = error.message?.takeIf(String::isNotBlank) ?: "Could not connect to the party service.",
            )
        }
    }

    private fun validateName(displayName: String): String {
        val name = displayName.trim().filterNot(Char::isISOControl)
        if (name.length !in 1..MAX_NAME_LENGTH) {
            throw PartyException("invalid_name")
        }
        return name
    }

    private fun validateVideo(video: VideoItem) {
        if (video.isLive || video.id.length != YOUTUBE_ID_LENGTH ||
            !video.id.matches(Regex("^[A-Za-z0-9_-]{11}$"))
        ) {
            throw PartyException("invalid_video")
        }
    }

    private fun encodeSnapshot(snapshot: PartySnapshot): JsonObject =
        PartyApi.json.encodeToJsonElement(PartySnapshot.serializer(), snapshot).jsonObject

    private const val PARTY_CODE_LENGTH = 6
    private const val MAX_NAME_LENGTH = 24
    private const val YOUTUBE_ID_LENGTH = 11
    private const val HEARTBEAT_INTERVAL_MS = 25_000L
    private const val SYNC_INTERVAL_MS = 500L
    private const val PUBLISH_DEBOUNCE_MS = 180L
    private const val SEEK_COOLDOWN_MS = 4_000L
    private const val CLOCK_OFFSET_SMOOTHING = 0.15
    private const val RATE_EPSILON = 0.01f
    private val TERMINAL_PARTY_ERRORS = setOf("party_not_found", "party_ended", "not_member")
}
