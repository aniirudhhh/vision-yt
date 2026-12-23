package com.nuvioyt.app.data

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.StreamingService
import org.schabi.newpipe.extractor.comments.CommentsInfo
import org.schabi.newpipe.extractor.comments.CommentsInfoItem

data class CommentItem(
    val id: String,
    val author: String,
    val authorUrl: String,
    val avatar: String,
    val text: String,
    val uploadedText: String,
    val likesText: String,
    val isPinned: Boolean,
    val isHearted: Boolean,
    val isCreator: Boolean,
    val replyCount: Int,
    val repliesPage: Page?,
)

data class CommentsPageResult(
    val items: List<CommentItem>,
    val totalCount: Int,
    val disabled: Boolean,
    val nextPage: Page?,
    val sourceInfo: CommentsInfo?,
    val failed: Boolean = false,
)

data class MoreCommentsPageResult(
    val items: List<CommentItem>,
    val nextPage: Page?,
    val failed: Boolean = false,
)

/**
 * Fetches read-only YouTube comments and replies via NewPipeExtractor (zero cookies required).
 */
object CommentsEngine {
    private const val TAG = "VisionComments"
    private val service: StreamingService by lazy {
        NewPipe.getService(ServiceList.YouTube.serviceId)
    }

    suspend fun loadComments(videoId: String): CommentsPageResult = withContext(Dispatchers.IO) {
        val url = "https://www.youtube.com/watch?v=$videoId"
        try {
            val info = CommentsInfo.getInfo(service, url)
            val mapped = info.relatedItems.filterIsInstance<CommentsInfoItem>().map { it.toCommentItem() }
            Log.d(TAG, "Loaded ${mapped.size} comments (total=${info.commentsCount}, disabled=${info.isCommentsDisabled}) for $videoId")
            CommentsPageResult(
                items = mapped,
                totalCount = info.commentsCount,
                disabled = info.isCommentsDisabled,
                nextPage = info.nextPage,
                sourceInfo = info,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.w(TAG, "Failed loading comments for $videoId", error)
            CommentsPageResult(emptyList(), -1, false, null, null, failed = true)
        }
    }

    suspend fun loadMoreComments(info: CommentsInfo, page: Page): MoreCommentsPageResult =
        withContext(Dispatchers.IO) {
            try {
                val more = CommentsInfo.getMoreItems(service, info, page)
                MoreCommentsPageResult(
                    items = more.items.filterIsInstance<CommentsInfoItem>().map { it.toCommentItem() },
                    nextPage = more.nextPage,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.w(TAG, "Failed loading more comments", error)
                MoreCommentsPageResult(emptyList(), null, failed = true)
            }
        }

    suspend fun loadReplies(info: CommentsInfo, repliesPage: Page): List<CommentItem> =
        withContext(Dispatchers.IO) {
            runCatching {
                val more = CommentsInfo.getMoreItems(service, info, repliesPage)
                more.items.filterIsInstance<CommentsInfoItem>().map { it.toCommentItem() }
            }.getOrDefault(emptyList())
        }

    private fun CommentsInfoItem.toCommentItem(): CommentItem = CommentItem(
        id = commentId.orEmpty().ifBlank { "${uploaderName}_${commentText?.content?.hashCode() ?: 0}" },
        author = uploaderName.orEmpty().ifBlank { "YouTube user" },
        authorUrl = uploaderUrl.orEmpty(),
        avatar = uploaderAvatars.maxByOrNull { it.width }?.url.orEmpty(),
        text = stripSimpleHtml(commentText?.content.orEmpty()),
        uploadedText = textualUploadDate.orEmpty(),
        likesText = textualLikeCount?.takeIf { it.isNotBlank() }
            ?: if (likeCount > 0) formatCompactCount(likeCount) else "",
        isPinned = isPinned,
        isHearted = isHeartedByUploader,
        isCreator = isChannelOwner,
        replyCount = replyCount.coerceAtLeast(0),
        repliesPage = replies,
    )

    private fun formatCompactCount(count: Int): String = when {
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0).replace(".0M", "M")
        count >= 1_000 -> String.format("%.1fK", count / 1_000.0).replace(".0K", "K")
        else -> count.toString()
    }

    private fun stripSimpleHtml(raw: String): String =
        raw.replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("""<[^>]+>"""), "")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .trim()
}
