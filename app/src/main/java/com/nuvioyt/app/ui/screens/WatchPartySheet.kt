package com.nuvioyt.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuvioyt.app.data.party.PartyChatMessage
import com.nuvioyt.app.data.party.PartySession
import com.nuvioyt.app.data.party.PartyUiState
import com.nuvioyt.app.data.party.normalizePartyRoomCode
import com.nuvioyt.app.ui.components.VisionIcons
import com.nuvioyt.app.ui.nuvio.components.NuvioChip
import com.nuvioyt.app.ui.nuvio.components.NuvioFloatingBottomSheet
import com.nuvioyt.app.ui.nuvio.components.NuvioSheetPageTransition
import com.nuvioyt.app.ui.nuvio.theme.NuvioRadius
import com.nuvioyt.app.ui.nuvio.theme.nuvioPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun WatchPartySheet(
    state: PartyUiState,
    isConfigured: Boolean,
    initialDisplayName: String,
    allowCreate: Boolean = true,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
    onJoin: (String, String) -> Unit,
    onLeave: () -> Unit,
    onShare: (String) -> Unit,
    onSendMessage: (String) -> Unit = {},
) {
    NuvioFloatingBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        useTranslucentGlass = false,
    ) {
        WatchPartyContent(
            state = state,
            isConfigured = isConfigured,
            initialDisplayName = initialDisplayName,
            allowCreate = allowCreate,
            onDismiss = onDismiss,
            onCreate = onCreate,
            onJoin = onJoin,
            onLeave = onLeave,
            onShare = onShare,
            onSendMessage = onSendMessage,
            modifier = Modifier.fillMaxWidth(),
            landscapePanel = false,
        )
    }
}

@Composable
fun WatchPartyLandscapePanel(
    state: PartyUiState,
    isConfigured: Boolean,
    initialDisplayName: String,
    allowCreate: Boolean = true,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
    onJoin: (String, String) -> Unit,
    onLeave: () -> Unit,
    onShare: (String) -> Unit,
    onSendMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.nuvioPalette
    val sideShape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp)
    Surface(
        modifier = modifier,
        shape = sideShape,
        color = palette.surfaceSheet,
        border = BorderStroke(0.75.dp, palette.borderDefault),
    ) {
        WatchPartyContent(
            state = state,
            isConfigured = isConfigured,
            initialDisplayName = initialDisplayName,
            allowCreate = allowCreate,
            onDismiss = onDismiss,
            onCreate = onCreate,
            onJoin = onJoin,
            onLeave = onLeave,
            onShare = onShare,
            onSendMessage = onSendMessage,
            modifier = Modifier.fillMaxSize(),
            landscapePanel = true,
        )
    }
}

