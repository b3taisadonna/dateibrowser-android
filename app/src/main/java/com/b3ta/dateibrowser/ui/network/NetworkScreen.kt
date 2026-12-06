package com.b3ta.dateibrowser.ui.network

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.b3ta.dateibrowser.core.net.RemoteEntry
import com.b3ta.dateibrowser.core.util.formatSize
import com.b3ta.dateibrowser.ui.components.AppBackground
import com.b3ta.dateibrowser.ui.components.DesignChip
import com.b3ta.dateibrowser.ui.components.DesignTextField
import com.b3ta.dateibrowser.ui.components.FileIcon
import com.b3ta.dateibrowser.ui.components.FocusableSurface
import com.b3ta.dateibrowser.ui.design.LocalDesign

@Composable
fun NetworkScreen(
    targetUri: Uri?,
    targetName: String?,
    isTv: Boolean,
    onBack: () -> Unit,
    onPickFolder: () -> Unit
) {
    val vm: NetworkViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()
    val design = LocalDesign.current

    AppBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, "Zurück", tint = design.onBackground)
                }
                Text(
                    text = "Netzwerk & Cloud",
                    color = design.onBackground,
                    fontSize = if (isTv) 24.sp else 20.sp,
                    fontFamily = design.fontFamily,
                    modifier = Modifier.weight(1f)
                )
                if (state.connected) {
                    IconButton(onClick = { vm.disconnect() }) {
                        Icon(Icons.Rounded.Close, "Trennen", tint = design.onBackground)
                    }
                }
            }
            Column(Modifier.weight(1f).padding(horizontal = if (isTv) 48.dp else 16.dp)) {
                if (!state.connected) {
                    ConnectForm(state, vm, onPickFolder)
                } else {
                    RemoteBrowser(state, vm, targetName, targetUri)
                }
                state.message?.let { message ->
                    Text(
                        text = message,
                        color = design.onSurface.copy(alpha = 0.7f),
                        fontSize = 12.sp,
                        fontFamily = design.fontFamily,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConnectForm(
    state: NetworkUiState,
    vm: NetworkViewModel,
    onPickFolder: () -> Unit
) {
    val design = LocalDesign.current
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DesignChip("FTP", active = state.protocol == NetProtocol.FTP, onClick = { vm.setProtocol(NetProtocol.FTP) })
            DesignChip("WebDAV", active = state.protocol == NetProtocol.WEBDAV, onClick = { vm.setProtocol(NetProtocol.WEBDAV) })
            DesignChip("SMB", active = state.protocol == NetProtocol.SMB, onClick = { vm.setProtocol(NetProtocol.SMB) })
            DesignChip("Cloud", active = state.protocol == NetProtocol.CLOUD, onClick = { vm.setProtocol(NetProtocol.CLOUD) })
        }
        if (state.protocol == NetProtocol.CLOUD) {
            CloudList(onPickFolder)
        } else {
            DesignTextField(
                value = state.server,
                onValueChange = vm::setServer,
                placeholder = when (state.protocol) {
                    NetProtocol.FTP -> "Server, z. B. 192.168.1.10 oder ftp.example.com"
                    NetProtocol.SMB -> "Server, z. B. 192.168.1.10 oder nas.local"
                    else -> "WebDAV-URL, z. B. https://cloud.example.com/remote.php/dav/files/benutzer"
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (state.protocol == NetProtocol.FTP) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DesignTextField(state.port, vm::setPort, "Port", Modifier.weight(1f))
                    DesignTextField(state.user, vm::setUser, "Benutzer", Modifier.weight(1f))
                }
            } else {
                DesignTextField(state.user, vm::setUser, "Benutzer", Modifier.fillMaxWidth())
            }
            DesignTextField(state.password, vm::setPassword, "Passwort", Modifier.fillMaxWidth())
            FocusableSurface(
                onClick = { vm.connect() },
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Text(
                    text = if (state.loading) "Verbinde…" else "Verbinden",
                    color = design.onSurface,
                    fontFamily = design.fontFamily,
                    fontWeight = design.titleWeight
                )
            }
        }
    }
}

@Composable
private fun CloudList(onPickFolder: () -> Unit) {
    val design = LocalDesign.current
    val providers = listOf(
        Triple("Google Drive", "Über Android-Speicher einbinden (Drive-App installiert)", true),
        Triple("OneDrive", "Über Android-Speicher einbinden (OneDrive-App)", true),
        Triple("Dropbox", "Über Android-Speicher einbinden (Dropbox-App)", true),
        Triple("Box", "Über Android-Speicher oder WebDAV", true),
        Triple("Proton Drive", "Kein offener WebDAV/SAF-Zugang – eigene API-Anbindung nötig", false),
        Triple("TeraBox", "Kein offener WebDAV/SAF-Zugang – eigene API-Anbindung nötig", false)
    )
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp)
    ) {
        item {
            Text(
                text = "Cloud-Dienste",
                color = design.onBackground,
                fontFamily = design.fontFamily,
                fontSize = 16.sp,
                fontWeight = design.titleWeight
            )
        }
        items(providers) { provider ->
            FocusableSurface(
                onClick = { if (provider.third) onPickFolder() },
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Rounded.Cloud,
                        null,
                        tint = design.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = provider.first,
                            color = design.onSurface,
                            fontFamily = design.fontFamily,
                            fontSize = 14.sp
                        )
                        Text(
                            text = provider.second,
                            color = design.onSurface.copy(alpha = 0.55f),
                            fontFamily = design.fontFamily,
                            fontSize = 10.sp,
                            maxLines = 2
                        )
                    }
                    if (provider.third) DesignChip(text = "Hinzufügen", active = true)
                }
            }
        }
        item {
            Text(
                text = "Tipp: In der Android-Dateiauswahl erscheinen installierte Cloud-Apps als Speicherorte. Nach dem Auswählen browst du sie wie jeden Ordner.",
                color = design.onSurface.copy(alpha = 0.5f),
                fontFamily = design.fontFamily,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun RemoteBrowser(
    state: NetworkUiState,
    vm: NetworkViewModel,
    targetName: String?,
    targetUri: Uri?
) {
    val design = LocalDesign.current
    Column(Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Text(
                text = state.path,
                color = design.onSurface.copy(alpha = 0.7f),
                fontFamily = design.fontFamily,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            DesignChip(text = "↑ Hoch", onClick = { vm.up() })
        }
        Text(
            text = if (targetName != null) "Ziel: $targetName" else "Kein Zielordner – öffne zuerst einen Ordner im Browser",
            color = if (targetName != null) design.accent else design.onSurface.copy(alpha = 0.5f),
            fontFamily = design.fontFamily,
            fontSize = 11.sp
        )
        if (state.loading) {
            Text(
                text = "Lädt…",
                color = design.onSurface,
                fontFamily = design.fontFamily,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            items(state.entries, key = { it.path }) { entry: RemoteEntry ->
                FocusableSurface(
                    onClick = { if (entry.isDirectory) vm.open(entry) else vm.download(entry, targetUri) },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FileIcon(isDirectory = entry.isDirectory, mimeType = null, name = entry.name)
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = entry.name,
                                color = design.onSurface,
                                fontFamily = design.fontFamily,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (entry.isDirectory) "Ordner" else formatSize(entry.size),
                                color = design.onSurface.copy(alpha = 0.5f),
                                fontFamily = design.fontFamily,
                                fontSize = 10.sp
                            )
                        }
                        if (!entry.isDirectory) {
                            Icon(
                                Icons.Rounded.Download,
                                "Herunterladen",
                                tint = design.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
