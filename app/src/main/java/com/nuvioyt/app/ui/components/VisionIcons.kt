package com.nuvioyt.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.Ban
import com.composables.icons.lucide.Bookmark
import com.composables.icons.lucide.Captions
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.CircleUser
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Database
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.EllipsisVertical
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.Gauge
import com.composables.icons.lucide.Hand
import com.composables.icons.lucide.Heart
import com.composables.icons.lucide.House
import com.composables.icons.lucide.Info
import com.composables.icons.lucide.Layers
import com.composables.icons.lucide.Library
import com.composables.icons.lucide.List
import com.composables.icons.lucide.ListEnd
import com.composables.icons.lucide.ListPlus
import com.composables.icons.lucide.ListStart
import com.composables.icons.lucide.ListVideo
import com.composables.icons.lucide.LockKeyhole
import com.composables.icons.lucide.LockKeyholeOpen
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Maximize
import com.composables.icons.lucide.MessageSquare
import com.composables.icons.lucide.Mic
import com.composables.icons.lucide.Minimize
import com.composables.icons.lucide.Palette
import com.composables.icons.lucide.Pause
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Ratio
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Repeat
import com.composables.icons.lucide.Repeat1
import com.composables.icons.lucide.RotateCcw
import com.composables.icons.lucide.RotateCw
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.SearchX
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Share2
import com.composables.icons.lucide.Shuffle
import com.composables.icons.lucide.SkipBack
import com.composables.icons.lucide.SkipForward
import com.composables.icons.lucide.SlidersHorizontal
import com.composables.icons.lucide.ThumbsDown
import com.composables.icons.lucide.ThumbsUp
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.User
import com.composables.icons.lucide.UserX
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.Volume2
import com.composables.icons.lucide.VolumeX
import com.composables.icons.lucide.WifiOff
import com.composables.icons.lucide.X

/**
 * Centralized Lucide icon registry for VISION.
 * All UI icons come statically from `com.composables:icons-lucide-cmp:2.2.1`
 * (24dp default, 2.0 rounded stroke caps/joins, zero runtime SVG parsing).
 * Active filled variants (`ThumbUpFilled`, `ThumbDownFilled`) provide genuine
 * filled states where Lucide is stroke-only.
 */
object VisionIcons {
    val Home: ImageVector get() = Lucide.House
    val Search: ImageVector get() = Lucide.Search
    val Mic: ImageVector get() = Lucide.Mic
    val Library: ImageVector get() = Lucide.Library
    val Profile: ImageVector get() = Lucide.User
    val Account: ImageVector get() = Lucide.CircleUser
    val Settings: ImageVector get() = Lucide.Settings
    val Refresh: ImageVector get() = Lucide.RefreshCw
    val Reload: ImageVector get() = Lucide.RotateCw

    val ArrowBack: ImageVector get() = Lucide.ChevronLeft
    val ChevronRight: ImageVector get() = Lucide.ChevronRight
    val ChevronDown: ImageVector get() = Lucide.ChevronDown
    val Close: ImageVector get() = Lucide.X
    val Check: ImageVector get() = Lucide.Check

    val Play: ImageVector get() = Lucide.Play
    val Pause: ImageVector get() = Lucide.Pause
    val Next: ImageVector get() = Lucide.SkipForward
    val Previous: ImageVector get() = Lucide.SkipBack
    val Edit: ImageVector get() = Lucide.Pencil
    val Replay10: ImageVector get() = Lucide.RotateCcw
    val Forward10: ImageVector get() = Lucide.RotateCw
    val Quality: ImageVector get() = Lucide.SlidersHorizontal
    val Speed: ImageVector get() = Lucide.Gauge
    val AspectRatio: ImageVector get() = Lucide.Ratio
    val Fullscreen: ImageVector get() = Lucide.Maximize
    val FullscreenExit: ImageVector get() = Lucide.Minimize
    val Lock: ImageVector get() = Lucide.LockKeyhole
    val Unlock: ImageVector get() = Lucide.LockKeyholeOpen
    val Playlist: ImageVector get() = Lucide.ListVideo
    val Lyrics: ImageVector get() = Lucide.Captions
    val Comments: ImageVector get() = Lucide.MessageSquare
    val WatchParty: ImageVector get() = Lucide.Users

