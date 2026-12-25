package com.xmithu16.syncyy.data.persistence

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.xmithu16.syncyy.data.model.LyricProject
import com.xmithu16.syncyy.data.model.SavedSession
import com.xmithu16.syncyy.data.model.TimingMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

private val Context.syncyyDataStore: DataStore<Preferences> by preferencesDataStore(name = "syncyy_prefs")

data class SyncyyPreferences(
    val volumeKeysEnabled: Boolean = true,
    val defaultTimingMode: TimingMode = TimingMode.BALANCED,
    val appleMusicBetaStyle: Boolean = false,
    val geminiApiKey: String = ""
)

class ProjectRepository(private val context: Context) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val draftFile: File
        get() = File(context.filesDir, "syncyy_autosave_draft.json")

    private val sessionsFile: File
        get() = File(context.filesDir, "syncyy_sessions.json")

    private object Keys {
        val VOLUME_KEYS_ENABLED = booleanPreferencesKey("volume_keys_enabled")
        val DEFAULT_TIMING_MODE = stringPreferencesKey("default_timing_mode")
        val APPLE_MUSIC_BETA_STYLE = booleanPreferencesKey("apple_music_beta_style")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
    }

    val preferencesFlow: Flow<SyncyyPreferences> = context.syncyyDataStore.data.map { prefs ->
        val modeName = prefs[Keys.DEFAULT_TIMING_MODE] ?: TimingMode.BALANCED.name
        val mode = runCatching { TimingMode.valueOf(modeName) }.getOrDefault(TimingMode.BALANCED)
        SyncyyPreferences(
            volumeKeysEnabled = prefs[Keys.VOLUME_KEYS_ENABLED] ?: true,
            defaultTimingMode = mode,
            appleMusicBetaStyle = prefs[Keys.APPLE_MUSIC_BETA_STYLE] ?: false,
            geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: ""
        )
    }

    suspend fun setVolumeKeysEnabled(enabled: Boolean) {
        context.syncyyDataStore.edit { prefs ->
            prefs[Keys.VOLUME_KEYS_ENABLED] = enabled
        }
    }

    suspend fun setDefaultTimingMode(mode: TimingMode) {
        context.syncyyDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_TIMING_MODE] = mode.name
        }
    }

    suspend fun setAppleMusicBetaStyle(enabled: Boolean) {
        context.syncyyDataStore.edit { prefs ->
            prefs[Keys.APPLE_MUSIC_BETA_STYLE] = enabled
        }
    }

    suspend fun setGeminiApiKey(apiKey: String) {
        context.syncyyDataStore.edit { prefs ->
            prefs[Keys.GEMINI_API_KEY] = apiKey.trim()
        }
    }

    suspend fun saveDraft(project: LyricProject) = withContext(Dispatchers.IO) {
        runCatching {
            val tmp = File(context.filesDir, "syncyy_autosave_draft.json.tmp")
            tmp.writeText(json.encodeToString(project))
            tmp.renameTo(draftFile)
        }
    }

    suspend fun loadDraft(): LyricProject? = withContext(Dispatchers.IO) {
        runCatching {
            if (!draftFile.exists()) return@withContext null
            val content = draftFile.readText()
            if (content.isBlank()) return@withContext null
            json.decodeFromString<LyricProject>(content)
        }.getOrNull()
    }

    suspend fun exportJsonToUri(uri: Uri, project: LyricProject): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = json.encodeToString(project)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(encoded.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Unable to open output stream")
            Unit
        }
    }

    suspend fun importJsonFromUri(uri: Uri): Result<LyricProject> = withContext(Dispatchers.IO) {
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to read project file")
            json.decodeFromString<LyricProject>(text)
        }
    }

    suspend fun exportTextToUri(uri: Uri, text: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(text.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Unable to open output stream")
            Unit
        }
    }

    suspend fun readTextFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to read file")
        }
    }

    suspend fun writeShareCacheFile(fileName: String, content: String): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = fileName.replace(Regex("""[^a-zA-Z0-9._-]"""), "_")
            val file = File(dir, safeName)
            file.writeText(content, Charsets.UTF_8)
            file
        }
    }

    suspend fun loadSessions(): List<SavedSession> = withContext(Dispatchers.IO) {
        runCatching {
            if (!sessionsFile.exists()) return@withContext emptyList()
            val text = sessionsFile.readText()
            if (text.isBlank()) return@withContext emptyList()
            json.decodeFromString<List<SavedSession>>(text)
                .sortedByDescending { it.lastEditedEpochMs }
        }.getOrElse { emptyList() }
    }

    suspend fun upsertSession(session: SavedSession): List<SavedSession> = withContext(Dispatchers.IO) {
        val current = loadSessions().toMutableList()
        val idx = current.indexOfFirst { it.id == session.id }
        if (idx >= 0) {
            current[idx] = session
        } else {
            current.add(0, session)
        }
        val sorted = current.sortedByDescending { it.lastEditedEpochMs }
        runCatching {
            val tmp = File(context.filesDir, "syncyy_sessions.json.tmp")
            tmp.writeText(json.encodeToString(sorted))
            tmp.renameTo(sessionsFile)
        }
        sorted
    }

    suspend fun deleteSession(sessionId: String): List<SavedSession> = withContext(Dispatchers.IO) {
        val updated = loadSessions().filterNot { it.id == sessionId }
        runCatching {
            val tmp = File(context.filesDir, "syncyy_sessions.json.tmp")
            tmp.writeText(json.encodeToString(updated))
            tmp.renameTo(sessionsFile)
        }
        updated
    }

    fun clearCurrentDraftSync() {
        runCatching {
            if (draftFile.exists()) draftFile.delete()
        }
    }
}
