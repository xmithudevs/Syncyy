package com.xmithu16.syncyy.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.xmithu16.syncyy.ui.apple.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.xmithu16.syncyy.ui.apple.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Keep these in everyday words
private val NEWS = listOf(
    "Redo one line" to "Long-press a word and tap Redo this line. The song jumps back and you tap only that line.",
    "Share to Syncyy" to "In another app, share a song and pick Syncyy.",
    "Album art karaoke" to "Your song's cover now glows softly behind the lyrics.",
    "Export checker" to "The Export screen shows missed words, with a Fix button.",
    "New intro" to "The welcome screens got a fresh look."
)

@Composable
fun WhatsNewDialog(version: String, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("What's new in $version") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                NEWS.forEach { (title, body) ->
                    Column {
                        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(body, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("Got it") } }
    )
}
