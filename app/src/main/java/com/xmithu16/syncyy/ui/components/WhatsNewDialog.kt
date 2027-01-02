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
    "Brighter colors" to "Colors from your album cover are now light and easy to read.",
    "Export folder" to "Pick a folder in Settings and saving no longer opens the file picker.",
    "Save lyrics button" to "On the Studio screen, save your lyrics to the menu with one tap."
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
