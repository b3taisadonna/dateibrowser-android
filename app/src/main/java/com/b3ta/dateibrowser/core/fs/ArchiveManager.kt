package com.b3ta.dateibrowser.core.fs

import android.net.Uri
import com.b3ta.dateibrowser.core.model.FileItem
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.BufferedOutputStream
import java.io.InputStream
import java.util.zip.GZIPInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Extract and create ZIP / TAR / TAR.GZ / GZ archives. */
class ArchiveManager(private val repo: FileRepository) {

    fun extract(archive: FileItem, targetDir: Uri): Int {
        val name = archive.name.lowercase()
        val input = repo.openInput(archive.uri) ?: return 0
        var count = 0
        try {
            input.use { raw ->
                when {
                    name.endsWith(".zip") -> {
                        ZipInputStream(raw).use { zip ->
                            var entry = zip.nextEntry
                            while (entry != null) {
                                if (entry.isDirectory) {
                                    ensureDir(targetDir, entry.name.split('/').filter { it.isNotBlank() })
                                } else {
                                    val parent = ensureDir(targetDir, entry.name.split('/').dropLast(1).filter { it.isNotBlank() })
                                    val fileName = entry.name.substringAfterLast('/')
                                    val target = repo.createFile(parent, fileName, mimeForName(fileName))
                                    if (target != null) {
                                        repo.openOutput(target)?.use { zip.copyTo(it) }
                                        count++
                                    }
                                }
                                zip.closeEntry()
                                entry = zip.nextEntry
                            }
                        }
                    }
                    name.endsWith(".tar.gz") || name.endsWith(".tgz") -> {
                        TarArchiveInputStream(GzipCompressorInputStream(raw)).use { tar ->
                            count += extractTar(tar, targetDir)
                        }
                    }
                    name.endsWith(".tar") -> {
                        TarArchiveInputStream(raw).use { tar ->
                            count += extractTar(tar, targetDir)
                        }
                    }
                    name.endsWith(".gz") -> {
                        val outName = archive.name.dropLast(3)
                        val target = repo.createFile(targetDir, outName, mimeForName(outName))
                        if (target != null) {
                            GZIPInputStream(raw).use { gz ->
                                repo.openOutput(target)?.use { gz.copyTo(it) }
                                count++
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Return whatever was extracted before the archive broke.
        }
        return count
    }

    private fun extractTar(tar: TarArchiveInputStream, targetDir: Uri): Int {
        var count = 0
        var entry = tar.nextEntry
        while (entry != null) {
            val parts = entry.name.split('/').filter { it.isNotBlank() }
            if (entry.isDirectory) {
                ensureDir(targetDir, parts)
            } else if (parts.isNotEmpty() && tar.canReadEntryData(entry)) {
                val parent = ensureDir(targetDir, parts.dropLast(1))
                val target = repo.createFile(parent, parts.last(), mimeForName(parts.last()))
                if (target != null) {
                    repo.openOutput(target)?.use { tar.copyTo(it) }
                    count++
                }
            }
            entry = tar.nextEntry
        }
        return count
    }

    fun zip(items: List<FileItem>, targetDir: Uri, zipName: String): Uri? {
        val outUri = repo.createFile(targetDir, zipName, "application/zip") ?: return null
        try {
            repo.openOutput(outUri)?.use { raw ->
                ZipOutputStream(BufferedOutputStream(raw)).use { zip ->
                    items.forEach { addToZip(zip, it, it.name) }
                }
            }
        } catch (_: Exception) {
            return null
        }
        return outUri
    }

    private fun addToZip(zip: ZipOutputStream, item: FileItem, path: String) {
        if (item.isDirectory) {
            zip.putNextEntry(ZipEntry("$path/"))
            zip.closeEntry()
            repo.list(item.uri).forEach { addToZip(zip, it, "$path/${it.name}") }
        } else {
            zip.putNextEntry(ZipEntry(path))
            repo.openInput(item.uri)?.use { input: InputStream -> input.copyTo(zip) }
            zip.closeEntry()
        }
    }

    private fun ensureDir(root: Uri, parts: List<String>): Uri {
        var dir = root
        for (part in parts) {
            val existing = repo.list(dir).firstOrNull { it.isDirectory && it.name == part }
            dir = existing?.uri ?: repo.createFolder(dir, part) ?: return dir
        }
        return dir
    }

    private fun mimeForName(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "pdf" -> "application/pdf"
            "txt", "md", "json", "xml", "csv" -> "text/plain"
            "mp3" -> "audio/mpeg"
            "mp4" -> "video/mp4"
            else -> "application/octet-stream"
        }
    }
}
