package com.nuvioyt.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType

class YouTubeEngineSearchTest {

    private fun videoItem(id: String, title: String = "Video $id") =
        StreamInfoItem(0, "https://www.youtube.com/watch?v=$id", title, StreamType.VIDEO_STREAM).apply {
            uploaderName = "Creator"
            uploaderUrl = "https://www.youtube.com/@creator"
            viewCount = 42_000L
            duration = 185L
            thumbnails = listOf(Image("https://i.ytimg.com/vi/$id/hqdefault.jpg", 480, 360, Image.ResolutionLevel.MEDIUM))
        }

    private fun channelItem(url: String, name: String) =
        ChannelInfoItem(0, url, name).apply {
            description = "Official channel"
            subscriberCount = 1_200_000L
            streamCount = 340L
            isVerified = true
            thumbnails = listOf(
                Image("https://example.com/small.jpg", 88, 88, Image.ResolutionLevel.LOW),
                Image("https://example.com/large.jpg", 240, 240, Image.ResolutionLevel.HIGH),
            )
        }

    private fun playlistItem(url: String, name: String) =
        PlaylistInfoItem(0, url, name).apply {
            uploaderName = "Curator"
            isUploaderVerified = true
            streamCount = 24L
            thumbnails = listOf(Image("https://example.com/pl.jpg", 480, 360, Image.ResolutionLevel.MEDIUM))
        }

    @Test
    fun allFilterPreservesInterleavedProviderOrderAndMapsFields() {
        val raw = listOf(
            videoItem("vid00000001", "First video"),
            channelItem("https://www.youtube.com/@vision", "VISION"),
            playlistItem("https://www.youtube.com/playlist?list=PL123", "Best Hits"),
            videoItem("vid00000002", "Second video"),
        )

        val mapped = YouTubeEngine.mapSearchItems(raw, SearchFilter.ALL)

        assertEquals(
            listOf(
                "video:vid00000001",
                "channel:https://www.youtube.com/@vision",
                "playlist:https://www.youtube.com/playlist?list=PL123",
                "video:vid00000002",
            ),
            mapped.map { it.key },
        )

        val channel = mapped[1] as SearchResultItem.Channel
        assertEquals("VISION", channel.name)
        assertEquals("https://example.com/large.jpg", channel.avatar)
        assertEquals("Official channel", channel.description)
        assertEquals(1_200_000L, channel.subscriberCount)
        assertEquals(340L, channel.streamCount)
        assertTrue(channel.verified)

        val playlist = mapped[2] as SearchResultItem.Playlist
        assertEquals("Best Hits", playlist.playlist.name)
        assertEquals(24L, playlist.playlist.streamCount)
        assertEquals("Curator", playlist.uploaderName)
        assertTrue(playlist.uploaderVerified)
    }

    @Test
    fun specificFiltersReturnOnlyMatchingTypesFromMixedProviderItems() {
        val raw = listOf(
            videoItem("vid00000001"),
            channelItem("https://www.youtube.com/@one", "One"),
            playlistItem("https://www.youtube.com/playlist?list=PL1", "Mix"),
        )

        assertEquals(
            listOf("video:vid00000001"),
            YouTubeEngine.mapSearchItems(raw, SearchFilter.VIDEOS).map { it.key },
        )
        assertEquals(
            listOf("channel:https://www.youtube.com/@one"),
            YouTubeEngine.mapSearchItems(raw, SearchFilter.CHANNELS).map { it.key },
        )
        assertEquals(
            listOf("playlist:https://www.youtube.com/playlist?list=PL1"),
            YouTubeEngine.mapSearchItems(raw, SearchFilter.PLAYLISTS).map { it.key },
        )
    }

