package com.b3ta.dateibrowser.core.model

import android.net.Uri

data class FileItem(
    val uri: Uri,
    val name: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
    val mimeType: String?
) {
    val extension: String get() = name.substringAfterLast('.', "").lowercase()
    val isHidden: Boolean get() = name.startsWith(".")
}

enum class SortField { NAME, DATE, SIZE, TYPE }

data class Crumb(val uri: Uri, val name: String)

data class Bookmark(val uri: Uri, val name: String)

data class RecentEntry(val uri: Uri, val name: String, val openedAt: Long)

data class ClipboardEntry(val items: List<FileItem>, val cut: Boolean)

data class TrashEntry(
    val id: String,
    val originalName: String,
    val parentUri: Uri,
    val mimeType: String?,
    val size: Long,
    val deletedAt: Long
)
