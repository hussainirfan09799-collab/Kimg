package com.example.ui

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.UltronAudioManager
import com.example.data.local.GmbPreferencesStore
import com.example.data.model.ChatMessage
import com.example.data.model.JarvisSettings
import com.example.data.model.JarvisTab
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem
import com.example.data.model.RoutineItem
import com.example.data.model.ScreenRoute
import com.example.data.model.TaskItem
import com.example.data.model.UserSession
import com.example.data.model.VisionImagePayload
import com.example.data.remote.SupabaseApiClient
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.net.URLEncoder
import java.util.UUID

data class ExternalLinkRequest(
    val label: String,
    val url: String
)

data class GmbUiState(
    val systemStatus: String = "SYSTEM READY",
    val systemOk: Boolean = true,
    val session: UserSession? = null,
    val authModeLogin: Boolean = true,
    val authBusy: Boolean = false,
    val authMessage: String = "Use your GMB account. Your password is handled by Supabase Auth.",
    val authMessageIsError: Boolean = false,
    val authMessageIsSuccess: Boolean = false,
    val dbConnectionState: String = "Connected",

    val activeConversationId: String? = null,
    val chatMessages: List<ChatMessage> = listOf(
        ChatMessage(
            id = "greeting",
            role = "ai",
            content = "Namaste! Main GMB hoon. Hindi, Hinglish ya English mein kuch bhi poochho."
        )
    ),
    val chatInput: String = "",
    val chatSending: Boolean = false,
    val chatStatus: String = "Sign in required to use AI.",
    val readReplies: Boolean = true,

    val tasks: List<TaskItem> = emptyList(),
    val memories: List<MemoryItem> = emptyList(),
    val selectedMemoryCategory: MemoryCategory = MemoryCategory.PERSONAL_NOTE,
    val memoryError: String? = null,

    val wakeEnabled: Boolean = false,
    val wakeWaiting: Boolean = false,
    val isListening: Boolean = false,
    val wakeStatusLabel: String = "Microphone off",
    val voiceInfo: String = "Tap Enable Wake Word, keep this screen open, then say \"Hey Ultron\" followed by your command. Microphone use is visible and can be stopped anytime.",
    val lastVoiceTranscript: String = "",
    val ttsStatus: String = "SonexLabs voice: ready to test after sign-in",
    val pendingExternalLink: ExternalLinkRequest? = null,

    val visionActiveKind: String? = null, // "camera" or null
    val visionStatus: String = "Camera/screen is off. No capture is happening.",

    val selectedJarvisTab: JarvisTab = JarvisTab.ABILITIES,
    val settings: JarvisSettings = JarvisSettings(),
    val customSkills: List<String> = emptyList(),
    val skillSyncError: String? = null,
    val routines: List<RoutineItem> = emptyList(),
    val selectedBrainFolder: MemoryCategory = MemoryCategory.PERSONAL_NOTE,
    val permissionCheckStatus: String = "No new permission requested yet.",
    val nativePermissionStatus: String = "Checking Android permissions…",
    val selectedFilesSummary: String = "",
    val generalSettingsStatus: String = ""
)

class GmbViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = GmbPreferencesStore(application)
    private val api = SupabaseApiClient()
    val audio = UltronAudioManager(application)

    private val _uiState = MutableStateFlow(GmbUiState())
    val uiState: StateFlow<GmbUiState> = _uiState.asStateFlow()

    private val _navigationEvents = MutableSharedFlow<ScreenRoute>(extraBufferCapacity = 4)
    val navigationEvents: SharedFlow<ScreenRoute> = _navigationEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            val savedSession = prefs.loadSession()
            val savedTasks = prefs.loadTasks()
            val savedMemories = prefs.loadMemories()
            val savedSettings = prefs.loadSettings()
            val savedSkills = prefs.loadSkills()
            val savedRoutines = prefs.loadRoutines()

            _uiState.update {
                it.copy(
                    session = savedSession,
                    tasks = savedTasks,
                    memories = savedMemories,
                    settings = savedSettings,
                    readReplies = savedSettings.spokenReplies,
                    customSkills = savedSkills,
                    routines = savedRoutines,
                    chatStatus = if (savedSession != null) "AI ready · Signed in" else "Sign in required to use AI.",
                    dbConnectionState = if (savedSession != null) "Signed in" else "Connected"
                )
            }
            refreshNativePermissionStatus(application)
            if (savedSession != null) {
                refreshSessionAndSync(savedSession)
            }
        }
    }

    private suspend fun refreshSessionAndSync(current: UserSession) {
        var activeSession = current
        val nowSec = System.currentTimeMillis() / 1000L
        if (current.expiresAtEpochSec > 0 && current.expiresAtEpochSec - 60 < nowSec && current.refreshToken.isNotBlank()) {
            api.refreshSession(current.refreshToken).onSuccess { refreshed ->
                activeSession = refreshed
                prefs.saveSession(refreshed)
                _uiState.update { it.copy(session = refreshed) }
            }
        }
        syncCloudData(activeSession)
    }

    private fun syncCloudData(session: UserSession) {
        viewModelScope.launch {
            api.loadLatestConversation(session).onSuccess { (convId, msgs) ->
                if (convId != null && msgs.isNotEmpty()) {
                    _uiState.update { it.copy(activeConversationId = convId, chatMessages = msgs) }
                }
            }
        }
        viewModelScope.launch {
            api.fetchTasks(session).onSuccess { cloudTasks ->
                prefs.saveTasks(cloudTasks)
                _uiState.update { it.copy(tasks = cloudTasks) }
            }
        }
        viewModelScope.launch {
            api.fetchMemories(session).onSuccess { cloudMemories ->
                val existingLocal = _uiState.value.memories
                val keys = cloudMemories.map { "${it.category}|${it.content}" }.toSet()
                val merged = cloudMemories + existingLocal.filter { "${it.category}|${it.content}" !in keys }
                prefs.saveMemories(merged)
                _uiState.update { it.copy(memories = merged) }
            }
        }
    }

    fun setAuthMode(login: Boolean) {
        _uiState.update {
            it.copy(
                authModeLogin = login,
                authMessage = if (login) "Sign in to your GMB account." else "Create your account with email and password.",
                authMessageIsError = false,
                authMessageIsSuccess = false
            )
        }
    }

    fun submitAuth(email: String, password: String) {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank() || password.length < 6) {
            _uiState.update {
                it.copy(
                    authMessage = "Enter a valid email and a password of at least 6 characters.",
                    authMessageIsError = true,
                    authMessageIsSuccess = false
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authMessage = "Please wait…", authMessageIsError = false, authMessageIsSuccess = false) }
            if (_uiState.value.authModeLogin) {
                api.signIn(cleanEmail, password).onSuccess { session ->
                    prefs.saveSession(session)
                    _uiState.update {
                        it.copy(
                            session = session,
                            authBusy = false,
                            authMessage = "Signed in successfully.",
                            authMessageIsSuccess = true,
                            authMessageIsError = false,
                            chatStatus = "AI ready · Signed in",
                            dbConnectionState = "Signed in"
                        )
                    }
                    syncCloudData(session)
                    _navigationEvents.tryEmit(ScreenRoute.Chat)
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            authBusy = false,
                            authMessage = err.message ?: "Sign in failed",
                            authMessageIsError = true,
                            authMessageIsSuccess = false
                        )
                    }
                }
            } else {
                api.signUp(cleanEmail, password).onSuccess { outcome ->
                    when (outcome) {
                        is SupabaseApiClient.AuthOutcome.ConfirmationRequired -> {
                            _uiState.update {
                                it.copy(
                                    authBusy = false,
                                    authMessage = "Account created. Check your email if confirmation is enabled, then login.",
                                    authMessageIsSuccess = true,
                                    authMessageIsError = false
                                )
                            }
                        }
                        is SupabaseApiClient.AuthOutcome.SignedIn -> {
                            prefs.saveSession(outcome.session)
                            _uiState.update {
                                it.copy(
                                    session = outcome.session,
                                    authBusy = false,
                                    authMessage = "Signed in successfully.",
                                    authMessageIsSuccess = true,
                                    authMessageIsError = false,
                                    chatStatus = "AI ready · Signed in",
                                    dbConnectionState = "Signed in"
                                )
                            }
                            syncCloudData(outcome.session)
                            _navigationEvents.tryEmit(ScreenRoute.Chat)
                        }
                    }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(
                            authBusy = false,
                            authMessage = err.message ?: "Sign up failed",
                            authMessageIsError = true,
                            authMessageIsSuccess = false
                        )
                    }
                }
            }
        }
    }

    fun signOut() {
        val currentToken = _uiState.value.session?.accessToken
        viewModelScope.launch {
            if (!currentToken.isNullOrBlank()) {
                api.signOut(currentToken)
            }
            prefs.saveSession(null)
            _uiState.update {
                it.copy(
                    session = null,
                    activeConversationId = null,
                    chatStatus = "Sign in required to use AI.",
                    dbConnectionState = "Connected",
                    authMessage = "Signed out.",
                    authMessageIsError = false,
                    authMessageIsSuccess = false
                )
            }
            _navigationEvents.tryEmit(ScreenRoute.Home)
        }
    }

    fun updateChatInput(value: String) {
        _uiState.update { it.copy(chatInput = value) }
    }

    fun clearChat() {
        _uiState.update {
            it.copy(
                activeConversationId = null,
                chatMessages = listOf(
                    ChatMessage(
                        id = "new_${System.currentTimeMillis()}",
                        role = "ai",
                        content = "New chat started. Ask me anything."
                    )
                )
            )
        }
    }

    fun toggleReadReplies() {
        val next = !_uiState.value.readReplies
        if (!next) audio.stopAllAudio()
        _uiState.update { it.copy(readReplies = next) }
    }

    fun askGmb(rawMessage: String, visionImage: VisionImagePayload? = null) {
        val message = rawMessage.trim()
        if (message.isBlank()) return
        val session = _uiState.value.session
        if (session == null) {
            _uiState.update {
                it.copy(
                    authMessage = "Please login or create an account before chatting.",
                    authMessageIsError = false
                )
            }
            _navigationEvents.tryEmit(ScreenRoute.Auth)
            return
        }

        val userMsg = ChatMessage(id = UUID.randomUUID().toString(), role = "user", content = message)
        val pendingMsg = ChatMessage(id = "pending_${System.currentTimeMillis()}", role = "ai", content = "GMB is thinking…", isPending = true)

        _uiState.update {
            it.copy(
                chatInput = "",
                chatSending = true,
                chatStatus = "GMB is thinking…",
                chatMessages = it.chatMessages + userMsg + pendingMsg
            )
        }

        viewModelScope.launch {
            val ensuredConvId = api.ensureConversation(session, _uiState.value.activeConversationId, message).getOrNull()
            if (ensuredConvId != null) {
                _uiState.update { it.copy(activeConversationId = ensuredConvId) }
                api.saveChatMessage(session, ensuredConvId, "user", message)
            }

            val result = api.askGmbChat(
                session = session,
                message = message,
                conversationId = _uiState.value.activeConversationId,
                settings = _uiState.value.settings,
                visionImage = visionImage
            )

            result.onSuccess { reply ->
                val aiMsg = ChatMessage(id = UUID.randomUUID().toString(), role = "ai", content = reply)
                _uiState.update { state ->
                    state.copy(
                        chatSending = false,
                        chatStatus = "Reply received",
                        chatMessages = state.chatMessages.filterNot { it.isPending } + aiMsg
                    )
                }
                val cid = _uiState.value.activeConversationId
                if (cid != null) {
                    api.saveChatMessage(session, cid, "assistant", reply)
                }
                if (_uiState.value.readReplies) {
                    speakAiReply(reply)
                }
            }.onFailure { err ->
                val errText = "GMB error: ${err.message ?: "Could not reach GMB server."}"
                val errMsg = ChatMessage(id = UUID.randomUUID().toString(), role = "ai", content = errText)
                _uiState.update { state ->
                    state.copy(
                        chatSending = false,
                        chatStatus = "Could not get reply",
                        chatMessages = state.chatMessages.filterNot { it.isPending } + errMsg
                    )
                }
            }
        }
    }

    fun speakAiReply(text: String) {
        val state = _uiState.value
        val session = state.session
        val useSonex = state.settings.abilitySonex && session != null
        if (!useSonex) {
            audio.speakFallback(text, state.settings.voiceRate, state.settings.voicePitch)
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(ttsStatus = "SonexLabs is creating ULTRON voice…") }
            api.requestSonexTts(session!!, text).onSuccess { mp3 ->
                audio.playMp3Bytes(
                    bytes = mp3,
                    onEnded = { },
                    onError = { err ->
                        _uiState.update { it.copy(ttsStatus = "SonexLabs unavailable: $err · using phone voice") }
                        audio.speakFallback(text, _uiState.value.settings.voiceRate, _uiState.value.settings.voicePitch)
                    }
                )
                _uiState.update { it.copy(ttsStatus = "SonexLabs ULTRON voice is speaking · Priya") }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(ttsStatus = "SonexLabs unavailable: ${err.message} · using phone voice")
                }
                audio.speakFallback(text, _uiState.value.settings.voiceRate, _uiState.value.settings.voicePitch)
            }
        }
    }

    fun testSonexVoice() {
        val session = _uiState.value.session
        if (session == null) {
            _uiState.update { it.copy(ttsStatus = "Voice test failed: Please sign in first.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(ttsStatus = "SonexLabs is creating ULTRON voice…") }
            api.requestSonexTts(session, "Hello. I am Ultron, your personal assistant. How can I help you today?")
                .onSuccess { mp3 ->
                    audio.playMp3Bytes(
                        bytes = mp3,
                        onError = { err ->
                            _uiState.update { it.copy(ttsStatus = "Voice test failed: $err") }
                        }
                    )
                    _uiState.update { it.copy(ttsStatus = "SonexLabs ULTRON voice is speaking · Priya") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(ttsStatus = "Voice test failed: ${err.message}") }
                }
        }
    }

    // --- Voice Recognition & Wake Word ---

    fun startOneTimeVoice(target: String) {
        if (!audio.isSpeechRecognitionAvailable()) {
            _uiState.update {
                it.copy(voiceInfo = "Speech recognition is not available on this device.")
            }
            return
        }
        _uiState.update {
            it.copy(
                wakeEnabled = false,
                wakeWaiting = false,
                isListening = true,
                wakeStatusLabel = "Listening…",
                voiceInfo = "Listening… speak now."
            )
        }
        audio.startListening(
            languageTag = _uiState.value.settings.speechLanguage,
            continuousMode = false,
            onStarted = {
                _uiState.update { it.copy(isListening = true, voiceInfo = "Listening… speak now.") }
            },
            onPartial = { partial ->
                _uiState.update { it.copy(lastVoiceTranscript = partial) }
            },
            onFinalResult = { phrase ->
                _uiState.update {
                    it.copy(
                        lastVoiceTranscript = phrase,
                        chatInput = if (target == "chat") phrase else it.chatInput
                    )
                }
            },
            onError = { err ->
                _uiState.update { it.copy(isListening = false, voiceInfo = "Microphone: $err") }
            },
            onEnded = {
                _uiState.update {
                    it.copy(
                        isListening = false,
                        wakeStatusLabel = if (it.wakeEnabled) it.wakeStatusLabel else "Microphone off",
                        voiceInfo = "Voice capture finished."
                    )
                }
            }
        )
    }

    fun toggleWakeWord() {
        if (_uiState.value.wakeEnabled) {
            stopVoice()
            return
        }
        if (!audio.isSpeechRecognitionAvailable()) {
            _uiState.update {
                it.copy(voiceInfo = "This device does not support speech recognition.")
            }
            return
        }
        _uiState.update {
            it.copy(
                wakeEnabled = true,
                wakeWaiting = false,
                voiceInfo = "Wake-word mode is on while this app remains open. Say ${_uiState.value.settings.wakePhrase}, then your command."
            )
        }
        startWakeLoop()
    }

    private fun startWakeLoop() {
        if (!_uiState.value.wakeEnabled) return
        audio.startListening(
            languageTag = _uiState.value.settings.speechLanguage,
            continuousMode = true,
            onStarted = {
                val waiting = _uiState.value.wakeWaiting
                _uiState.update {
                    it.copy(
                        isListening = true,
                        wakeStatusLabel = if (waiting) "Wake word heard — say your command"
                        else "Listening for ${_uiState.value.settings.wakePhrase}…"
                    )
                }
            },
            onPartial = { },
            onFinalResult = { phrase ->
                handleWakePhraseResult(phrase)
            },
            onError = { err ->
                if (err.contains("permission", ignoreCase = true)) {
                    _uiState.update {
                        it.copy(
                            wakeEnabled = false,
                            isListening = false,
                            wakeStatusLabel = "Microphone permission required",
                            voiceInfo = "Microphone: $err"
                        )
                    }
                }
            },
            onEnded = {
                val state = _uiState.value
                if (state.wakeEnabled && state.settings.autoListen) {
                    audio.scheduleRestart(650L) {
                        if (_uiState.value.wakeEnabled) startWakeLoop()
                    }
                } else if (!state.wakeEnabled) {
                    _uiState.update { it.copy(isListening = false, wakeStatusLabel = "Microphone off") }
                }
            }
        )
    }

    private fun handleWakePhraseResult(phrase: String) {
        val state = _uiState.value
        val normalized = phrase.lowercase().replace(Regex("[.,!?]"), " ")
        val escapedWake = Regex.escape(state.settings.wakePhrase.ifBlank { "Hey Ultron" }.lowercase())
            .replace("\\ ", "\\s+")
        val wakeRegex = Regex("(?:$escapedWake)|ultron|हे\\s*अल्ट्रॉन|अल्ट्रॉन")
        val match = wakeRegex.find(normalized)

        if (!state.wakeWaiting && match != null) {
            val remainder = normalized.substring(match.range.last + 1).trim()
            if (remainder.isNotBlank()) {
                _uiState.update { it.copy(wakeWaiting = false) }
                runVoiceCommand(remainder)
            } else {
                _uiState.update {
                    it.copy(
                        wakeWaiting = true,
                        wakeStatusLabel = "Ultron heard — say your command now"
                    )
                }
                speakAiReply("Yes, I am listening.")
            }
        } else if (state.wakeWaiting) {
            _uiState.update { it.copy(wakeWaiting = false) }
            runVoiceCommand(phrase)
        }
    }

    fun stopVoice() {
        audio.stopListening()
        _uiState.update {
            it.copy(
                wakeEnabled = false,
                wakeWaiting = false,
                isListening = false,
                wakeStatusLabel = "Microphone off",
                voiceInfo = "Microphone stopped. Tap Enable Wake Word when you want to use voice again."
            )
        }
    }

    fun onAppBackgrounded() {
        if (_uiState.value.wakeEnabled) {
            stopVoice()
            _uiState.update {
                it.copy(voiceInfo = "Wake-word listening paused because the app went into the background. Re-enable it when you return.")
            }
        }
    }

    fun runVoiceCommand(raw: String) {
        val text = raw.trim()
        if (text.isBlank()) return
        _uiState.update { it.copy(lastVoiceTranscript = text, pendingExternalLink = null) }
        val q = text.lowercase()

        val urlMatch = Regex("(?:open|visit)\\s+((?:https?://)?[a-z0-9.-]+\\.[a-z]{2,}(?:/[^ ]*)?)", RegexOption.IGNORE_CASE).find(q)
        if (urlMatch != null) {
            var u = urlMatch.groupValues[1]
            if (!u.startsWith("http://", ignoreCase = true) && !u.startsWith("https://", ignoreCase = true)) {
                u = "https://$u"
            }
            _uiState.update { it.copy(pendingExternalLink = ExternalLinkRequest("Open requested site: $u", u)) }
            return
        }

        val searchMatch = Regex("(?:search the web for|google)\\s+(.+)", RegexOption.IGNORE_CASE).find(q)
        if (searchMatch != null) {
            val query = searchMatch.groupValues[1].trim()
            val url = "https://www.google.com/search?q=${URLEncoder.encode(query, "UTF-8")}"
            _uiState.update { it.copy(pendingExternalLink = ExternalLinkRequest("Search Google for: $query", url)) }
            return
        }

        when {
            Regex("\\b(open|show)\\s+(jarvis|settings|control center)\\b").containsMatchIn(q) -> {
                _navigationEvents.tryEmit(ScreenRoute.Jarvis)
            }
            Regex("\\b(open|show|go to)\\s+(my\\s+)?tasks?\\b").containsMatchIn(q) -> {
                _navigationEvents.tryEmit(ScreenRoute.Tasks)
            }
            Regex("\\b(open|show|go to)\\s+(my\\s+)?memory\\b").containsMatchIn(q) -> {
                _navigationEvents.tryEmit(ScreenRoute.Memory)
            }
            Regex("\\b(open|show|go to)\\s+(brain|chat)\\b").containsMatchIn(q) -> {
                _navigationEvents.tryEmit(ScreenRoute.Chat)
            }
            Regex("\\b(open|show|go to)\\s+(screen|vision|camera)\\b").containsMatchIn(q) -> {
                _navigationEvents.tryEmit(ScreenRoute.Vision)
            }
            Regex("\\b(mute|stop speaking)\\b").containsMatchIn(q) -> {
                audio.stopAllAudio()
                _uiState.update { it.copy(readReplies = false) }
            }
            Regex("\\b(unmute|speak replies|read replies)\\b").containsMatchIn(q) -> {
                _uiState.update { it.copy(readReplies = true) }
                speakAiReply("Voice replies are on.")
            }
            Regex("\\b(stop listening|disable wake word)\\b").containsMatchIn(q) -> {
                stopVoice()
            }
            else -> {
                askGmb(text)
                _navigationEvents.tryEmit(ScreenRoute.Chat)
            }
        }
    }

    fun clearPendingExternalLink() {
        _uiState.update { it.copy(pendingExternalLink = null) }
    }

    // --- Tasks CRUD ---

    fun addTask(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val newTask = TaskItem(localId = UUID.randomUUID().toString(), text = clean, done = false)
        val updated = listOf(newTask) + _uiState.value.tasks
        _uiState.update { it.copy(tasks = updated) }
        viewModelScope.launch {
            prefs.saveTasks(updated)
            val session = _uiState.value.session ?: return@launch
            api.upsertTask(session, newTask).onSuccess { cloudId ->
                val synced = _uiState.value.tasks.map {
                    if (it.localId == newTask.localId) it.copy(cloudId = cloudId) else it
                }
                _uiState.update { it.copy(tasks = synced) }
                prefs.saveTasks(synced)
            }
        }
    }

    fun toggleTask(localId: String) {
        val current = _uiState.value.tasks
        val target = current.firstOrNull { it.localId == localId } ?: return
        val toggled = target.copy(done = !target.done)
        val updated = current.map { if (it.localId == localId) toggled else it }
        _uiState.update { it.copy(tasks = updated) }
        viewModelScope.launch {
            prefs.saveTasks(updated)
            val session = _uiState.value.session ?: return@launch
            api.upsertTask(session, toggled).onSuccess { cloudId ->
                if (toggled.cloudId == null) {
                    val synced = _uiState.value.tasks.map {
                        if (it.localId == localId) it.copy(cloudId = cloudId) else it
                    }
                    _uiState.update { it.copy(tasks = synced) }
                    prefs.saveTasks(synced)
                }
            }
        }
    }

    fun deleteTask(localId: String) {
        val current = _uiState.value.tasks
        val target = current.firstOrNull { it.localId == localId } ?: return
        val updated = current.filterNot { it.localId == localId }
        _uiState.update { it.copy(tasks = updated) }
        viewModelScope.launch {
            prefs.saveTasks(updated)
            val session = _uiState.value.session
            if (session != null && !target.cloudId.isNullOrBlank()) {
                api.deleteTask(session, target.cloudId)
            }
        }
    }

    // --- Memory CRUD ---

    fun selectMemoryCategory(category: MemoryCategory) {
        _uiState.update { it.copy(selectedMemoryCategory = category, memoryError = null) }
    }

    fun addMemory(content: String) {
        val clean = content.trim()
        if (clean.isBlank()) return
        val cat = _uiState.value.selectedMemoryCategory.key
        val newItem = MemoryItem(localId = UUID.randomUUID().toString(), category = cat, content = clean)
        val updated = listOf(newItem) + _uiState.value.memories
        _uiState.update { it.copy(memories = updated, memoryError = null) }
        viewModelScope.launch {
            prefs.saveMemories(updated)
            val session = _uiState.value.session ?: return@launch
            api.insertMemory(session, cat, clean).onSuccess { cloudId ->
                val synced = _uiState.value.memories.map {
                    if (it.localId == newItem.localId) it.copy(cloudId = cloudId) else it
                }
                _uiState.update { it.copy(memories = synced) }
                prefs.saveMemories(synced)
            }.onFailure { err ->
                _uiState.update { it.copy(memoryError = "Cloud save failed: ${err.message}") }
            }
        }
    }

    fun deleteMemory(localId: String) {
        val current = _uiState.value.memories
        val target = current.firstOrNull { it.localId == localId } ?: return
        val updated = current.filterNot { it.localId == localId }
        _uiState.update { it.copy(memories = updated) }
        viewModelScope.launch {
            prefs.saveMemories(updated)
            val session = _uiState.value.session
            if (session != null && !target.cloudId.isNullOrBlank()) {
                api.deleteMemory(session, target.cloudId)
            }
        }
    }

    // --- Vision ---

    fun setVisionActive(active: Boolean, status: String) {
        _uiState.update {
            it.copy(
                visionActiveKind = if (active) "camera" else null,
                visionStatus = status
            )
        }
    }

    fun sendVisionFrame(payload: VisionImagePayload) {
        _uiState.update {
            it.copy(
                visionActiveKind = null,
                visionStatus = "One still frame sent to ULTRON. Live sharing is stopped."
            )
        }
        _navigationEvents.tryEmit(ScreenRoute.Chat)
        askGmb(
            "Please inspect the screenshot I explicitly shared. Describe what is visible and help me with it.",
            visionImage = payload
        )
    }

    // --- Build Workspace ---

    fun submitBuildPlan(prompt: String) {
        val p = prompt.trim()
        if (p.isBlank()) return
        _navigationEvents.tryEmit(ScreenRoute.Chat)
        askGmb("Mere liye is idea ka detailed step-by-step build plan banao: $p")
    }

    // --- JARVIS Control Center ---

    fun selectJarvisTab(tab: JarvisTab) {
        _uiState.update { it.copy(selectedJarvisTab = tab) }
    }

    fun updateSettings(transform: (JarvisSettings) -> JarvisSettings, statusMessage: String? = null) {
        val updated = transform(_uiState.value.settings)
        _uiState.update {
            it.copy(
                settings = updated,
                readReplies = updated.spokenReplies,
                generalSettingsStatus = statusMessage ?: it.generalSettingsStatus
            )
        }
        viewModelScope.launch {
            prefs.saveSettings(updated)
        }
    }

    fun addCustomSkill(skill: String) {
        val clean = skill.trim()
        if (clean.isBlank()) return
        val updated = listOf(clean) + _uiState.value.customSkills
        _uiState.update { it.copy(customSkills = updated, skillSyncError = null) }
        viewModelScope.launch {
            prefs.saveSkills(updated)
            val session = _uiState.value.session ?: return@launch
            api.insertMemory(session, MemoryCategory.SKILL.key, clean).onFailure { err ->
                _uiState.update { it.copy(skillSyncError = "Cloud skill sync failed: ${err.message}") }
            }
        }
    }

    fun deleteCustomSkill(index: Int) {
        val current = _uiState.value.customSkills.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            _uiState.update { it.copy(customSkills = current) }
            viewModelScope.launch { prefs.saveSkills(current) }
        }
    }

    fun addRoutine(name: String, action: String) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return
        val item = RoutineItem(id = UUID.randomUUID().toString(), name = cleanName, action = action)
        val updated = listOf(item) + _uiState.value.routines
        _uiState.update { it.copy(routines = updated) }
        viewModelScope.launch { prefs.saveRoutines(updated) }
    }

    fun deleteRoutine(id: String) {
        val updated = _uiState.value.routines.filterNot { it.id == id }
        _uiState.update { it.copy(routines = updated) }
        viewModelScope.launch { prefs.saveRoutines(updated) }
    }

    fun runShortcutAction(action: String) {
        val route = when (action) {
            "home" -> ScreenRoute.Home
            "chat" -> ScreenRoute.Chat
            "tasks" -> ScreenRoute.Tasks
            "memory" -> ScreenRoute.Memory
            "vision" -> ScreenRoute.Vision
            "voice" -> ScreenRoute.Voice
            "connect" -> ScreenRoute.Connect
            "jarvis" -> ScreenRoute.Jarvis
            else -> ScreenRoute.Chat
        }
        _navigationEvents.tryEmit(route)
    }

    fun selectBrainFolder(folder: MemoryCategory) {
        _uiState.update { it.copy(selectedBrainFolder = folder) }
    }

    fun openSelectedBrainFolder() {
        _uiState.update { it.copy(selectedMemoryCategory = it.selectedBrainFolder) }
        _navigationEvents.tryEmit(ScreenRoute.Memory)
    }

    fun setPermissionCheckStatus(msg: String) {
        _uiState.update { it.copy(permissionCheckStatus = msg) }
    }

    fun setSelectedFilesSummary(summary: String) {
        _uiState.update { it.copy(selectedFilesSummary = summary) }
    }

    fun refreshNativePermissionStatus(context: Context) {
        val micGranted = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val camGranted = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val micState = if (micGranted) "granted" else "prompt/denied"
        val camState = if (camGranted) "granted" else "prompt/denied"
        _uiState.update {
            it.copy(nativePermissionStatus = "Android permissions — microphone: $micState, camera: $camState.")
        }
    }

    override fun onCleared() {
        super.onCleared()
        audio.release()
    }
}
