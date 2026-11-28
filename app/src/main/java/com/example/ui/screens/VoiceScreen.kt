package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.GmbUiState
import com.example.ui.components.GmbBackHeader
import com.example.ui.components.GmbOrangeButton
import com.example.ui.components.GmbPanel
import com.example.ui.components.GmbPrimaryButton
import com.example.ui.components.GmbSecondaryButton
import com.example.ui.components.UltronOrb
import com.example.ui.theme.LocalUltronPalette
import kotlin.math.roundToInt

@Composable
fun VoiceScreen(
    state: GmbUiState,
    onBackHome: () -> Unit,
    onToggleWakeWord: () -> Unit,
    onOneTimeSpeak: () -> Unit,
    onTestSonex: () -> Unit,
    onSendLastTranscript: () -> Unit,
    onStopMic: () -> Unit,
    onVoiceRateChanged: (Float) -> Unit,
    onVoicePitchChanged: (Float) -> Unit,
    onDismissExternalLink: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackHome() }
    val palette = LocalUltronPalette.current
    val context = LocalContext.current

    var pendingAction: (() -> Unit)? = null
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            pendingAction?.invoke()
        }
    }

    fun withMicPermission(action: () -> Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            action()
        } else {
            pendingAction = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 880.dp)) {
            GmbBackHeader(title = "🎙️ ULTRON VOICE CONTROL", onBack = onBackHome)

            GmbPanel(contentPadding = 20.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    UltronOrb(size = 76.dp, isActive = state.wakeEnabled || state.isListening)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = state.settings.wakePhrase.ifBlank { "Hey Ultron" },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.text
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.voiceInfo,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Wake Indicator
                    val active = state.wakeEnabled || state.isListening
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(13.dp),
                        color = Color(0xFF0A1427),
                        border = BorderStroke(
                            1.dp,
                            if (active) palette.greenLine else Color(0xFF294568)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(if (active) palette.green else Color(0xFF64748B))
                                    .border(
                                        2.dp,
                                        if (active) palette.green.copy(alpha = 0.35f) else Color.Transparent,
                                        CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = state.wakeStatusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) palette.green else palette.muted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GmbOrangeButton(
                            text = if (state.wakeEnabled) "Disable Wake Word" else "Enable Wake Word",
                            onClick = { withMicPermission(onToggleWakeWord) },
                            testTag = "voice_wake_toggle_button",
                            modifier = Modifier.weight(1f)
                        )
                        GmbSecondaryButton(
                            text = "One-time Speak",
                            onClick = { withMicPermission(onOneTimeSpeak) },
                            testTag = "voice_onetime_button",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    GmbSecondaryButton(
                        text = "🔊 Test ULTRON Voice",
                        onClick = onTestSonex,
                        testTag = "voice_test_sonex_button",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = state.ttsStatus,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = if (state.lastVoiceTranscript.isBlank()) "Example: \"Hey Ultron, open my tasks\""
                        else "Heard: ${state.lastVoiceTranscript}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (state.lastVoiceTranscript.isBlank()) palette.muted else palette.cyan,
                        textAlign = TextAlign.Center
                    )

                    state.pendingExternalLink?.let { link ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = palette.panel2,
                            border = BorderStroke(1.dp, palette.cyan)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = link.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.text
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GmbPrimaryButton(
                                        text = "Open in Browser",
                                        onClick = {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                                            }
                                            onDismissExternalLink()
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    GmbSecondaryButton(
                                        text = "Dismiss",
                                        onClick = onDismissExternalLink
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GmbPrimaryButton(
                            text = "Send last transcript",
                            enabled = state.lastVoiceTranscript.isNotBlank(),
                            onClick = onSendLastTranscript,
                            testTag = "voice_send_transcript_button",
                            modifier = Modifier.weight(1f)
                        )
                        GmbSecondaryButton(
                            text = "Stop microphone",
                            onClick = onStopMic,
                            testTag = "voice_stop_button",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Voice delivery sliders
                    GmbPanel(contentPadding = 14.dp) {
                        Text(
                            text = "Voice delivery",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.text
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Phone fallback speaking speed (${(state.settings.voiceRate * 100).roundToInt() / 100f}x)",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                        Slider(
                            value = state.settings.voiceRate,
                            onValueChange = onVoiceRateChanged,
                            valueRange = 0.75f..1.35f,
                            colors = SliderDefaults.colors(thumbColor = palette.cyan, activeTrackColor = palette.cyan)
                        )
                        Text(
                            text = "Phone fallback voice pitch (${(state.settings.voicePitch * 100).roundToInt() / 100f}x)",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                        Slider(
                            value = state.settings.voicePitch,
                            onValueChange = onVoicePitchChanged,
                            valueRange = 0.80f..1.30f,
                            colors = SliderDefaults.colors(thumbColor = palette.cyan, activeTrackColor = palette.cyan)
                        )
                        Text(
                            text = "SonexLabs voice uses its selected provider voice; these sliders tune the phone fallback voice.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Privacy: wake-word listening works only while this app is open and active in the foreground. It stops automatically when backgrounded.",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            GmbPanel {
                Text(
                    text = "Quick voice commands",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "\"Hey Ultron, open chat\" · \"open tasks\" · \"open memory\" · \"open vision\" · \"open jarvis\" · \"stop listening\" · \"mute replies\" · \"unmute replies\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted
                )
            }
        }
    }
}
