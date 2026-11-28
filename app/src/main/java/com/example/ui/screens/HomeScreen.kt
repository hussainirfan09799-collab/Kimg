package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ScreenRoute
import com.example.ui.GmbUiState
import com.example.ui.components.GmbPanel
import com.example.ui.components.GmbPrimaryButton
import com.example.ui.components.GmbSecondaryButton
import com.example.ui.components.GmbTileCard
import com.example.ui.components.UltronOrb
import com.example.ui.theme.LocalUltronPalette

private data class ControlTileSpec(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val route: ScreenRoute,
    val testTag: String
)

@Composable
fun HomeScreen(
    state: GmbUiState,
    isWideLayout: Boolean,
    onNavigate: (ScreenRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalUltronPalette.current
    val tiles = listOf(
        ControlTileSpec("01 · Tasks", "Cloud-synced daily planner", Icons.Filled.Checklist, palette.cyan, ScreenRoute.Tasks, "tile_tasks"),
        ControlTileSpec("02 · Voice", "Speak to GMB", Icons.Filled.Mic, palette.orange, ScreenRoute.Voice, "tile_voice"),
        ControlTileSpec("03 · Brain", "Live AI conversation", Icons.Filled.Psychology, palette.cyan, ScreenRoute.Chat, "tile_brain"),
        ControlTileSpec("04 · Build", "Turn ideas into plans", Icons.Filled.Bolt, palette.orange, ScreenRoute.Build, "tile_build"),
        ControlTileSpec("05 · Connect", "Connected services", Icons.Filled.Link, palette.green, ScreenRoute.Connect, "tile_connect"),
        ControlTileSpec("06 · Memory", "Notes, projects & skills", Icons.Filled.Memory, palette.cyan, ScreenRoute.Memory, "tile_memory"),
        ControlTileSpec("09 · Live Vision", "Share camera or image with ULTRON", Icons.Filled.Visibility, palette.orange, ScreenRoute.Vision, "tile_vision"),
        ControlTileSpec("10 · JARVIS Control", "Abilities, routines, voice & permissions", Icons.Filled.SettingsInputComponent, palette.cyan, ScreenRoute.Jarvis, "tile_jarvis"),
        ControlTileSpec("07 · Deploy", "Native Android status", Icons.Filled.PhoneAndroid, palette.green, ScreenRoute.Deploy, "tile_deploy"),
        ControlTileSpec("08 · Live Chat", "Ask anything, get replies", Icons.Filled.ChatBubble, palette.cyan, ScreenRoute.Chat, "tile_live_chat")
    )

    val columns = if (isWideLayout) 4 else 2

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 1040.dp)) {
                // Top Brand Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        UltronOrb(size = 42.dp, isActive = state.wakeEnabled || state.chatSending)
                        Spacer(modifier = Modifier.width(11.dp))
                        Column {
                            Text(
                                text = "GMB",
                                style = MaterialTheme.typography.headlineMedium,
                                letterSpacing = 2.sp,
                                color = palette.text
                            )
                            Text(
                                text = "PERSONAL AI SYSTEM",
                                style = MaterialTheme.typography.labelMedium,
                                fontSize = 10.sp,
                                letterSpacing = 2.5.sp,
                                color = palette.muted
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(30.dp),
                        color = palette.greenBg,
                        border = BorderStroke(1.dp, palette.greenLine)
                    ) {
                        Text(
                            text = "● ${state.systemStatus}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.systemOk) palette.green else palette.error,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                        )
                    }
                }

                // Hero Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    UltronOrb(size = 84.dp, isActive = state.wakeEnabled || state.chatSending)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "YOUR PERSONAL ASSISTANT",
                        style = MaterialTheme.typography.labelMedium,
                        letterSpacing = 3.5.sp,
                        color = palette.cyan
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${state.settings.assistantName.ifBlank { "GMB" }} AI",
                        style = MaterialTheme.typography.displayLarge,
                        color = palette.text,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "One assistant. Eight powerful modules. Voice-first personal AI.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        textAlign = TextAlign.Center
                    )
                }

                // Control Center Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CONTROL CENTER",
                        style = MaterialTheme.typography.titleMedium,
                        letterSpacing = 2.sp,
                        color = palette.text
                    )
                    Text(
                        text = state.session?.email ?: "Guest mode",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted
                    )
                }

                // Grid of Control Tiles
                val rows = tiles.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowTiles.forEach { tile ->
                                GmbTileCard(
                                    title = tile.title,
                                    subtitle = tile.subtitle,
                                    icon = tile.icon,
                                    iconTint = tile.tint,
                                    testTag = tile.testTag,
                                    onClick = { onNavigate(tile.route) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowTiles.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Quick Start Panel
                GmbPanel {
                    Text(
                        text = "⚡ QUICK START",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.text
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Sign in, then open Brain or Live Chat. Your message is sent securely to the GMB server function; the private AI key stays on the server.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GmbPrimaryButton(
                            text = "Start chatting →",
                            onClick = { onNavigate(ScreenRoute.Chat) },
                            testTag = "home_start_chat_button",
                            modifier = Modifier.weight(1f)
                        )
                        GmbSecondaryButton(
                            text = if (state.session == null) "Sign in" else "Account",
                            onClick = { onNavigate(ScreenRoute.Auth) },
                            testTag = "home_auth_button",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
