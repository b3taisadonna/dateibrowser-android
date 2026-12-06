package com.b3ta.dateibrowser.ui.misc

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.b3ta.dateibrowser.core.model.Bookmark
import com.b3ta.dateibrowser.core.model.RecentEntry
import com.b3ta.dateibrowser.core.model.TrashEntry
import com.b3ta.dateibrowser.core.util.formatDate
import com.b3ta.dateibrowser.core.util.formatSize
import com.b3ta.dateibrowser.core.util.mimeFor
import com.b3ta.dateibrowser.ui.browser.BrowserViewModel
import com.b3ta.dateibrowser.ui.components.AppBackground
import com.b3ta.dateibrowser.ui.components.DesignChip
import com.b3ta.dateibrowser.ui.components.DesignSurface
import com.b3ta.dateibrowser.ui.components.EmptyHint
import com.b3ta.dateibrowser.ui.components.FileIcon
import com.b3ta.dateibrowser.ui.components.FocusableSurface
import com.b3ta.dateibrowser.ui.components.SectionLabel
import com.b3ta.dateibrowser.ui.design.LocalDesign

@Composable
private fun UtilityScaffold(
    title: String,
    isTv: Boolean,
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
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
                    text = title,
                    color = design.onBackground,
                    fontSize = if (isTv) 24.sp else 20.sp,
                    fontFamily = design.fontFamily,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = if (isTv) 48.dp else 16.dp)) { content() }
        }
    }
}

@Composable
fun SettingsScreen(
    vm: BrowserViewModel,
    isTv: Boolean,
    onBack: () -> Unit,
    onPickFolder: () -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val design = LocalDesign.current

    UtilityScaffold("Einstellungen", isTv, onBack) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item {
                DesignSurface(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SectionLabel("Design")
                        Text(
                            text = "${design.label} · ${if (design.dark) "Dark" else "Light"}",
                            color = design.onSurface,
                            fontSize = 18.sp,
                            fontFamily = design.fontFamily
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DesignChip("Blockpost", active = state.designKey == "blockpost", onClick = { vm.setDesign("blockpost") })
                            DesignChip("Nebula", active = state.designKey == "nebula", onClick = { vm.setDesign("nebula") })
                            DesignChip("Phosphor", active = state.designKey == "phosphor", onClick = { vm.setDesign("phosphor") })
                        }
                        Text(
                            text = "Alle drei Versionen teilen den gleichen Funktionsumfang – nur die Optik unterscheidet sich.",
                            color = design.onSurface.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            fontFamily = design.fontFamily
                        )
                    }
                }
            }
            item {
                SettingRow(
                    title = "Speicherort",
                    subtitle = state.rootUri?.lastPathSegment ?: "Nicht gewählt",
                    action = "Ändern",
                    onAction = onPickFolder
                )
            }
            item {
                SettingRow(
                    title = "Versteckte Dateien",
                    subtitle = "Dateien, die mit einem Punkt beginnen",
                    action = if (state.showHidden) "An" else "Aus",
                    onAction = { vm.toggleHidden() }
                )
            }
            item {
                SettingRow(
                    title = "Rasteransicht",
                    subtitle = "Kacheln statt Liste (TV nutzt immer Raster)",
                    action = if (state.grid) "An" else "Aus",
                    onAction = { vm.toggleGrid() }
                )
            }
            item {
                SettingRow(
                    title = "Zuletzt geöffnet",
                    subtitle = "${state.recent.size} Einträge",
                    action = "Löschen",
                    onAction = { vm.clearRecent() }
                )
            }
            item {
                DesignSurface(Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SectionLabel("Über")
                        Text("DateiBrowser 1.0", color = design.onSurface, fontSize = 15.sp, fontFamily = design.fontFamily)
                        Text(
                            "Drei Designs: Nebula · Blockpost · Phosphor. Läuft auf Handy, Tablet und Android TV.",
                            color = design.onSurface.copy(alpha = 0.6f),
                            fontSize = 12.sp,
                            fontFamily = design.fontFamily
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    action: String,
    onAction: () -> Unit
) {
    val design = LocalDesign.current
    FocusableSurface(
        onClick = onAction,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = design.onSurface, fontSize = 15.sp, fontFamily = design.fontFamily)
                Text(
                    subtitle,
                    color = design.onSurface.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    fontFamily = design.fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            DesignChip(text = action, active = true)
        }
    }
}

@Composable
fun BookmarksScreen(vm: BrowserViewModel, isTv: Boolean, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val design = LocalDesign.current
    val context = LocalContext.current

    fun openRecent(entry: RecentEntry) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(entry.uri, mimeFor(entry.name))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(intent) }
    }

    UtilityScaffold("Lesezeichen & Verlauf", isTv, onBack) {
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item { SectionLabel("Lesezeichen") }
            if (state.bookmarks.isEmpty()) {
                item { EmptyHint("Noch keine Lesezeichen") }
            } else {
                items(state.bookmarks, key = { it.uri.toString() }) { bookmark ->
                    FocusableSurface(
                        onClick = {
                            vm.openUri(bookmark.uri, bookmark.name)
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FileIcon(isDirectory = true, mimeType = null, name = bookmark.name)
                            Text(
                                bookmark.name,
                                color = design.onSurface,
                                fontFamily = design.fontFamily,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(8.dp)); SectionLabel("Zuletzt geöffnet") }
            if (state.recent.isEmpty()) {
                item { EmptyHint("Noch nichts geöffnet") }
            } else {
                items(state.recent, key = { it.uri.toString() + it.openedAt }) { entry ->
                    FocusableSurface(
                        onClick = { openRecent(entry) },
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FileIcon(isDirectory = false, mimeType = mimeFor(entry.name), name = entry.name)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.name,
                                    color = design.onSurface,
                                    fontFamily = design.fontFamily,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    formatDate(entry.openedAt),
                                    color = design.onSurface.copy(alpha = 0.5f),
                                    fontFamily = design.fontFamily,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrashScreen(vm: BrowserViewModel, isTv: Boolean, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val design = LocalDesign.current

    LaunchedEffect(Unit) { vm.refreshTrash() }

    UtilityScaffold("Papierkorb", isTv, onBack) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.End) {
                DesignChip(text = "Papierkorb leeren", onClick = { vm.emptyTrash() })
            }
            if (state.trash.isEmpty()) {
                EmptyHint("Papierkorb ist leer", Modifier.padding(top = 24.dp))
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(state.trash, key = { it.id }) { entry ->
                        TrashRow(entry, onRestore = { vm.restoreTrash(entry) }, onDelete = { vm.removeTrash(entry) })
                    }
                }
            }
        }
    }
}

@Composable
private fun TrashRow(entry: TrashEntry, onRestore: () -> Unit, onDelete: () -> Unit) {
    val design = LocalDesign.current
    FocusableSurface(
        onClick = onRestore,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FileIcon(isDirectory = false, mimeType = entry.mimeType, name = entry.originalName)
            Column(Modifier.weight(1f)) {
                Text(
                    entry.originalName,
                    color = design.onSurface,
                    fontFamily = design.fontFamily,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${formatSize(entry.size)} · ${formatDate(entry.deletedAt)}",
                    color = design.onSurface.copy(alpha = 0.5f),
                    fontFamily = design.fontFamily,
                    fontSize = 11.sp
                )
            }
            IconButton(onClick = onRestore) {
                Icon(Icons.Rounded.RestoreFromTrash, "Wiederherstellen", tint = design.accent)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, "Endgültig löschen", tint = design.accent)
            }
        }
    }
}
