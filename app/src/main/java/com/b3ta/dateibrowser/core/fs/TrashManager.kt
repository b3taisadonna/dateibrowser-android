package com.b3ta.dateibrowser.core.fs

import android.content.Context
import android.net.Uri
import com.b3ta.dateibrowser.core.model.FileItem
import com.b3ta.dateibrowser.core.model.TrashEntry
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Deleted files land in the app's private trash folder with a small JSON
 * index, so they can be restored to their original directory.
 */
class TrashManager(context: Context) {

    private val dir = File(context.filesDir, "trash").apply { mkdirs() }
    private val indexFile = File(dir, "index.json")

    fun entries(): List<TrashEntry> = try {
        val array = JSONArray(indexFile.readText())
        (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            TrashEntry(
                id = obj.optString("id"),
                originalName = obj.optString("name"),
                parentUri = Uri.parse(obj.optString("parent")),
                mimeType = obj.optString("mime").takeIf { it.isNotBlank() },
                size = obj.optLong("size"),
                deletedAt = obj.optLong("at")
            )
        }
    } catch (_: Exception) {
        emptyList()
    }

    fun trash(item: FileItem, parentUri: Uri, repo: FileRepository): Boolean {
        if (item.isDirectory) return repo.delete(item.uri)
        val id = "${System.currentTimeMillis()}_${item.name}"
        val target = File(dir, id)
        try {
            repo.openInput(item.uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: return false
        } catch (_: Exception) {
            return false
        }
        if (!repo.delete(item.uri)) {
            target.delete()
            return false
        }
        val entry = TrashEntry(
            id = id,
            originalName = item.name,
            parentUri = parentUri,
            mimeType = item.mimeType,
            size = target.length(),
            deletedAt = System.currentTimeMillis()
        )
        writeIndex(entries() + entry)
        return true
    }

    fun restore(entry: TrashEntry, repo: FileRepository): Boolean {
        val source = File(dir, entry.id)
        if (!source.exists()) {
            remove(entry.id)
            return false
        }
        val target = repo.createFile(
            entry.parentUri,
            entry.originalName,
            entry.mimeType ?: "application/octet-stream"
        ) ?: return false
        val ok = try {
            source.inputStream().use { input ->
                repo.openOutput(target)?.use { output -> input.copyTo(output) }
            }
            true
        } catch (_: Exception) {
            false
        }
        if (ok) {
            source.delete()
            remove(entry.id)
        }
        return ok
    }

    fun remove(id: String) {
        File(dir, id).delete()
        writeIndex(entries().filterNot { it.id == id })
    }

    fun empty() {
        dir.listFiles()?.forEach { if (it.name != "index.json") it.delete() }
        writeIndex(emptyList())
    }

    private fun writeIndex(list: List<TrashEntry>) {
        val array = JSONArray()
        list.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.originalName)
                    .put("parent", it.parentUri.toString())
                    .put("mime", it.mimeType.orEmpty())
                    .put("size", it.size)
                    .put("at", it.deletedAt)
            )
        }
        indexFile.writeText(array.toString())
    }
}
