package com.nuvioyt.app.data

import org.junit.Assert.assertEquals
import org.junit.Test
import org.schabi.newpipe.extractor.Page

class ChannelEngineTest {

    @Test
    fun sortOptionsExposeLatestAndAvailableYouTubeSortsInOrder() {
        val pages = mapOf(
            "oldest" to Page("oldest"),
            "popular" to Page("popular"),
            "Latest" to Page("latest"),
        )

        val options = ChannelEngine.sortOptions(pages)

        assertEquals(listOf("Latest", "Popular", "Oldest"), options.map { it.label })
        assertEquals(null, options.first().page)
        assertEquals("popular", options[1].page?.url)
        assertEquals("oldest", options[2].page?.url)
    }
}
