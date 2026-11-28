package com.example.data.remote

import com.example.data.model.ChatMessage
import com.example.data.model.JarvisSettings
import com.example.data.model.MemoryItem
import com.example.data.model.TaskItem
import com.example.data.model.UserSession
import com.example.data.model.VisionImagePayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

class SupabaseApiClient {

    companion object {
        const val SUPABASE_URL = "https://mreharzuosadmvtikqgr.supabase.co"
        // Public Supabase anon key from the original GMB ULTRON project
        const val SUPABASE_ANON_KEY =
            "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im1yZWhhcnp1b3NhZG12dGlrcWdyIiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTQ2Mjc5NDQsImV4cCI6MjExMDIwMzk0NH0.BFXjpNPnMhCmVQ2FncRGhRunAE_nq1ju41PMxg4hpMs"
    }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    @Serializable
    private data class AuthPayload(
        val email: String,
        val password: String
    )

    @Serializable
    private data class AuthUserDto(
        val id: String = "",
        val email: String = ""
    )

    @Serializable
    private data class AuthResponseDto(
        @SerialName("access_token") val accessToken: String? = null,
        @SerialName("refresh_token") val refreshToken: String? = null,
        @SerialName("expires_at") val expiresAt: Long? = null,
        val user: AuthUserDto? = null,
        val msg: String? = null,
        val error_description: String? = null,
        val error: String? = null,
        val message: String? = null
    )

    @Serializable
    private data class ConversationDto(
        val id: String,
        val title: String? = null
    )

    @Serializable
    private data class MessageDto(
        val id: String? = null,
        val role: String = "assistant",
        val content: String = ""
    )

    @Serializable
    private data class TaskDto(
        val id: String? = null,
        val title: String = "",
        val status: String = "open"
    )

    @Serializable
    private data class MemoryDto(
        val id: String? = null,
        val category: String = "personal_note",
        val content: String = ""
    )

    sealed interface AuthOutcome {
        data class SignedIn(val session: UserSession) : AuthOutcome
        data object ConfirmationRequired : AuthOutcome
    }

