package com.b3ta.dateibrowser.core.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatSize(bytes: Long): String {
    if (bytes < 0) return "–"
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.1f GB", gb)
}

fun formatDate(millis: Long): String {
    if (millis <= 0) return "–"
    val fmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.GERMAN)
    return fmt.format(Date(millis))
}

fun mimeFor(name: String): String {
    val ext = name.substringAfterLast('.', "").lowercase()
    return when (ext) {
        "jpg", "jpeg" -> "image/jpeg"
        "png" -> "image/png"
        "gif" -> "image/gif"
        "webp" -> "image/webp"
        "mp4" -> "video/mp4"
        "mkv" -> "video/x-matroska"
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "pdf" -> "application/pdf"
        "zip" -> "application/zip"
        "apk" -> "application/vnd.android.package-archive"
        "txt", "md", "log", "csv", "json", "xml", "kt", "java", "kts" -> "text/plain"
        else -> "application/octet-stream"
    }
}

fun isTextMime(mime: String?, name: String): Boolean {
    if (mime?.startsWith("text/") == true) return true
    val ext = name.substringAfterLast('.', "").lowercase()
    return ext in setOf("txt", "md", "log", "csv", "json", "xml", "kt", "java", "kts", "yaml", "yml", "ini", "conf")
}

fun isImageMime(mime: String?, name: String): Boolean {
    if (mime?.startsWith("image/") == true) return true
    val ext = name.substringAfterLast('.', "").lowercase()
    return ext in setOf("jpg", "jpeg", "png", "gif", "webp", "bmp")
}