@Composable
private fun WatchPartyContent(
    state: PartyUiState,
    isConfigured: Boolean,
    initialDisplayName: String,
    allowCreate: Boolean,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
    onJoin: (String, String) -> Unit,
    onLeave: () -> Unit,
    onShare: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    modifier: Modifier,
    landscapePanel: Boolean,
) {
    val palette = MaterialTheme.nuvioPalette
    var displayName by remember(initialDisplayName) { mutableStateOf(initialDisplayName) }
    var roomCode by remember { mutableStateOf("") }
    var selectedTab by remember(state.session?.room?.id) { mutableStateOf("room") }
    var lastSeenChatCount by remember(state.session?.room?.id) { mutableStateOf(state.chatMessages.size) }
    val session = state.session
    val isChatOpen = session != null && selectedTab == "chat"

    LaunchedEffect(selectedTab, state.chatMessages.size) {
        if (selectedTab == "chat") {
            lastSeenChatCount = state.chatMessages.size
        }
    }
    val unreadCount = if (isChatOpen) 0 else (state.chatMessages.size - lastSeenChatCount).coerceAtLeast(0)

    Column(
        modifier = modifier
            .then(
                if (landscapePanel) {
                    Modifier.imePadding()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .then(if (isChatOpen) Modifier.fillMaxHeight().imePadding() else Modifier)
                },
            )
            .padding(
                horizontal = if (landscapePanel) 12.dp else 18.dp,
                vertical = if (landscapePanel) 6.dp else if (isChatOpen) 8.dp else 10.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(if (landscapePanel) 6.dp else if (isChatOpen) 8.dp else 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (landscapePanel) 8.dp else 10.dp),
        ) {
            when {
                session == null -> {
                    Text(
                        text = "Watch Party",
                        modifier = Modifier.weight(1f),
                        style = if (landscapePanel) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                    )
                }
                selectedTab == "chat" -> {
                    Text(
                        text = "Chat · ${session.room.code}",
                        modifier = Modifier.weight(1f),
                        style = if (landscapePanel) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                    )
                }
                else -> {
                    if (landscapePanel) {
                        Text(
                            text = "Room ${session.room.code}",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                        )
                    } else {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Watch Party",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                            )
                            Text(
                                text = if (session.connected) "CONNECTED · ROOM ${session.room.code}" else "RECONNECTING TO ROOM",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (session.connected) palette.accent else palette.textMuted,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            if (session != null) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(if (session.connected) palette.accent else palette.textMuted),
                )
            }
            if (landscapePanel) {
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = VisionIcons.Close,
                        contentDescription = "Close watch party",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        if (session != null) {
            BackHandler(enabled = selectedTab == "chat") {
                selectedTab = "room"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (landscapePanel) 6.dp else 8.dp),
            ) {
                NuvioChip("Room", selectedTab == "room", { selectedTab = "room" }, compact = landscapePanel)
                NuvioChip(
                    label = if (unreadCount > 0) "Chat ($unreadCount)" else "Chat",
                    selected = selectedTab == "chat",
                    onClick = { selectedTab = "chat" },
                    compact = landscapePanel,
                )
            }
            NuvioSheetPageTransition(
                targetState = selectedTab,
                depthOf = { if (it == "chat") 1 else 0 },
                modifier = Modifier.then(if (selectedTab == "chat") Modifier.weight(1f) else Modifier),
            ) { tab ->
                if (tab == "chat") {
                    PartyChatPanel(
                        state = state,
                        session = session,
                        onSendMessage = onSendMessage,
                        modifier = if (selectedTab == "chat") {
                            Modifier.fillMaxSize()
                        } else {
                            Modifier.fillMaxWidth().heightIn(max = if (landscapePanel) 320.dp else 360.dp)
                        },
                    )
                } else {
                    RoomDetails(
                        state = state,
                        session = session,
                        onShare = onShare,
                        onLeave = onLeave,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = if (landscapePanel) 600.dp else 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (allowCreate) {
                        "Watch the same YouTube video together. The host controls playback."
                    } else {
                        "Enter a room code to join the host's video. Playback will start after you join."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                )
                if (!isConfigured) {
                    Text(
                        text = "Supabase setup is required. Add the project URL and publishable key to local.properties, then run the SQL setup script.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.danger,
                    )
                }
                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    disabledTextColor = palette.textMuted,
                    focusedContainerColor = palette.surfaceCard,
                    unfocusedContainerColor = palette.surfaceCard,
                    disabledContainerColor = palette.surfaceCard,
                    cursorColor = palette.accent,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.borderStrong,
                    disabledBorderColor = palette.borderSubtle,
                    focusedLabelColor = palette.textPrimary,
                    unfocusedLabelColor = palette.textSecondary,
                    disabledLabelColor = palette.textMuted,
                )
                val fieldShape = RoundedCornerShape(NuvioRadius.lg)
                val createEnabled = isConfigured && !state.busy && displayName.trim().isNotEmpty()
                val joinEnabled = isConfigured && !state.busy &&
                    displayName.trim().isNotEmpty() && roomCode.length == 6
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(24) },
                    label = { Text("Your name") },
                    singleLine = true,
                    enabled = !state.busy,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (allowCreate) {
                    Button(
                        onClick = { onCreate(displayName) },
                        enabled = createEnabled,
                        shape = fieldShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent,
                            disabledContainerColor = palette.overlayHover,
                            disabledContentColor = palette.textMuted,
                        ),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(
                            "Create room with this video",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                OutlinedTextField(
                    value = roomCode,
                    onValueChange = { roomCode = normalizePartyRoomCode(it) },
                    label = { Text("Room code") },
                    singleLine = true,
                    enabled = !state.busy,
                    shape = fieldShape,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = { onJoin(roomCode, displayName) },
                    enabled = joinEnabled,
                    shape = fieldShape,
                    border = BorderStroke(
                        1.dp,
                        if (joinEnabled) palette.borderStrong else palette.borderSubtle,
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = palette.textPrimary,
                        disabledContentColor = palette.textMuted,
                    ),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(
                        "Join room",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        if (!isChatOpen) {
            state.error?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.danger,
                )
            }
            if (state.busy) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
private fun RoomDetails(
    state: PartyUiState,
    session: PartySession,
    onShare: (String) -> Unit,
    onLeave: () -> Unit,
) {
    val palette = MaterialTheme.nuvioPalette
    val context = LocalContext.current
    var copiedCode by remember(session.room.code) { mutableStateOf(false) }
    LaunchedEffect(copiedCode) {
        if (copiedCode) {
            delay(1_800L)
            copiedCode = false
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(NuvioRadius.xl),
            color = palette.surfaceCard,
            border = BorderStroke(1.dp, palette.borderDefault),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("ROOM CODE", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    Surface(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("VISION Watch Party Code", session.room.code))
                            copiedCode = true
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (copiedCode) palette.accent.copy(alpha = 0.16f) else palette.surface,
                        border = BorderStroke(0.75.dp, if (copiedCode) palette.accent else palette.borderStrong),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (copiedCode) {
                                Icon(
                                    imageVector = VisionIcons.Check,
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                            Text(
                                text = if (copiedCode) "Copied" else "Copy",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (copiedCode) palette.accent else palette.textPrimary,
                            )
                        }
                    }
                }
                Text(
                    text = session.room.code.chunked(3).joinToString(" "),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                )
                Text(
                    text = "Watching ${session.room.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Text(
            text = "HERE TOGETHER · ${session.members.size}",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = palette.textMuted,
        )
        session.members.forEach { member ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(NuvioRadius.lg))
                    .background(palette.surfaceCard)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(palette.accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = member.displayName.firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accent,
                    )
                }
                Text(
                    text = member.displayName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (member.isHost) {
                    Text(
                        "HOST",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        OutlinedButton(
            onClick = { onShare(session.room.code) },
            enabled = !state.busy,
            shape = RoundedCornerShape(NuvioRadius.lg),
            border = BorderStroke(1.dp, if (!state.busy) palette.borderStrong else palette.borderSubtle),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = palette.textPrimary,
                disabledContentColor = palette.textMuted,
            ),
            modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
        ) {
            Text(
                "Share room code",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
        TextButton(
            onClick = onLeave,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                if (session.isHost) "End party" else "Leave party",
                color = palette.danger,
            )
        }
    }
}

@Composable
private fun PartyChatPanel(
    state: PartyUiState,
    session: PartySession,
    onSendMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MaterialTheme.nuvioPalette
    var draft by remember(session.room.id) { mutableStateOf("") }
    var pendingDraftMessage by remember(session.room.id) { mutableStateOf<String?>(null) }
    var pendingDraftBaseline by remember(session.room.id) { mutableStateOf<Set<String>>(emptySet()) }
    val listState = rememberLazyListState()
    val cleanedDraft = draft.trim()
    val messageLength = cleanedDraft.codePointCount(0, cleanedDraft.length)

    LaunchedEffect(session.room.id, state.chatMessages.size) {
        if (state.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.chatMessages.lastIndex)
        }
        val pending = pendingDraftMessage
        if (pending != null && state.chatMessages.any {
                it.id !in pendingDraftBaseline &&
                    it.memberId == session.memberId &&
                    it.body == pending
            }
        ) {
            // Only clear if the user hasn't started typing a newer message while sending.
            if (draft.trim() == pending) {
                draft = ""
            }
            pendingDraftMessage = null
            pendingDraftBaseline = emptySet()
        }
    }

    val canSend = session.connected && !state.sendingChatMessage &&
        cleanedDraft.isNotEmpty() && messageLength <= MAX_CHAT_LENGTH
    fun submitDraft() {
        if (!canSend) return
        pendingDraftMessage = cleanedDraft
        pendingDraftBaseline = state.chatMessages.mapTo(mutableSetOf()) { it.id }
        onSendMessage(cleanedDraft)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (state.chatMessages.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(NuvioRadius.xl))
                    .background(palette.surfaceCard)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(NuvioRadius.xl))
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (state.loadingChatHistory) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent,
                        )
                        Text(
                            "Loading recent messages…",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                        )
                    }
                } else {
                    Text(
                        text = "Same scene. Shared moment.",
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(NuvioRadius.xl))
                    .background(palette.background)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(NuvioRadius.xl)),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(state.chatMessages, key = { it.id }) { message ->
                    PartyChatBubble(
                        message = message,
                        isOwnMessage = message.memberId == session.memberId,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(NuvioRadius.xl))
                .background(palette.surfaceCard)
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(NuvioRadius.xl))
                .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicTextField(
                value = draft,
                onValueChange = { value ->
                    if (value.codePointCount(0, value.length) <= MAX_CHAT_LENGTH) draft = value
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp, max = 92.dp)
                    .padding(vertical = 9.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = palette.textPrimary),
                cursorBrush = SolidColor(palette.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { submitDraft() }),
                decorationBox = { innerTextField ->
                    Box {
                        if (draft.isEmpty()) {
                            Text(
                                "Message the party…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textMuted,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            Surface(
                onClick = ::submitDraft,
                enabled = canSend,
                shape = RoundedCornerShape(NuvioRadius.lg),
                color = palette.accent,
                contentColor = palette.onAccent,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (state.sendingChatMessage) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = palette.onAccent,
                        )
                    } else {
                        Text(
                            "Send",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
        val chatError = state.chatError
        if (!chatError.isNullOrBlank() || messageLength >= MAX_CHAT_LENGTH - 50) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (!chatError.isNullOrBlank()) {
                    Text(
                        chatError,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.danger,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    "$messageLength/$MAX_CHAT_LENGTH",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (messageLength > MAX_CHAT_LENGTH) palette.danger else palette.textMuted,
                )
            }
        }
    }
}

@Composable
private fun PartyChatBubble(
    message: PartyChatMessage,
    isOwnMessage: Boolean,
) {
    val palette = MaterialTheme.nuvioPalette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isOwnMessage) Arrangement.End else Arrangement.Start,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(
                    RoundedCornerShape(
                        topStart = NuvioRadius.lg,
                        topEnd = NuvioRadius.lg,
                        bottomEnd = if (isOwnMessage) NuvioRadius.xs else NuvioRadius.lg,
                        bottomStart = if (isOwnMessage) NuvioRadius.lg else NuvioRadius.xs,
                    ),
                )
                .background(if (isOwnMessage) palette.accent.copy(alpha = 0.18f) else palette.surfaceCard)
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (isOwnMessage) "You" else message.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isOwnMessage) palette.accent else palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    remember(message.createdAtMs) {
                        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.createdAtMs))
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                )
            }
            Text(
                text = message.body,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textPrimary,
            )
        }
    }
}

private const val MAX_CHAT_LENGTH = 500
