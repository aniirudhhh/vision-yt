package com.nuvioyt.app.data.party

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuestPlaybackCorrectionTest {
    @Test
    fun moderatePlayingDriftUsesRateCorrectionInsteadOfSeek() {
        val result = guestPlaybackCorrection(
            expectedPositionMs = 12_000L,
            currentPositionMs = 10_000L,
            hostRate = 1f,
            currentRate = 1f,
            paused = false,
            canSeek = true,
        )

        assertTrue(result is GuestPlaybackCorrection.SetRate)
        assertEquals(1.08f, (result as GuestPlaybackCorrection.SetRate).rate, 0.001f)
    }

    @Test
    fun rateCorrectionUsesHysteresisNearDeadband() {
        val alreadyAdjusting = guestPlaybackCorrection(
            expectedPositionMs = 10_500L,
            currentPositionMs = 10_000L,
            hostRate = 1f,
            currentRate = 1.05f,
            paused = false,
            canSeek = true,
        )
        val notYetAdjusting = guestPlaybackCorrection(
            expectedPositionMs = 10_500L,
            currentPositionMs = 10_000L,
            hostRate = 1f,
            currentRate = 1f,
            paused = false,
            canSeek = true,
        )

        assertTrue(alreadyAdjusting is GuestPlaybackCorrection.SetRate)
        assertTrue((alreadyAdjusting as GuestPlaybackCorrection.SetRate).rate > 1f)
        assertEquals(1f, (notYetAdjusting as GuestPlaybackCorrection.SetRate).rate, 0f)
    }

    @Test
    fun onlyLargeDriftSeeksAndCooldownDefersRepeatedSeek() {
        val seek = guestPlaybackCorrection(
            expectedPositionMs = 10_000L,
            currentPositionMs = 4_000L,
            hostRate = 1f,
            currentRate = 1f,
            paused = false,
            canSeek = true,
        )
        val deferred = guestPlaybackCorrection(
            expectedPositionMs = 10_000L,
            currentPositionMs = 4_000L,
            hostRate = 1f,
            currentRate = 1f,
            paused = false,
            canSeek = false,
        )

        assertEquals(GuestPlaybackCorrection.Seek(10_000L), seek)
        assertTrue(deferred is GuestPlaybackCorrection.SetRate)
    }
}