    suspend fun signIn(email: String, password: String): Result<UserSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = json.encodeToString(AuthPayload(email, password))
                    .toRequestBody(jsonMediaType)
                val req = Request.Builder()
                    .url("$SUPABASE_URL/auth/v1/token?grant_type=password")
                    .post(body)
                    .addHeader("apikey", SUPABASE_ANON_KEY)
                    .addHeader("Content-Type", "application/json")
                    .build()
                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val dto = runCatching { json.decodeFromString<AuthResponseDto>(raw) }.getOrNull()
                    if (!resp.isSuccessful) {
                        val errMsg = dto?.error_description ?: dto?.msg ?: dto?.message ?: dto?.error
                            ?: "Authentication failed (${resp.code})"
                        error(errMsg)
                    }
                    val token = dto?.accessToken ?: error("Missing access token")
                    val user = dto.user ?: error("Missing user details")
                    UserSession(
                        accessToken = token,
                        refreshToken = dto.refreshToken.orEmpty(),
                        userId = user.id,
                        email = user.email.ifBlank { email },
                        expiresAtEpochSec = dto.expiresAt ?: 0L
                    )
                }
            }
        }

    suspend fun signUp(email: String, password: String): Result<AuthOutcome> =
        withContext(Dispatchers.IO) {
            runCatching {
                val body = json.encodeToString(AuthPayload(email, password))
                    .toRequestBody(jsonMediaType)
                val req = Request.Builder()
                    .url("$SUPABASE_URL/auth/v1/signup")
                    .post(body)
                    .addHeader("apikey", SUPABASE_ANON_KEY)
                    .addHeader("Content-Type", "application/json")
                    .build()
                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val dto = runCatching { json.decodeFromString<AuthResponseDto>(raw) }.getOrNull()
                    if (!resp.isSuccessful) {
                        val errMsg = dto?.error_description ?: dto?.msg ?: dto?.message ?: dto?.error
                            ?: "Sign up failed (${resp.code})"
                        error(errMsg)
                    }
                    val token = dto?.accessToken
                    val user = dto?.user
                    if (token != null && user != null) {
                        AuthOutcome.SignedIn(
                            UserSession(
                                accessToken = token,
                                refreshToken = dto.refreshToken.orEmpty(),
                                userId = user.id,
                                email = user.email.ifBlank { email },
                                expiresAtEpochSec = dto.expiresAt ?: 0L
                            )
                        )
                    } else {
                        AuthOutcome.ConfirmationRequired
                    }
                }
            }
        }

    suspend fun refreshSession(refreshToken: String): Result<UserSession> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = buildJsonObject { put("refresh_token", refreshToken) }.toString()
                    .toRequestBody(jsonMediaType)
                val req = Request.Builder()
                    .url("$SUPABASE_URL/auth/v1/token?grant_type=refresh_token")
                    .post(payload)
                    .addHeader("apikey", SUPABASE_ANON_KEY)
                    .addHeader("Content-Type", "application/json")
                    .build()
                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    val dto = json.decodeFromString<AuthResponseDto>(raw)
                    if (!resp.isSuccessful) error(dto.error_description ?: "Session expired")
                    val token = dto.accessToken ?: error("Missing access token")
                    val user = dto.user ?: error("Missing user")
                    UserSession(
                        accessToken = token,
                        refreshToken = dto.refreshToken.orEmpty(),
                        userId = user.id,
                        email = user.email,
                        expiresAtEpochSec = dto.expiresAt ?: 0L
                    )
                }
            }
        }

    suspend fun signOut(accessToken: String) {
        withContext(Dispatchers.IO) {
            runCatching {
                val req = Request.Builder()
                    .url("$SUPABASE_URL/auth/v1/logout")
                    .post("{}".toRequestBody(jsonMediaType))
                    .addHeader("apikey", SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer $accessToken")
                    .build()
                client.newCall(req).execute().close()
            }
        }
    }

    suspend fun loadLatestConversation(session: UserSession): Result<Pair<String?, List<ChatMessage>>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uid = URLEncoder.encode(session.userId, "UTF-8")
                val convReq = Request.Builder()
                    .url("$SUPABASE_URL/rest/v1/gmb_ai_conversations?select=id,title&user_id=eq.$uid&order=updated_at.desc&limit=1")
                    .get()
                    .addHeader("apikey", SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${session.accessToken}")
                    .build()
                val convId = client.newCall(convReq).execute().use { resp ->
                    if (!resp.isSuccessful) error("Conversations fetch failed (${resp.code})")
                    val list = json.decodeFromString<List<ConversationDto>>(resp.body?.string().orEmpty())
                    list.firstOrNull()?.id
                } ?: return@runCatching (null to emptyList())

                val cid = URLEncoder.encode(convId, "UTF-8")
                val msgReq = Request.Builder()
                    .url("$SUPABASE_URL/rest/v1/gmb_ai_messages?select=id,role,content&conversation_id=eq.$cid&user_id=eq.$uid&order=created_at.asc&limit=80")
                    .get()
                    .addHeader("apikey", SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${session.accessToken}")
                    .build()
                val msgs = client.newCall(msgReq).execute().use { resp ->
                    if (!resp.isSuccessful) error("Messages fetch failed (${resp.code})")
                    val list = json.decodeFromString<List<MessageDto>>(resp.body?.string().orEmpty())
                    list.mapIndexed { idx, m ->
                        ChatMessage(
                            id = m.id ?: "msg_$idx",
                            role = if (m.role == "user") "user" else "ai",
                            content = m.content
                        )
                    }
                }
                convId to msgs
            }
        }

    suspend fun ensureConversation(session: UserSession, currentId: String?, firstMessage: String): Result<String> =
        withContext(Dispatchers.IO) {
            if (!currentId.isNullOrBlank()) return@withContext Result.success(currentId)
            runCatching {
                val payload = buildJsonObject {
                    put("user_id", session.userId)
                    put("title", firstMessage.take(70))
                }.toString().toRequestBody(jsonMediaType)
                val req = Request.Builder()
                    .url("$SUPABASE_URL/rest/v1/gmb_ai_conversations?select=id")
                    .post(payload)
                    .addHeader("apikey", SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${session.accessToken}")
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=representation")
                    .build()
                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("Create conversation failed (${resp.code}): $raw")
                    val rows = json.decodeFromString<List<ConversationDto>>(raw)
                    rows.firstOrNull()?.id ?: error("Conversation ID missing")
                }
            }
        }

    suspend fun saveChatMessage(
        session: UserSession,
        conversationId: String,
        role: String,
        content: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildJsonObject {
                put("conversation_id", conversationId)
                put("user_id", session.userId)
                put("role", role)
                put("content", content)
                put("metadata", JsonObject(emptyMap()))
            }.toString().toRequestBody(jsonMediaType)
            val req = Request.Builder()
                .url("$SUPABASE_URL/rest/v1/gmb_ai_messages")
                .post(payload)
                .addHeader("apikey", SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${session.accessToken}")
                .addHeader("Content-Type", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Message save failed (${resp.code})")
            }
        }
    }

    suspend fun askGmbChat(
        session: UserSession,
        message: String,
        conversationId: String?,
        settings: JarvisSettings,
        visionImage: VisionImagePayload? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildJsonObject {
                put("message", message)
                if (!conversationId.isNullOrBlank()) {
                    put("conversation_id", conversationId)
                }
                put("preferences", buildJsonObject {
                    put("reply_style", settings.replyStyle)
                    put("reply_language", settings.replyLanguage)
                    put("assistant_name", settings.assistantName)
                })
                if (visionImage != null) {
                    put("image", buildJsonObject {
                        put("mime_type", visionImage.mimeType)
                        put("data", visionImage.base64Data)
                    })
                }
            }.toString().toRequestBody(jsonMediaType)

            val req = Request.Builder()
                .url("$SUPABASE_URL/functions/v1/gmb-chat")
                .post(payload)
                .addHeader("apikey", SUPABASE_ANON_KEY)
                .addHeader("Authorization", "Bearer ${session.accessToken}")
                .addHeader("Content-Type", "application/json")
                .build()

            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
                if (!resp.isSuccessful) {
                    val err = obj?.get("error")?.jsonPrimitive?.content ?: "GMB server error (${resp.code})"
                    val detail = obj?.get("detail")?.jsonPrimitive?.content
                    val upstream = obj?.get("upstream_status")?.jsonPrimitive?.content
                    val full = buildString {
                        append(err)
                        if (!detail.isNullOrBlank()) append(" — $detail")
                        if (!upstream.isNullOrBlank()) append(" (API $upstream)")
                    }
                    error(full)
                }
                val reply = obj?.get("reply")?.jsonPrimitive?.content
                val err = obj?.get("error")?.jsonPrimitive?.content
                reply ?: err ?: "GMB returned an empty reply. Check the Edge Function logs."
            }
        }
    }

    suspend fun requestSonexTts(session: UserSession, text: String): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = buildJsonObject {
                    put("text", text.take(5000))
                }.toString().toRequestBody(jsonMediaType)
                val req = Request.Builder()
                    .url("$SUPABASE_URL/functions/v1/gmb-tts")
                    .post(payload)
                    .addHeader("apikey", SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${session.accessToken}")
                    .addHeader("Content-Type", "application/json")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val raw = resp.body?.string().orEmpty()
                        val obj = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull()
                        val err = obj?.get("error")?.jsonPrimitive?.content
                            ?: "SonexLabs voice request failed (${resp.code})"
                        val detail = obj?.get("detail")?.jsonPrimitive?.content
                        val upstream = obj?.get("upstream_status")?.jsonPrimitive?.content
                        error(buildString {
                            append(err)
                            if (!detail.isNullOrBlank()) append(" — $detail")
                            if (!upstream.isNullOrBlank()) append(" (API $upstream)")
                        })
                    }
                    val bytes = resp.body?.bytes() ?: ByteArray(0)
                    if (bytes.isEmpty()) error("SonexLabs returned an empty audio file.")
                    bytes
                }
            }
        }

    suspend fun fetchTasks(session: UserSession): Result<List<TaskItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uid = URLEncoder.encode(session.userId, "UTF-8")
                val req = Request.Builder()
                    .url("$SUPABASE_URL/rest/v1/gmb_ai_tasks?select=id,title,status&user_id=eq.$uid&order=created_at.desc&limit=200")
                    .get()
                    .addHeader("apikey", SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${session.accessToken}")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Task load failed (${resp.code})")
                    val rows = json.decodeFromString<List<TaskDto>>(resp.body?.string().orEmpty())
                    rows.map { row ->
                        TaskItem(
                            localId = row.id ?: UUID.randomUUID().toString(),
                            cloudId = row.id,
                            text = row.title,
                            done = row.status == "done" || row.status == "completed"
                        )
                    }
                }
            }
        }

    suspend fun upsertTask(session: UserSession, task: TaskItem): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val statusVal = if (task.done) "done" else "open"
                val payload = buildJsonObject {
                    put("user_id", session.userId)
                    put("title", task.text)
                    put("details", "")
                    put("status", statusVal)
                }.toString().toRequestBody(jsonMediaType)
                if (!task.cloudId.isNullOrBlank()) {
                    val tid = URLEncoder.encode(task.cloudId, "UTF-8")
                    val uid = URLEncoder.encode(session.userId, "UTF-8")
                    val req = Request.Builder()
                        .url("$SUPABASE_URL/rest/v1/gmb_ai_tasks?id=eq.$tid&user_id=eq.$uid")
                        .patch(payload)
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Authorization", "Bearer ${session.accessToken}")
                        .addHeader("Content-Type", "application/json")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) error("Task update failed (${resp.code})")
                    }
                    task.cloudId
                } else {
                    val req = Request.Builder()
                        .url("$SUPABASE_URL/rest/v1/gmb_ai_tasks?select=id")
                        .post(payload)
                        .addHeader("apikey", SUPABASE_ANON_KEY)
                        .addHeader("Authorization", "Bearer ${session.accessToken}")
                        .addHeader("Content-Type", "application/json")
                        .addHeader("Prefer", "return=representation")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        val raw = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) error("Task insert failed (${resp.code})")
                        val rows = json.decodeFromString<List<TaskDto>>(raw)
                        rows.firstOrNull()?.id ?: error("Task ID missing")
                    }
                }
            }
        }

    suspend fun deleteTask(session: UserSession, cloudId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val tid = URLEncoder.encode(cloudId, "UTF-8")
                val uid = URLEncoder.encode(session.userId, "UTF-8")
                val req = Request.Builder()
                    .url("$SUPABASE_URL/rest/v1/gmb_ai_tasks?id=eq.$tid&user_id=eq.$uid")
                    .delete()
                    .addHeader("apikey", SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${session.accessToken}")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Task delete failed (${resp.code})")
                }
            }
        }

    suspend fun fetchMemories(session: UserSession): Result<List<MemoryItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val uid = URLEncoder.encode(session.userId, "UTF-8")
                val req = Request.Builder()
                    .url("$SUPABASE_URL/rest/v1/gmb_ai_memories?select=id,category,content&user_id=eq.$uid&order=updated_at.desc&limit=100")
                    .get()
                    .addHeader("apikey", SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${session.accessToken}")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Memory load failed (${resp.code})")
                    val rows = json.decodeFromString<List<MemoryDto>>(resp.body?.string().orEmpty())
                    rows.map { row ->
                        MemoryItem(
                            localId = row.id ?: UUID.randomUUID().toString(),
                            cloudId = row.id,
                            category = row.category,
                            content = row.content
                        )
                    }
                }
            }
        }

    suspend fun insertMemory(session: UserSession, category: String, content: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = buildJsonObject {
                    put("user_id", session.userId)
                    put("category", category)
                    put("content", content)
                }.toString().toRequestBody(jsonMediaType)
                val req = Request.Builder()
                    .url("$SUPABASE_URL/rest/v1/gmb_ai_memories?select=id")
                    .post(payload)
                    .addHeader("apikey", SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${session.accessToken}")
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Prefer", "return=representation")
                    .build()
                client.newCall(req).execute().use { resp ->
                    val raw = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) error("Cloud save failed (${resp.code}): $raw")
                    val rows = json.decodeFromString<List<MemoryDto>>(raw)
                    rows.firstOrNull()?.id ?: error("Memory ID missing")
                }
            }
        }

    suspend fun deleteMemory(session: UserSession, cloudId: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val mid = URLEncoder.encode(cloudId, "UTF-8")
                val uid = URLEncoder.encode(session.userId, "UTF-8")
                val req = Request.Builder()
                    .url("$SUPABASE_URL/rest/v1/gmb_ai_memories?id=eq.$mid&user_id=eq.$uid")
                    .delete()
                    .addHeader("apikey", SUPABASE_ANON_KEY)
                    .addHeader("Authorization", "Bearer ${session.accessToken}")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Memory delete failed (${resp.code})")
                }
            }
        }
}
