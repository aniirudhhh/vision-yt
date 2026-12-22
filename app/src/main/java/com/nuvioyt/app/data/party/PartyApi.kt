package com.nuvioyt.app.data.party

import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal object PartyApi {
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    suspend fun create(
        displayName: String,
        videoId: String,
        title: String,
        author: String,
        thumbnail: String,
        durationMs: Long,
        positionMs: Long,
        paused: Boolean,
        rate: Float,
    ): PartySnapshot = call("watch_party_create", buildJsonObject {
        put("p_display_name", displayName)
        put("p_video_id", videoId)
        put("p_title", title)
        put("p_author", author)
        put("p_thumbnail", thumbnail)
        put("p_duration_ms", durationMs)
        put("p_position_ms", positionMs)
        put("p_paused", paused)
        put("p_rate", rate)
    })

    suspend fun join(code: String, displayName: String): PartySnapshot =
        call("watch_party_join", buildJsonObject {
            put("p_code", code)
            put("p_display_name", displayName)
        })

    suspend fun heartbeat(partyId: String, displayName: String): PartySnapshot =
        call("watch_party_heartbeat", buildJsonObject {
            put("p_party_id", partyId)
            put("p_display_name", displayName)
        })

    suspend fun updatePlayback(
        partyId: String,
        videoId: String,
        title: String,
        author: String,
        thumbnail: String,
        durationMs: Long,
        positionMs: Long,
        paused: Boolean,
        rate: Float,
    ): PartySnapshot = call("watch_party_update_playback", buildJsonObject {
        put("p_party_id", partyId)
        put("p_video_id", videoId)
        put("p_title", title)
        put("p_author", author)
        put("p_thumbnail", thumbnail)
        put("p_duration_ms", durationMs)
        put("p_position_ms", positionMs)
        put("p_paused", paused)
        put("p_rate", rate)
    })

    suspend fun leave(partyId: String): PartySnapshot =
        call("watch_party_leave", buildJsonObject { put("p_party_id", partyId) })

    suspend fun end(partyId: String): PartySnapshot =
        call("watch_party_end", buildJsonObject { put("p_party_id", partyId) })

    private suspend fun call(name: String, parameters: kotlinx.serialization.json.JsonObject): PartySnapshot {
        val body = PartySupabase.client().postgrest.rpc(name, parameters).data
        val snapshot = json.decodeFromString<PartySnapshot>(body)
        snapshot.error?.let { throw PartyException(it) }
        return snapshot
    }
}
