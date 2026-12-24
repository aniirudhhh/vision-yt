package com.nuvioyt.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TasteStoreFeedTest {

    private fun video(id: String, title: String, author: String = "Channel", durationSec: Long = 300L, isLive: Boolean = false) =
        VideoItem(
            id = id,
            title = title,
            author = author,
            thumbnail = "https://i.ytimg.com/vi/$id/hqdefault.jpg",
            durationSec = durationSec,
            isLive = isLive,
        )

    @Test
    fun homeTabsNormalizeMapsLegacyAndUnknownTabsToForYou() {
        assertEquals(HomeTabs.FOR_YOU, HomeTabs.normalize("Bhojpuri"))
        assertEquals(HomeTabs.FOR_YOU, HomeTabs.normalize("90s Jhankar"))
        assertEquals(HomeTabs.FOR_YOU, HomeTabs.normalize("Arijit & Hindi"))
        assertEquals(HomeTabs.FOR_YOU, HomeTabs.normalize("Unknown"))
        assertEquals(HomeTabs.FOR_YOU, HomeTabs.normalize(null))
        assertEquals(HomeTabs.TRENDING, HomeTabs.normalize(HomeTabs.TRENDING))
        assertEquals(HomeTabs.MUSIC, HomeTabs.normalize(HomeTabs.MUSIC))
        assertEquals(HomeTabs.GAMING, HomeTabs.normalize(HomeTabs.GAMING))
        assertEquals(HomeTabs.PODCASTS, HomeTabs.normalize(HomeTabs.PODCASTS))
        assertEquals(HomeTabs.TECH, HomeTabs.normalize(HomeTabs.TECH))
    }

    @Test
    fun cleanCandidatesAllowsLongVideosAndFiltersShortsLiveSpamAndBlocked() {
        val raw = listOf(
            video("v1", "Deep Dive Documentary on Space", durationSec = 2_400L), // 40 min — must stay!
            video("v2", "Quick Clip #short", durationSec = 45L),                 // Short — filtered
            video("v3", "Live Stream Event", durationSec = 0L, isLive = true),   // Live — filtered
            video("v4", "2 Hour Nonstop Mashup Compilation", durationSec = 600L),// Spam — filtered
            video("v5", "Blocked Creator Video", author = "BadChan"),            // Blocked — filtered
            video("v6", "Not Interested Video"),                                 // Hidden — filtered
            video("v7", "Duplicate Title Video"),
            video("v8", "Duplicate Title Video"),                                // Dup title — filtered
            video("v9", "Tech Podcast Episode 42", durationSec = 3_600L),        // Podcast — must stay!
        )

        val cleaned = TasteStore.cleanCandidates(
            list = raw,
            notInterestedIds = setOf("v6"),
            blockedChannels = setOf("badchan"),
            skipShorts = true,
        )

        assertEquals(listOf("v1", "v7", "v9"), cleaned.map { it.id })
    }

    @Test
    fun cleanCandidatesKeepsShortsWhenSkipShortsDisabled() {
        val raw = listOf(video("s1", "Short Clip", durationSec = 30L))
        val cleaned = TasteStore.cleanCandidates(raw, skipShorts = false)
        assertEquals(listOf("s1"), cleaned.map { it.id })
    }
}
