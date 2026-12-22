package com.nuvioyt.app

import com.nuvioyt.app.data.AppSettings
import com.nuvioyt.app.data.AutoplayMode
import com.nuvioyt.app.data.AutoplaySound
import com.nuvioyt.app.data.NetworkMonitor
import com.nuvioyt.app.data.NetworkType
import com.nuvioyt.app.player.FeedAutoplayPolicy
import com.nuvioyt.app.player.VisibleFeedCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedAutoplayTest {

    @Test
    fun defaultsAreWifiOnlyAndMuted() {
        val defaults = AppSettings()
        assertEquals(AutoplayMode.WIFI_ONLY, defaults.autoplayMode)
        assertEquals(AutoplaySound.MUTED, defaults.autoplaySound)
    }

    @Test
    fun soundPreferenceRoundTripsByKey() {
        assertEquals(AutoplaySound.MUTED, AutoplaySound.fromKey(AutoplaySound.MUTED.key))
        assertEquals(AutoplaySound.SOUND_ON, AutoplaySound.fromKey(AutoplaySound.SOUND_ON.key))
        assertEquals(AutoplaySound.MUTED, AutoplaySound.fromKey("unknown_key"))
    }

    @Test
    fun autoplayModeMatrixRespectsNetworkType() {
        // Offline never autoplays regardless of setting
        AutoplayMode.entries.forEach { mode ->
            assertFalse("Expected $mode to block offline", NetworkMonitor.isAutoplayAllowed(mode, NetworkType.NONE))
        }

        // Always on allows Wi-Fi, Ethernet, and Cellular
        assertTrue(NetworkMonitor.isAutoplayAllowed(AutoplayMode.ALWAYS_ON, NetworkType.WIFI))
        assertTrue(NetworkMonitor.isAutoplayAllowed(AutoplayMode.ALWAYS_ON, NetworkType.CELLULAR))
        assertTrue(NetworkMonitor.isAutoplayAllowed(AutoplayMode.ALWAYS_ON, NetworkType.ETHERNET))

        // Wi-Fi only allows Wi-Fi/Ethernet, blocks Cellular
        assertTrue(NetworkMonitor.isAutoplayAllowed(AutoplayMode.WIFI_ONLY, NetworkType.WIFI))
        assertTrue(NetworkMonitor.isAutoplayAllowed(AutoplayMode.WIFI_ONLY, NetworkType.ETHERNET))
        assertFalse(NetworkMonitor.isAutoplayAllowed(AutoplayMode.WIFI_ONLY, NetworkType.CELLULAR))

        // Mobile data only allows Cellular, blocks Wi-Fi/Ethernet
        assertTrue(NetworkMonitor.isAutoplayAllowed(AutoplayMode.MOBILE_ONLY, NetworkType.CELLULAR))
        assertFalse(NetworkMonitor.isAutoplayAllowed(AutoplayMode.MOBILE_ONLY, NetworkType.WIFI))
        assertFalse(NetworkMonitor.isAutoplayAllowed(AutoplayMode.MOBILE_ONLY, NetworkType.ETHERNET))

        // Off blocks everything
        assertFalse(NetworkMonitor.isAutoplayAllowed(AutoplayMode.OFF, NetworkType.WIFI))
        assertFalse(NetworkMonitor.isAutoplayAllowed(AutoplayMode.OFF, NetworkType.CELLULAR))
    }

    @Test
    fun canAutoplayBlocksWhenBackgroundedOrOtherScreenOrFullPlayerActive() {
        assertTrue(
            FeedAutoplayPolicy.canAutoplay(
                mode = AutoplayMode.ALWAYS_ON,
                network = NetworkType.WIFI,
                isHomeActive = true,
                isAppForeground = true,
                isFullPlayerActive = false,
            ),
        )
        assertFalse(
            FeedAutoplayPolicy.canAutoplay(
                mode = AutoplayMode.ALWAYS_ON,
                network = NetworkType.WIFI,
                isHomeActive = false,
                isAppForeground = true,
                isFullPlayerActive = false,
            ),
        )
        assertFalse(
            FeedAutoplayPolicy.canAutoplay(
                mode = AutoplayMode.ALWAYS_ON,
                network = NetworkType.WIFI,
                isHomeActive = true,
                isAppForeground = false,
                isFullPlayerActive = false,
            ),
        )
        assertFalse(
            FeedAutoplayPolicy.canAutoplay(
                mode = AutoplayMode.ALWAYS_ON,
                network = NetworkType.WIFI,
                isHomeActive = true,
                isAppForeground = true,
                isFullPlayerActive = true,
            ),
        )
    }

    @Test
    fun picksMostVisibleCardMeetingThreshold() {
        val cards = listOf(
            VisibleFeedCard(videoId = "a", topPx = -250, bottomPx = 150), // 150/400 = 37.5%
            VisibleFeedCard(videoId = "b", topPx = 160, bottomPx = 560),  // 400/400 = 100%
            VisibleFeedCard(videoId = "c", topPx = 570, bottomPx = 970),  // 330/400 = 82.5%
        )
        assertEquals("b", FeedAutoplayPolicy.pickMostVisibleVideoId(cards, viewportHeight = 900))
    }

    @Test
    fun returnsNullWhenNoCardMeetsVisibilityThresholdOrViewportEmpty() {
        val cards = listOf(
            VisibleFeedCard(videoId = "a", topPx = -280, bottomPx = 120), // 30%
            VisibleFeedCard(videoId = "b", topPx = 780, bottomPx = 1180), // 30%
        )
        assertNull(FeedAutoplayPolicy.pickMostVisibleVideoId(cards, viewportHeight = 900))
        assertNull(FeedAutoplayPolicy.pickMostVisibleVideoId(emptyList(), viewportHeight = 900))
        assertNull(FeedAutoplayPolicy.pickMostVisibleVideoId(cards, viewportHeight = 0))
    }

    @Test
    fun formatPreviewTimestampShowsLiveCountdownAndRestoresDuration() {
        // Actively playing 12s into a 3m00s (180s) video -> 2:48 remaining
        assertEquals(
            "2:48",
            FeedAutoplayPolicy.formatPreviewTimestamp(
                isPlaying = true,
                positionMs = 12_000L,
                durationMs = 180_000L,
                fallbackDurationSec = 180L,
            ),
        )
        // Stopped/paused restores static duration
        assertEquals(
            "3:00",
            FeedAutoplayPolicy.formatPreviewTimestamp(
                isPlaying = false,
                positionMs = 45_000L,
                durationMs = 180_000L,
                fallbackDurationSec = 180L,
            ),
        )
        // Reached end restores static duration
        assertEquals(
            "3:00",
            FeedAutoplayPolicy.formatPreviewTimestamp(
                isPlaying = true,
                positionMs = 180_000L,
                durationMs = 180_000L,
                fallbackDurationSec = 180L,
            ),
        )
        // Supports hour-long videos
        assertEquals(
            "1:00:00",
            FeedAutoplayPolicy.formatPreviewTimestamp(
                isPlaying = true,
                positionMs = 60_000L,
                durationMs = 3_660_000L,
                fallbackDurationSec = 3_660L,
            ),
        )
    }

    @Test
    fun autoplayAlwaysOnLabelMatchesBothNetworks() {
        assertEquals("Both Wi-Fi and mobile data", AutoplayMode.ALWAYS_ON.label)
    }
}
