package com.nuvioyt.app.ui.components

import androidx.compose.ui.graphics.vector.ImageVector
import me.rerere.hugeicons.HugeIcons
import me.rerere.hugeicons.stroke.ArrowDown01
import me.rerere.hugeicons.stroke.ArrowExpand02
import me.rerere.hugeicons.stroke.ArrowLeft01
import me.rerere.hugeicons.stroke.ArrowRight01
import me.rerere.hugeicons.stroke.ArrowShrink02
import me.rerere.hugeicons.stroke.ArrowUp01
import me.rerere.hugeicons.stroke.ArrowUpRight01
import me.rerere.hugeicons.stroke.AspectRatio
import me.rerere.hugeicons.stroke.Bookmark02
import me.rerere.hugeicons.stroke.BubbleChat
import me.rerere.hugeicons.stroke.Cancel01
import me.rerere.hugeicons.stroke.CancelCircle
import me.rerere.hugeicons.stroke.Clock01
import me.rerere.hugeicons.stroke.DashboardSpeed01
import me.rerere.hugeicons.stroke.Database01
import me.rerere.hugeicons.stroke.Delete02
import me.rerere.hugeicons.stroke.Download01
import me.rerere.hugeicons.stroke.Favourite
import me.rerere.hugeicons.stroke.GoBackward10Sec
import me.rerere.hugeicons.stroke.GoForward10Sec
import me.rerere.hugeicons.stroke.Hd
import me.rerere.hugeicons.stroke.Home01
import me.rerere.hugeicons.stroke.InformationCircle
import me.rerere.hugeicons.stroke.Layers01
import me.rerere.hugeicons.stroke.Library
import me.rerere.hugeicons.stroke.ListView
import me.rerere.hugeicons.stroke.LockKeyhole
import me.rerere.hugeicons.stroke.LockKeyholeOpen
import me.rerere.hugeicons.stroke.MoreVertical
import me.rerere.hugeicons.stroke.Next
import me.rerere.hugeicons.stroke.Palette
import me.rerere.hugeicons.stroke.Pause
import me.rerere.hugeicons.stroke.PencilEdit02
import me.rerere.hugeicons.stroke.Play
import me.rerere.hugeicons.stroke.PlayList
import me.rerere.hugeicons.stroke.PlayListAdd
import me.rerere.hugeicons.stroke.PlusSign
import me.rerere.hugeicons.stroke.Previous
import me.rerere.hugeicons.stroke.Queue01
import me.rerere.hugeicons.stroke.Queue02
import me.rerere.hugeicons.stroke.Refresh
import me.rerere.hugeicons.stroke.Reload
import me.rerere.hugeicons.stroke.Repeat
import me.rerere.hugeicons.stroke.RepeatOne01
import me.rerere.hugeicons.stroke.Search01
import me.rerere.hugeicons.stroke.SearchRemove
import me.rerere.hugeicons.stroke.Settings02
import me.rerere.hugeicons.stroke.Share01
import me.rerere.hugeicons.stroke.Shuffle
import me.rerere.hugeicons.stroke.Subtitle
import me.rerere.hugeicons.stroke.ThumbsDown
import me.rerere.hugeicons.stroke.ThumbsUp
import me.rerere.hugeicons.stroke.Tick02
import me.rerere.hugeicons.stroke.Touch01
import me.rerere.hugeicons.stroke.User
import me.rerere.hugeicons.stroke.UserBlock01
import me.rerere.hugeicons.stroke.UserCircle02
import me.rerere.hugeicons.stroke.VolumeHigh
import me.rerere.hugeicons.stroke.VolumeOff
import me.rerere.hugeicons.stroke.WifiOff01

/**
 * Centralized Hugeicons (stroke) icon registry for VISION.
 * All icons come directly from `com.github.rikkahub:hugeicons-compose:1.5`.
 */
