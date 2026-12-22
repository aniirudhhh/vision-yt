package com.nuvioyt.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nuvioyt.app.data.party.PartyUiState
import com.nuvioyt.app.ui.nuvio.components.NuvioFloatingBottomSheet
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
) {
    var displayName by remember(initialDisplayName) { mutableStateOf(initialDisplayName) }
    var roomCode by remember { mutableStateOf("") }
    val session = state.session

    NuvioFloatingBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Watch Party",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )

            if (session != null) {
                Text(
                    text = if (session.connected) "Connected" else "Connecting…",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = "Room code",
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = session.room.code.chunked(3).joinToString(" "),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Watching: ${session.room.title}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "Members (${session.members.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                session.members.forEach { member ->
                    Text(
                        text = member.displayName + if (member.isHost) " · Host" else "",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                OutlinedButton(
                    onClick = { onShare(session.room.code) },
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Share room code")
                }
                Button(
                    onClick = onLeave,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (session.isHost) "End party" else "Leave party")
                }
            } else {
                Text(
                    text = if (allowCreate) {
                        "Watch the same YouTube video together. The host controls playback."
                    } else {
                        "Enter a room code to join the host's video. Playback will start after you join."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (!isConfigured) {
                    Text(
                        text = "Supabase setup is required. Add the project URL and publishable key to local.properties, then run the SQL setup script.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(24) },
                    label = { Text("Your name") },
                    singleLine = true,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (allowCreate) {
                    Button(
                        onClick = { onCreate(displayName) },
                        enabled = isConfigured && !state.busy && displayName.trim().isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Create room with this video")
                    }
                    Spacer(Modifier.height(2.dp))
                }
                OutlinedTextField(
                    value = roomCode,
                    onValueChange = {
                        roomCode = it.filter { char -> char in 'A'..'Z' || char in 'a'..'z' || char in '0'..'9' }
                            .take(6)
                            .uppercase(Locale.ROOT)
                    },
                    label = { Text("Room code") },
                    singleLine = true,
                    enabled = !state.busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = { onJoin(roomCode, displayName) },
                    enabled = isConfigured && !state.busy &&
                        displayName.trim().isNotEmpty() && roomCode.length == 6,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Join room")
                }
            }

            state.error?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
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
