package com.xmithu16.syncyy.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import com.xmithu16.syncyy.ui.apple.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import com.xmithu16.syncyy.ui.apple.IconButton
import androidx.compose.material3.MaterialTheme
import com.xmithu16.syncyy.ui.apple.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.xmithu16.syncyy.domain.LyricsProvider
import com.xmithu16.syncyy.domain.OnlineLyric
import com.xmithu16.syncyy.domain.OnlineLyrics
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private sealed interface Found {
    data object Searching : Found
    data class Done(val results: List<OnlineLyric>) : Found
    data class Failed(val reason: String) : Found
}

/** A list of lyric providers. Tap a result to paste it, the arrow shows it first. */
@Composable
fun FindLyricsDialog(
    initialSong: String,
    initialArtist: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var song by remember { mutableStateOf(initialSong) }
    var artist by remember { mutableStateOf(initialArtist) }
    var expanded by remember { mutableStateOf<String?>(null) }
    val found = remember { mutableStateMapOf<LyricsProvider, Found>() }
    val jobs = remember { mutableListOf<Job>() }
    val scope = rememberCoroutineScope()

    fun search() {
        jobs.forEach { it.cancel() }
        jobs.clear()
        expanded = null
        LyricsProvider.entries.forEach { provider ->
            found[provider] = Found.Searching
            jobs += scope.launch {
                found[provider] = try {
                    Found.Done(OnlineLyrics.search(provider, song, artist))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: IllegalArgumentException) {
                    Found.Failed(e.message ?: "Couldn't search")
                } catch (e: Exception) {
                    Found.Failed("Couldn't connect. Check your internet.")
                }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                    Text("Find lyrics online", style = MaterialTheme.typography.titleLarge)
                }
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(song, { song = it }, Modifier.fillMaxWidth(), label = { Text("Song name") }, singleLine = true)
                    OutlinedTextField(artist, { artist = it }, Modifier.fillMaxWidth(), label = { Text("Artist") }, singleLine = true)
                    Button(onClick = { search() }, enabled = song.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                        Text("Search")
                    }

                    LyricsProvider.entries.forEach { provider ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth().animateContentSize()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(provider.label, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    provider.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                when (val state = found[provider]) {
                                    null -> Unit
                                    Found.Searching -> CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                    is Found.Failed -> Text(state.reason, color = MaterialTheme.colorScheme.error)
                                    is Found.Done -> {
                                        if (state.results.isEmpty()) Text("Nothing found")
                                        state.results.forEachIndexed { index, result ->
                                            val key = "${provider.name}$index"
                                            val open = expanded == key
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.fillMaxWidth().clickable { onPick(result.text) }
                                            ) {
                                                Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
                                                    Text("${result.title} • ${result.artist}", style = MaterialTheme.typography.bodyMedium)
                                                    Text(
                                                        result.syncLabel,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                IconButton(onClick = { expanded = if (open) null else key }) {
                                                    Icon(
                                                        if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                                        "Show lyrics"
                                                    )
                                                }
                                            }
                                            if (open) {
                                                Text(result.text, style = MaterialTheme.typography.bodyMedium)
                                                Button(onClick = { onPick(result.text) }) { Text("Use these lyrics") }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