object VisionIcons {
    val Home: ImageVector get() = HugeIcons.Home01
    val Search: ImageVector get() = HugeIcons.Search01
    val Library: ImageVector get() = HugeIcons.Library
    val Profile: ImageVector get() = HugeIcons.User
    val Account: ImageVector get() = HugeIcons.UserCircle02
    val Settings: ImageVector get() = HugeIcons.Settings02
    val Refresh: ImageVector get() = HugeIcons.Refresh
    val Reload: ImageVector get() = HugeIcons.Reload

    val ArrowBack: ImageVector get() = HugeIcons.ArrowLeft01
    val ChevronRight: ImageVector get() = HugeIcons.ArrowRight01
    val ChevronDown: ImageVector get() = HugeIcons.ArrowDown01
    val Close: ImageVector get() = HugeIcons.Cancel01
    val Check: ImageVector get() = HugeIcons.Tick02

    val Play: ImageVector get() = HugeIcons.Play
    val Pause: ImageVector get() = HugeIcons.Pause
    val Next: ImageVector get() = HugeIcons.Next
    val Previous: ImageVector get() = HugeIcons.Previous
    val Edit: ImageVector get() = HugeIcons.PencilEdit02
    val Replay10: ImageVector get() = HugeIcons.GoBackward10Sec
    val Forward10: ImageVector get() = HugeIcons.GoForward10Sec
    val Quality: ImageVector get() = HugeIcons.Hd
    val Speed: ImageVector get() = HugeIcons.DashboardSpeed01
    val AspectRatio: ImageVector get() = HugeIcons.AspectRatio
    val Fullscreen: ImageVector get() = HugeIcons.ArrowExpand02
    val FullscreenExit: ImageVector get() = HugeIcons.ArrowShrink02
    val Lock: ImageVector get() = HugeIcons.LockKeyhole
    val Unlock: ImageVector get() = HugeIcons.LockKeyholeOpen
    val Playlist: ImageVector get() = HugeIcons.PlayList
    val Lyrics: ImageVector get() = HugeIcons.Subtitle
    val Comments: ImageVector get() = HugeIcons.BubbleChat

    val ThumbUp: ImageVector get() = HugeIcons.ThumbsUp
    val ThumbDown: ImageVector get() = HugeIcons.ThumbsDown
    val Heart: ImageVector get() = HugeIcons.Favourite
    val Share: ImageVector get() = HugeIcons.Share01

    val Palette: ImageVector get() = HugeIcons.Palette
    val Feed: ImageVector get() = HugeIcons.Layers01
    val Touch: ImageVector get() = HugeIcons.Touch01
    val Storage: ImageVector get() = HugeIcons.Database01
    val Info: ImageVector get() = HugeIcons.InformationCircle
    val History: ImageVector get() = HugeIcons.Clock01
    val SearchOff: ImageVector get() = HugeIcons.SearchRemove
    val Download: ImageVector get() = HugeIcons.Download01
    val ExternalLink: ImageVector get() = HugeIcons.ArrowUpRight01
    val WifiOff: ImageVector get() = HugeIcons.WifiOff01
    val MoreVertical: ImageVector get() = HugeIcons.MoreVertical
    val PlayNext: ImageVector get() = HugeIcons.Queue01
    val PlayLast: ImageVector get() = HugeIcons.Queue02
    val Bookmark: ImageVector get() = HugeIcons.Bookmark02
    val PlaylistAdd: ImageVector get() = HugeIcons.PlayListAdd
    val Plus: ImageVector get() = HugeIcons.PlusSign
    val Shuffle: ImageVector get() = HugeIcons.Shuffle
    val Repeat: ImageVector get() = HugeIcons.Repeat
    val RepeatOne: ImageVector get() = HugeIcons.RepeatOne01
    val ArrowUp: ImageVector get() = HugeIcons.ArrowUp01
    val Delete: ImageVector get() = HugeIcons.Delete02
    val NotInterested: ImageVector get() = HugeIcons.CancelCircle
    val BlockChannel: ImageVector get() = HugeIcons.UserBlock01
    val Chapters: ImageVector get() = HugeIcons.ListView
    val VolumeOn: ImageVector get() = HugeIcons.VolumeHigh
    val VolumeOff: ImageVector get() = HugeIcons.VolumeOff
}
