package com.xmithu16.syncyy.ui

import com.xmithu16.syncyy.data.persistence.ExportFolder
import kotlinx.serialization.json.Json
import android.graphics.Bitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.xmithu16.syncyy.domain.LinkFetch
import com.xmithu16.syncyy.domain.FetchError
import com.xmithu16.syncyy.domain.TrackHit
import com.xmithu16.syncyy.ui.components.FetchState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.isActive
import java.io.IOException
import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xmithu16.syncyy.data.model.BalancedLineTiming
import com.xmithu16.syncyy.data.model.LineRole
import com.xmithu16.syncyy.data.model.LyricLine
import com.xmithu16.syncyy.data.model.LyricProject
import com.xmithu16.syncyy.data.model.LyricWord
import com.xmithu16.syncyy.data.model.ProjectMetadata
import com.xmithu16.syncyy.data.model.SavedSession
import com.xmithu16.syncyy.data.model.Singer
import com.xmithu16.syncyy.data.model.TimingMode
import com.xmithu16.syncyy.data.model.WordPointer
import com.xmithu16.syncyy.data.persistence.BackupData
import com.xmithu16.syncyy.data.persistence.BackupStore
import com.xmithu16.syncyy.data.persistence.ProjectRepository
import com.xmithu16.syncyy.data.persistence.SyncyyPreferences
import com.xmithu16.syncyy.domain.AlbumColor
import com.xmithu16.syncyy.domain.GeminiAiSyncService
import com.xmithu16.syncyy.domain.GeminiModels
import com.xmithu16.syncyy.domain.SyncedImporter
import com.xmithu16.syncyy.domain.LrcExporter
import com.xmithu16.syncyy.domain.LyricsParser
import com.xmithu16.syncyy.domain.TimingTools
import com.xmithu16.syncyy.domain.TimingBalancer
import com.xmithu16.syncyy.domain.TtmlExporter
import com.xmithu16.syncyy.domain.WaveformExtractor
import com.xmithu16.syncyy.player.AudioPlayerState
import com.xmithu16.syncyy.player.SyncyyAudioPlayer
import com.xmithu16.syncyy.player.TakeRecorder
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class SyncyyDestination {
    STUDIO,
    PREVIEW,
    EXPORT
}

data class LoopRange(val startMs: Long? = null, val endMs: Long? = null)

data class TakeState(
    val recording: Boolean = false,
    val playing: Boolean = false,
    val hasTake: Boolean = false
)

data class SyncyyUiState(
    val project: LyricProject = LyricProject(),
    val player: AudioPlayerState = AudioPlayerState(),
    val balancedTimings: Map<String, BalancedLineTiming> = emptyMap(),
    val waveform: List<Float> = emptyList(),
    val destination: SyncyyDestination = SyncyyDestination.STUDIO,
    val selectedPointer: WordPointer? = null,
    val activePlaybackWordId: String? = null,
    val activePlaybackLineId: String? = null,
    val activeWordIds: Set<String> = emptySet(),
    val activeLineIds: Set<String> = emptySet(),
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val hasUnsavedChanges: Boolean = false,
    val isAiSyncing: Boolean = false,
    val sessions: List<SavedSession> = emptyList(),
    val ttmlPreview: String = "",
    val preferences: SyncyyPreferences = SyncyyPreferences(),
    val stampedCount: Int = 0,
    val totalWordCount: Int = 0
)

class SyncyyViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = ProjectRepository(application)
    private val audioPlayer = SyncyyAudioPlayer(application, viewModelScope)

    private val _project = MutableStateFlow(LyricProject())
    private val _waveform = MutableStateFlow<List<Float>>(emptyList())
    private val _destination = MutableStateFlow(SyncyyDestination.STUDIO)
    private val _selectedPointer = MutableStateFlow<WordPointer?>(null)
    private val _undoStack = MutableStateFlow<List<List<LyricLine>>>(emptyList())
    private val _redoStack = MutableStateFlow<List<List<LyricLine>>>(emptyList())
    private val _hasUnsavedChanges = MutableStateFlow(false)
    private val _isAiSyncing = MutableStateFlow(false)
    private val _sessions = MutableStateFlow<List<SavedSession>>(emptyList())

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private var autoSaveJob: Job? = null

    private val _fetch = MutableStateFlow<FetchState>(FetchState.Idle)
    val fetch: StateFlow<FetchState> = _fetch.asStateFlow()
    private var fetchJob: Job? = null
    private var lastFetch: Pair<String, TrackHit?>? = null

    private var balanceKey: Triple<List<LyricLine>, TimingMode, Long>? = null
    private var balanceCache: Map<String, BalancedLineTiming> = emptyMap()
    private var lastActiveLines: Set<String> = emptySet()
    private var lastActiveWords: Set<String> = emptySet()

    val uiState: StateFlow<SyncyyUiState> = combine(
        _project,
        audioPlayer.state,
        _waveform,
        _destination,
        _selectedPointer,
        _undoStack,
        _redoStack,
        _hasUnsavedChanges,
        _isAiSyncing,
        _sessions,
        repo.preferencesFlow
    ) { values ->
        val project = values[0] as LyricProject
        val player = values[1] as AudioPlayerState
        @Suppress("UNCHECKED_CAST")
        val waveform = values[2] as List<Float>
        val destination = values[3] as SyncyyDestination
        val selected = values[4] as WordPointer?
        @Suppress("UNCHECKED_CAST")
        val undoStack = values[5] as List<List<LyricLine>>
        @Suppress("UNCHECKED_CAST")
        val redoStack = values[6] as List<List<LyricLine>>
        val hasUnsaved = values[7] as Boolean
        val isAiSyncing = values[8] as Boolean
        @Suppress("UNCHECKED_CAST")
        val sessions = values[9] as List<SavedSession>
        val prefs = values[10] as SyncyyPreferences

        val effectiveDuration = if (player.durationMs > 0L) player.durationMs else project.audioDurationMs
        val updatedProject = if (effectiveDuration != project.audioDurationMs && effectiveDuration > 0L) {
            project.copy(audioDurationMs = effectiveDuration)
        } else {
            project
        }

        // The player ticks 60 times a second; only rebalance when the lyrics change
        val key = balanceKey
        if (key == null || key.first !== updatedProject.lines ||
            key.second != updatedProject.timingMode || key.third != effectiveDuration
        ) {
            balanceKey = Triple(updatedProject.lines, updatedProject.timingMode, effectiveDuration)
            balanceCache = TimingBalancer.balance(
                lines = updatedProject.lines,
                mode = updatedProject.timingMode,
                audioDurationMs = effectiveDuration
            )
        }
        val balanced = balanceCache

        // Duets can have two lines singing at once
        val activeLines = LinkedHashSet<String>()
        val activeWords = LinkedHashSet<String>()
        val pos = player.positionMs
        if (player.isLoaded) {
            for ((lineId, lineTiming) in balanced) {
                if (pos in lineTiming.beginMs..lineTiming.endMs) {
                    activeLines += lineId
                    lineTiming.words.entries.firstOrNull { pos in it.value.beginMs..it.value.endMs }
                        ?.let { activeWords += it.key }
                }
            }
        }

        // Hand back the same sets until they change, so the lyric cards aren't redrawn every tick
        if (activeLines != lastActiveLines) lastActiveLines = activeLines
        if (activeWords != lastActiveWords) lastActiveWords = activeWords

        var stamped = 0
        var total = 0
        updatedProject.lines.forEach { line ->
            if (!line.isInstrumental) {
                line.words.forEach { w ->
                    total++
                    if (w.isStamped) stamped++
                }
            }
        }

        val ttml = if (destination == SyncyyDestination.EXPORT) {
            TtmlExporter.export(updatedProject, prefs.instrumentalTags)
        } else {
            ""
        }

        SyncyyUiState(
            project = updatedProject,
            player = player,
            balancedTimings = balanced,
            waveform = waveform,
            destination = destination,
            selectedPointer = selected,
            activePlaybackWordId = activeWords.firstOrNull(),
            activePlaybackLineId = activeLines.firstOrNull(),
            activeWordIds = lastActiveWords,
            activeLineIds = lastActiveLines,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            hasUnsavedChanges = hasUnsaved,
            isAiSyncing = isAiSyncing,
            sessions = sessions,
            ttmlPreview = ttml,
            preferences = prefs,
            stampedCount = stamped,
            totalWordCount = total
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SyncyyUiState()
    )

    private val backup = BackupStore(application)
    private val takes = TakeRecorder(application)

    private val _loop = MutableStateFlow(LoopRange())
    val loop: StateFlow<LoopRange> = _loop.asStateFlow()
    private val _stampFilter = MutableStateFlow<Singer?>(null)
    val stampFilter: StateFlow<Singer?> = _stampFilter.asStateFlow()
    private val _albumColor = MutableStateFlow<Int?>(null)
    val albumColor: StateFlow<Int?> = _albumColor.asStateFlow()
    private val _cover = MutableStateFlow<Bitmap?>(null)
    val cover: StateFlow<Bitmap?> = _cover.asStateFlow()
    private val _take = MutableStateFlow(TakeState(hasTake = takes.file.exists()))
    val take: StateFlow<TakeState> = _take.asStateFlow()
    private var takeStartMs = 0L
    private var heldWord: String? = null
    private var redoLineId: String? = null
    private val ready: Job

    init {
        viewModelScope.launch {
            audioPlayer.state.collect { player ->
                val range = _loop.value
                val a = range.startMs
                val b = range.endMs
                if (player.isPlaying && a != null && b != null && player.positionMs >= b) audioPlayer.seekTo(a)
            }
        }
        viewModelScope.launch {
            _project.map { it.audioUri }.distinctUntilChanged().collect { uri ->
                _loop.value = LoopRange()
                _albumColor.value = uri?.let { AlbumColor.extract(getApplication(), Uri.parse(it)) }
                _cover.value = uri?.let { AlbumColor.cover(getApplication(), Uri.parse(it)) }
            }
        }
        ready = viewModelScope.launch {
            _sessions.value = repo.loadSessions()
            val saved = repo.loadDraft()
            if (saved != null) {
                _project.value = saved
                _selectedPointer.value = findFirstSelectableWord(saved.lines)
                saved.audioUri?.let { uriStr ->
                    runCatching {
                        val uri = Uri.parse(uriStr)
                        audioPlayer.loadUri(uri)
                        _waveform.value = WaveformExtractor.extract(getApplication(), uri)
                    }
                }
            }
        }
    }

    fun setDestination(dest: SyncyyDestination) {
        _destination.value = dest
    }

    fun loadAudioUri(uri: Uri, announce: Boolean = true) {
        val ctx = getApplication<Application>()
        runCatching {
            ctx.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val fileName = resolveFileName(uri) ?: "Audio Track"
        val cleanTitle = fileName.substringBeforeLast('.')

        audioPlayer.loadUri(uri)
        updateProject { current ->
            val updatedMeta = if (current.metadata.title == "Untitled Track" || current.metadata.title.isBlank()) {
                current.metadata.copy(title = cleanTitle)
            } else {
                current.metadata
            }
            current.copy(
                audioUri = uri.toString(),
                audioFileName = fileName,
                metadata = updatedMeta
            )
        }

        viewModelScope.launch {
            _waveform.value = WaveformExtractor.extract(ctx, uri)
        }
        if (announce) _snackbarEvents.tryEmit("Loaded audio: $fileName")
    }

    fun fetchLink(link: String, hit: TrackHit?) {
        lastFetch = link to hit
        fetchJob?.cancel()
        _fetch.value = FetchState.Working(null)
        fetchJob = viewModelScope.launch {
            try {
                val prefs = uiState.value.preferences
                val about = hit ?: LinkFetch.describe(link)
                val source = LinkFetch.resolve(prefs.cobaltServer, prefs.cobaltKey, link)
                val folder = File(getApplication<Application>().filesDir, "fetched/${System.currentTimeMillis()}")
                folder.mkdirs()
                val file = File(folder, LinkFetch.fileName(about?.title.orEmpty(), source.filename))
                LinkFetch.download(source.url, file) { progress ->
                    if (isActive) _fetch.value = FetchState.Working(progress)
                }
                val artist = about?.artist.orEmpty()
                if (artist.isNotBlank() && _project.value.metadata.artist.isBlank()) {
                    updateProject { it.copy(metadata = it.metadata.copy(artist = artist)) }
                }
                loadAudioUri(Uri.fromFile(file), announce = false)
                _fetch.value = FetchState.Success
            } catch (e: CancellationException) {
                throw e
            } catch (e: FetchError) {
                _fetch.value = FetchState.Failed(e.message.orEmpty())
            } catch (e: IOException) {
                _fetch.value = FetchState.Failed("Couldn't reach the internet or your server. Check both and try again.")
            } catch (e: Exception) {
                _fetch.value = FetchState.Failed("Something went wrong with that link. Check it and try again.")
            }
        }
    }

    fun retryFetch() {
        lastFetch?.let { (link, hit) -> fetchLink(link, hit) }
    }

    fun closeFetch(success: Boolean) {
        fetchJob?.cancel()
        _fetch.value = FetchState.Idle
        if (success) _snackbarEvents.tryEmit("Download successful")
    }

    fun importLyricsText(rawText: String, lineByLine: Boolean) {
        val parsed = LyricsParser.parse(rawText)
        val result = if (lineByLine) parsed.copy(lines = LyricsParser.asWholeLines(parsed.lines)) else parsed
        if (result.lines.isEmpty()) {
            _snackbarEvents.tryEmit("No lyric lines found")
            return
        }
        pushUndo()
        updateProject { current ->
            val meta = current.metadata.copy(
                title = result.detectedTitle ?: current.metadata.title,
                artist = result.detectedArtist ?: current.metadata.artist
            )
            current.copy(lines = result.lines, metadata = meta)
        }
        _selectedPointer.value = findFirstSelectableWord(result.lines)

        if (result.strippedTimestamps) {
            _snackbarEvents.tryEmit("Existing timestamps stripped — starting fresh")
        } else {
            _snackbarEvents.tryEmit("Imported ${result.lines.size} lines")
        }
    }

    fun importLrcUri(uri: Uri) {
        viewModelScope.launch {
            repo.readTextFromUri(uri).onSuccess { content ->
                importLyricsText(content, lineByLine = false)
            }.onFailure {
                _snackbarEvents.tryEmit("Could not read lyrics file")
            }
        }
    }

    fun togglePlayPause() = audioPlayer.togglePlayPause()

    fun seekTo(ms: Long) = audioPlayer.seekTo(ms)

    fun setPlaybackSpeed(speed: Float) = audioPlayer.setSpeed(speed)

    fun setPitch(semitones: Int) = audioPlayer.setPitch(semitones)

    fun seekBy(deltaMs: Long) = audioPlayer.seekTo(audioPlayer.currentPositionMs() + deltaMs)

    private var rangeJob: Job? = null

    /** Plays one word so its timing can be checked by ear. */
    fun playRange(beginMs: Long, endMs: Long) {
        rangeJob?.cancel()
        audioPlayer.seekTo(beginMs)
        audioPlayer.play()
        rangeJob = viewModelScope.launch {
            var waited = 0L
            while (audioPlayer.currentPositionMs() < endMs && waited < 30_000L) {
                delay(10L)
                waited += 10L
            }
            audioPlayer.pause()
        }
    }

    /** Sets when one word starts and ends. The word before is trimmed so it doesn't overlap. */
    fun setWordTiming(pointer: WordPointer, beginMs: Long, endMs: Long) {
        val lines = _project.value.lines.toMutableList()
        val word = lines.getOrNull(pointer.lineIndex)?.words?.getOrNull(pointer.wordIndex) ?: return
        pushUndo()
        fun put(at: WordPointer, change: (LyricWord) -> LyricWord) {
            val words = lines[at.lineIndex].words.toMutableList()
            words[at.wordIndex] = change(words[at.wordIndex])
            lines[at.lineIndex] = lines[at.lineIndex].copy(words = words)
        }
        put(pointer) { word.copy(beginMs = beginMs, endMs = endMs, customEnd = true) }
        val flat = buildStampPointers(lines)
        flat.getOrNull(flat.indexOf(pointer) - 1)?.let { before ->
            if (!lines[before.lineIndex].isInstrumental && lines[before.lineIndex].singer == lines[pointer.lineIndex].singer) {
                put(before) { prev ->
                    val end = prev.endMs
                    if (end != null && end > beginMs) prev.copy(endMs = beginMs) else prev
                }
            }
        }
        updateProject { it.copy(lines = lines) }
    }

    fun selectWord(pointer: WordPointer, seekIfStamped: Boolean = true) {
        _selectedPointer.value = pointer
        if (seekIfStamped) {
            val line = _project.value.lines.getOrNull(pointer.lineIndex) ?: return
            val balancedLine = uiState.value.balancedTimings[line.id]
            val word = line.words.getOrNull(pointer.wordIndex)
            val targetMs = if (line.isInstrumental) {
                line.instrumentalBeginMs
            } else {
                word?.let { balancedLine?.words?.get(it.id)?.beginMs ?: it.beginMs }
            }
            if (targetMs != null) {
                audioPlayer.seekTo(targetMs)
            }
        }
    }

    fun moveSelection(delta: Int) {
        val lines = _project.value.lines
        if (lines.isEmpty()) return
        val flat = buildFlatPointers(lines)
        if (flat.isEmpty()) return
        val cur = _selectedPointer.value
        val curIdx = if (cur != null) flat.indexOf(cur) else -1
        val nextIdx = if (curIdx < 0) 0 else (curIdx + delta).coerceIn(0, flat.lastIndex)
        _selectedPointer.value = flat[nextIdx]
    }

    /**
     * Stamps the currently selected word (or instrumental break) at the current playback position
     * and advances selection to the next word.
     */
    /** Forgets one line's taps and plays from just before it. */
    fun redoLine(lineIndex: Int) {
        val line = _project.value.lines.getOrNull(lineIndex) ?: return
        if (line.isInstrumental || line.words.isEmpty()) return
        val start = line.words.mapNotNull { it.beginMs }.minOrNull()
        pushUndo()
        _loop.value = LoopRange()
        modifyLine(lineIndex) { old ->
            old.copy(words = old.words.map { it.copy(beginMs = null, endMs = null, customEnd = false) })
        }
        _stampFilter.value = null
        _selectedPointer.value = WordPointer(lineIndex, 0)
        redoLineId = line.id
        if (start != null) audioPlayer.seekTo((start - 2000L).coerceAtLeast(0L))
        audioPlayer.play()
        _snackbarEvents.tryEmit("Tap this line again")
    }

    private fun finishRedo() {
        val id = redoLineId ?: return
        val line = _project.value.lines.firstOrNull { it.id == id }
        if (line != null && line.words.any { !it.isStamped }) return
        redoLineId = null
        if (line == null) return
        // Let the last word ring out before stopping
        viewModelScope.launch {
            delay(1200L)
            audioPlayer.pause()
            _snackbarEvents.tryEmit("Line redone")
        }
    }

    /** A song shared from another app is copied in, because access to it doesn't last. */
    fun importShared(uri: Uri) {
        viewModelScope.launch {
            ready.join()
            val ctx = getApplication<Application>()
            val copied = withContext(Dispatchers.IO) {
                runCatching {
                    val name = resolveFileName(uri) ?: "Shared song.mp3"
                    val folder = File(ctx.filesDir, "shared/${System.currentTimeMillis()}")
                    folder.mkdirs()
                    val file = File(folder, LinkFetch.fileName(name.substringBeforeLast('.'), name))
                    ctx.contentResolver.openInputStream(uri)!!.use { input ->
                        file.outputStream().use { input.copyTo(it) }
                    }
                    file
                }.getOrNull()
            }
            if (copied == null) {
                _snackbarEvents.tryEmit("Couldn't open that song")
            } else {
                _destination.value = SyncyyDestination.STUDIO
                loadAudioUri(Uri.fromFile(copied))
            }
        }
    }

    fun stampCurrentWord(): Boolean {
        val lines = _project.value.lines
        if (lines.isEmpty()) return false
        val pointer = _selectedPointer.value ?: buildStampPointers(lines).firstOrNull() ?: return false
        val nowMs = (audioPlayer.currentPositionMs() - uiState.value.preferences.stampOffsetMs).coerceAtLeast(0L)

        pushUndo()
        val updated = lines.toMutableList()
        val line = updated.getOrNull(pointer.lineIndex) ?: return false

        if (line.isInstrumental) {
            updated[pointer.lineIndex] = line.copy(
                instrumentalBeginMs = nowMs,
                instrumentalEndMs = null
            )
        } else {
            val words = line.words.toMutableList()
            val word = words.getOrNull(pointer.wordIndex) ?: return false
            words[pointer.wordIndex] = word.copy(beginMs = nowMs, endMs = null, customEnd = false)
            updated[pointer.lineIndex] = line.copy(words = words)
        }

        // Also close previous word's endMs if it was stamped right before this one
        val flat = buildStampPointers(updated)
        val curFlatIdx = flat.indexOf(pointer)
        if (curFlatIdx > 0) {
            val prevPtr = flat[curFlatIdx - 1]
            val prevLine = updated[prevPtr.lineIndex]
            if (!prevLine.isInstrumental && prevPtr.lineIndex == pointer.lineIndex) {
                val prevWords = prevLine.words.toMutableList()
                val prevWord = prevWords[prevPtr.wordIndex]
                if (prevWord.beginMs != null && prevWord.endMs == null && nowMs > prevWord.beginMs) {
                    prevWords[prevPtr.wordIndex] = prevWord.copy(endMs = nowMs)
                    updated[prevPtr.lineIndex] = prevLine.copy(words = prevWords)
                }
            }
        }

        updateProject { it.copy(lines = updated) }

        // Advance pointer to next word
        if (curFlatIdx >= 0 && curFlatIdx + 1 < flat.size) {
            _selectedPointer.value = flat[curFlatIdx + 1]
        }
        // With hold-to-stamp the line is done when the finger lifts
        if (!uiState.value.preferences.holdToStamp) finishRedo()
        return true
    }

    /**
     * Re-stamps the currently selected word without advancing (useful for fine-tuning).
     */
    fun restampSelectedWord(): Boolean {
        val lines = _project.value.lines
        val pointer = _selectedPointer.value ?: return false
        val nowMs = (audioPlayer.currentPositionMs() - uiState.value.preferences.stampOffsetMs).coerceAtLeast(0L)
        pushUndo()
        val updated = lines.toMutableList()
        val line = updated.getOrNull(pointer.lineIndex) ?: return false
        if (line.isInstrumental) {
            updated[pointer.lineIndex] = line.copy(instrumentalBeginMs = nowMs, instrumentalEndMs = null)
        } else {
            val words = line.words.toMutableList()
            val w = words.getOrNull(pointer.wordIndex) ?: return false
            words[pointer.wordIndex] = w.copy(beginMs = nowMs)
            updated[pointer.lineIndex] = line.copy(words = words)
        }
        updateProject { it.copy(lines = updated) }
        return true
    }

    /** Hold-to-stamp: press marks the start, release marks the end. */
    fun stampPress() {
        val pointer = _selectedPointer.value ?: buildStampPointers(_project.value.lines).firstOrNull() ?: return
        heldWord = _project.value.lines.getOrNull(pointer.lineIndex)?.let { line ->
            if (line.isInstrumental) line.id else line.words.getOrNull(pointer.wordIndex)?.id
        }
        stampCurrentWord()
    }

    fun stampRelease() {
        val id = heldWord ?: return
        heldWord = null
        val now = (audioPlayer.currentPositionMs() - uiState.value.preferences.stampOffsetMs).coerceAtLeast(0L)
        updateProject { project ->
            project.copy(lines = project.lines.map { line ->
                if (line.isInstrumental && line.id == id) {
                    // A quick tap leaves the end automatic
                    val begin = line.instrumentalBeginMs ?: now
                    if (now - begin >= 1000L) line.copy(instrumentalEndMs = now) else line
                } else {
                    line.copy(words = line.words.map { w ->
                        if (w.id == id && w.beginMs != null && now > w.beginMs) w.copy(endMs = now) else w
                    })
                }
            })
        }
        finishRedo()
    }

    fun setStampFilter(singer: Singer?) {
        _stampFilter.value = singer
        val lines = _project.value.lines
        val pointers = buildStampPointers(lines)
        _selectedPointer.value = pointers.firstOrNull { ptr ->
            val line = lines[ptr.lineIndex]
            !line.isInstrumental && line.words.getOrNull(ptr.wordIndex)?.isStamped == false
        } ?: pointers.firstOrNull()
    }

    private fun buildStampPointers(lines: List<LyricLine>): List<WordPointer> {
        val singer = _stampFilter.value.takeIf { lines.any { it.singer != Singer.ONE } }
        val all = buildFlatPointers(lines)
        if (singer == null) return all
        return all.filter { lines[it.lineIndex].singer == singer }.ifEmpty { all }
    }

    /** First tap sets A, second sets B, third clears. */
    fun cycleLoop() {
        val range = _loop.value
        val now = audioPlayer.currentPositionMs()
        _loop.value = when {
            range.startMs == null -> LoopRange(startMs = now)
            range.endMs == null && now > range.startMs + 300 -> range.copy(endMs = now)
            else -> LoopRange()
        }
    }

    // --- Sing-along ---

    fun toggleRecording() {
        if (_take.value.recording) {
            stopRecording()
            return
        }
        stopTakePlayback()
        takeStartMs = audioPlayer.currentPositionMs()
        if (takes.start()) {
            _take.value = TakeState(recording = true)
            audioPlayer.play()
        } else {
            _take.value = TakeState(hasTake = takes.file.exists())
            _snackbarEvents.tryEmit("Couldn't start the microphone")
        }
    }

    private fun stopRecording() {
        if (!_take.value.recording) return
        takes.stop()
        audioPlayer.pause()
        _take.value = TakeState(hasTake = takes.file.exists())
    }

    fun toggleTakePlayback() {
        if (_take.value.playing) {
            stopTakePlayback()
            return
        }
        audioPlayer.seekTo(takeStartMs)
        if (takes.play { stopTakePlayback() }) {
            _take.value = TakeState(hasTake = true, playing = true)
            audioPlayer.play()
        }
    }

    private fun stopTakePlayback() {
        if (!_take.value.playing) return
        takes.stopPlayback()
        audioPlayer.pause()
        _take.value = TakeState(hasTake = takes.file.exists())
    }

    fun takeFile(): File = takes.file

    fun stopSingAlong() {
        stopRecording()
        stopTakePlayback()
    }

    // --- Open synced files and backups ---

    fun importSyncedUri(uri: Uri) {
        viewModelScope.launch {
            repo.readTextFromUri(uri)
                .mapCatching { SyncedImporter.parse(it) }
                .onSuccess { lines ->
                    if (lines.isEmpty()) {
                        _snackbarEvents.tryEmit("No timed lyrics found in that file")
                    } else {
                        pushUndo()
                        updateProject { it.copy(lines = lines) }
                        _selectedPointer.value = findFirstSelectableWord(lines)
                        _snackbarEvents.tryEmit("Opened ${lines.size} timed lines")
                    }
                }
                .onFailure { _snackbarEvents.tryEmit("Couldn't read that TTML / LRC file") }
        }
    }

    fun chooseBackupFolder(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                getApplication<Application>().contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            // Bring back an existing backup before anything can overwrite it
            backup.read(uri).onSuccess { data ->
                data?.let { restore(it) }
                repo.updatePreferences { it.copy(backupFolder = uri.toString()) }
                backup.write(uri, BackupData(_project.value, _sessions.value))
                    .onSuccess {
                        _snackbarEvents.tryEmit(if (data == null) "Auto backup is on" else "Backup restored, auto backup is on")
                    }
                    .onFailure { _snackbarEvents.tryEmit("Couldn't write to that folder") }
            }.onFailure {
                _snackbarEvents.tryEmit("The backup in that folder can't be read, so it was left untouched")
            }
        }
    }

    private suspend fun restore(data: BackupData) {
        val known = _sessions.value.map { it.id }.toSet()
        data.sessions.filter { it.id !in known }.forEach { _sessions.value = repo.upsertSession(it) }
        val draft = data.draft
        if (_project.value.lines.isEmpty() && draft != null && draft.lines.isNotEmpty()) {
            _project.value = draft
            _selectedPointer.value = findFirstSelectableWord(draft.lines)
            repo.saveDraft(draft)
        }
    }

    private suspend fun backUp() {
        val folder = uiState.value.preferences.backupFolder
        if (folder.isBlank()) return
        if (_project.value.lines.isEmpty() && _sessions.value.isEmpty()) return
        backup.write(Uri.parse(folder), BackupData(_project.value, _sessions.value))
            .onFailure { _snackbarEvents.tryEmit("Auto backup failed. Pick the folder again in Settings") }
    }

    fun undo() {
        val stack = _undoStack.value
        if (stack.isEmpty()) return
        val previous = stack.last()
        _undoStack.value = stack.dropLast(1)
        _redoStack.value = _redoStack.value + listOf(_project.value.lines)
        updateProject { it.copy(lines = previous) }
        val cur = _selectedPointer.value
        if (cur != null) {
            val line = previous.getOrNull(cur.lineIndex)
            if (line == null || (!line.isInstrumental && cur.wordIndex >= line.words.size)) {
                _selectedPointer.value = findFirstSelectableWord(previous)
            }
        }
    }

    fun toggleTimingMode() {
        val next = if (_project.value.timingMode == TimingMode.BALANCED) {
            TimingMode.STRICT
        } else {
            TimingMode.BALANCED
        }
        updateProject { it.copy(timingMode = next) }
        viewModelScope.launch { repo.updatePreferences { it.copy(defaultTimingMode = next) } }
        _snackbarEvents.tryEmit(
            if (next == TimingMode.BALANCED) "Anti-jump Balanced mode enabled"
            else "Strict raw timing mode enabled"
        )
    }

    fun updatePreferences(transform: (SyncyyPreferences) -> SyncyyPreferences) {
        viewModelScope.launch { repo.updatePreferences(transform) }
    }

    fun setLineSinger(lineIndex: Int, singer: Singer) {
        pushUndo()
        modifyLine(lineIndex) { it.copy(singer = singer) }
    }

    fun shiftAllTimings(deltaMs: Long) {
        if (_project.value.lines.isEmpty()) return
        pushUndo()
        updateProject { it.copy(lines = TimingTools.shift(it.lines, deltaMs)) }
        _snackbarEvents.tryEmit("Shifted all stamps by ${if (deltaMs > 0) "+" else ""}$deltaMs ms")
    }

    fun clearAllTimings() {
        if (_project.value.lines.isEmpty()) return
        pushUndo()
        updateProject { it.copy(lines = TimingTools.clear(it.lines)) }
        _selectedPointer.value = findFirstSelectableWord(_project.value.lines)
        _snackbarEvents.tryEmit("Cleared all stamps (Undo brings them back)")
    }

    fun chooseExportFolder(uri: Uri) {
        runCatching {
            getApplication<Application>().contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        }.onSuccess {
            updatePreferences { it.copy(exportFolder = uri.toString()) }
            _snackbarEvents.tryEmit("Export folder set")
        }.onFailure { _snackbarEvents.tryEmit("Can't use that folder") }
    }

    /** False when there is no usable folder, so the caller should ask where to save. */
    suspend fun saveToExportFolder(extension: String): Boolean {
        val folder = uiState.value.preferences.exportFolder
        if (folder.isBlank()) return false
        val project = _project.value
        val text = when (extension) {
            "lrc" -> LrcExporter.export(project)
            "json" -> Json { prettyPrint = true; encodeDefaults = true }.encodeToString(LyricProject.serializer(), project)
            else -> TtmlExporter.export(project, uiState.value.preferences.instrumentalTags)
        }
        val name = LinkFetch.fileName(project.metadata.title.ifBlank { "syncyy_lyrics" }, "x.$extension")
        val saved = ExportFolder.write(getApplication(), Uri.parse(folder), name, text).isSuccess
        _snackbarEvents.tryEmit(if (saved) "Saved $name" else "Couldn't use your export folder, pick a spot")
        return saved
    }

    fun exportLrc(uri: Uri) {
        viewModelScope.launch {
            repo.exportTextToUri(uri, LrcExporter.export(_project.value))
                .onSuccess { _snackbarEvents.tryEmit("Exported LRC successfully") }
                .onFailure { _snackbarEvents.tryEmit("Failed to export LRC") }
        }
    }

    fun lrcText(): String = LrcExporter.export(_project.value)

    // --- Inline Word & Line Editing ---

    fun updateWordText(pointer: WordPointer, newText: String) {
        val trimmed = newText.trim()
        if (trimmed.isEmpty()) return
        pushUndo()
        modifyLine(pointer.lineIndex) { line ->
            val words = line.words.toMutableList()
            val w = words.getOrNull(pointer.wordIndex) ?: return@modifyLine line
            words[pointer.wordIndex] = w.copy(text = trimmed)
            line.copy(words = words)
        }
    }

    fun splitWord(pointer: WordPointer) {
        val line = _project.value.lines.getOrNull(pointer.lineIndex) ?: return
        val word = line.words.getOrNull(pointer.wordIndex) ?: return
        if (word.text.length < 2) return

        val mid = word.text.length / 2
        val left = word.text.substring(0, mid)
        val right = word.text.substring(mid)
        if (left.isBlank() || right.isBlank()) return

        pushUndo()
        modifyLine(pointer.lineIndex) { l ->
            val words = l.words.toMutableList()
            val first = word.copy(text = left)
            val second = LyricWord(text = right)
            words[pointer.wordIndex] = first
            words.add(pointer.wordIndex + 1, second)
            l.copy(words = words)
        }
    }

    fun mergeWordWithNext(pointer: WordPointer) {
        val line = _project.value.lines.getOrNull(pointer.lineIndex) ?: return
        if (pointer.wordIndex >= line.words.lastIndex) return
        val current = line.words[pointer.wordIndex]
        val next = line.words[pointer.wordIndex + 1]

        pushUndo()
        modifyLine(pointer.lineIndex) { l ->
            val words = l.words.toMutableList()
            words[pointer.wordIndex] = current.copy(
                text = "${current.text}${next.text}",
                endMs = next.endMs ?: current.endMs
            )
            words.removeAt(pointer.wordIndex + 1)
            l.copy(words = words)
        }
    }

    fun deleteWord(pointer: WordPointer) {
        val line = _project.value.lines.getOrNull(pointer.lineIndex) ?: return
        if (line.words.size <= 1) {
            deleteLine(pointer.lineIndex)
            return
        }
        pushUndo()
        modifyLine(pointer.lineIndex) { l ->
            val words = l.words.toMutableList()
            if (pointer.wordIndex in words.indices) {
                words.removeAt(pointer.wordIndex)
            }
            l.copy(words = words)
        }
        _selectedPointer.value = pointer.copy(
            wordIndex = pointer.wordIndex.coerceAtMost((line.words.size - 2).coerceAtLeast(0))
        )
    }

    fun addWordAfter(pointer: WordPointer, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        pushUndo()
        modifyLine(pointer.lineIndex) { l ->
            val words = l.words.toMutableList()
            val insertIdx = (pointer.wordIndex + 1).coerceIn(0, words.size)
            words.add(insertIdx, LyricWord(text = clean))
            l.copy(words = words)
        }
    }

    fun moveWord(pointer: WordPointer, delta: Int) {
        val line = _project.value.lines.getOrNull(pointer.lineIndex) ?: return
        val targetIdx = pointer.wordIndex + delta
        if (targetIdx !in line.words.indices) return
        pushUndo()
        modifyLine(pointer.lineIndex) { l ->
            val words = l.words.toMutableList()
            val item = words.removeAt(pointer.wordIndex)
            words.add(targetIdx, item)
            l.copy(words = words)
        }
        _selectedPointer.value = pointer.copy(wordIndex = targetIdx)
    }

    fun clearWordTiming(pointer: WordPointer) {
        pushUndo()
        modifyLine(pointer.lineIndex) { l ->
            if (l.isInstrumental) {
                l.copy(instrumentalBeginMs = null, instrumentalEndMs = null)
            } else {
                val words = l.words.toMutableList()
                val w = words.getOrNull(pointer.wordIndex) ?: return@modifyLine l
                words[pointer.wordIndex] = w.copy(beginMs = null, endMs = null)
                l.copy(words = words)
            }
        }
    }

    fun setLineRole(lineIndex: Int, role: LineRole) {
        pushUndo()
        modifyLine(lineIndex) { l ->
            if (role == LineRole.INSTRUMENTAL && l.words.isEmpty()) {
                l.copy(role = role, words = listOf(LyricWord(text = "Instrumental")))
            } else {
                l.copy(role = role)
            }
        }
    }

    fun deleteLine(lineIndex: Int) {
        val lines = _project.value.lines
        if (lineIndex !in lines.indices) return
        pushUndo()
        val updated = lines.toMutableList().apply { removeAt(lineIndex) }
        updateProject { it.copy(lines = updated) }
        _selectedPointer.value = findFirstSelectableWord(updated)
    }

    fun addInstrumentalAfter(lineIndex: Int) {
        val lines = _project.value.lines
        pushUndo()
        val updated = lines.toMutableList()
        val insertIdx = (lineIndex + 1).coerceIn(0, updated.size)
        updated.add(
            insertIdx,
            LyricLine(
                words = listOf(LyricWord(text = "Instrumental")),
                role = LineRole.INSTRUMENTAL
            )
        )
        updateProject { it.copy(lines = updated) }
    }

    fun updateMetadata(metadata: ProjectMetadata) {
        updateProject { it.copy(metadata = metadata) }
    }

    // --- Save / Load / Export ---

    fun exportProjectJson(uri: Uri) {
        viewModelScope.launch {
            repo.exportJsonToUri(uri, _project.value)
                .onSuccess { _snackbarEvents.tryEmit("Project saved as JSON") }
                .onFailure { _snackbarEvents.tryEmit("Failed to save JSON project") }
        }
    }

    fun importProjectJson(uri: Uri) {
        viewModelScope.launch {
            repo.importJsonFromUri(uri)
                .onSuccess { loaded ->
                    _undoStack.value = emptyList()
                    _project.value = loaded
                    _selectedPointer.value = findFirstSelectableWord(loaded.lines)
                    loaded.audioUri?.let { audioStr ->
                        runCatching {
                            val audioUri = Uri.parse(audioStr)
                            audioPlayer.loadUri(audioUri)
                            _waveform.value = WaveformExtractor.extract(getApplication(), audioUri)
                        }
                    }
                    viewModelScope.launch { repo.saveDraft(loaded) }
                    _snackbarEvents.tryEmit("Loaded project: ${loaded.metadata.title}")
                }
                .onFailure {
                    _snackbarEvents.tryEmit("Invalid Syncyy JSON project file")
                }
        }
    }

    fun exportTtml(uri: Uri) {
        viewModelScope.launch {
            val ttml = TtmlExporter.export(
                _project.value,
                uiState.value.preferences.instrumentalTags
            )
            repo.exportTextToUri(uri, ttml)
                .onSuccess { _snackbarEvents.tryEmit("Exported TTML successfully") }
                .onFailure { _snackbarEvents.tryEmit("Failed to export TTML") }
        }
    }

    suspend fun prepareShareTtmlFile(): Result<File> {
        val ttml = TtmlExporter.export(
                _project.value,
                uiState.value.preferences.instrumentalTags
            )
        val base = _project.value.metadata.title.ifBlank { "syncyy_lyrics" }
        return repo.writeShareCacheFile("$base.ttml", ttml)
    }

    private fun modifyLine(lineIndex: Int, transform: (LyricLine) -> LyricLine) {
        val lines = _project.value.lines.toMutableList()
        if (lineIndex !in lines.indices) return
        lines[lineIndex] = transform(lines[lineIndex])
        updateProject { it.copy(lines = lines) }
    }

    private fun pushUndo() {
        val stack = _undoStack.value
        val trimmed = if (stack.size >= 40) stack.drop(1) else stack
        _undoStack.value = trimmed + listOf(_project.value.lines)
        _redoStack.value = emptyList()
    }

    private fun updateProject(transform: (LyricProject) -> LyricProject) {
        val next = transform(_project.value).copy(updatedAtEpochMs = System.currentTimeMillis())
        _project.value = next
        _hasUnsavedChanges.value = true
        scheduleAutoSave(next)
    }

    fun redo() {
        val stack = _redoStack.value
        if (stack.isEmpty()) return
        val next = stack.last()
        _redoStack.value = stack.dropLast(1)
        _undoStack.value = _undoStack.value + listOf(_project.value.lines)
        updateProject { it.copy(lines = next) }
    }

    fun setGeminiApiKey(apiKey: String) {
        viewModelScope.launch {
            repo.updatePreferences { it.copy(geminiApiKey = apiKey) }
            _snackbarEvents.tryEmit("Gemini API key saved")
        }
    }

    fun setGeminiModel(id: String) {
        viewModelScope.launch { repo.updatePreferences { it.copy(geminiModel = id) } }
    }

    fun aiSynchronize(apiKeyOverride: String? = null) {
        val current = _project.value
        val audioUriStr = current.audioUri
        if (audioUriStr.isNullOrBlank()) {
            _snackbarEvents.tryEmit("Import an audio file first")
            return
        }
        if (current.lines.isEmpty()) {
            _snackbarEvents.tryEmit("Add lyrics first before AI Synchronize")
            return
        }
        val key = (apiKeyOverride ?: uiState.value.preferences.geminiApiKey).trim()
        if (key.isEmpty()) {
            _snackbarEvents.tryEmit("Enter a Gemini API key first")
            return
        }

        viewModelScope.launch {
            _isAiSyncing.value = true
            val result = GeminiAiSyncService.synchronize(
                context = getApplication(),
                apiKey = key,
                audioUri = Uri.parse(audioUriStr),
                model = GeminiModels.find(uiState.value.preferences.geminiModel),
                lines = current.lines
            )
            _isAiSyncing.value = false
            result.onSuccess { syncedLines ->
                pushUndo()
                updateProject { it.copy(lines = syncedLines) }
                _snackbarEvents.tryEmit("AI Synchronize complete")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "AI Synchronize failed")
            }
        }
    }

    fun startNewBlankSession() {
        audioPlayer.pause()
        _undoStack.value = emptyList()
        _redoStack.value = emptyList()
        _waveform.value = emptyList()
        _selectedPointer.value = null
        _project.value = LyricProject()
        _hasUnsavedChanges.value = false
        _destination.value = SyncyyDestination.STUDIO
        repo.clearCurrentDraftSync()
    }

    fun saveCurrentSession(isDraft: Boolean, customName: String? = null) {
        val current = _project.value
        val resolvedName = customName?.trim()?.takeIf { it.isNotEmpty() }
            ?: current.metadata.title.takeIf { it.isNotBlank() && it != "Untitled Track" }
            ?: "Untitled session"

        val updatedProject = current.copy(
            metadata = current.metadata.copy(title = resolvedName),
            updatedAtEpochMs = System.currentTimeMillis()
        )
        _project.value = updatedProject

        val totalWords = updatedProject.lines.sumOf { if (it.isInstrumental) 0 else it.words.size }
        val stampedWords = updatedProject.lines.sumOf { l ->
            if (l.isInstrumental) 0 else l.words.count { it.isStamped }
        }
        val pct = if (totalWords > 0) ((stampedWords * 100f) / totalWords).toInt().coerceIn(0, 100) else 0

        val session = SavedSession(
            id = updatedProject.id,
            name = resolvedName,
            isDraft = isDraft,
            lastEditedEpochMs = updatedProject.updatedAtEpochMs,
            lineCount = updatedProject.lines.size,
            stampedPercent = pct,
            project = updatedProject
        )

        viewModelScope.launch {
            _sessions.value = repo.upsertSession(session)
            _hasUnsavedChanges.value = false
            backUp()
            _snackbarEvents.tryEmit(if (isDraft) "Saved to Drafts" else "Saved \"$resolvedName\"")
        }
    }

    fun resumeSession(session: SavedSession) {
        audioPlayer.pause()
        _undoStack.value = emptyList()
        _redoStack.value = emptyList()
        _project.value = session.project
        _selectedPointer.value = findFirstSelectableWord(session.project.lines)
        _hasUnsavedChanges.value = false
        _destination.value = SyncyyDestination.STUDIO

        session.project.audioUri?.let { uriStr ->
            runCatching {
                val uri = Uri.parse(uriStr)
                audioPlayer.loadUri(uri)
                viewModelScope.launch {
                    _waveform.value = WaveformExtractor.extract(getApplication(), uri)
                }
            }
        } ?: run { _waveform.value = emptyList() }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            _sessions.value = repo.deleteSession(sessionId)
            backUp()
            _snackbarEvents.tryEmit("Session deleted")
        }
    }

    fun clearCurrentSessionOnTaskRemoved() {
        repo.clearCurrentDraftSync()
    }

    private fun scheduleAutoSave(project: LyricProject) {
        autoSaveJob?.cancel()
        autoSaveJob = viewModelScope.launch {
            delay(350L)
            repo.saveDraft(project)
            delay(1500L)
            backUp()
        }
    }

    private fun findFirstSelectableWord(lines: List<LyricLine>): WordPointer? {
        lines.forEachIndexed { lIdx, line ->
            if (line.isInstrumental || line.words.isNotEmpty()) {
                return WordPointer(lIdx, 0)
            }
        }
        return null
    }

    private fun buildFlatPointers(lines: List<LyricLine>): List<WordPointer> {
        val list = mutableListOf<WordPointer>()
        lines.forEachIndexed { lIdx, line ->
            if (line.isInstrumental) {
                list.add(WordPointer(lIdx, 0))
            } else {
                line.words.indices.forEach { wIdx ->
                    list.add(WordPointer(lIdx, wIdx))
                }
            }
        }
        return list
    }

    private fun resolveFileName(uri: Uri): String? {
        val ctx = getApplication<Application>()
        return runCatching {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }

    override fun onCleared() {
        super.onCleared()
        takes.release()
        audioPlayer.release()
    }
}
