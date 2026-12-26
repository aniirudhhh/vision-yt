package com.nuvioyt.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.nuvioyt.app.data.ChannelNavRequest
import com.nuvioyt.app.data.CommentItem
import com.nuvioyt.app.data.CommentsEngine
import com.nuvioyt.app.ui.components.SkeletonCommentList
import com.nuvioyt.app.ui.components.VisionIcons
import com.nuvioyt.app.ui.nuvio.components.NuvioFloatingBottomSheet
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.comments.CommentsInfo

private val TIMESTAMP_RE = Regex("""\b(?:(\d{1,2}):)?([0-5]?\d):([0-5]\d)\b""")

/**
 * Floating Nuvio bottom sheet displaying YouTube comments + expandable replies + clickable timestamps.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    videoId: String,
    onDismiss: () -> Unit,
    onSeek: (Long) -> Unit,
    onOpenChannel: (ChannelNavRequest) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    fun dismissSmoothly(after: (() -> Unit)? = null) {
        scope.launch {
            runCatching { sheetState.hide() }
            onDismiss()
            after?.invoke()
        }
    }

    NuvioFloatingBottomSheet(
        onDismissRequest = { dismissSmoothly() },
        sheetState = sheetState,
    ) {
        CommentsPanelContent(
            videoId = videoId,
            onClose = { dismissSmoothly() },
            onSeek = { ms -> dismissSmoothly { onSeek(ms) } },
            onOpenChannel = { req -> dismissSmoothly { onOpenChannel(req) } },
            modifier = Modifier.fillMaxWidth().height(490.dp),
            bottomPadding = 10.dp,
        )
    }
}

/**
 * Full-space comments panel (reused by portrait expanded player area and landscape sheet fallback).
 */
