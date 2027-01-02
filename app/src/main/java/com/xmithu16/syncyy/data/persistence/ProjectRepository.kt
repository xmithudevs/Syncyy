package com.xmithu16.syncyy.data.persistence

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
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

enum class AppTheme(val label: String) {
    OBSIDIAN("Obsidian"),
    AURORA("Aurora"),
    SUNSET("Sunset"),
    OCEAN("Ocean"),
    SAKURA("Sakura"),
    ALBUM("Album art"),
    DYNAMIC("Wallpaper")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    DARK("Dark"),
    AMOLED("AMOLED"),
    LIGHT("Light")
}

enum class WordMarker(val label: String) {
    UNDERLINE("Underline"),
    HIGHLIGHT("Highlight"),
    DOT("Dot"),
    CROSS("Cross")
}

data class SyncyyPreferences(
    val volumeKeysEnabled: Boolean = true,
    val defaultTimingMode: TimingMode = TimingMode.BALANCED,
    val appleMusicBetaStyle: Boolean = false,
    val geminiApiKey: String = "",
    val glassEnabled: Boolean = true,
    val glassStrength: Float = 1f,
    val glassBlur: Float = 2f,
    val glassTint: Float = 0.28f,
    val theme: AppTheme = AppTheme.OBSIDIAN,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val hapticsEnabled: Boolean = true,
    val keepScreenOn: Boolean = false,
    val onboardingSeen: Boolean = false,
    val holdToStamp: Boolean = false,
    val backupFolder: String = "",
    val wordMarker: WordMarker = WordMarker.UNDERLINE,
    val seekBackMs: Int = 2000,
    val seekForwardMs: Int = 2000,
    val lastSeenVersion: String = "",
    val instrumentalTags: Boolean = false,
    val loaded: Boolean = false,
    val stampOffsetMs: Int = 0,
    val karaokeTextScale: Float = 1f,
    val showWordTimes: Boolean = true,
    val cobaltServer: String = "",
    val cobaltKey: String = "",
    val youtubeKey: String = "",
    val blurInactiveLines: Boolean = false,
    val albumArtBackground: Boolean = true,
    val exportFolder: String = "",
    val geminiModel: String = ""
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
        val GLASS_ENABLED = booleanPreferencesKey("glass_enabled")
        val GLASS_STRENGTH = floatPreferencesKey("glass_strength")
        val GLASS_BLUR = floatPreferencesKey("glass_blur")
        val GLASS_TINT = floatPreferencesKey("glass_tint")
        val THEME = stringPreferencesKey("theme")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HAPTICS = booleanPreferencesKey("haptics")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val ONBOARDING_SEEN = booleanPreferencesKey("onboarding_seen")
        val HOLD_TO_STAMP = booleanPreferencesKey("hold_to_stamp")
        val BACKUP_FOLDER = stringPreferencesKey("backup_folder")
        val WORD_MARKER = stringPreferencesKey("word_marker")
        val SEEK_BACK = intPreferencesKey("seek_back_ms")
        val SEEK_FORWARD = intPreferencesKey("seek_forward_ms")
        val LAST_SEEN_VERSION = stringPreferencesKey("last_seen_version")
        val INSTRUMENTAL_TAGS = booleanPreferencesKey("instrumental_tags")
        val STAMP_OFFSET = intPreferencesKey("stamp_offset_ms")
        val KARAOKE_SCALE = floatPreferencesKey("karaoke_text_scale")
        val SHOW_WORD_TIMES = booleanPreferencesKey("show_word_times")
        val COBALT_SERVER = stringPreferencesKey("cobalt_server")
        val COBALT_KEY = stringPreferencesKey("cobalt_key")
        val YOUTUBE_KEY = stringPreferencesKey("youtube_key")
        val BLUR_LINES = booleanPreferencesKey("blur_inactive_lines")
        val ALBUM_ART = booleanPreferencesKey("album_art_background")
        val EXPORT_FOLDER = stringPreferencesKey("export_folder")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback

    private fun read(prefs: Preferences): SyncyyPreferences {
        val d = SyncyyPreferences()
        return SyncyyPreferences(
            volumeKeysEnabled = prefs[Keys.VOLUME_KEYS_ENABLED] ?: d.volumeKeysEnabled,
            defaultTimingMode = enumOr(prefs[Keys.DEFAULT_TIMING_MODE], d.defaultTimingMode),
            appleMusicBetaStyle = prefs[Keys.APPLE_MUSIC_BETA_STYLE] ?: d.appleMusicBetaStyle,
            geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: d.geminiApiKey,
            glassEnabled = prefs[Keys.GLASS_ENABLED] ?: d.glassEnabled,
            glassStrength = prefs[Keys.GLASS_STRENGTH] ?: d.glassStrength,
            glassBlur = prefs[Keys.GLASS_BLUR] ?: d.glassBlur,
            glassTint = prefs[Keys.GLASS_TINT] ?: d.glassTint,
            theme = enumOr(prefs[Keys.THEME], d.theme),
            themeMode = enumOr(prefs[Keys.THEME_MODE], d.themeMode),
            hapticsEnabled = prefs[Keys.HAPTICS] ?: d.hapticsEnabled,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: d.keepScreenOn,
            onboardingSeen = prefs[Keys.ONBOARDING_SEEN] ?: false,
            holdToStamp = prefs[Keys.HOLD_TO_STAMP] ?: false,
            backupFolder = prefs[Keys.BACKUP_FOLDER] ?: "",
            wordMarker = enumOr(prefs[Keys.WORD_MARKER], d.wordMarker),
            seekBackMs = prefs[Keys.SEEK_BACK] ?: d.seekBackMs,
            seekForwardMs = prefs[Keys.SEEK_FORWARD] ?: d.seekForwardMs,
            lastSeenVersion = prefs[Keys.LAST_SEEN_VERSION] ?: "",
            instrumentalTags = prefs[Keys.INSTRUMENTAL_TAGS] ?: d.instrumentalTags,
            loaded = true,
            stampOffsetMs = prefs[Keys.STAMP_OFFSET] ?: d.stampOffsetMs,
            karaokeTextScale = prefs[Keys.KARAOKE_SCALE] ?: d.karaokeTextScale,
            showWordTimes = prefs[Keys.SHOW_WORD_TIMES] ?: d.showWordTimes,
            cobaltServer = prefs[Keys.COBALT_SERVER] ?: "",
            cobaltKey = prefs[Keys.COBALT_KEY] ?: "",
            youtubeKey = prefs[Keys.YOUTUBE_KEY] ?: "",
            blurInactiveLines = prefs[Keys.BLUR_LINES] ?: false,
            albumArtBackground = prefs[Keys.ALBUM_ART] ?: true,
            exportFolder = prefs[Keys.EXPORT_FOLDER] ?: "",
            geminiModel = prefs[Keys.GEMINI_MODEL] ?: ""
        )
    }

    val preferencesFlow: Flow<SyncyyPreferences> = context.syncyyDataStore.data.map { read(it) }

    suspend fun updatePreferences(transform: (SyncyyPreferences) -> SyncyyPreferences) {
        context.syncyyDataStore.edit { prefs ->
            val next = transform(read(prefs))
            prefs[Keys.VOLUME_KEYS_ENABLED] = next.volumeKeysEnabled
            prefs[Keys.DEFAULT_TIMING_MODE] = next.defaultTimingMode.name
            prefs[Keys.APPLE_MUSIC_BETA_STYLE] = next.appleMusicBetaStyle
            prefs[Keys.GEMINI_API_KEY] = next.geminiApiKey.trim()
            prefs[Keys.GLASS_ENABLED] = next.glassEnabled
            prefs[Keys.GLASS_STRENGTH] = next.glassStrength
            prefs[Keys.GLASS_BLUR] = next.glassBlur
            prefs[Keys.GLASS_TINT] = next.glassTint
            prefs[Keys.THEME] = next.theme.name
            prefs[Keys.THEME_MODE] = next.themeMode.name
            prefs[Keys.HAPTICS] = next.hapticsEnabled
            prefs[Keys.KEEP_SCREEN_ON] = next.keepScreenOn
            prefs[Keys.ONBOARDING_SEEN] = next.onboardingSeen
            prefs[Keys.HOLD_TO_STAMP] = next.holdToStamp
            prefs[Keys.BACKUP_FOLDER] = next.backupFolder
            prefs[Keys.WORD_MARKER] = next.wordMarker.name
            prefs[Keys.SEEK_BACK] = next.seekBackMs
            prefs[Keys.SEEK_FORWARD] = next.seekForwardMs
            prefs[Keys.LAST_SEEN_VERSION] = next.lastSeenVersion
            prefs[Keys.INSTRUMENTAL_TAGS] = next.instrumentalTags
            prefs[Keys.STAMP_OFFSET] = next.stampOffsetMs
            prefs[Keys.KARAOKE_SCALE] = next.karaokeTextScale
            prefs[Keys.SHOW_WORD_TIMES] = next.showWordTimes
            prefs[Keys.COBALT_SERVER] = next.cobaltServer.trim()
            prefs[Keys.COBALT_KEY] = next.cobaltKey.trim()
            prefs[Keys.YOUTUBE_KEY] = next.youtubeKey.trim()
            prefs[Keys.BLUR_LINES] = next.blurInactiveLines
            prefs[Keys.ALBUM_ART] = next.albumArtBackground
            prefs[Keys.EXPORT_FOLDER] = next.exportFolder
            prefs[Keys.GEMINI_MODEL] = next.geminiModel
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
