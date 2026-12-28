package com.nuvioyt.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PublicDownloadExporterTest {

    @Test
    fun `sanitizes illegal filename characters and appends quality`() {
        val name = PublicDownloadExporter.sanitizeDownloadFileName(
            title = "My Video: Part 1 / Best?* \"Ever\"",
            qualityLabel = "1080p",
            extension = "mp4",
        )
        assertEquals("My Video Part 1 Best Ever (1080p).mp4", name)
    }

    @Test
    fun `handles blank title and dotted extension cleanly`() {
        val name = PublicDownloadExporter.sanitizeDownloadFileName(
            title = "   /:*   ",
            qualityLabel = "Audio",
            extension = ".m4a",
        )
        assertEquals("VISION_video (Audio).m4a", name)
    }
}