@Composable
fun CommentsPanelContent(
    videoId: String,
    onClose: () -> Unit,
    onSeek: (Long) -> Unit,
    onOpenChannel: (ChannelNavRequest) -> Unit,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 16.dp,
) {
    val palette = MaterialTheme.nuvioPalette
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var comments by remember(videoId) { mutableStateOf<List<CommentItem>>(emptyList()) }
    var totalCount by remember(videoId) { mutableStateOf(-1) }
    var disabled by remember(videoId) { mutableStateOf(false) }
    var sourceInfo by remember(videoId) { mutableStateOf<CommentsInfo?>(null) }
    var nextPage by remember(videoId) { mutableStateOf<Page?>(null) }
    var isLoading by remember(videoId) { mutableStateOf(true) }
    var isLoadingMore by remember(videoId) { mutableStateOf(false) }
    var initialLoadError by remember(videoId) { mutableStateOf(false) }
    var loadMoreError by remember(videoId) { mutableStateOf(false) }
    var initialLoadRetry by remember(videoId) { mutableStateOf(0) }

    val repliesMap = remember(videoId) { mutableStateMapOf<String, List<CommentItem>>() }
    val loadingReplies = remember(videoId) { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(videoId, initialLoadRetry) {
        isLoading = true
        initialLoadError = false
        loadMoreError = false
        comments = emptyList()
        sourceInfo = null
        nextPage = null
        val res = CommentsEngine.loadComments(videoId)
        comments = res.items
        totalCount = res.totalCount
        disabled = res.disabled
        sourceInfo = res.sourceInfo
        nextPage = res.nextPage
        initialLoadError = res.failed
        isLoading = false
    }

    LaunchedEffect(videoId) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            val nearEnd = layoutInfo.totalItemsCount > 0 &&
                lastVisibleIndex >= layoutInfo.totalItemsCount - 3
            nearEnd && nextPage != null && !isLoading && !isLoadingMore && !loadMoreError
        }
            .distinctUntilChanged()
            .filter { it }
            .collect {
                val info = sourceInfo ?: return@collect
                val page = nextPage ?: return@collect
                isLoadingMore = true
                try {
                    val result = CommentsEngine.loadMoreComments(info, page)
                    if (result.failed) {
                        loadMoreError = true
                    } else {
                        comments = (comments + result.items).distinctBy { it.id }
                        nextPage = result.nextPage
                    }
                } finally {
                    isLoadingMore = false
                }
            }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Comments",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary,
                    )
                    if (totalCount > 0) {
                        Text(
                            text = if (totalCount >= 1000) String.format("%.1fK", totalCount / 1000.0).replace(".0K", "K") else "$totalCount",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textMuted,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.surfaceCard)
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(VisionIcons.Close, "Close", tint = palette.textPrimary, modifier = Modifier.size(16.dp))
                }
            }

            when {
                isLoading -> {
                    SkeletonCommentList(
                        count = 5,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    )
                }

                disabled -> {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Text("Comments are turned off for this video.", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                    }
                }

                comments.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        if (initialLoadError) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "Couldn't load comments.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textMuted,
                                )
                                TextButton(onClick = { initialLoadRetry++ }) {
                                    Text("Try again")
                                }
                            }
                        } else {
                            Text("No comments yet.", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = bottomPadding,
                        ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxWidth().weight(1f),
                    ) {
                        items(comments, key = { it.id }) { comment ->
                            val replies = repliesMap[comment.id]
                            val loadingReply = loadingReplies[comment.id] == true
                            Column(modifier = Modifier.fillMaxWidth()) {
                                CommentRow(
                                    comment = comment,
                                    onSeek = onSeek,
                                    onAuthorClick = {
                                        onOpenChannel(
                                            ChannelNavRequest(
                                                name = comment.author,
                                                url = comment.authorUrl,
                                                avatar = comment.avatar,
                                            ),
                                        )
                                    },
                                )
                                if (comment.replyCount > 0 && comment.repliesPage != null && sourceInfo != null) {
                                    Text(
                                        text = when {
                                            loadingReply -> "Loading replies..."
                                            replies != null -> "Hide replies"
                                            else -> "${comment.replyCount} ${if (comment.replyCount == 1) "reply" else "replies"}"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.accent,
                                        modifier = Modifier
                                            .padding(start = 44.dp, top = 4.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                if (replies != null) {
                                                    repliesMap.remove(comment.id)
                                                } else if (!loadingReply) {
                                                    loadingReplies[comment.id] = true
                                                    val info = sourceInfo!!
                                                    val page = comment.repliesPage
                                                    scope.launch {
                                                        repliesMap[comment.id] = CommentsEngine.loadReplies(info, page)
                                                        loadingReplies[comment.id] = false
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 4.dp, vertical = 2.dp),
                                    )
                                }
                                if (replies != null && replies.isNotEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 42.dp, top = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        replies.forEach { reply ->
                                            CommentRow(
                                                comment = reply,
                                                compact = true,
                                                onSeek = onSeek,
                                                onAuthorClick = {
                                                    onOpenChannel(
                                                        ChannelNavRequest(
                                                            name = reply.author,
                                                            url = reply.authorUrl,
                                                            avatar = reply.avatar,
                                                        ),
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (isLoadingMore || loadMoreError) {
                            item(key = "comments_more") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isLoadingMore) {
                                        CircularProgressIndicator(
                                            color = palette.accent,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    } else {
                                        TextButton(onClick = { loadMoreError = false }) {
                                            Text("Couldn't load more comments. Retry")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
}

@Suppress("DEPRECATION")
@Composable
private fun CommentRow(
    comment: CommentItem,
    onSeek: (Long) -> Unit,
    onAuthorClick: () -> Unit,
    compact: Boolean = false,
) {
    val palette = MaterialTheme.nuvioPalette
    val avatarSize = if (compact) 26.dp else 32.dp

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .size(avatarSize)
                .clip(CircleShape)
                .background(palette.surfaceCard)
                .clickable(onClick = onAuthorClick),
            contentAlignment = Alignment.Center,
        ) {
            if (comment.avatar.isNotBlank()) {
                AsyncImage(
                    model = comment.avatar,
                    contentDescription = comment.author,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(avatarSize),
                )
            } else {
                Text(
                    text = comment.author.take(1).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textPrimary,
                )
            }
        }

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = comment.author,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (comment.isCreator) palette.accent else palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(onClick = onAuthorClick),
                )
                if (comment.uploadedText.isNotBlank()) {
                    Text(
                        text = comment.uploadedText,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                    )
                }
                if (comment.isPinned) {
                    Text(
                        text = "Pinned",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = palette.textPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(palette.surfaceCard)
                            .border(0.5.dp, palette.borderStrong, RoundedCornerShape(4.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }

            // Rich text with clickable timestamps (e.g. "2:14" seeks directly!)
            val annotated = remember(comment.text, palette.accent) {
                buildAnnotatedString {
                    append(comment.text)
                    for (m in TIMESTAMP_RE.findAll(comment.text)) {
                        val h = m.groupValues[1].toLongOrNull() ?: 0L
                        val min = m.groupValues[2].toLongOrNull() ?: 0L
                        val sec = m.groupValues[3].toLongOrNull() ?: 0L
                        val ms = (h * 3600L + min * 60L + sec) * 1000L
                        addStyle(
                            style = SpanStyle(color = palette.accent, fontWeight = FontWeight.SemiBold),
                            start = m.range.first,
                            end = m.range.last + 1,
                        )
                        addStringAnnotation("TS", ms.toString(), m.range.first, m.range.last + 1)
                    }
                }
            }
            ClickableText(
                text = annotated,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = palette.textPrimary,
                    lineHeight = 19.sp,
                ),
                onClick = { offset ->
                    annotated.getStringAnnotations("TS", offset, offset).firstOrNull()?.let { ann ->
                        ann.item.toLongOrNull()?.let(onSeek)
                    }
                },
            )

            Row(
                modifier = Modifier.padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (comment.likesText.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(VisionIcons.ThumbUp, null, tint = palette.textMuted, modifier = Modifier.size(13.dp))
                        Text(comment.likesText, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    }
                }
                if (comment.isHearted) {
                    Icon(VisionIcons.Heart, "Hearted by creator", tint = Color(0xFFFF5E7E), modifier = Modifier.size(13.dp))
                }
            }
        }
    }
}
