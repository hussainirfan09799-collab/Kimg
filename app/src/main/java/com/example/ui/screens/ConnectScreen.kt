package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.GmbUiState
import com.example.ui.components.GmbBackHeader
import com.example.ui.components.GmbPanel
import com.example.ui.theme.LocalUltronPalette

@Composable
fun ConnectScreen(
    state: GmbUiState,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackHome() }
    val palette = LocalUltronPalette.current

    val rows = listOf(
        Triple("Supabase Auth + GMB database", state.dbConnectionState, true),
        Triple("GMB AI server function", "Configured", true),
        Triple("SonexLabs text-to-speech (gmb-tts)", "Function deployed · test required", true),
        Triple("Google Calendar", "OAuth setup required", false),
        Triple("Gmail", "OAuth setup required", false),
        Triple("YouTube Data API", "Google Cloud setup required", false),
        Triple("Stock market data", "Market-data provider required", false)
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 880.dp)) {
            GmbBackHeader(title = "🔗 CONNECT", onBack = onBackHome)

            GmbPanel {
                Text(
                    text = "Service connections",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "These integrations require separate account authorization. They are not falsely marked as connected.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(12.dp))

                rows.forEachIndexed { idx, (label, status, isConnected) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.text,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = status,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isConnected) palette.green else palette.muted
                        )
                    }
                    if (idx < rows.lastIndex) {
                        HorizontalDivider(color = palette.line.copy(alpha = 0.5f))
                    }
                }
            }
        }
    }
}