    @Test
    fun deduplicatesItemsAndSkipsBlankChannelOrPlaylistEntries() {
        val raw = listOf(
            channelItem("", "Missing URL"),
            channelItem("https://www.youtube.com/@blank", ""),
            playlistItem("", "Missing Playlist URL"),
            playlistItem("https://www.youtube.com/playlist?list=PL0", ""),
            videoItem("vid00000001", "First"),
            videoItem("vid00000001", "Duplicate"),
            channelItem("https://www.youtube.com/@dup", "First Channel"),
            channelItem("https://www.youtube.com/@dup", "Duplicate Channel"),
            playlistItem("https://www.youtube.com/playlist?list=PL9", "First Playlist"),
            playlistItem("https://www.youtube.com/playlist?list=PL9", "Duplicate Playlist"),
        )

        val mapped = YouTubeEngine.mapSearchItems(raw, SearchFilter.ALL)

        assertEquals(
            listOf(
                "video:vid00000001",
                "channel:https://www.youtube.com/@dup",
                "playlist:https://www.youtube.com/playlist?list=PL9",
            ),
            mapped.map { it.key },
        )
        assertEquals("First", (mapped[0] as SearchResultItem.Video).video.title)
        assertEquals("First Channel", (mapped[1] as SearchResultItem.Channel).name)
        assertEquals("First Playlist", (mapped[2] as SearchResultItem.Playlist).playlist.name)
    }

    @Test
    fun searchFilterContentFiltersMatchNewPipeConstants() {
        assertEquals(YoutubeSearchQueryHandlerFactory.ALL, SearchFilter.ALL.contentFilter)
        assertEquals(YoutubeSearchQueryHandlerFactory.VIDEOS, SearchFilter.VIDEOS.contentFilter)
        assertEquals(YoutubeSearchQueryHandlerFactory.CHANNELS, SearchFilter.CHANNELS.contentFilter)
        assertEquals(YoutubeSearchQueryHandlerFactory.PLAYLISTS, SearchFilter.PLAYLISTS.contentFilter)
    }

    @Test
    fun mergeSearchResultsAppendsNewItemsWithoutDuplicatesInOrder() {
        val page1 = YouTubeEngine.mapSearchItems(
            listOf(
                channelItem("https://www.youtube.com/@one", "One"),
                videoItem("vid00000001", "First"),
            ),
            SearchFilter.ALL,
        )
        val page2 = YouTubeEngine.mapSearchItems(
            listOf(
                videoItem("vid00000001", "Duplicate"),
                playlistItem("https://www.youtube.com/playlist?list=PL2", "Playlist Two"),
                videoItem("vid00000002", "Second"),
            ),
            SearchFilter.ALL,
        )

        val merged = YouTubeEngine.mergeSearchResults(page1, page2)

        assertEquals(
            listOf(
                "channel:https://www.youtube.com/@one",
                "video:vid00000001",
                "playlist:https://www.youtube.com/playlist?list=PL2",
                "video:vid00000002",
            ),
            merged.map { it.key },
        )
        assertEquals("First", (merged[1] as SearchResultItem.Video).video.title)
    }

    @Test
    fun mergeSearchSuggestionsPrioritizesRecentMatchesAndDeduplicates() {
        val merged = YouTubeEngine.mergeSearchSuggestions(
            query = "ari",
            recentSearches = listOf("Arijit Singh", "Tech Review", "Arijit live"),
            remoteSuggestions = listOf("arijit singh", "arijit singh songs", "ariana grande", "  "),
            maxRecent = 3,
            limit = 4,
        )

        assertEquals(
            listOf(
                YouTubeEngine.SearchSuggestion("Arijit Singh", isRecent = true),
                YouTubeEngine.SearchSuggestion("Arijit live", isRecent = true),
                YouTubeEngine.SearchSuggestion("arijit singh songs", isRecent = false),
                YouTubeEngine.SearchSuggestion("ariana grande", isRecent = false),
            ),
            merged,
        )
    }

    @Test
    fun mergeSearchSuggestionsReturnsEmptyForBlankQuery() {
        assertTrue(
            YouTubeEngine.mergeSearchSuggestions(
                query = "   ",
                recentSearches = listOf("Music"),
                remoteSuggestions = listOf("Music videos"),
            ).isEmpty(),
        )
    }
}
