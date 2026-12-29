package com.nuvioyt.app.data

import android.net.Uri

sealed interface YouTubeDeepLink {
    data class Video(val videoId: String) : YouTubeDeepLink
    data class Playlist(val playlistId: String) : YouTubeDeepLink
    data class Channel(val name: String, val url: String) : YouTubeDeepLink
}

/**
 * Parses incoming `youtube.com`, `youtu.be`, and `music.youtube.com` URLs from
 * direct app links (`ACTION_VIEW`) or shared plain text (`ACTION_SEND`).
 */
object YouTubeLinkParser {
    private val URL_RE = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
    private val VIDEO_ID_RE = Regex("""^[A-Za-z0-9_-]{11}$""")

    fun parseFromText(raw: String?): YouTubeDeepLink? {
        if (raw.isNullOrBlank()) return null
        val match = URL_RE.find(raw)?.value?.trimEnd('.', ',', ')', ']', '"', '\'') ?: raw.trim()
        return parseUrl(match)
    }

    fun parseUrl(urlString: String?): YouTubeDeepLink? {
        if (urlString.isNullOrBlank()) return null
        val uri = runCatching { Uri.parse(urlString.trim()) }.getOrNull() ?: return null
        return parseUri(uri)
    }

    fun parseUri(uri: Uri?): YouTubeDeepLink? {
        if (uri == null) return null
        val host = uri.host?.lowercase().orEmpty().removePrefix("www.").removePrefix("m.")
        val segments = uri.pathSegments.orEmpty()

        // Short youtu.be/<videoId> links
        if (host == "youtu.be") {
            val id = segments.firstOrNull()?.takeIf { VIDEO_ID_RE.matches(it) } ?: return null
            return YouTubeDeepLink.Video(id)
        }

        if (host != "youtube.com" && host != "music.youtube.com") return null

        // Direct /watch?v=... (prefer video when both v= and list= are present, matching YouTube)
        uri.getQueryParameter("v")?.takeIf { VIDEO_ID_RE.matches(it) }?.let {
            return YouTubeDeepLink.Video(it)
        }

        val first = segments.firstOrNull().orEmpty()

        // /shorts/<id>, /live/<id>, /embed/<id>
        if (first == "shorts" || first == "live" || first == "embed") {
            val id = segments.getOrNull(1)?.takeIf { VIDEO_ID_RE.matches(it) } ?: return null
            return YouTubeDeepLink.Video(id)
        }

        // /playlist?list=...
        if (first == "playlist") {
            val listId = uri.getQueryParameter("list")?.takeIf { it.isNotBlank() } ?: return null
            return YouTubeDeepLink.Playlist(listId)
        }

        // /channel/UC..., /@handle, /c/..., /user/...
        if (first == "channel") {
            val channelId = segments.getOrNull(1)?.takeIf { it.startsWith("UC") } ?: return null
            return YouTubeDeepLink.Channel(
                name = "Channel",
                url = "https://www.youtube.com/channel/$channelId",
            )
        }
        if (first.startsWith("@") && first.length > 1) {
            return YouTubeDeepLink.Channel(
                name = first,
                url = "https://www.youtube.com/$first",
            )
        }
        if ((first == "c" || first == "user") && segments.getOrNull(1)?.isNotBlank() == true) {
            val slug = segments[1]
            return YouTubeDeepLink.Channel(
                name = slug,
                url = "https://www.youtube.com/$first/$slug",
            )
        }

        return null
    }
}
