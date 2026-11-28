package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.GmbUiState
import com.example.ui.components.GmbBackHeader
import com.example.ui.components.GmbPanel
import com.example.ui.theme.LocalUltronPalette

@Composable
fun DeployScreen(
    state: GmbUiState,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackHome() }
    val palette = LocalUltronPalette.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 880.dp)) {
            GmbBackHeader(title = "📱 NATIVE ANDROID", onBack = onBackHome)

            GmbPanel {
                Text(
                    text = "Android installation & runtime",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "• Running natively on Android (Jetpack Compose).\n" +
                        "• Connected to Supabase project mreharzuosadmvtikqgr (gmb-chat & gmb-tts).\n" +
                        "• Native runtime permissions for Microphone and Camera are managed in JARVIS Control > Permissions.\n" +
                        "• Tasks, Second Brain memory, and JARVIS settings persist locally via DataStore and sync to Supabase when signed in.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Account status: ${state.session?.email ?: "Guest mode (sign in for cloud sync & AI)"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.cyan
                )
            }
        }
    }
}
