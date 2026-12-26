package com.nuvioyt.app.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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

    @Test
    fun isFeedCacheStaleRespectsFreshnessWindow() {
        val now = 10_000_000L
        val items = listOf(video("v1", "Video One"))

        assertTrue(TasteStore.isFeedCacheStale(null, nowMs = now))
        assertTrue(TasteStore.isFeedCacheStale(TasteStore.FeedData(cachedAtMs = now), nowMs = now))
        assertTrue(TasteStore.isFeedCacheStale(TasteStore.FeedData(forYou = items, cachedAtMs = 0L), nowMs = now))

        val fresh = TasteStore.FeedData(forYou = items, cachedAtMs = now - 10L * 60L * 1000L)
        assertFalse(TasteStore.isFeedCacheStale(fresh, nowMs = now))

        val atBoundary = TasteStore.FeedData(forYou = items, cachedAtMs = now - TasteStore.HOME_CACHE_FRESH_MS)
        assertTrue(TasteStore.isFeedCacheStale(atBoundary, nowMs = now))

        val stale = TasteStore.FeedData(forYou = items, cachedAtMs = now - 2L * 60L * 60L * 1000L)
        assertTrue(TasteStore.isFeedCacheStale(stale, nowMs = now))
    }

    @Test
    fun resolveStableHeroLocksHeroIdAndRespectsSquareCoverPreference() {
        val items = listOf(
            video("v1", "First Video"),
            video("v2", "Second Song"),
            video("v3", "Third Video"),
        )
        val data = TasteStore.FeedData(
            forYou = items,
            heroVideoId = "v2",
            heroSquareArtUrl = "https://lh3.googleusercontent.com/cover=w1080-h1080-l90-rj",
        )

        val withSquare = TasteStore.resolveStableHero(data, useSquareMusicHero = true)
        assertEquals("v2", withSquare?.first?.id)
        assertEquals("https://lh3.googleusercontent.com/cover=w1080-h1080-l90-rj", withSquare?.second)

        val withoutSquare = TasteStore.resolveStableHero(data, useSquareMusicHero = false)
        assertEquals("v2", withoutSquare?.first?.id)
        assertNull(withoutSquare?.second)

        val legacy = TasteStore.FeedData(forYou = items)
        val legacyHero = TasteStore.resolveStableHero(legacy, useSquareMusicHero = true)
        assertEquals("v1", legacyHero?.first?.id)
        assertNull(legacyHero?.second)

        val missingHero = TasteStore.FeedData(forYou = items, heroVideoId = "deleted", heroSquareArtUrl = "https://x")
        val missingFallback = TasteStore.resolveStableHero(missingHero, useSquareMusicHero = true)
        assertEquals("v1", missingFallback?.first?.id)
        assertNull(missingFallback?.second)
    }

    @Test
    fun feedDataJsonRoundTripPreservesChipsAndHero() {
        val json = Json { ignoreUnknownKeys = true }
        val original = TasteStore.FeedData(
            forYou = listOf(video("v1", "Song")),
            activeTab = HomeTabs.FOR_YOU,
            fromYouTubeAccount = true,
            cachedAtMs = 1_700_000_000_000L,
            homeChips = listOf(
                HomeChip(id = "all", label = "All", isAll = true),
                HomeChip(id = "music", label = "Music", continuationToken = "tok123"),
            ),
            heroVideoId = "v1",
            heroSquareArtUrl = "https://lh3.googleusercontent.com/a=w1080-h1080-l90-rj",
        )
        val decoded = json.decodeFromString<TasteStore.FeedData>(json.encodeToString(original))
        assertEquals(original, decoded)
    }

    @Test
    fun pickDiscoveryQueriesUsesPreferredTopicsWithoutPollutingLearnedScores() {
        val emptyProfile = TasteProfile()
        val picked = listOf("Cooking", "Anime", "Cars")

        val (page0, served0) = LocalTasteEngine.pickDiscoveryQueries(
            profile = emptyProfile,
            count = 2,
            pageIndex = 0,
            preferredTopics = picked,
        )
        assertEquals(listOf("Cooking", "Anime"), page0)
        assertTrue(served0.isEmpty())

        val (page1, _) = LocalTasteEngine.pickDiscoveryQueries(
            profile = emptyProfile,
            count = 2,
            pageIndex = 1,
            preferredTopics = picked,
        )
        assertEquals(listOf("Anime", "Cars"), page1)
    }
}
