package com.nuvioyt.app.data.party

import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.broadcastFlow
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject

internal class PartyChannel(
    private val partyId: String,
) {
    private var channel: RealtimeChannel? = null
    private var listenerJobs: List<Job> = emptyList()

    suspend fun open(
        scope: CoroutineScope,
        onPlayback: (JsonObject) -> Unit,
        onRoster: (JsonObject) -> Unit,
        onChat: (JsonObject) -> Unit,
        onEnded: () -> Unit,
        onConnectionChanged: (Boolean) -> Unit,
    ) {
        val created = PartySupabase.client().realtime.channel("watch-party:$partyId") {
            isPrivate = true
            broadcast {
                receiveOwnBroadcasts = false
                acknowledgeBroadcasts = false
            }
        }
        channel = created
        listenerJobs = listOf(
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                created.broadcastFlow<JsonObject>("state").collect(onPlayback)
            },
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                created.broadcastFlow<JsonObject>("roster").collect(onRoster)
            },
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                created.broadcastFlow<JsonObject>("chat").collect(onChat)
            },
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                created.broadcastFlow<JsonObject>("ended").collect { onEnded() }
            },
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                created.status.collect { status ->
                    onConnectionChanged(status == RealtimeChannel.Status.SUBSCRIBED)
                }
            },
        )
        created.subscribe(blockUntilSubscribed = false)
    }

    suspend fun waitUntilConnected(): Boolean {
        val current = channel ?: return false
        return withTimeoutOrNull(8_000L) {
            current.status.first { it == RealtimeChannel.Status.SUBSCRIBED }
            true
        } ?: false
    }

    suspend fun sendPlayback(snapshot: JsonObject) {
        val current = channel ?: return
        if (current.status.value == RealtimeChannel.Status.SUBSCRIBED) {
            current.broadcast("state", snapshot)
        }
    }

    suspend fun sendRoster(snapshot: JsonObject) {
        val current = channel ?: return
        if (current.status.value == RealtimeChannel.Status.SUBSCRIBED) {
            current.broadcast("roster", snapshot)
        }
    }

    suspend fun sendChat(message: JsonObject) {
        val current = channel ?: return
        if (current.status.value == RealtimeChannel.Status.SUBSCRIBED) {
            current.broadcast("chat", message)
        }
    }

    suspend fun sendEnded() {
        val current = channel ?: return
        if (current.status.value == RealtimeChannel.Status.SUBSCRIBED) {
            current.broadcast("ended", JsonObject(emptyMap()))
        }
    }

    suspend fun close() {
        listenerJobs.forEach(Job::cancel)
        listenerJobs = emptyList()
        val current = channel ?: return
        channel = null
        PartySupabase.client().realtime.removeChannel(current)
    }
}
