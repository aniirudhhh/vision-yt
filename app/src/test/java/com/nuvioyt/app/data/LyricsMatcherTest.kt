package com.nuvioyt.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsMatcherTest {

    @Test
    fun parsesBollywoodDashTitleWithLabelChannel() {
        val title = "Arijit Singh - Mareez - E - Ishq | ZiD | Mannara Chopra | Karanvir"
        val author = "SonyMusicIndiaVEVO"
        val plan = LyricsClient.buildQueryPlan(title, author)

        assertTrue(plan.structuredPairs.any { (t, a) ->
            t.equals("Mareez - E - Ishq", ignoreCase = true) && a.equals("Arijit Singh", ignoreCase = true)
        })

        val right = LyricsCandidate(
            trackName = "Mareez-E-Ishq",
            artistName = "Arijit Singh",
            durationSec = 210.0,
            syncedLyrics = "[00:05.00]Test line",
            plainLyrics = "Test line",
        )
        val wrongMovieSong = LyricsCandidate(
            trackName = "Saanson Ko",
            artistName = "Arijit Singh",
            durationSec = 210.0,
            syncedLyrics = "[00:05.00]Wrong line",
            plainLyrics = "Wrong line",
        )

        val pick = LyricsClient.pickBestCandidate(title, author, 210L, plan, listOf(wrongMovieSong, right))
        assertNotNull(pick)
        assertEquals("Mareez-E-Ishq", pick!!.first.trackName)
    }

    @Test
    fun skipsLeadingLyricalNoiseSegment() {
        val title = "Lyrical | Tum Ho Toh Song | Saiyaara | Ahaan, Aneet | Vishal Mishra"
        val author = "YRF"
        val plan = LyricsClient.buildQueryPlan(title, author)

        assertEquals("Tum Ho Toh", plan.primaryTrack)
        assertTrue(plan.artistHints.any { it.equals("Vishal Mishra", ignoreCase = true) })
    }

    @Test
    fun rejectsUnrelatedLyricsOnTechReview() {
        val title = "I Bought 13 Gadgets to Make Winter Easier"
        val author = "GyanTherapy"
        val plan = LyricsClient.buildQueryPlan(title, author)

        val bogus = LyricsCandidate(
            trackName = "Winter",
            artistName = "Random Artist",
            durationSec = 215.0,
            syncedLyrics = "[00:01.00]Fake lyrics",
            plainLyrics = "Fake lyrics",
        )

        val pick = LyricsClient.pickBestCandidate(title, author, 738L, plan, listOf(bogus))
        assertNull(pick)
    }

    @Test
    fun allowsMusicVideoIntroDurationForExactArtistAndTrack() {
        val title = "The Weeknd - Blinding Lights (Official Video)"
        val author = "The Weeknd"
        val plan = LyricsClient.buildQueryPlan(title, author)

        val albumTrack = LyricsCandidate(
            trackName = "Blinding Lights",
            artistName = "The Weeknd",
            durationSec = 200.0,
            syncedLyrics = "[00:10.00]I've been tryna call",
            plainLyrics = "I've been tryna call",
        )

        val pick = LyricsClient.pickBestCandidate(title, author, 262L, plan, listOf(albumTrack))
        assertNotNull(pick)
        assertEquals("Blinding Lights", pick!!.first.trackName)
    }

    @Test
    fun prefersStudioOverKaraokeAndRemixForStudioTitle() {
        val title = "Chahun Main Ya Naa 8K Full Video Song | Aashiqui 2 | Arijit Singh"
        val author = "T-Series"
        val plan = LyricsClient.buildQueryPlan(title, author)

        val remix = LyricsCandidate(
            trackName = "Chahun Main Ya Naa (Remix)",
            artistName = "Arijit Singh",
            durationSec = 240.0,
            syncedLyrics = "[00:02.00]Remix",
            plainLyrics = "Remix",
        )
        val studio = LyricsCandidate(
            trackName = "Chahun Main Ya Naa",
            artistName = "Arijit Singh, Palak Muchhal",
            durationSec = 240.0,
            syncedLyrics = "",
            plainLyrics = "Studio plain lyrics",
        )

        val pick = LyricsClient.pickBestCandidate(title, author, 240L, plan, listOf(remix, studio))
        assertNotNull(pick)
        assertEquals("Chahun Main Ya Naa", pick!!.first.trackName)
    }

    @Test
    fun rejectsWildlyDifferentDurationOnNonExactMatch() {
        val title = "Night Drive Chill Mix | Late Night Vibes"
        val author = "Some Channel"
        val plan = LyricsClient.buildQueryPlan(title, author)

        val wrongSong = LyricsCandidate(
            trackName = "Night Drive",
            artistName = "Synthwave Guy",
            durationSec = 190.0,
            syncedLyrics = "[00:01.00]Wrong",
            plainLyrics = "Wrong",
        )

        val pick = LyricsClient.pickBestCandidate(title, author, 3600L, plan, listOf(wrongSong))
        assertNull(pick)
    }

    @Test
    fun parsesMultiTimestampLrcAndOffsetAndSkipsMetadata() {
        val lrc = """
            [ar:The Weeknd]
            [ti:Blinding Lights]
            [offset:500]
            [00:10.00][01:20.50]I'm blinded by the lights
            [00:15.25]No, I can't sleep
        """.trimIndent()

        val parsed = LyricsClient.parseLrc(lrc)
        assertEquals(3, parsed.size)
        assertEquals(10_500L, parsed[0].timeMs)
        assertEquals("I'm blinded by the lights", parsed[0].text)
        assertEquals(15_750L, parsed[1].timeMs)
        assertEquals(81_000L, parsed[2].timeMs)
        assertEquals("I'm blinded by the lights", parsed[2].text)
    }
}
