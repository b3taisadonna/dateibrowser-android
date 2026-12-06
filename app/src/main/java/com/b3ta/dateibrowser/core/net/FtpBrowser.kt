package com.b3ta.dateibrowser.core.net

import org.apache.commons.net.ftp.FTP
import org.apache.commons.net.ftp.FTPClient
import java.io.InputStream

/** Minimal FTP client wrapper (passive mode, binary transfers). */
class FtpBrowser {

    private var client: FTPClient? = null

    fun connect(host: String, port: Int, user: String, password: String) {
        disconnect()
        val ftp = FTPClient()
        ftp.connectTimeout = 10_000
        ftp.defaultTimeout = 15_000
        ftp.connect(host, port)
        if (!ftp.login(user, password)) {
            ftp.disconnect()
            throw IllegalStateException("FTP-Login fehlgeschlagen")
        }
        ftp.enterLocalPassiveMode()
        ftp.setFileType(FTP.BINARY_FILE_TYPE)
        client = ftp
    }

    fun disconnect() {
        val ftp = client
        client = null
        if (ftp != null) {
            runCatching { ftp.logout() }
            runCatching { ftp.disconnect() }
        }
    }

    fun list(path: String): List<RemoteEntry> {
        val ftp = client ?: throw IllegalStateException("Nicht verbunden")
        val normalized = if (path.isBlank()) "/" else path
        val files = ftp.listFiles(normalized) ?: return emptyList()
        val parent = if (normalized == "/") "/" else normalized.trimEnd('/') + "/"
        return files
            .filter { it.name != "." && it.name != ".." }
            .map {
                RemoteEntry(
                    name = it.name,
                    path = parent + it.name,
                    isDirectory = it.isDirectory,
                    size = it.size,
                    modified = it.timestamp?.timeInMillis ?: 0L
                )
            }
            .sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
    }

    fun download(remotePath: String): InputStream? {
        val ftp = client ?: return null
        return ftp.retrieveFileStream(remotePath)
    }

    fun finishDownload() {
        client?.completePendingCommand()
    }
}
