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
    "Less lag" to "The app does much less work while a song plays or sits paused.",
    "Smoother karaoke" to "Lines now slide up one after another, and light sweeps across each word as it is sung.",
    "Blur is your choice" to "Other lines stay sharp. Turn on \"Blur other lines\" in Settings if you like the blur.",
    "A whole new look" to "Syncyy looks and feels like an Apple app, with bouncy buttons."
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
