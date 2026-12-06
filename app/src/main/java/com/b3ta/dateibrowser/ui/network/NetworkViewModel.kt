package com.b3ta.dateibrowser.ui.network

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.b3ta.dateibrowser.DateiBrowserApp
import com.b3ta.dateibrowser.core.net.FtpBrowser
import com.b3ta.dateibrowser.core.net.RemoteEntry
import com.b3ta.dateibrowser.core.net.SmbBrowser
import com.b3ta.dateibrowser.core.net.WebDavBrowser
import com.b3ta.dateibrowser.core.util.mimeFor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class NetProtocol { FTP, WEBDAV, SMB, CLOUD }

data class NetworkUiState(
    val protocol: NetProtocol = NetProtocol.FTP,
    val server: String = "",
    val port: String = "21",
    val user: String = "",
    val password: String = "",
    val connected: Boolean = false,
    val path: String = "/",
    val basePath: String = "/",
    val entries: List<RemoteEntry> = emptyList(),
    val loading: Boolean = false,
    val message: String? = null
)

class NetworkViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as DateiBrowserApp).files
    private val ftp = FtpBrowser()
    private val dav = WebDavBrowser()
    private val smb = SmbBrowser()

    private val _state = MutableStateFlow(NetworkUiState())
    val state = _state.asStateFlow()

    fun setProtocol(protocol: NetProtocol) = _state.update {
        it.copy(
            protocol = protocol,
            connected = false,
            entries = emptyList(),
            message = null,
            path = "/",
            basePath = "/",
            port = if (protocol == NetProtocol.FTP) "21" else ""
        )
    }

    fun setServer(value: String) = _state.update { it.copy(server = value) }
    fun setPort(value: String) = _state.update { it.copy(port = value) }
    fun setUser(value: String) = _state.update { it.copy(user = value) }
    fun setPassword(value: String) = _state.update { it.copy(password = value) }
    fun consumeMessage() = _state.update { it.copy(message = null) }

    fun connect() {
        val s = _state.value
        if (s.server.isBlank() || s.protocol == NetProtocol.CLOUD) return
        _state.update { it.copy(loading = true, message = null) }
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    when (s.protocol) {
                        NetProtocol.FTP -> ftp.connect(
                            s.server.trim(),
                            s.port.toIntOrNull() ?: 21,
                            s.user.ifBlank { "anonymous" },
                            s.password
                        )
                        NetProtocol.SMB -> smb.connect(s.server.trim(), s.user, s.password)
                        else -> Unit
                    }
                }
                val base = when (s.protocol) {
                    NetProtocol.FTP -> "/"
                    NetProtocol.SMB -> "smb://" + s.server.trim() + "/"
                    else -> dav.basePath(s.server)
                }
                val entries = withContext(Dispatchers.IO) {
                    when (s.protocol) {
                        NetProtocol.FTP -> ftp.list(base)
                        NetProtocol.SMB -> smb.list(base)
                        else -> dav.list(s.server, s.user, s.password, base)
                    }
                }
                _state.update {
                    it.copy(connected = true, path = base, basePath = base, entries = entries, loading = false)
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, message = e.message ?: "Verbindung fehlgeschlagen") }
            }
        }
    }

    fun open(entry: RemoteEntry) {
        if (!entry.isDirectory) return
        loadPath(entry.path)
    }

    fun up() {
        val s = _state.value
        val current = s.path.trimEnd('/')
        val parent = current.substringBeforeLast('/', "")
        val target = if (parent.isEmpty()) "/" else parent
        if (s.protocol != NetProtocol.FTP && target.length < s.basePath.trimEnd('/').length) return
        loadPath(target)
    }

    private fun loadPath(path: String) {
        val s = _state.value
        _state.update { it.copy(loading = true, path = path) }
        viewModelScope.launch {
            try {
                val entries = withContext(Dispatchers.IO) {
                    when (s.protocol) {
                        NetProtocol.FTP -> ftp.list(path)
                        NetProtocol.SMB -> smb.list(path)
                        else -> dav.list(s.server, s.user, s.password, path)
                    }
                }
                _state.update { it.copy(entries = entries, loading = false) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, message = e.message ?: "Fehler beim Laden") }
            }
        }
    }

    /** Downloads a remote file into the SAF folder that is open in the browser. */
    fun download(entry: RemoteEntry, target: Uri?) {
        if (entry.isDirectory) return
        if (target == null) {
            _state.update { it.copy(message = "Kein Zielordner – öffne zuerst einen Ordner im Browser") }
            return
        }
        val s = _state.value
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    val input = when (s.protocol) {
                        NetProtocol.FTP -> ftp.download(entry.path)
                        NetProtocol.SMB -> smb.download(entry.path)
                        else -> dav.download(s.server, s.user, s.password, entry.path)
                    }
                    input?.use { stream ->
                        val uri = repo.createFile(target, entry.name, mimeFor(entry.name))
                        if (uri == null) {
                            false
                        } else {
                            repo.openOutput(uri)?.use { out -> stream.copyTo(out) } != null
                        }
                    } ?: false
                } catch (_: Exception) {
                    false
                } finally {
                    if (s.protocol == NetProtocol.FTP) runCatching { ftp.finishDownload() }
                }
            }
            _state.update {
                it.copy(
                    loading = false,
                    message = if (ok) "Gespeichert: ${entry.name}" else "Download fehlgeschlagen"
                )
            }
        }
    }

    fun disconnect() {
        ftp.disconnect()
        smb.close()
        _state.update { NetworkUiState() }
    }

    override fun onCleared() {
        ftp.disconnect()
        smb.close()
        super.onCleared()
    }
}
