package com.xmithu16.syncyy.data.persistence

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Writes into the folder the user picked, replacing an earlier export of the same name. */
object ExportFolder {
    suspend fun write(context: Context, tree: Uri, name: String, text: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val rootId = DocumentsContract.getTreeDocumentId(tree)
                val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, rootId)
                val columns = arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME
                )
                var existing: Uri? = null
                resolver.query(children, columns, null, null, null)?.use { cursor ->
                    while (existing == null && cursor.moveToNext()) {
                        if (cursor.getString(1) == name) {
                            existing = DocumentsContract.buildDocumentUriUsingTree(tree, cursor.getString(0))
                        }
                    }
                }
                // A generic type keeps the extension exactly as written
                val file = existing ?: DocumentsContract.createDocument(
                    resolver,
                    DocumentsContract.buildDocumentUriUsingTree(tree, rootId),
                    "application/octet-stream",
                    name
                )!!
                resolver.openOutputStream(file, "wt")!!.use { it.write(text.toByteArray()) }
            }
        }
}
