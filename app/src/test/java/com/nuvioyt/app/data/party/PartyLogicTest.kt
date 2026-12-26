package com.nuvioyt.app.data.party

import com.nuvioyt.app.data.VideoItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PartyLogicTest {

    private fun room(
        id: String = "room-1",
        seq: Long = 1L,
        paused: Boolean = false,
        positionMs: Long = 10_000L,
        rate: Float = 1f,
        stateAtMs: Long = 100_000L,
    ) = PartyRoom(
        id = id,
        code = "AB23CD",
        hostUserId = "host-1",
        videoId = "dQw4w9WgXcQ",
        title = "Sample Video",
        author = "Creator",
        thumbnail = "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
        durationMs = 180_000L,
        seq = seq,
        paused = paused,
        positionMs = positionMs,
        rate = rate,
        stateAtMs = stateAtMs,
    )

    private fun message(id: String, createdAtMs: Long, partyId: String = "room-1") = PartyChatMessage(
        id = id,
        partyId = partyId,
        memberId = "m1",
        displayName = "Alice",
        body = "msg-$id",
        createdAtMs = createdAtMs,
    )

    @Test
    fun normalizePartyRoomCodeStripsAmbiguousCharsAndCapsLength() {
        assertEquals("AB23CD", normalizePartyRoomCode("a0b1i2o3cd99"))
        assertEquals("XYZ923", normalizePartyRoomCode("x-y z!9_2 3"))
        assertEquals("", normalizePartyRoomCode("01IO"))
    }

    @Test(expected = PartyException::class)
    fun validatePartyNameRejectsBlank() {
        validatePartyName("   \n\t  ")
    }

    @Test
    fun validatePartyNameTrimsAndStripsControlChars() {
        assertEquals("Alex", validatePartyName("  Al\u0000ex  "))
    }

    @Test(expected = PartyException::class)
    fun validatePartyNameRejectsTooLong() {
        validatePartyName("A".repeat(25))
    }

    @Test(expected = PartyException::class)
    fun validatePartyVideoRejectsLiveStream() {
        validatePartyVideo(
            VideoItem(
                id = "dQw4w9WgXcQ",
                title = "Live",
                author = "Host",
                thumbnail = "",
                isLive = true,
            ),
        )
    }

    @Test(expected = PartyException::class)
    fun validatePartyVideoRejectsInvalidId() {
        validatePartyVideo(
            VideoItem(
                id = "short",
                title = "Bad",
                author = "Host",
                thumbnail = "",
            ),
        )
    }

    @Test
    fun validatePartyVideoAcceptsStandardYouTubeId() {
        validatePartyVideo(
            VideoItem(
                id = "dQw4w9WgXcQ",
                title = "Good",
                author = "Host",
                thumbnail = "",
            ),
        )
    }

    @Test
    fun applyPartySnapshotPreservesDisconnectedFlagAndIgnoresStaleSeq() {
        val currentRoom = room(seq = 5L, positionMs = 20_000L)
        val initial = PartyUiState(
            session = PartySession(
                room = currentRoom,
                memberId = "guest-1",
                members = listOf(PartyMember("host-1", "Host", isHost = true)),
                connected = false,
            ),
            error = "Temporary error",
        )

        val stale = PartySnapshot(party = room(seq = 4L, positionMs = 1_000L))
        assertEquals(initial, applyPartySnapshot(initial, stale))

        val otherRoom = PartySnapshot(party = room(id = "room-2", seq = 10L))
        assertEquals(initial, applyPartySnapshot(initial, otherRoom))

        val newer = PartySnapshot(
            party = room(seq = 6L, positionMs = 25_000L),
            members = listOf(
                PartyMember("host-1", "Host", isHost = true),
                PartyMember("guest-1", "Guest", isHost = false),
            ),
        )
        val updated = applyPartySnapshot(initial, newer)
        val session = updated.session!!
        assertFalse(session.connected)
        assertEquals(6L, session.room.seq)
        assertEquals(25_000L, session.room.positionMs)
        assertEquals(2, session.members.size)
        assertEquals(null, updated.error)
    }

    @Test
    fun mergePartyChatMessagesDeduplicatesSortsDeterministicallyAndCaps() {
        val existing = listOf(
            message("b", createdAtMs = 200L),
            message("a", createdAtMs = 100L),
        )
        val incoming = listOf(
            message("b", createdAtMs = 200L),
            message("c", createdAtMs = 200L),
            message("d", createdAtMs = 300L),
        )
        val merged = mergePartyChatMessages(existing, incoming)
        assertEquals(listOf("a", "b", "c", "d"), merged.map { it.id })

        val overflow = (1..120).map { idx -> message("m${idx.toString().padStart(3, '0')}", createdAtMs = idx.toLong()) }
        val capped = mergePartyChatMessages(emptyList(), overflow)
        assertEquals(100, capped.size)
        assertEquals("m021", capped.first().id)
        assertEquals("m120", capped.last().id)
    }

    @Test
    fun expectedPartyPositionMsHandlesPausedPlayingAndRate() {
        val paused = room(paused = true, positionMs = 12_000L, rate = 1.5f, stateAtMs = 100_000L)
        assertEquals(12_000L, expectedPartyPositionMs(paused, serverNowMs = 120_000L))

        val playing = room(paused = false, positionMs = 12_000L, rate = 1.5f, stateAtMs = 100_000L)
        assertEquals(18_000L, expectedPartyPositionMs(playing, serverNowMs = 104_000L))
        assertEquals(12_000L, expectedPartyPositionMs(playing, serverNowMs = 95_000L))
    }

    @Test
    fun partyErrorMessageMapsKnownAndUnknownCodes() {
        assertTrue(partyErrorMessage("party_not_found").contains("not found", ignoreCase = true))
        assertTrue(partyErrorMessage("party_full").contains("full", ignoreCase = true))
        assertTrue(partyErrorMessage("not_host").contains("host", ignoreCase = true))
        assertTrue(partyErrorMessage("rate_limited").contains("quickly", ignoreCase = true))
        assertTrue(partyErrorMessage("something_else").isNotBlank())
    }
}
