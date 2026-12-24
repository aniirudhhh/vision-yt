package com.nuvioyt.app.data

import kotlinx.serialization.Serializable

@Serializable
data class VideoItem(
    val id: String,
    val title: String,
    val author: String,
    val thumbnail: String,
    val uploaderAvatar: String = "",
    val uploaderUrl: String = "",
    val views: Long = -1L,
    val durationSec: Long = 0L,
    val uploadedText: String = "",
    val isLive: Boolean = false,
)

@Serializable
data class SubscribedChannel(
    val url: String,
    val name: String,
    val avatar: String = "",
    val subscriberCount: Long = -1L,
    val verified: Boolean = false,
    val subscribedAtMs: Long = 0L,
)

data class ChannelPlaylistItem(
    val url: String,
    val name: String,
    val thumbnail: String,
    val streamCount: Long = -1L,
)

data class ChannelNavRequest(
    val name: String,
    val url: String = "",
    val avatar: String = "",
)

enum class SearchFilter(val label: String, val contentFilter: String) {
    ALL("All", "all"),
    VIDEOS("Videos", "videos"),
    CHANNELS("Channels", "channels"),
    PLAYLISTS("Playlists", "playlists"),
}

sealed interface SearchResultItem {
    val key: String

    data class Video(val video: VideoItem) : SearchResultItem {
        override val key: String = "video:${video.id}"
    }

    data class Channel(
        val url: String,
        val name: String,
        val avatar: String = "",
        val description: String = "",
        val subscriberCount: Long = -1L,
        val streamCount: Long = -1L,
        val verified: Boolean = false,
    ) : SearchResultItem {
        override val key: String = "channel:$url"
    }

    data class Playlist(
        val playlist: ChannelPlaylistItem,
        val uploaderName: String = "",
        val uploaderVerified: Boolean = false,
    ) : SearchResultItem {
        override val key: String = "playlist:${playlist.url}"
    }
}

data class DashSegmentInfo(
    val url: String,
    val itag: Int,
    val mimeType: String,
    val codec: String,
    val bitrate: Int,
    val initStart: Int,
    val initEnd: Int,
    val indexStart: Int,
    val indexEnd: Int,
    val width: Int = 0,
    val height: Int = 0,
    val fps: Int = 0,
    val sampleRate: Int = 44100,
) {
    val hasValidRanges: Boolean
        get() = initEnd > initStart && indexEnd > indexStart && initStart >= 0 && indexStart >= 0
}

data class QualityOption(
    val label: String,       // e.g. "2160p", "1080p", "720p"
    val height: Int,
    val videoUrl: String,
    val audioUrl: String?,   // null if progressive muxed stream
    val isAdaptive: Boolean,
    val codecHint: String = "",
    val videoDash: DashSegmentInfo? = null,
    val audioDash: DashSegmentInfo? = null,
)

data class StreamBundle(
    val videoId: String,
    val title: String,
    val author: String,
    val thumbnail: String,
    val views: Long,
    val durationSec: Long,
    val description: String,
    val isLive: Boolean,
    val hlsUrl: String?,
    val qualities: List<QualityOption>,
    val related: List<VideoItem>,
    val uploaderUrl: String = "",
    val uploaderAvatar: String = "",
    val uploaderVerified: Boolean = false,
    val uploaderSubscribers: Long = -1L,
    val sourceClient: String = "",
    val extractedAtMs: Long = System.currentTimeMillis(),
)

fun formatSubscribers(count: Long): String {
    if (count < 0) return ""
    return when {
        count >= 1_000_000 -> String.format("%.2fM subscribers", count / 1_000_000.0).replace(".00M", "M")
        count >= 1_000 -> String.format("%.1fK subscribers", count / 1_000.0).replace(".0K", "K")
        else -> "$count subscribers"
    }
}

fun formatViews(views: Long): String {
    if (views < 0) return ""
    return when {
        views >= 1_000_000_000 -> String.format("%.1fB views", views / 1_000_000_000.0).replace(".0B", "B")
        views >= 1_000_000 -> String.format("%.1fM views", views / 1_000_000.0).replace(".0M", "M")
        views >= 1_000 -> String.format("%.1fK views", views / 1_000.0).replace(".0K", "K")
        else -> "$views views"
    }
}

fun formatDuration(seconds: Long): String {
    if (seconds <= 0L) return "LIVE"
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%d:%02d", m, s)
}

fun extractVideoId(url: String?): String {
    if (url.isNullOrBlank()) return ""
    val vMatch = Regex("""[?&]v=([A-Za-z0-9_-]{11})""").find(url)
    if (vMatch != null) return vMatch.groupValues[1]
    val shortMatch = Regex("""youtu\.be/([A-Za-z0-9_-]{11})""").find(url)
    if (shortMatch != null) return shortMatch.groupValues[1]
    val shortsMatch = Regex("""/shorts/([A-Za-z0-9_-]{11})""").find(url)
    if (shortsMatch != null) return shortsMatch.groupValues[1]
    return url.substringAfterLast("/").take(11)
}
