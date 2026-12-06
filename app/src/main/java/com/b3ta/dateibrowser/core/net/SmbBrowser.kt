package com.b3ta.dateibrowser.core.net

import jcifs.CIFSContext
import jcifs.config.PropertyConfiguration
import jcifs.context.BaseContext
import jcifs.ntlmssp.NtlmPasswordAuthenticator
import jcifs.smb.SmbFile
import java.io.InputStream
import java.util.Properties

/** SMB/CIFS browser for NAS shares (SMB1/SMB2 via jcifs-ng). */
class SmbBrowser {

    private var context: CIFSContext? = null

    fun connect(host: String, user: String, password: String) {
        val props = Properties().apply {
            setProperty("jcifs.smb.client.enableSMB2", "true")
            setProperty("jcifs.smb.client.useSMB2Negotiation", "true")
        }
        val base = BaseContext(PropertyConfiguration(props))
        val ctx = if (user.isBlank()) base
        else base.withCredentials(NtlmPasswordAuthenticator("", user, password))
        // Probe the server so a bad login fails immediately.
        SmbFile("smb://" + host.trim() + "/", ctx).listFiles()
        context = ctx
    }

    fun list(path: String): List<RemoteEntry> {
        val ctx = context ?: throw IllegalStateException("Nicht verbunden")
        val files = SmbFile(path, ctx).listFiles()
        return files.mapNotNull { file ->
            runCatching {
                RemoteEntry(
                    name = file.name.trimEnd('/').substringAfterLast('/'),
                    path = file.path,
                    isDirectory = file.isDirectory,
                    size = if (file.isDirectory) 0L else file.length(),
                    modified = file.lastModified()
                )
            }.getOrNull()
        }.sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }

    fun download(path: String): InputStream {
        val ctx = context ?: throw IllegalStateException("Nicht verbunden")
        return SmbFile(path, ctx).inputStream
    }

    fun close() {
        runCatching { context?.close() }
        context = null
    }
}
