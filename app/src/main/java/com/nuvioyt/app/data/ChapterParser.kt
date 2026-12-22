package com.nuvioyt.app.data

data class VideoChapter(
    val title: String,
    val startMs: Long,
)

/**
 * Extracts YouTube chapters from a video description (e.g. `0:00 Intro`, `1:23 - Topic`,
 * `01:02:03 Finale`, or `Intro 0:00`). Requires at least 2 ascending timestamps.
 */
object ChapterParser {
    private val LEADING_TS_RE = Regex("""^[\s•·\-*]*(\d{1,2}:)?(\d{1,2}):(\d{2})\s*[-–—:|•·]?\s*(.+)$""")
    private val TRAILING_TS_RE = Regex("""^(.+?)\s*[-–—:|•·]?\s*\(?(\d{1,2}:)?(\d{1,2}):(\d{2})\)?$""")
    private val HTML_TAG_RE = Regex("<[^>]+>")

    fun parse(rawDescription: String, durationMs: Long = 0L): List<VideoChapter> {
        if (rawDescription.isBlank()) return emptyList()
        val cleaned = rawDescription
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(HTML_TAG_RE, "")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")

        val found = mutableListOf<VideoChapter>()
        for (rawLine in cleaned.lineSequence()) {
            val line = rawLine.trim()
            if (line.length < 4 || line.length > 160) continue

            val lead = LEADING_TS_RE.matchEntire(line)
            if (lead != null) {
                val h = lead.groupValues[1].removeSuffix(":").toLongOrNull() ?: 0L
                val m = lead.groupValues[2].toLongOrNull() ?: continue
                val s = lead.groupValues[3].toLongOrNull() ?: continue
                val title = lead.groupValues[4].trim().trim('-', '–', '—', ':', '|', ' ')
                if (m < 60 && s < 60 && title.isNotBlank()) {
                    val startMs = ((h * 3600L) + (m * 60L) + s) * 1000L
                    found.add(VideoChapter(title = title.take(80), startMs = startMs))
                }
                continue
            }

            val trail = TRAILING_TS_RE.matchEntire(line)
            if (trail != null) {
                val title = trail.groupValues[1].trim().trim('-', '–', '—', ':', '|', ' ')
                val h = trail.groupValues[2].removeSuffix(":").toLongOrNull() ?: 0L
                val m = trail.groupValues[3].toLongOrNull() ?: continue
                val s = trail.groupValues[4].toLongOrNull() ?: continue
                if (m < 60 && s < 60 && title.length in 2..80 && !title.contains("http", ignoreCase = true)) {
                    val startMs = ((h * 3600L) + (m * 60L) + s) * 1000L
                    found.add(VideoChapter(title = title, startMs = startMs))
                }
            }
        }

        val sorted = found
            .distinctBy { it.startMs }
            .filter { durationMs <= 0L || it.startMs < durationMs - 1_000L }
            .sortedBy { it.startMs }

        if (sorted.size < 2) return emptyList()
        if (sorted.first().startMs > 15_000L) return emptyList()
        return sorted
    }

    fun currentChapterIndex(chapters: List<VideoChapter>, positionMs: Long): Int {
        if (chapters.isEmpty()) return -1
        var idx = 0
        for (i in chapters.indices) {
            if (positionMs >= chapters[i].startMs) idx = i else break
        }
        return idx
    }
}
