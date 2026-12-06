package com.b3ta.dateibrowser.core.net

/** One entry on a remote server (FTP or WebDAV). */
data class RemoteEntry(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long,
    val modified: Long
)
