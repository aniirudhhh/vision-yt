package com.nuvioyt.app.data.party

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PartyMember(
    val id: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("is_host") val isHost: Boolean = false,
)

@Serializable
data class PartyRoom(
    val id: String,
    val code: String,
    @SerialName("host_user_id") val hostUserId: String,
    @SerialName("video_id") val videoId: String,
    val title: String,
    val author: String,
    val thumbnail: String,
    @SerialName("duration_ms") val durationMs: Long,
    val seq: Long,
    val paused: Boolean,
    @SerialName("position_ms") val positionMs: Long,
    val rate: Float,
    @SerialName("state_at_ms") val stateAtMs: Long,
)

@Serializable
data class PartySnapshot(
    val party: PartyRoom? = null,
    val members: List<PartyMember> = emptyList(),
    @SerialName("member_id") val memberId: String? = null,
    @SerialName("server_time_ms") val serverTimeMs: Long? = null,
    val error: String? = null,
)

data class PartySession(
    val room: PartyRoom,
    val memberId: String,
    val members: List<PartyMember>,
    val connected: Boolean = false,
) {
    val isHost: Boolean
        get() = memberId == room.hostUserId
}

@Serializable
data class PartyChatMessage(
    val id: String,
    @SerialName("party_id") val partyId: String,
    @SerialName("member_id") val memberId: String,
    @SerialName("display_name") val displayName: String,
    val body: String,
    @SerialName("created_at_ms") val createdAtMs: Long,
)

data class PartyUiState(
    val session: PartySession? = null,
    val chatMessages: List<PartyChatMessage> = emptyList(),
    val loadingChatHistory: Boolean = false,
    val chatError: String? = null,
    val sendingChatMessage: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
)

class PartyException(
    val code: String,
    message: String = partyErrorMessage(code),
) : Exception(message)

internal fun partyErrorMessage(code: String?): String = when (code) {
    "party_not_found" -> "That room code was not found or has expired."
    "party_full" -> "This room is full."
    "party_ended" -> "This party has ended."
    "not_member" -> "You are no longer in this party."
    "invalid_video" -> "This video cannot be shared in a party."
    "invalid_name" -> "Enter a name between 1 and 24 characters."
    "invalid_message" -> "Messages must contain 1 to 500 characters."
    "not_host" -> "Only the host can control playback or end the party."
    "rate_limited" -> "You're sending requests too quickly. Please wait a moment and try again."
    else -> "The party request could not be completed."
}
