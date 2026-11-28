package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.ChatMessage
import com.example.ui.GmbUiState
import com.example.ui.components.GmbBackHeader
import com.example.ui.components.GmbSecondaryButton
import com.example.ui.components.GmbTextField
import com.example.ui.theme.LocalUltronPalette

@Composable
fun ChatScreen(
    state: GmbUiState,
    onBackHome: () -> Unit,
    onInputChanged: (String) -> Unit,
    onSend: (String) -> Unit,
    onClearChat: () -> Unit,
    onToggleReadReplies: () -> Unit,
    onStartMicCapture: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackHome() }
    val palette = LocalUltronPalette.current
    val context = LocalContext.current
    val listState = rememberLazyListState()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartMicCapture()
    }

    LaunchedEffect(state.chatMessages.size) {
        if (state.chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(state.chatMessages.lastIndex)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 880.dp)
                .fillMaxSize()
        ) {
            GmbBackHeader(title = "🧠 GMB LIVE CHAT", onBack = onBackHome)

            // Message box
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF070D1A),
                border = BorderStroke(1.dp, palette.line)
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.chatMessages, key = { it.id }) { msg ->
                        ChatBubbleItem(
                            message = msg,
                            assistantLabel = state.settings.assistantName.ifBlank { "GMB AI" }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Composer Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GmbTextField(
                    value = state.chatInput,
                    onValueChange = onInputChanged,
                    placeholder = "Message GMB...",
                    singleLine = false,
                    maxLines = 4,
                    testTag = "chat_message_input",
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) onStartMicCapture()
                        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFF172640))
                        .border(1.dp, palette.line, RoundedCornerShape(11.dp))
                        .minimumInteractiveComponentSize()
                        .testTag("chat_mic_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Voice input",
                        tint = if (state.isListening) palette.green else palette.text
                    )
                }
                IconButton(
                    onClick = { onSend(state.chatInput) },
                    enabled = !state.chatSending && state.chatInput.isNotBlank(),
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (state.chatSending || state.chatInput.isBlank()) palette.cyan.copy(alpha = 0.4f) else palette.cyan)
                        .minimumInteractiveComponentSize()
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = Color(0xFF00121B)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Tools Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GmbSecondaryButton(
                    text = "Clear",
                    onClick = onClearChat,
                    testTag = "chat_clear_button"
                )
                GmbSecondaryButton(
                    text = if (state.readReplies) "Read: ON" else "Read: OFF",
                    onClick = onToggleReadReplies,
                    testTag = "chat_read_toggle_button"
                )
                Icon(
                    imageVector = if (state.readReplies) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = null,
                    tint = if (state.readReplies) palette.cyan else palette.muted,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = state.chatStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    assistantLabel: String
) {
    val palette = LocalUltronPalette.current
    val isUser = message.role == "user"
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 560.dp),
            shape = RoundedCornerShape(14.dp),
            color = if (isUser) palette.userBubble else palette.aiBubble,
            border = BorderStroke(1.dp, if (isUser) palette.userBubbleLine else palette.aiBubbleLine)
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                Text(
                    text = if (isUser) "YOU" else assistantLabel.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.cyan
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.text
                )
            }
        }
    }
}
