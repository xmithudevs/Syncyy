package com.xmithu16.syncyy.data.persistence

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.xmithu16.syncyy.data.model.LyricProject
import com.xmithu16.syncyy.data.model.SavedSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class BackupData(
    val draft: LyricProject? = null,
    val sessions: List<SavedSession> = emptyList()
)

/** Keeps one backup file in a folder the user picked, so it survives uninstalling. */
class BackupStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val lock = Mutex()
    private val fileName = "syncyy-backup.json"

    private fun find(tree: Uri): Uri? {
        val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME
        )
        context.contentResolver.query(children, columns, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                if (cursor.getString(1) == fileName) {
                    return DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0))
                }
            }
        }
        return null
    }

    /** Null when there is no backup yet. Fails if a backup exists but can't be read. */
    suspend fun read(tree: Uri): Result<BackupData?> = withContext(Dispatchers.IO) {
        lock.withLock {
            runCatching {
                val file = find(tree) ?: return@runCatching null
                val text = context.contentResolver.openInputStream(file)!!.use { it.bufferedReader().readText() }
                json.decodeFromString<BackupData>(text)
            }
        }
    }

    suspend fun write(tree: Uri, data: BackupData): Result<Unit> = withContext(Dispatchers.IO) {
        lock.withLock {
            runCatching {
                val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
                val file = find(tree)
                    ?: DocumentsContract.createDocument(context.contentResolver, parent, "application/json", fileName)!!
                context.contentResolver.openOutputStream(file, "wt")!!.use {
                    it.write(json.encodeToString(data).toByteArray())
                }
            }
        }
    }
}
