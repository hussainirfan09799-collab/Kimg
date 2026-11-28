package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.JarvisSettings
import com.example.data.model.MemoryItem
import com.example.data.model.RoutineItem
import com.example.data.model.TaskItem
import com.example.data.model.UserSession
import kotlinx.coroutines.flow.first
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.gmbDataStore: DataStore<Preferences> by preferencesDataStore(name = "gmb_ultron_prefs")

class GmbPreferencesStore(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val SESSION = stringPreferencesKey("gmb_session")
        val TASKS = stringPreferencesKey("gmb_tasks")
        val MEMORIES = stringPreferencesKey("gmb_memory")
        val SETTINGS = stringPreferencesKey("gmb_jarvis_settings")
        val SKILLS = stringPreferencesKey("gmb_jarvis_skills")
        val ROUTINES = stringPreferencesKey("gmb_jarvis_routines")
    }

    suspend fun loadSession(): UserSession? = readJson(Keys.SESSION)
    suspend fun saveSession(session: UserSession?) {
        context.gmbDataStore.edit { prefs ->
            if (session == null) prefs.remove(Keys.SESSION)
            else prefs[Keys.SESSION] = json.encodeToString(session)
        }
    }

    suspend fun loadTasks(): List<TaskItem> = readJson(Keys.TASKS) ?: emptyList()
    suspend fun saveTasks(tasks: List<TaskItem>) = writeJson(Keys.TASKS, tasks)

    suspend fun loadMemories(): List<MemoryItem> = readJson(Keys.MEMORIES) ?: emptyList()
    suspend fun saveMemories(memories: List<MemoryItem>) = writeJson(Keys.MEMORIES, memories)

    suspend fun loadSettings(): JarvisSettings = readJson(Keys.SETTINGS) ?: JarvisSettings()
    suspend fun saveSettings(settings: JarvisSettings) = writeJson(Keys.SETTINGS, settings)

    suspend fun loadSkills(): List<String> = readJson(Keys.SKILLS) ?: emptyList()
    suspend fun saveSkills(skills: List<String>) = writeJson(Keys.SKILLS, skills)

    suspend fun loadRoutines(): List<RoutineItem> = readJson(Keys.ROUTINES) ?: emptyList()
    suspend fun saveRoutines(routines: List<RoutineItem>) = writeJson(Keys.ROUTINES, routines)

    private suspend inline fun <reified T> readJson(key: Preferences.Key<String>): T? {
        val raw = context.gmbDataStore.data.first()[key] ?: return null
        return runCatching { json.decodeFromString<T>(raw) }.getOrNull()
    }

    private suspend inline fun <reified T> writeJson(key: Preferences.Key<String>, value: T) {
        context.gmbDataStore.edit { prefs ->
            prefs[key] = json.encodeToString(value)
        }
    }
}
