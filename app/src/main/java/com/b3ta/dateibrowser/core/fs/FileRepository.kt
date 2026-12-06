package com.b3ta.dateibrowser.core.fs

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.b3ta.dateibrowser.core.model.FileItem
import com.b3ta.dateibrowser.core.util.mimeFor
import java.io.InputStream
import java.io.OutputStream

/**
 * All storage access goes through the Storage Access Framework, which works
 * the same on phones and on Android TV and needs no broad permissions.
 */
class FileRepository(private val context: Context) {

    private val resolver = context.contentResolver

    var treeUri: Uri? = null
        private set

    fun setTree(uri: Uri) {
        treeUri = uri
    }

    fun persistPermission(uri: Uri) {
        try {
            resolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            // Some providers grant read-only access – persist what we can get.
            try {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
                // Nothing persisted; the tree still works for this session.
            }
        }
    }

    fun rootDocumentUri(tree: Uri): Uri =
        DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

    fun displayName(uri: Uri): String? =
        resolver.query(uri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
            ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }

    fun list(dirUri: Uri): List<FileItem> {
        val tree = treeUri ?: return emptyList()
        val docId = DocumentsContract.getDocumentId(dirUri)
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId)
        val result = mutableListOf<FileItem>()
        resolver.query(
            childrenUri,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED
            ),
            null, null, null
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(0)
                if (id != null) {
                    val name = cursor.getString(1) ?: id.substringAfterLast('/')
                    val mime = cursor.getString(2)
                    val size = cursor.getLong(3)
                    val modified = cursor.getLong(4)
                    result += FileItem(
                        uri = DocumentsContract.buildDocumentUriUsingTree(tree, id),
                        name = name,
                        isDirectory = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                        size = size,
                        lastModified = modified,
                        mimeType = mime
                    )
                }
            }
        }
        return result
    }

    fun search(dirUri: Uri, query: String, limit: Int = 300): List<FileItem> {
        val out = mutableListOf<FileItem>()
        fun walk(uri: Uri, depth: Int) {
            if (out.size >= limit || depth > 12) return
            list(uri).forEach { item ->
                if (item.name.contains(query, ignoreCase = true)) out += item
                if (item.isDirectory && out.size < limit) walk(item.uri, depth + 1)
            }
        }
        walk(dirUri, 0)
        return out
    }

    fun createFolder(parent: Uri, name: String): Uri? =
        DocumentsContract.createDocument(resolver, parent, DocumentsContract.Document.MIME_TYPE_DIR, name)

    fun createFile(parent: Uri, name: String, mime: String): Uri? =
        DocumentsContract.createDocument(resolver, parent, mime, name)

    fun rename(uri: Uri, newName: String): Boolean = try {
        DocumentsContract.renameDocument(resolver, uri, newName) != null
    } catch (_: Exception) {
        false
    }

    fun delete(uri: Uri): Boolean = try {
        DocumentsContract.deleteDocument(resolver, uri)
    } catch (_: Exception) {
        false
    }

    /** Recursively copies a file or folder into [targetDir]. */
    fun copy(source: FileItem, targetDir: Uri): Uri? {
        return if (source.isDirectory) {
            val newDir = createFolder(targetDir, source.name) ?: return null
            list(source.uri).forEach { child -> copy(child, newDir) }
            newDir
        } else {
            val outUri = createFile(targetDir, source.name, source.mimeType ?: mimeFor(source.name))
                ?: return null
            try {
                openInput(source.uri)?.use { input ->
                    openOutput(outUri)?.use { output -> input.copyTo(output) }
                } ?: return null
                outUri
            } catch (_: Exception) {
                null
            }
        }
    }

    fun move(source: FileItem, targetDir: Uri): Uri? {
        val copied = copy(source, targetDir)
        if (copied != null) delete(source.uri)
        return copied
    }

    fun openInput(uri: Uri): InputStream? = resolver.openInputStream(uri)

    fun openOutput(uri: Uri): OutputStream? = resolver.openOutputStream(uri)

    fun readBytes(uri: Uri, limit: Int = Int.MAX_VALUE): ByteArray? = try {
        openInput(uri)?.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(64 * 1024)
            var remaining = limit
            while (remaining > 0) {
                val read = input.read(buffer, 0, minOf(buffer.size, remaining))
                if (read <= 0) break
                output.write(buffer, 0, read)
                remaining -= read
            }
            output.toByteArray()
        }
    } catch (_: Exception) {
        null
    }

    fun writeBytes(uri: Uri, bytes: ByteArray): Boolean = try {
        openOutput(uri)?.use { it.write(bytes) }
        true
    } catch (_: Exception) {
        false
    }

    fun viewIntent(uri: Uri): Intent {
        val mime = resolver.getType(uri) ?: mimeFor(uri.lastPathSegment.orEmpty())
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun shareIntent(uri: Uri): Intent {
        val mime = resolver.getType(uri) ?: mimeFor(uri.lastPathSegment.orEmpty())
        return Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
