package com.nuvioyt.app.player

import com.nuvioyt.app.data.DashSegmentInfo
import com.nuvioyt.app.data.NetworkType
import com.nuvioyt.app.data.QualityOption
import com.nuvioyt.app.data.YouTubeEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DashAbrTest {

    private fun dashTrack(
        itag: Int,
        height: Int,
        bitrate: Int,
        mimeType: String = "video/mp4",
        codec: String = "avc1.640028",
        validRanges: Boolean = true,
    ) = DashSegmentInfo(
        url = "https://example.googlevideo.com/videoplayback?itag=$itag&a=1&b=2",
        itag = itag,
        mimeType = mimeType,
        codec = codec,
        bitrate = bitrate,
        initStart = if (validRanges) 0 else -1,
        initEnd = if (validRanges) 700 else -1,
        indexStart = if (validRanges) 701 else -1,
        indexEnd = if (validRanges) 1400 else -1,
        width = height * 16 / 9,
        height = height,
        fps = 30,
    )

    private fun opt(
        label: String,
        height: Int,
        videoDash: DashSegmentInfo,
        codecHint: String = "H.264",
    ) = QualityOption(
        label = label,
        height = height,
        videoUrl = videoDash.url,
        audioUrl = "https://example.googlevideo.com/audio",
        isAdaptive = true,
        codecHint = codecHint,
        videoDash = videoDash,
    )

    @Test
    fun effectiveAutoMaxHeightCapsMobileTo720AndPreservesWifi() {
        assertEquals(1080, effectiveAutoMaxHeight(1080, NetworkType.WIFI))
        assertEquals(1440, effectiveAutoMaxHeight(1440, NetworkType.ETHERNET))
        assertEquals(720, effectiveAutoMaxHeight(1080, NetworkType.CELLULAR))
        assertEquals(720, effectiveAutoMaxHeight(2160, NetworkType.CELLULAR))
        assertEquals(480, effectiveAutoMaxHeight(480, NetworkType.CELLULAR))
        assertEquals(720, effectiveAutoMaxHeight(1080, NetworkType.NONE))
    }

    @Test
    fun selectAbrVideoTracksEnforcesMaxHeightSingleMimeAndUniqueHeights() {
        val qualities = listOf(
            opt("1080p", 1080, dashTrack(137, 1080, 4_000_000)),
            opt("720p", 720, dashTrack(136, 720, 2_000_000)),
            opt("720p dup", 720, dashTrack(298, 720, 2_800_000)),
            opt("480p", 480, dashTrack(135, 480, 900_000)),
            opt("360p vp9", 360, dashTrack(243, 360, 400_000, mimeType = "video/webm", codec = "vp9"), codecHint = "VP9"),
            opt("240p invalid", 240, dashTrack(133, 240, 250_000, validRanges = false)),
        )

        val mobileTracks = YouTubeEngine.selectAbrVideoTracks(qualities, maxHeight = 720, preferH264 = true)
        assertEquals(listOf(720, 480), mobileTracks.map { it.height })
        assertEquals(listOf(136, 135), mobileTracks.map { it.itag })
        assertTrue(mobileTracks.all { it.mimeType == "video/mp4" })

        val wifiTracks = YouTubeEngine.selectAbrVideoTracks(qualities, maxHeight = 1080, preferH264 = true)
        assertEquals(listOf(1080, 720, 480), wifiTracks.map { it.height })
    }

    @Test
    fun buildAdaptiveDashMpdEmitsMultipleCompatibleRepresentationsAndEscapesUrls() {
        val v1080 = dashTrack(137, 1080, 4_000_000)
        val v720 = dashTrack(136, 720, 1_800_000)
        val v480Webm = dashTrack(244, 480, 700_000, mimeType = "video/webm", codec = "vp9")
        val audio = DashSegmentInfo(
            url = "https://example.googlevideo.com/audio?x=1&y=2",
            itag = 140,
            mimeType = "audio/mp4",
            codec = "mp4a.40.2",
            bitrate = 128_000,
            initStart = 0,
            initEnd = 600,
            indexStart = 601,
            indexEnd = 1200,
        )

        val xml = YouTubeEngine.buildAdaptiveDashMpd(120L, listOf(v1080, v720, v480Webm), audio)
        assertTrue(xml.contains("""<Representation id="137""""))
        assertTrue(xml.contains("""<Representation id="136""""))
        // Incompatible mimeType representation must be excluded from video/mp4 AdaptationSet
        assertTrue(!xml.contains("""<Representation id="244""""))
        assertTrue(xml.contains("&amp;b=2"))
        assertTrue(xml.contains("&amp;y=2"))
    }
}
