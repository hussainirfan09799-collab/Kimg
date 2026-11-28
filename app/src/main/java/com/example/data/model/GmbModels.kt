package com.example.data.model

import kotlinx.serialization.Serializable

@Serializable
sealed interface ScreenRoute {
    @Serializable data object Home : ScreenRoute
    @Serializable data object Auth : ScreenRoute
    @Serializable data object Chat : ScreenRoute
    @Serializable data object Tasks : ScreenRoute
    @Serializable data object Memory : ScreenRoute
    @Serializable data object Voice : ScreenRoute
    @Serializable data object Vision : ScreenRoute
    @Serializable data object Build : ScreenRoute
    @Serializable data object Connect : ScreenRoute
    @Serializable data object Jarvis : ScreenRoute
    @Serializable data object Deploy : ScreenRoute
}

@Serializable
data class UserSession(
    val accessToken: String,
    val refreshToken: String = "",
    val userId: String,
    val email: String,
    val expiresAtEpochSec: Long = 0L
)

@Serializable
data class ChatMessage(
    val id: String,
    val role: String, // "user" or "ai"
    val content: String,
    val isPending: Boolean = false
)

@Serializable
data class TaskItem(
    val localId: String,
    val cloudId: String? = null,
    val text: String,
    val done: Boolean = false
)

enum class MemoryCategory(val key: String, val label: String) {
    PERSONAL_NOTE("personal_note", "Notes"),
    PROJECT("project", "Projects"),
    SKILL("skill", "Skills"),
    CONTEXT("context", "Context");

    companion object {
        fun fromKey(key: String?): MemoryCategory =
            entries.firstOrNull { it.key == key } ?: PERSONAL_NOTE
    }
}

@Serializable
data class MemoryItem(
    val localId: String,
    val cloudId: String? = null,
    val category: String = MemoryCategory.PERSONAL_NOTE.key,
    val content: String
)

@Serializable
data class RoutineItem(
    val id: String,
    val name: String,
    val action: String
)

data class VisionImagePayload(
    val mimeType: String,
    val base64Data: String
)

enum class JarvisTab(val id: String, val title: String, val subtitle: String) {
    ABILITIES("abilities", "Abilities & Skills", "Enable modules and add skills"),
    SPEAKING("speaking", "Speaking", "Voice, tone and reply mode"),
    LISTENING("listening", "Listening", "Wake word and mic settings"),
    SHORTCUTS("shortcuts", "Shortcuts", "Quick actions and voice commands"),
    ROUTINES("routines", "Routines", "Saved routines you can run"),
    PERMISSIONS("permissions", "Permissions", "Mic, camera, screen and files"),
    GENERAL("general", "General", "Language, appearance and defaults"),
    BRAIN("brain", "Second Brain", "Open notes, projects and skills")
}

@Serializable
data class JarvisSettings(
    val replyStyle: String = "balanced",
    val spokenReplies: Boolean = true,
    val replyLanguage: String = "auto",
    val autoListen: Boolean = true,
    val wakePhrase: String = "Hey Ultron",
    val speechLanguage: String = "hi-IN",
    val assistantName: String = "ULTRON",
    val appTheme: String = "dark",
    val confirmExternal: Boolean = true,
    val voiceRate: Float = 1.0f,
    val voicePitch: Float = 1.0f,
    val abilityChat: Boolean = true,
    val abilityVision: Boolean = true,
    val abilityVoice: Boolean = true,
    val abilitySonex: Boolean = true,
    val abilityTasks: Boolean = true,
    val abilityMemory: Boolean = true
)

sealed interface VoiceCommandResult {
    data class Navigate(val route: ScreenRoute) : VoiceCommandResult
    data object MuteReplies : VoiceCommandResult
    data object UnmuteReplies : VoiceCommandResult
    data object StopListening : VoiceCommandResult
    data class OpenUrl(val url: String) : VoiceCommandResult
    data class WebSearch(val query: String, val url: String) : VoiceCommandResult
    data class AskAi(val prompt: String) : VoiceCommandResult
}