    val ThumbUp: ImageVector get() = Lucide.ThumbsUp
    val ThumbDown: ImageVector get() = Lucide.ThumbsDown
    val ThumbUpFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "ThumbUpFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(2f, 20f)
                horizontalLineTo(5f)
                verticalLineTo(10f)
                horizontalLineTo(2f)
                verticalLineTo(20f)
                close()
                moveTo(22f, 11f)
                curveTo(22f, 9.9f, 21.1f, 9f, 20f, 9f)
                horizontalLineTo(13.69f)
                lineTo(14.64f, 4.43f)
                lineTo(14.67f, 4.11f)
                curveTo(14.67f, 3.7f, 14.5f, 3.32f, 14.23f, 3.05f)
                lineTo(13.17f, 2f)
                lineTo(6.59f, 8.59f)
                curveTo(6.22f, 8.95f, 6f, 9.45f, 6f, 10f)
                verticalLineTo(19f)
                curveTo(6f, 20.1f, 6.9f, 21f, 8f, 21f)
                horizontalLineTo(17f)
                curveTo(17.83f, 21f, 18.54f, 20.5f, 18.84f, 19.78f)
                lineTo(21.86f, 12.73f)
                curveTo(21.95f, 12.5f, 22f, 12.26f, 22f, 12f)
                verticalLineTo(11f)
                close()
            }
        }.build()
    }
    val ThumbDownFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "ThumbDownFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(22f, 4f)
                horizontalLineTo(19f)
                verticalLineTo(14f)
                horizontalLineTo(22f)
                verticalLineTo(4f)
                close()
                moveTo(2f, 13f)
                curveTo(2f, 14.1f, 2.9f, 15f, 4f, 15f)
                horizontalLineTo(10.31f)
                lineTo(9.36f, 19.57f)
                lineTo(9.33f, 19.89f)
                curveTo(9.33f, 20.3f, 9.5f, 20.68f, 9.77f, 20.95f)
                lineTo(10.83f, 22f)
                lineTo(17.41f, 15.41f)
                curveTo(17.78f, 15.05f, 18f, 14.55f, 18f, 14f)
                verticalLineTo(5f)
                curveTo(18f, 3.9f, 17.1f, 3f, 16f, 3f)
                horizontalLineTo(7f)
                curveTo(6.17f, 3f, 5.46f, 3.5f, 5.16f, 4.22f)
                lineTo(2.14f, 11.27f)
                curveTo(2.05f, 11.5f, 2f, 11.74f, 2f, 12f)
                verticalLineTo(13f)
                close()
            }
        }.build()
    }
    val Heart: ImageVector get() = Lucide.Heart
    val Share: ImageVector get() = Lucide.Share2

    val Palette: ImageVector get() = Lucide.Palette
    val Feed: ImageVector get() = Lucide.Layers
    val Touch: ImageVector get() = Lucide.Hand
    val Storage: ImageVector get() = Lucide.Database
    val Info: ImageVector get() = Lucide.Info
    val History: ImageVector get() = Lucide.Clock
    val SearchOff: ImageVector get() = Lucide.SearchX
    val Download: ImageVector get() = Lucide.Download
    val ExternalLink: ImageVector get() = Lucide.ExternalLink
    val WifiOff: ImageVector get() = Lucide.WifiOff
    val MoreVertical: ImageVector get() = Lucide.EllipsisVertical
    val PlayNext: ImageVector get() = Lucide.ListStart
    val PlayLast: ImageVector get() = Lucide.ListEnd
    val Bookmark: ImageVector get() = Lucide.Bookmark
    val PlaylistAdd: ImageVector get() = Lucide.ListPlus
    val Plus: ImageVector get() = Lucide.Plus
    val Shuffle: ImageVector get() = Lucide.Shuffle
    val Repeat: ImageVector get() = Lucide.Repeat
    val RepeatOne: ImageVector get() = Lucide.Repeat1
    val ArrowUp: ImageVector get() = Lucide.ChevronUp
    val Delete: ImageVector get() = Lucide.Trash2
    val NotInterested: ImageVector get() = Lucide.Ban
    val BlockChannel: ImageVector get() = Lucide.UserX
    val Chapters: ImageVector get() = Lucide.List
    val VolumeOn: ImageVector get() = Lucide.Volume2
    val VolumeOff: ImageVector get() = Lucide.VolumeX
}
