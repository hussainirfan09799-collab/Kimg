package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.JarvisSettings
import com.example.data.model.JarvisTab
import com.example.data.model.MemoryCategory
import com.example.ui.GmbUiState
import com.example.ui.components.GmbBackHeader
import com.example.ui.components.GmbPanel
import com.example.ui.components.GmbPrimaryButton
import com.example.ui.components.GmbSecondaryButton
import com.example.ui.components.GmbTextField
import com.example.ui.components.GmbTileCard
import com.example.ui.theme.LocalUltronPalette

@Composable
fun JarvisScreen(
    state: GmbUiState,
    isWideLayout: Boolean,
    onBackHome: () -> Unit,
    onSelectTab: (JarvisTab) -> Unit,
    onUpdateSettings: ((JarvisSettings) -> JarvisSettings, String?) -> Unit,
    onAddSkill: (String) -> Unit,
    onDeleteSkill: (Int) -> Unit,
    onAddRoutine: (String, String) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onRunShortcut: (String) -> Unit,
    onSelectBrainFolder: (MemoryCategory) -> Unit,
    onOpenBrainFolder: () -> Unit,
    onSetPermissionStatus: (String) -> Unit,
    onSetFilesSummary: (String) -> Unit,
    onRefreshNativePermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBackHome() }
    val palette = LocalUltronPalette.current
    val context = LocalContext.current

    val micPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSetPermissionStatus(
            if (granted) "Android microphone permission: granted."
            else "Android microphone permission: denied."
        )
        onRefreshNativePermissions()
    }

    val camPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onSetPermissionStatus(
            if (granted) "Android camera permission: granted."
            else "Android camera permission: denied."
        )
        onRefreshNativePermissions()
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isEmpty()) {
            onSetFilesSummary("No files selected.")
        } else {
            val summary = uris.joinToString(" · ") { uri ->
                var name = uri.lastPathSegment ?: "file"
                var sizeKb = 0L
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                        if (sizeIdx >= 0) sizeKb = (cursor.getLong(sizeIdx) / 1024L)
                    }
                }
                "$name ($sizeKb KB)"
            }
            onSetFilesSummary(summary)
        }
    }

    val tabIcons = mapOf(
        JarvisTab.ABILITIES to Icons.Filled.Extension,
        JarvisTab.SPEAKING to Icons.Filled.VolumeUp,
        JarvisTab.LISTENING to Icons.Filled.Hearing,
        JarvisTab.SHORTCUTS to Icons.Filled.Keyboard,
        JarvisTab.ROUTINES to Icons.Filled.Repeat,
        JarvisTab.PERMISSIONS to Icons.Filled.Security,
        JarvisTab.GENERAL to Icons.Filled.Settings,
        JarvisTab.BRAIN to Icons.Filled.FolderSpecial
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 1040.dp)) {
            GmbBackHeader(title = "🛰️ JARVIS CONTROL CENTER", onBack = onBackHome)

            GmbPanel {
                Text(
                    text = "System profile",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.text
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Choose how GMB responds and which device capabilities you allow.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted
                )
                Spacer(modifier = Modifier.height(12.dp))

                val cols = if (isWideLayout) 4 else 2
                val rows = JarvisTab.entries.chunked(cols)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowTabs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowTabs.forEach { tab ->
                                val selected = tab == state.selectedJarvisTab
                                GmbTileCard(
                                    title = tab.title,
                                    subtitle = tab.subtitle,
                                    icon = tabIcons[tab] ?: Icons.Filled.Settings,
                                    iconTint = if (selected) palette.orange else palette.cyan,
                                    testTag = "jarvis_tab_${tab.id}",
                                    onClick = { onSelectTab(tab) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(cols - rowTabs.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (state.selectedJarvisTab) {
                JarvisTab.ABILITIES -> AbilitiesPanel(
                    state = state,
                    onUpdateSettings = onUpdateSettings,
                    onAddSkill = onAddSkill,
                    onDeleteSkill = onDeleteSkill
                )
                JarvisTab.SPEAKING -> SpeakingPanel(
                    settings = state.settings,
                    statusMessage = state.generalSettingsStatus,
                    onUpdateSettings = onUpdateSettings
                )
                JarvisTab.LISTENING -> ListeningPanel(
                    settings = state.settings,
                    statusMessage = state.generalSettingsStatus,
                    onUpdateSettings = onUpdateSettings
                )
                JarvisTab.SHORTCUTS -> ShortcutsPanel(onRunShortcut = onRunShortcut)
                JarvisTab.ROUTINES -> RoutinesPanel(
                    state = state,
                    onAddRoutine = onAddRoutine,
                    onDeleteRoutine = onDeleteRoutine,
                    onRunShortcut = onRunShortcut
                )
                JarvisTab.PERMISSIONS -> PermissionsPanel(
                    state = state,
                    onCheckMic = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            onSetPermissionStatus("Microphone permission granted.")
                            onRefreshNativePermissions()
                        } else {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    onCheckCamera = {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            onSetPermissionStatus("Camera permission granted.")
                            onRefreshNativePermissions()
                        } else {
                            camPermLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    onPickFiles = { filePickerLauncher.launch(arrayOf("*/*")) },
                    onRefreshNative = onRefreshNativePermissions,
                    onOpenSystemSettings = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                        context.startActivity(intent)
                        onSetPermissionStatus("Opened Android app settings.")
                    }
                )
                JarvisTab.GENERAL -> GeneralPanel(
                    settings = state.settings,
                    statusMessage = state.generalSettingsStatus,
                    onUpdateSettings = onUpdateSettings
                )
                JarvisTab.BRAIN -> BrainPanel(
                    selected = state.selectedBrainFolder,
                    onSelect = onSelectBrainFolder,
                    onOpen = onOpenBrainFolder
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SwitchSettingRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalUltronPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.text,
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = palette.cyan, checkedTrackColor = palette.cyan.copy(alpha = 0.4f))
        )
    }
    HorizontalDivider(color = palette.line.copy(alpha = 0.5f))
}

@Composable
private fun DropdownSettingRow(
    label: String,
    currentLabel: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    val palette = LocalUltronPalette.current
    var expanded by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.text,
            modifier = Modifier.weight(1f)
        )
        Box {
            GmbSecondaryButton(
                text = currentLabel,
                onClick = { expanded = true }
            )
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (key, title) ->
                    DropdownMenuItem(
                        text = { Text(title) },
                        onClick = {
                            onSelect(key)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
    HorizontalDivider(color = palette.line.copy(alpha = 0.5f))
}

@Composable
private fun AbilitiesPanel(
    state: GmbUiState,
    onUpdateSettings: ((JarvisSettings) -> JarvisSettings, String?) -> Unit,
    onAddSkill: (String) -> Unit,
    onDeleteSkill: (Int) -> Unit
) {
    val palette = LocalUltronPalette.current
    var skillInput by rememberSaveable { mutableStateOf("") }
    GmbPanel {
        Text("Abilities & Skills", style = MaterialTheme.typography.titleMedium, color = palette.text)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Enable or disable built-in abilities for the GMB app.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.muted
        )
        Spacer(modifier = Modifier.height(8.dp))

        SwitchSettingRow("AI chat and reasoning", state.settings.abilityChat) { c ->
            onUpdateSettings({ it.copy(abilityChat = c) }, null)
        }
        SwitchSettingRow("Live Vision (shared still frame)", state.settings.abilityVision) { c ->
            onUpdateSettings({ it.copy(abilityVision = c) }, null)
        }
        SwitchSettingRow("Voice input and wake phrase", state.settings.abilityVoice) { c ->
            onUpdateSettings({ it.copy(abilityVoice = c) }, null)
        }
        SwitchSettingRow("SonexLabs voice replies", state.settings.abilitySonex) { c ->
            onUpdateSettings({ it.copy(abilitySonex = c) }, null)
        }
        SwitchSettingRow("Tasks and reminders list", state.settings.abilityTasks) { c ->
            onUpdateSettings({ it.copy(abilityTasks = c) }, null)
        }
        SwitchSettingRow("Second Brain memory", state.settings.abilityMemory) { c ->
            onUpdateSettings({ it.copy(abilityMemory = c) }, null)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GmbTextField(
                value = skillInput,
                onValueChange = { skillInput = it },
                placeholder = "Add a personal skill or instruction",
                testTag = "jarvis_skill_input",
                modifier = Modifier.weight(1f)
            )
            GmbPrimaryButton(
                text = "Add skill",
                onClick = {
                    if (skillInput.isNotBlank()) {
                        onAddSkill(skillInput)
                        skillInput = ""
                    }
                },
                testTag = "jarvis_add_skill_button"
            )
        }

        state.skillSyncError?.let { err ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(err, style = MaterialTheme.typography.labelSmall, color = palette.error)
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (state.customSkills.isEmpty()) {
            Text("No custom skills saved yet.", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
        } else {
            state.customSkills.forEachIndexed { idx, skill ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(skill, style = MaterialTheme.typography.bodyLarge, color = palette.text, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onDeleteSkill(idx) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.Close, contentDescription = "Delete skill", tint = palette.cyan)
                    }
                }
                HorizontalDivider(color = palette.line.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun SpeakingPanel(
    settings: JarvisSettings,
    statusMessage: String,
    onUpdateSettings: ((JarvisSettings) -> JarvisSettings, String?) -> Unit
) {
    val palette = LocalUltronPalette.current
    val styles = listOf("balanced" to "Balanced", "concise" to "Concise", "detailed" to "Detailed", "friendly" to "Friendly")
    val langs = listOf("auto" to "Auto detect", "hi" to "Hindi", "hinglish" to "Hinglish", "en" to "English")

    var replyStyle by remember(settings.replyStyle) { mutableStateOf(settings.replyStyle) }
    var spokenReplies by remember(settings.spokenReplies) { mutableStateOf(settings.spokenReplies) }
    var replyLang by remember(settings.replyLanguage) { mutableStateOf(settings.replyLanguage) }

    GmbPanel {
        Text("Speaking preferences", style = MaterialTheme.typography.titleMedium, color = palette.text)
        Spacer(modifier = Modifier.height(8.dp))
        DropdownSettingRow(
            label = "Reply style",
            currentLabel = styles.firstOrNull { it.first == replyStyle }?.second ?: "Balanced",
            options = styles,
            onSelect = { replyStyle = it }
        )
        SwitchSettingRow("Spoken replies", spokenReplies) { spokenReplies = it }
        DropdownSettingRow(
            label = "Preferred language",
            currentLabel = langs.firstOrNull { it.first == replyLang }?.second ?: "Auto detect",
            options = langs,
            onSelect = { replyLang = it }
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "SonexLabs TTS is the configured cloud voice. These settings choose reply behavior.",
            style = MaterialTheme.typography.labelSmall,
            color = palette.muted
        )
        Spacer(modifier = Modifier.height(10.dp))
        GmbPrimaryButton(
            text = "Save speaking settings",
            onClick = {
                onUpdateSettings(
                    { it.copy(replyStyle = replyStyle, spokenReplies = spokenReplies, replyLanguage = replyLang) },
                    "Speaking preferences saved."
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (statusMessage.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(statusMessage, style = MaterialTheme.typography.labelSmall, color = palette.green)
        }
    }
}

@Composable
private fun ListeningPanel(
    settings: JarvisSettings,
    statusMessage: String,
    onUpdateSettings: ((JarvisSettings) -> JarvisSettings, String?) -> Unit
) {
    val palette = LocalUltronPalette.current
    val langs = listOf("hi-IN" to "Hindi / Hinglish", "en-IN" to "English (India)", "en-US" to "English (US)")
    var autoListen by remember(settings.autoListen) { mutableStateOf(settings.autoListen) }
    var wakePhrase by remember(settings.wakePhrase) { mutableStateOf(settings.wakePhrase) }
    var speechLang by remember(settings.speechLanguage) { mutableStateOf(settings.speechLanguage) }

    GmbPanel {
        Text("Listening preferences", style = MaterialTheme.typography.titleMedium, color = palette.text)
        Spacer(modifier = Modifier.height(8.dp))
        SwitchSettingRow("Auto-restart wake listener while app is active", autoListen) { autoListen = it }
        Spacer(modifier = Modifier.height(8.dp))
        Text("Wake phrase", style = MaterialTheme.typography.labelSmall, color = palette.muted)
        Spacer(modifier = Modifier.height(4.dp))
        GmbTextField(
            value = wakePhrase,
            onValueChange = { if (it.length <= 40) wakePhrase = it },
            placeholder = "Hey Ultron"
        )
        Spacer(modifier = Modifier.height(8.dp))
        DropdownSettingRow(
            label = "Speech language",
            currentLabel = langs.firstOrNull { it.first == speechLang }?.second ?: "Hindi / Hinglish",
            options = langs,
            onSelect = { speechLang = it }
        )
        Spacer(modifier = Modifier.height(10.dp))
        GmbPrimaryButton(
            text = "Save listening settings",
            onClick = {
                onUpdateSettings(
                    { it.copy(autoListen = autoListen, wakePhrase = wakePhrase, speechLanguage = speechLang) },
                    "Listening preferences saved."
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (statusMessage.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(statusMessage, style = MaterialTheme.typography.labelSmall, color = palette.green)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Android speech recognition stops when the app is backgrounded. This is not an always-on background service.",
            style = MaterialTheme.typography.labelSmall,
            color = palette.muted
        )
    }
}

@Composable
private fun ShortcutsPanel(onRunShortcut: (String) -> Unit) {
    val palette = LocalUltronPalette.current
    val items = listOf(
        "chat" to "Open Chat",
        "tasks" to "Open Tasks",
        "memory" to "Open Memory",
        "vision" to "Open Vision",
        "voice" to "Open Voice",
        "connect" to "Connections"
    )
    GmbPanel {
        Text("Shortcuts", style = MaterialTheme.typography.titleMedium, color = palette.text)
        Spacer(modifier = Modifier.height(10.dp))
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { (action, label) ->
                    GmbSecondaryButton(
                        text = label,
                        onClick = { onRunShortcut(action) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Voice examples: \"Hey Ultron, open vision\", \"open memory\", \"search the web for SpaceX launches\", \"open youtube.com\".",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.muted
        )
    }
}

@Composable
private fun RoutinesPanel(
    state: GmbUiState,
    onAddRoutine: (String, String) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onRunShortcut: (String) -> Unit
) {
    val palette = LocalUltronPalette.current
    val actions = listOf(
        "chat" to "Open AI chat",
        "tasks" to "Open tasks",
        "memory" to "Open second brain",
        "vision" to "Open live vision",
        "voice" to "Open voice control"
    )
    var name by rememberSaveable { mutableStateOf("") }
    var selectedAction by rememberSaveable { mutableStateOf("chat") }

    GmbPanel {
        Text("Routines", style = MaterialTheme.typography.titleMedium, color = palette.text)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Create repeatable actions. Routines run when you tap Run.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.muted
        )
        Spacer(modifier = Modifier.height(10.dp))
        GmbTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = "Routine name",
            testTag = "routine_name_input"
        )
        DropdownSettingRow(
            label = "Action",
            currentLabel = actions.firstOrNull { it.first == selectedAction }?.second ?: "Open AI chat",
            options = actions,
            onSelect = { selectedAction = it }
        )
        Spacer(modifier = Modifier.height(10.dp))
        GmbPrimaryButton(
            text = "Save routine",
            onClick = {
                if (name.isNotBlank()) {
                    onAddRoutine(name, selectedAction)
                    name = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (state.routines.isEmpty()) {
            Text("No routines yet.", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
        } else {
            state.routines.forEach { r ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(r.name, style = MaterialTheme.typography.bodyLarge, color = palette.text)
                        Text("→ ${r.action}", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                    }
                    GmbPrimaryButton(text = "Run", onClick = { onRunShortcut(r.action) })
                    IconButton(onClick = { onDeleteRoutine(r.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Filled.Close, contentDescription = "Delete routine", tint = palette.cyan)
                    }
                }
                HorizontalDivider(color = palette.line.copy(alpha = 0.5f))
            }
        }
    }
}

@Composable
private fun PermissionsPanel(
    state: GmbUiState,
    onCheckMic: () -> Unit,
    onCheckCamera: () -> Unit,
    onPickFiles: () -> Unit,
    onRefreshNative: () -> Unit,
    onOpenSystemSettings: () -> Unit
) {
    val palette = LocalUltronPalette.current
    GmbPanel {
        Text("Permissions & device access", style = MaterialTheme.typography.titleMedium, color = palette.text)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Request access only when you tap each button. You can revoke permissions anytime in Android App Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.muted
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GmbPrimaryButton(text = "Check microphone", onClick = onCheckMic, modifier = Modifier.weight(1f))
            GmbSecondaryButton(text = "Check camera", onClick = onCheckCamera, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(state.permissionCheckStatus, style = MaterialTheme.typography.labelSmall, color = palette.cyan)
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("File access", style = MaterialTheme.typography.bodyLarge, color = palette.text)
            GmbSecondaryButton(text = "Choose files", onClick = onPickFiles)
        }
        if (state.selectedFilesSummary.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(state.selectedFilesSummary, style = MaterialTheme.typography.labelSmall, color = palette.muted)
        }
        Spacer(modifier = Modifier.height(14.dp))
        GmbPanel(contentPadding = 12.dp) {
            Text("Native device security", style = MaterialTheme.typography.titleMedium, color = palette.text)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Running on: Android Native", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GmbSecondaryButton(text = "Refresh status", onClick = onRefreshNative, modifier = Modifier.weight(1f))
                GmbSecondaryButton(text = "App settings", onClick = onOpenSystemSettings, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(state.nativePermissionStatus, style = MaterialTheme.typography.labelSmall, color = palette.green)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Native access is requested only after a visible action. No background microphone service, hidden screen capture, or silent file access is enabled.",
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted
            )
        }
    }
}

@Composable
private fun GeneralPanel(
    settings: JarvisSettings,
    statusMessage: String,
    onUpdateSettings: ((JarvisSettings) -> JarvisSettings, String?) -> Unit
) {
    val palette = LocalUltronPalette.current
    val themes = listOf("dark" to "Dark futuristic", "midnight" to "Midnight blue")
    var assistantName by remember(settings.assistantName) { mutableStateOf(settings.assistantName) }
    var appTheme by remember(settings.appTheme) { mutableStateOf(settings.appTheme) }
    var confirmExternal by remember(settings.confirmExternal) { mutableStateOf(settings.confirmExternal) }

    GmbPanel {
        Text("General settings", style = MaterialTheme.typography.titleMedium, color = palette.text)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Assistant name", style = MaterialTheme.typography.labelSmall, color = palette.muted)
        Spacer(modifier = Modifier.height(4.dp))
        GmbTextField(
            value = assistantName,
            onValueChange = { if (it.length <= 24) assistantName = it },
            placeholder = "ULTRON"
        )
        Spacer(modifier = Modifier.height(8.dp))
        DropdownSettingRow(
            label = "Theme",
            currentLabel = themes.firstOrNull { it.first == appTheme }?.second ?: "Dark futuristic",
            options = themes,
            onSelect = { appTheme = it }
        )
        SwitchSettingRow("Confirm before external website navigation", confirmExternal) { confirmExternal = it }
        Spacer(modifier = Modifier.height(10.dp))
        GmbPrimaryButton(
            text = "Save general settings",
            onClick = {
                onUpdateSettings(
                    {
                        it.copy(
                            assistantName = assistantName.ifBlank { "ULTRON" },
                            appTheme = appTheme,
                            confirmExternal = confirmExternal
                        )
                    },
                    "General settings saved."
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
        if (statusMessage.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(statusMessage, style = MaterialTheme.typography.labelSmall, color = palette.green)
        }
    }
}

@Composable
private fun BrainPanel(
    selected: MemoryCategory,
    onSelect: (MemoryCategory) -> Unit,
    onOpen: () -> Unit
) {
    val palette = LocalUltronPalette.current
    GmbPanel {
        Text("Second Brain", style = MaterialTheme.typography.titleMedium, color = palette.text)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Your existing cloud/local memory folders are kept intact.",
            style = MaterialTheme.typography.bodyMedium,
            color = palette.muted
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MemoryCategory.entries.forEach { cat ->
                if (cat == selected) {
                    GmbPrimaryButton(text = cat.label, onClick = { onSelect(cat) })
                } else {
                    GmbSecondaryButton(text = cat.label, onClick = { onSelect(cat) })
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        GmbPrimaryButton(
            text = "Open selected folder",
            onClick = onOpen,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
