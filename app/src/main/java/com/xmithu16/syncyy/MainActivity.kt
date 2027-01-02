package com.xmithu16.syncyy

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.xmithu16.syncyy.data.model.WordPointer
import com.xmithu16.syncyy.ui.SyncyyDestination
import com.xmithu16.syncyy.ui.SyncyyViewModel
import com.xmithu16.syncyy.ui.components.GlassSettings
import com.xmithu16.syncyy.ui.components.LocalGlassSettings
import com.xmithu16.syncyy.ui.screens.SettingsScreen
import com.xmithu16.syncyy.ui.components.DynamicDock
import com.xmithu16.syncyy.ui.components.LocalPitchControl
import com.xmithu16.syncyy.ui.components.LinkFetchOverlay
import com.xmithu16.syncyy.ui.components.PitchControl
import com.xmithu16.syncyy.ui.components.WhatsNewDialog
import com.xmithu16.syncyy.ui.components.LyricsImportSheet
import com.xmithu16.syncyy.ui.components.SessionsDrawerSheet
import com.xmithu16.syncyy.ui.screens.OnboardingScreen
import com.xmithu16.syncyy.ui.components.UnsavedChangesDialog
import com.xmithu16.syncyy.ui.components.WordEditSheet
import com.xmithu16.syncyy.ui.screens.ExportScreen
import com.xmithu16.syncyy.ui.screens.KaraokePreviewScreen
import com.xmithu16.syncyy.ui.screens.StudioScreen
import com.xmithu16.syncyy.ui.theme.SyncyyTheme
import com.xmithu16.syncyy.ui.theme.isDarkFor
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: SyncyyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Not again after a rotation or a relaunch from Recents
        if (savedInstanceState == null && intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0) {
            openShared(intent)
        }
        setContent {
            val state by viewModel.uiState.collectAsState()
            val prefs = state.preferences
            val view = LocalView.current
            DisposableEffect(prefs.keepScreenOn) {
                view.keepScreenOn = prefs.keepScreenOn
                onDispose { view.keepScreenOn = false }
            }
            val dark = isDarkFor(prefs.themeMode)
            LaunchedEffect(dark) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            val systemHaptics = LocalHapticFeedback.current
            val haptics = remember(prefs.hapticsEnabled, systemHaptics) {
                if (prefs.hapticsEnabled) systemHaptics else object : HapticFeedback {
                    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) = Unit
                }
            }

            val loop by viewModel.loop.collectAsState()
            val stampFilter by viewModel.stampFilter.collectAsState()
            val albumColor by viewModel.albumColor.collectAsState()
            val cover by viewModel.cover.collectAsState()
            val take by viewModel.take.collectAsState()

            SyncyyTheme(theme = prefs.theme, mode = prefs.themeMode, albumColor = albumColor?.let { Color(it) }) {
              CompositionLocalProvider(
                LocalHapticFeedback provides haptics,
                LocalPitchControl provides PitchControl(state.player.pitchSemitones) { viewModel.setPitch(it) },
                LocalGlassSettings provides GlassSettings(
                    prefs.glassEnabled, prefs.glassStrength, prefs.glassBlur, prefs.glassTint
                )
              ) {
                val snackbarHostState = remember { SnackbarHostState() }
                val hazeState = remember { HazeState() }
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val scope = rememberCoroutineScope()

                var showLyricsSheet by remember { mutableStateOf(false) }
                var linkOrigin by remember { mutableStateOf<Rect?>(null) }
                var audioBox by remember { mutableStateOf(Rect.Zero) }
                val fetchState by viewModel.fetch.collectAsState()
                var editingPointer by remember { mutableStateOf<WordPointer?>(null) }
                var showAboutSheet by remember { mutableStateOf(false) }
                var showWhatsNew by remember { mutableStateOf(false) }
                val version = remember { packageManager.getPackageInfo(packageName, 0).versionName.orEmpty() }
                var showGeminiKeyPrompt by remember { mutableStateOf(false) }
                // null = hidden, true = triggered by Back (exit app), false = triggered by "+" New Session
                var pendingUnsavedExit by remember { mutableStateOf<Boolean?>(null) }

                BackHandler(enabled = state.hasUnsavedChanges && pendingUnsavedExit == null) {
                    pendingUnsavedExit = true
                }

                // SAF Launchers
                val audioPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri?.let { viewModel.loadAudioUri(it) }
                }

                val lrcPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri?.let { viewModel.importLrcUri(it) }
                }

                val jsonLoadPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri?.let { viewModel.importProjectJson(it) }
                }

                val lrcSaveCreator = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/octet-stream")
                ) { uri ->
                    uri?.let { viewModel.exportLrc(it) }
                }

                val syncedPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    uri?.let { viewModel.importSyncedUri(it) }
                }

                val backupFolderPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { uri ->
                    uri?.let { viewModel.chooseBackupFolder(it) }
                }

                val micPermission = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { granted ->
                    if (granted) {
                        viewModel.toggleRecording()
                    } else {
                        scope.launch { snackbarHostState.showSnackbar("Microphone permission is needed to record") }
                    }
                }

                val shareTake = {
                    val uri = FileProvider.getUriForFile(this@MainActivity, "${packageName}.fileprovider", viewModel.takeFile())
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "audio/mp4"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    startActivity(Intent.createChooser(intent, "Share your take"))
                }

                LaunchedEffect(state.destination) {
                    if (state.destination != SyncyyDestination.PREVIEW) viewModel.stopSingAlong()
                }

                val exportFolderPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { uri ->
                    uri?.let { viewModel.chooseExportFolder(it) }
                }

                val jsonSaveCreator = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/json")
                ) { uri ->
                    uri?.let { viewModel.exportProjectJson(it) }
                }

                val ttmlSaveCreator = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/ttml+xml")
                ) { uri ->
                    uri?.let { viewModel.exportTtml(it) }
                }

                LaunchedEffect(Unit) {
                    viewModel.snackbarEvents.collect { msg ->
                        snackbarHostState.showSnackbar(msg)
                    }
                }

                val speeds = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f)
                val cycleSpeed = {
                    val curIdx = speeds.indexOfFirst { kotlin.math.abs(it - state.player.playbackSpeed) < 0.05f }
                    val next = speeds[(curIdx + 1) % speeds.size]
                    viewModel.setPlaybackSpeed(next)
                }

                val launchAudioPicker = {
                    audioPicker.launch(
                        arrayOf(
                            "audio/mpeg",
                            "audio/wav",
                            "audio/x-wav",
                            "audio/flac",
                            "audio/ogg",
                            "audio/mp4",
                            "audio/aac",
                            "audio/*"
                        )
                    )
                }

                val shareTtml = {
                    scope.launch {
                        viewModel.prepareShareTtmlFile().onSuccess { file ->
                            val shareUri = FileProvider.getUriForFile(
                                this@MainActivity,
                                "${packageName}.fileprovider",
                                file
                            )
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "application/ttml+xml"
                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            startActivity(Intent.createChooser(sendIntent, "Share TTML Lyrics"))
                        }.onFailure {
                            snackbarHostState.showSnackbar("Unable to prepare TTML share file")
                        }
                    }
                    Unit
                }

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        SessionsDrawerSheet(
                            sessions = state.sessions,
                            onResumeSession = { session ->
                                viewModel.resumeSession(session)
                                scope.launch { drawerState.close() }
                            },
                            onDeleteSession = { id -> viewModel.deleteSession(id) }
                        )
                    }
                ) {
                    Scaffold(
                        snackbarHost = {
                            SnackbarHost(
                                hostState = snackbarHostState,
                                modifier = Modifier.padding(bottom = 148.dp)
                            )
                        }
                    ) { _ ->
                        Box(modifier = Modifier.fillMaxSize()) {
                            // Main content tagged as HazeSource for real-time frosted glass behind the dock
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .haze(state = hazeState)
                            ) {
                                Crossfade(
                                    targetState = state.destination,
                                    label = "MainDestination"
                                ) { dest ->
                                    when (dest) {
                                        SyncyyDestination.STUDIO -> StudioScreen(
                                            state = state,
                                            onOpenDrawer = { scope.launch { drawerState.open() } },
                                            onNewSession = {
                                                if (state.hasUnsavedChanges) {
                                                    pendingUnsavedExit = false
                                                } else {
                                                    viewModel.startNewBlankSession()
                                                }
                                            },
                                            onPickAudio = launchAudioPicker,
                                            onOpenLyricsSheet = { showLyricsSheet = true },
                                            onSelectModel = viewModel::setGeminiModel,
                                            onAiSync = {
                                                if (state.preferences.geminiApiKey.isBlank()) {
                                                    showGeminiKeyPrompt = true
                                                } else {
                                                    viewModel.aiSynchronize()
                                                }
                                            },
                                            onSeek = { viewModel.seekTo(it) },
                                            onCycleSpeed = cycleSpeed,
                                            onSetSpeed = { viewModel.setPlaybackSpeed(it) },
                                            onToggleTimingMode = { viewModel.toggleTimingMode() },
                                            onTapWord = { ptr -> viewModel.selectWord(ptr, seekIfStamped = true) },
                                            onLongPressWord = { ptr -> editingPointer = ptr },
                                            onOpenLineMenu = { lineIdx -> editingPointer = WordPointer(lineIdx, 0) },
                                            onOpenAbout = { showAboutSheet = true },
                                            onToggleGlass = {
                                                viewModel.updatePreferences { it.copy(glassEnabled = !it.glassEnabled) }
                                            },
                                            loop = loop,
                                            onCycleLoop = { viewModel.cycleLoop() },
                                            stampFilter = stampFilter,
                                            onSetStampFilter = { viewModel.setStampFilter(it) },
                                            onUndo = { viewModel.undo() },
                                            onRedo = { viewModel.redo() },
                                            onSaveLyrics = { viewModel.saveCurrentSession(isDraft = false) },
                                            onOpenLinkFetch = { linkOrigin = it },
                                            onAudioBoxPlaced = { audioBox = it }
                                        )

                                    SyncyyDestination.PREVIEW -> KaraokePreviewScreen(
                                        state = state,
                                        onSeek = { viewModel.seekTo(it) },
                                        take = take,
                                        onRecord = {
                                            val granted = checkSelfPermission(Manifest.permission.RECORD_AUDIO) ==
                                                PackageManager.PERMISSION_GRANTED
                                            if (granted) viewModel.toggleRecording()
                                            else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                                        },
                                        onPlayTake = { viewModel.toggleTakePlayback() },
                                        onShareTake = shareTake,
                                        cover = cover
                                    )

                                    SyncyyDestination.EXPORT -> ExportScreen(
                                        state = state,
                                        onUpdateMetadata = { viewModel.updateMetadata(it) },
                                        onToggleTimingMode = { viewModel.toggleTimingMode() },
                                        onSaveProjectJson = {
                                            val name = state.project.metadata.title.ifBlank { "syncyy_project" }
                                            scope.launch {
                                if (!viewModel.saveToExportFolder("json")) jsonSaveCreator.launch("$name.json")
                            }
                                        },
                                        onSaveLrc = {
                                            val name = state.project.metadata.title.ifBlank { "syncyy_lyrics" }
                                            scope.launch {
                                if (!viewModel.saveToExportFolder("lrc")) lrcSaveCreator.launch("$name.lrc")
                            }
                                        },
                                        lrcText = { viewModel.lrcText() },
                                        onFix = { pointer ->
                                            viewModel.selectWord(pointer, seekIfStamped = true)
                                            viewModel.setDestination(SyncyyDestination.STUDIO)
                                        },
                                        onLoadProjectJson = {
                                            jsonLoadPicker.launch(arrayOf("application/json", "*/*"))
                                        }
                                    )
                                }
                            }
                        }

                        // Floating Dynamic Adjusting Frosted Dock
                        DynamicDock(
                            hazeState = hazeState,
                            destination = state.destination,
                            hasLyrics = state.project.lines.isNotEmpty(),
                            hasAudio = state.player.isLoaded,
                            isPlaying = state.player.isPlaying,
                            playbackSpeed = state.player.playbackSpeed,
                            seekBackMs = prefs.seekBackMs,
                            seekForwardMs = prefs.seekForwardMs,
                            onSeekBy = { viewModel.seekBy(it) },
                            onSetSeekStep = { forward, ms ->
                                viewModel.updatePreferences {
                                    if (forward) it.copy(seekForwardMs = ms) else it.copy(seekBackMs = ms)
                                }
                            },
                            onSelectDestination = { viewModel.setDestination(it) },
                            onStamp = { viewModel.stampCurrentWord() },
                            onRestamp = { viewModel.restampSelectedWord() },
                            holdToStamp = prefs.holdToStamp,
                            onStampPress = { viewModel.stampPress() },
                            onStampRelease = { viewModel.stampRelease() },
                            onTogglePlayPause = { viewModel.togglePlayPause() },
                            onRestartPlayback = { viewModel.seekTo(0L) },
                            onCycleSpeed = cycleSpeed,
                            onSetSpeed = { viewModel.setPlaybackSpeed(it) },
                            onImportAudio = launchAudioPicker,
                            onOpenLyricsSheet = { showLyricsSheet = true },
                            onSaveTtml = {
                                val name = state.project.metadata.title.ifBlank { "syncyy_lyrics" }
                                scope.launch {
                                if (!viewModel.saveToExportFolder("ttml")) ttmlSaveCreator.launch("$name.ttml")
                            }
                            },
                            onShareTtml = shareTtml,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                    }
                }

                if (showLyricsSheet) {
                    LyricsImportSheet(
                        songName = state.project.metadata.title.takeIf { it != "Untitled Track" }.orEmpty(),
                        artistName = state.project.metadata.artist,
                        onDismiss = { showLyricsSheet = false },
                        onImportText = { text, lineByLine -> viewModel.importLyricsText(text, lineByLine) },
                        onPickLrcFile = {
                            lrcPicker.launch(arrayOf("text/*", "application/octet-stream", "*/*"))
                        },
                        onPickSyncedFile = { syncedPicker.launch(arrayOf("*/*")) }
                    )
                }

                linkOrigin?.let { origin ->
                    LinkFetchOverlay(
                        state = fetchState,
                        origin = origin,
                        target = audioBox,
                        hasServer = prefs.cobaltServer.isNotBlank(),
                        youtubeKey = prefs.youtubeKey,
                        onFetch = { link, hit -> viewModel.fetchLink(link, hit) },
                        onRetry = { viewModel.retryFetch() },
                        onOpenSettings = {
                            linkOrigin = null
                            showAboutSheet = true
                        },
                        onDone = { success ->
                            linkOrigin = null
                            viewModel.closeFetch(success)
                        }
                    )
                }

                editingPointer?.let { ptr ->
                    val line = state.project.lines.getOrNull(ptr.lineIndex)
                    if (line != null) {
                        WordEditSheet(
                            pointer = ptr,
                            line = line,
                            onDismiss = { editingPointer = null },
                            onUpdateWordText = { p, txt -> viewModel.updateWordText(p, txt) },
                            onSplitWord = { p -> viewModel.splitWord(p) },
                            onMergeWithNext = { p -> viewModel.mergeWordWithNext(p) },
                            onAddWordAfter = { p, txt -> viewModel.addWordAfter(p, txt) },
                            onMoveWord = { p, delta -> viewModel.moveWord(p, delta) },
                            onClearTiming = { p -> viewModel.clearWordTiming(p) },
                            onDeleteWord = { p -> viewModel.deleteWord(p) },
                            onSetLineRole = { idx, role -> viewModel.setLineRole(idx, role) },
                            onAddInstrumentalAfter = { idx -> viewModel.addInstrumentalAfter(idx) },
                            onDeleteLine = { idx -> viewModel.deleteLine(idx) },
                            onSetSinger = { idx, singer -> viewModel.setLineSinger(idx, singer) },
                            timing = state.balancedTimings[line.id]?.words?.get(line.words.getOrNull(ptr.wordIndex)?.id),
                            earliestMs = line.words.getOrNull(ptr.wordIndex - 1)?.beginMs?.plus(120L)
                                ?: ((line.words.getOrNull(ptr.wordIndex)?.beginMs ?: 0L) - 1500L).coerceAtLeast(0L),
                            latestMs = line.words.getOrNull(ptr.wordIndex + 1)?.beginMs,
                            onSetTiming = { p, begin, end -> viewModel.setWordTiming(p, begin, end) },
                            onPlayRange = { begin, end -> viewModel.playRange(begin, end) },
                            onRedoLine = { idx -> viewModel.redoLine(idx) }
                        )
                    } else {
                        editingPointer = null
                    }
                }

                if (showAboutSheet) {
                    BackHandler { showAboutSheet = false }
                }
                AnimatedVisibility(
                    visible = showAboutSheet,
                    enter = slideInHorizontally(spring(dampingRatio = 0.82f, stiffness = 320f)) { it },
                    exit = slideOutHorizontally(tween(260)) { it }
                ) {
                        SettingsScreen(
                            prefs = prefs,
                            onUpdate = { viewModel.updatePreferences(it) },
                            onSaveGeminiApiKey = { viewModel.setGeminiApiKey(it) },
                            onShiftTimings = { viewModel.shiftAllTimings(it) },
                            onClearTimings = { viewModel.clearAllTimings() },
                            onChooseBackupFolder = { backupFolderPicker.launch(null) },
                        onChooseExportFolder = { exportFolderPicker.launch(null) },
                            onReplayIntro = {
                                showAboutSheet = false
                                viewModel.updatePreferences { it.copy(onboardingSeen = false) }
                            },
                            onShowWhatsNew = { showWhatsNew = true },
                            onClose = { showAboutSheet = false }
                        )
                }

                // Shown once after each update, and from Settings
                if (prefs.loaded && prefs.onboardingSeen && (showWhatsNew || prefs.lastSeenVersion != version)) {
                    WhatsNewDialog(version) {
                        showWhatsNew = false
                        viewModel.updatePreferences { it.copy(lastSeenVersion = version) }
                    }
                }

                if (showGeminiKeyPrompt) {
                    var keyDraft by remember { mutableStateOf(state.preferences.geminiApiKey) }
                    com.xmithu16.syncyy.ui.apple.AlertDialog(
                        onDismissRequest = { showGeminiKeyPrompt = false },
                        title = { androidx.compose.material3.Text("Gemini AI Sync (Beta)") },
                        text = {
                            androidx.compose.foundation.layout.Column {
                                androidx.compose.material3.Text(
                                    "Enter your Gemini API key so Syncyy can listen to the audio and generate word-level timestamps."
                                )
                                androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 8.dp))
                                com.xmithu16.syncyy.ui.apple.OutlinedTextField(
                                    value = keyDraft,
                                    onValueChange = { keyDraft = it },
                                    singleLine = true,
                                    placeholder = { androidx.compose.material3.Text("AIza...") }
                                )
                            }
                        },
                        confirmButton = {
                            com.xmithu16.syncyy.ui.apple.Button(
                                onClick = {
                                    val clean = keyDraft.trim()
                                    if (clean.isNotEmpty()) {
                                        viewModel.setGeminiApiKey(clean)
                                        showGeminiKeyPrompt = false
                                        viewModel.aiSynchronize(clean)
                                    }
                                },
                                enabled = keyDraft.isNotBlank()
                            ) {
                                androidx.compose.material3.Text("Save & Sync")
                            }
                        },
                        dismissButton = {
                            com.xmithu16.syncyy.ui.apple.TextButton(onClick = { showGeminiKeyPrompt = false }) {
                                androidx.compose.material3.Text("Cancel")
                            }
                        }
                    )
                }

                pendingUnsavedExit?.let { isExitApp ->
                    val title = state.project.metadata.title
                    val hasExplicitName = title.isNotBlank() && title != "Untitled Track"
                    UnsavedChangesDialog(
                        projectName = if (hasExplicitName) title else "Untitled session",
                        hasExplicitName = hasExplicitName,
                        onYesSave = { customName ->
                            viewModel.saveCurrentSession(isDraft = false, customName = customName)
                            pendingUnsavedExit = null
                            if (isExitApp) finish() else viewModel.startNewBlankSession()
                        },
                        onSaveAsDraft = {
                            viewModel.saveCurrentSession(isDraft = true)
                            pendingUnsavedExit = null
                            if (isExitApp) finish() else viewModel.startNewBlankSession()
                        },
                        onDiscard = {
                            pendingUnsavedExit = null
                            viewModel.startNewBlankSession()
                            if (isExitApp) finish()
                        },
                        onNoKeepEditing = {
                            pendingUnsavedExit = null
                        }
                    )
                }

                if (!prefs.loaded) {
                    // Settings load in a blink; avoid flashing the wrong screen
                    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
                } else if (!prefs.onboardingSeen) {
                    // Surface stops taps reaching the screen underneath
                    Surface(Modifier.fillMaxSize(), color = androidx.compose.ui.graphics.Color.Transparent) {
                        OnboardingScreen(
                            onDone = { viewModel.updatePreferences { it.copy(onboardingSeen = true, lastSeenVersion = version) } }
                        )
                    }
                }
              }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openShared(intent)
    }

    private fun openShared(intent: Intent) {
        @Suppress("DEPRECATION")
        val uri = when (intent.action) {
            Intent.ACTION_SEND -> intent.getParcelableExtra<android.net.Uri>(Intent.EXTRA_STREAM)
            Intent.ACTION_VIEW -> intent.data
            else -> null
        } ?: return
        // Only content links: a file path could point at Syncyy's own private files
        if (uri.scheme == "content") viewModel.importShared(uri)
    }

    override fun onStop() {
        super.onStop()
        viewModel.stopSingAlong()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val state = viewModel.uiState.value
            if (!state.preferences.onboardingSeen) return super.dispatchKeyEvent(event)
            when (event.keyCode) {
                KeyEvent.KEYCODE_SPACE -> {
                    if (state.player.isLoaded) {
                        viewModel.togglePlayPause()
                        return true
                    }
                }
                KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                    if (state.destination == SyncyyDestination.STUDIO && state.project.lines.isNotEmpty()) {
                        viewModel.stampCurrentWord()
                        return true
                    }
                }
                KeyEvent.KEYCODE_DEL -> {
                    if (state.destination == SyncyyDestination.STUDIO && state.canUndo) {
                        viewModel.undo()
                        return true
                    }
                }
                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (state.destination == SyncyyDestination.STUDIO && state.project.lines.isNotEmpty()) {
                        viewModel.moveSelection(-1)
                        return true
                    }
                }
                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (state.destination == SyncyyDestination.STUDIO && state.project.lines.isNotEmpty()) {
                        viewModel.moveSelection(1)
                        return true
                    }
                }
                KeyEvent.KEYCODE_VOLUME_DOWN -> {
                    if (state.preferences.volumeKeysEnabled &&
                        state.destination == SyncyyDestination.STUDIO &&
                        state.project.lines.isNotEmpty()
                    ) {
                        viewModel.stampCurrentWord()
                        return true
                    }
                }
                KeyEvent.KEYCODE_VOLUME_UP -> {
                    if (state.preferences.volumeKeysEnabled && state.player.isLoaded) {
                        viewModel.togglePlayPause()
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
