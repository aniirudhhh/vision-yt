package com.nuvioyt.app.data.party

import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.rpc
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put

internal object PartyApi {
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
    }

    @Serializable
    private data class ChatHistoryResponse(
        val messages: List<PartyChatMessage> = emptyList(),
        val error: String? = null,
    )

    @Serializable
    private data class ChatMessageResponse(
        val message: PartyChatMessage? = null,
        val error: String? = null,
    )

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

    suspend fun chatHistory(partyId: String): List<PartyChatMessage> {
        val body = PartySupabase.client().postgrest.rpc(
            "watch_party_chat_history",
            buildJsonObject { put("p_party_id", partyId) },
        ).data
        val response = json.decodeFromString<ChatHistoryResponse>(body)
        response.error?.let { throw PartyException(it) }
        return response.messages
    }

    suspend fun sendChatMessage(partyId: String, body: String): PartyChatMessage {
        val responseBody = PartySupabase.client().postgrest.rpc(
            "watch_party_send_message",
            buildJsonObject {
                put("p_party_id", partyId)
                put("p_body", body)
            },
        ).data
        val response = json.decodeFromString<ChatMessageResponse>(responseBody)
        response.error?.let { throw PartyException(it) }
        return response.message ?: throw PartyException(
            "invalid_chat_response",
            "The chat service returned an empty message.",
        )
    }

    fun decodeChatMessage(payload: kotlinx.serialization.json.JsonObject): PartyChatMessage =
        json.decodeFromJsonElement(payload)

    fun encodeChatMessage(message: PartyChatMessage): kotlinx.serialization.json.JsonObject =
        json.encodeToJsonElement(PartyChatMessage.serializer(), message).jsonObject

    private suspend fun call(name: String, parameters: kotlinx.serialization.json.JsonObject): PartySnapshot {
        val body = PartySupabase.client().postgrest.rpc(name, parameters).data
        val snapshot = json.decodeFromString<PartySnapshot>(body)
        snapshot.error?.let { throw PartyException(it) }
        return snapshot
    }
}
