package com.xmithu16.syncyy.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Keep these in everyday words
private val NEWS = listOf(
    "Fix just one word" to "Hold a word, then choose when it starts and when it ends.",
    "No more strange gaps" to "Words are no longer cut into two pieces when you save your lyrics.",
    "Slower songs" to "You can now play at 0.25x. Hold the speed button to also make the voice higher or lower.",
    "Your choice of mark" to "Show the current word with a line under it, a colour, a dot or a cross. Change it in Settings.",
    "Lyrics move up" to "Finished lines now slide up and out of the way.",
    "Back and forward buttons" to "Missed a word? Jump back. Hold a button to choose how far.",
    "Undo and redo moved" to "They now sit in the song box at the top.",
    "New song bar" to "A wavy bar you can drag to any part of the song."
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
