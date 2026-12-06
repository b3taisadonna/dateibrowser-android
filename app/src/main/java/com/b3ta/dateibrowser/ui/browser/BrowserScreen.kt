package com.b3ta.dateibrowser.ui.browser

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.b3ta.dateibrowser.core.model.FileItem
import com.b3ta.dateibrowser.core.model.SortField
import com.b3ta.dateibrowser.core.util.formatDate
import com.b3ta.dateibrowser.core.util.formatSize
import com.b3ta.dateibrowser.core.util.isImageMime
import com.b3ta.dateibrowser.core.util.isTextMime
import com.b3ta.dateibrowser.ui.components.AppBackground
import com.b3ta.dateibrowser.ui.components.DesignChip
import com.b3ta.dateibrowser.ui.components.DesignSurface
import com.b3ta.dateibrowser.ui.components.DesignTextField
import com.b3ta.dateibrowser.ui.components.EmptyHint
import com.b3ta.dateibrowser.ui.components.FileIcon
import com.b3ta.dateibrowser.ui.components.FocusableSurface
import com.b3ta.dateibrowser.ui.components.SectionLabel
import com.b3ta.dateibrowser.ui.components.UsbStorageBanner
import com.b3ta.dateibrowser.ui.design.LocalDesign
import kotlinx.coroutines.delay

@Composable
fun BrowserScreen(
    vm: BrowserViewModel,
    isTv: Boolean,
    onPickFolder: () -> Unit,
    onOpenText: (FileItem) -> Unit,
    onOpenImage: (FileItem) -> Unit,
    onOpenHex: (FileItem) -> Unit,
    onOpenMedia: (FileItem) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenExternal: (FileItem) -> Unit
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val design = LocalDesign.current
    val context = LocalContext.current

    var searchOpen by remember { mutableStateOf(false) }
    var showCreateFolder by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileItem?>(null) }
    var propertiesTarget by remember { mutableStateOf<FileItem?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(state.message) {
        if (state.message != null) {
            delay(2500)
            vm.consumeMessage()
        }
    }

    fun openItem(item: FileItem) {
        if (item.isDirectory) {
            vm.open(item)
            return
        }
        when {
            isTextMime(item.mimeType, item.name) -> onOpenText(item)
            isImageMime(item.mimeType, item.name) -> onOpenImage(item)
            item.mimeType?.startsWith("video/") == true || item.mimeType?.startsWith("audio/") == true ->
                onOpenMedia(item)
            item.extension in setOf("zip", "tar", "gz", "tgz") -> onOpenHex(item)
            else -> onOpenExternal(item)
        }
        vm.addRecent(item)
    }

    fun shareItem(item: FileItem) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType ?: "*/*"
            putExtra(Intent.EXTRA_STREAM, item.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Teilen")) }
    }

    AppBackground {
        if (state.rootUri == null) {
            StoragePicker(isTv = isTv, onPickFolder = onPickFolder)
        } else if (isTv) {
            TvBrowserLayout(
                state = state,
                vm = vm,
                onPickFolder = onPickFolder,
                menuOpen = menuOpen,
                onMenuOpenChange = { menuOpen = it },
                onItemClick = { openItem(it) },
                onItemLongClick = { vm.toggleSelect(it.uri) },
                onSearchToggle = { searchOpen = !searchOpen },
                searchOpen = searchOpen,
                onOpenSettings = onOpenSettings,
                onOpenBookmarks = onOpenBookmarks,
                onOpenTrash = onOpenTrash,
                onOpenNetwork = onOpenNetwork,
                onOpenApps = onOpenApps,
                onCreateFolder = { showCreateFolder = true },
                onRename = { renameTarget = it },
                onProperties = { propertiesTarget = it },
                onDelete = { confirmDelete = true },
                onShare = { shareItem(it) },
                onOpenExternal = onOpenExternal
            )
        } else {
            PhoneBrowserLayout(
                state = state,
                vm = vm,
                onPickFolder = onPickFolder,
                menuOpen = menuOpen,
                onMenuOpenChange = { menuOpen = it },
                onItemClick = { openItem(it) },
                onItemLongClick = { vm.toggleSelect(it.uri) },
                onSearchToggle = { searchOpen = !searchOpen },
                searchOpen = searchOpen,
                onOpenSettings = onOpenSettings,
                onOpenBookmarks = onOpenBookmarks,
                onOpenTrash = onOpenTrash,
                onOpenNetwork = onOpenNetwork,
                onOpenApps = onOpenApps,
                onCreateFolder = { showCreateFolder = true },
                onRename = { renameTarget = it },
                onProperties = { propertiesTarget = it },
                onDelete = { confirmDelete = true },
                onShare = { shareItem(it) },
                onOpenExternal = onOpenExternal
            )
        }

        state.message?.let { message ->
            Box(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
                DesignSurface(Modifier.padding(16.dp)) {
                    Text(message, color = design.onSurface, fontSize = 13.sp)
                }
            }
        }
    }

    if (showCreateFolder) {
        NameDialog(
            title = "Neuer Ordner",
            initial = "",
            confirmLabel = "Erstellen",
            onDismiss = { showCreateFolder = false },
            onConfirm = { name ->
                vm.createFolder(name)
                showCreateFolder = false
            }
        )
    }

    renameTarget?.let { target ->
        NameDialog(
            title = "Umbenennen",
            initial = target.name,
            confirmLabel = "OK",
            onDismiss = { renameTarget = null },
            onConfirm = { name ->
                vm.rename(target, name)
                renameTarget = null
            }
        )
    }

    propertiesTarget?.let { target ->
        PropertiesDialog(target, onDismiss = { propertiesTarget = null })
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Löschen?") },
            text = { Text("${state.selection.size} Element(e) in den Papierkorb verschieben?") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteSelected()
                    confirmDelete = false
                }) { Text("Löschen") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") }
            }
        )
    }
}

@Composable
private fun StoragePicker(isTv: Boolean, onPickFolder: () -> Unit) {
    val design = LocalDesign.current
    Column(
        modifier = Modifier.fillMaxSize().padding(if (isTv) 64.dp else 24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.Folder,
            contentDescription = null,
            tint = design.accent,
            modifier = Modifier.size(if (isTv) 96.dp else 72.dp)
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = "DateiBrowser ${design.label}",
            color = design.onBackground,
            fontSize = if (isTv) 34.sp else 26.sp,
            fontFamily = design.fontFamily
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Wähle einen Ordner oder ein Laufwerk, um loszulegen.",
            color = design.onBackground.copy(alpha = 0.7f),
            fontSize = if (isTv) 18.sp else 14.sp,
            fontFamily = design.fontFamily
        )
        Spacer(Modifier.height(32.dp))
        FocusableSurface(
            onClick = onPickFolder,
            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 18.dp)
        ) {
            Text(
                text = "Ordner auswählen",
                color = design.onSurface,
                fontSize = if (isTv) 20.sp else 16.sp,
                fontWeight = design.titleWeight
            )
        }
    }
}

@Composable
private fun PhoneBrowserLayout(
    state: BrowserUiState,
    vm: BrowserViewModel,
    onPickFolder: () -> Unit,
    menuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
    onItemClick: (FileItem) -> Unit,
    onItemLongClick: (FileItem) -> Unit,
    onSearchToggle: () -> Unit,
    searchOpen: Boolean,
    onOpenSettings: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenApps: () -> Unit,
    onCreateFolder: () -> Unit,
    onRename: (FileItem) -> Unit,
    onProperties: (FileItem) -> Unit,
    onDelete: () -> Unit,
    onShare: (FileItem) -> Unit,
    onOpenExternal: (FileItem) -> Unit
) {
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        BrowserTopBar(
            state = state,
            vm = vm,
            menuOpen = menuOpen,
            onMenuOpenChange = onMenuOpenChange,
            onSearchToggle = onSearchToggle,
            onOpenSettings = onOpenSettings,
            onOpenBookmarks = onOpenBookmarks,
            onOpenTrash = onOpenTrash,
            onOpenNetwork = onOpenNetwork,
            onOpenApps = onOpenApps,
            onCreateFolder = onCreateFolder
        )
        Breadcrumbs(state, vm)
        if (searchOpen) {
            SearchRow(state, vm)
        }
        SortRow(state, vm)
        UsbStorageBanner(onOpen = onPickFolder)
        Box(Modifier.weight(1f)) {
            FileContent(
                state = state,
                isTv = false,
                onClick = onItemClick,
                onLongClick = onItemLongClick
            )
        }
        SelectionBar(
            state = state,
            vm = vm,
            onRename = onRename,
            onProperties = onProperties,
            onDelete = onDelete,
            onShare = onShare
        )
    }
}

@Composable
private fun TvBrowserLayout(
    state: BrowserUiState,
    vm: BrowserViewModel,
    onPickFolder: () -> Unit,
    menuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
    onItemClick: (FileItem) -> Unit,
    onItemLongClick: (FileItem) -> Unit,
    onSearchToggle: () -> Unit,
    searchOpen: Boolean,
    onOpenSettings: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenApps: () -> Unit,
    onCreateFolder: () -> Unit,
    onRename: (FileItem) -> Unit,
    onProperties: (FileItem) -> Unit,
    onDelete: () -> Unit,
    onShare: (FileItem) -> Unit,
    onOpenExternal: (FileItem) -> Unit
) {
    val design = LocalDesign.current
    Row(Modifier.fillMaxSize().padding(24.dp)) {
        // TV sidebar: big, D-pad friendly entries
        Column(Modifier.width(260.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "DateiBrowser",
                color = design.onBackground,
                fontSize = 24.sp,
                fontWeight = design.titleWeight,
                fontFamily = design.fontFamily
            )
            SectionLabel(text = design.label)
            SidebarEntry("Lesezeichen", Icons.Rounded.Bookmark, onOpenBookmarks)
            SidebarEntry("Zuletzt geöffnet", Icons.Rounded.History, onOpenBookmarks)
            SidebarEntry("Papierkorb", Icons.Rounded.RestoreFromTrash, onOpenTrash)
            SidebarEntry("Einstellungen", Icons.Rounded.Settings, onOpenSettings)
            SidebarEntry("Netzwerk & Cloud", Icons.Rounded.Cloud, onOpenNetwork)
            SidebarEntry("Apps", Icons.Rounded.Android, onOpenApps)
            Spacer(Modifier.weight(1f))
            SidebarEntry("Neuer Ordner", Icons.Rounded.CreateNewFolder, onCreateFolder)
        }
        Spacer(Modifier.width(28.dp))
        Column(Modifier.weight(1f).fillMaxHeight()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.crumbs.lastOrNull()?.name ?: "Speicher",
                    color = design.onBackground,
                    fontSize = 30.sp,
                    fontWeight = design.titleWeight,
                    fontFamily = design.fontFamily,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                IconButton(onClick = onSearchToggle) { Icon(Icons.Rounded.Search, null, tint = design.onBackground) }
                IconButton(onClick = { onMenuOpenChange(true) }) { Icon(Icons.Rounded.MoreVert, null, tint = design.onBackground) }
                TvMenu(menuOpen, onMenuOpenChange, state, vm, onCreateFolder, onOpenSettings, onOpenTrash)
            }
            Breadcrumbs(state, vm)
            if (searchOpen) SearchRow(state, vm)
            SortRow(state, vm)
            UsbStorageBanner(onOpen = onPickFolder)
            Box(Modifier.weight(1f)) {
                FileContent(
                    state = state,
                    isTv = true,
                    onClick = onItemClick,
                    onLongClick = onItemLongClick
                )
            }
            SelectionBar(
                state = state,
                vm = vm,
                onRename = onRename,
                onProperties = onProperties,
                onDelete = onDelete,
                onShare = onShare
            )
        }
    }
}

@Composable
private fun TvMenu(
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    state: BrowserUiState,
    vm: BrowserViewModel,
    onCreateFolder: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTrash: () -> Unit
) {
    Box {
        DropdownMenu(expanded = open, onDismissRequest = { onOpenChange(false) }) {
            DropdownMenuItem(text = { Text("Neuer Ordner") }, onClick = { onOpenChange(false); onCreateFolder() })
            DropdownMenuItem(text = { Text("Einfügen") }, enabled = state.clipboard != null, onClick = { onOpenChange(false); vm.paste() })
            DropdownMenuItem(text = { Text("Lesezeichen setzen") }, onClick = { onOpenChange(false); vm.toggleBookmark() })
            DropdownMenuItem(text = { Text(if (state.showHidden) "Versteckte aus" else "Versteckte an") }, onClick = { onOpenChange(false); vm.toggleHidden() })
            DropdownMenuItem(text = { Text(if (state.grid) "Listenansicht" else "Rasteransicht") }, onClick = { onOpenChange(false); vm.toggleGrid() })
            DropdownMenuItem(text = { Text("Papierkorb") }, onClick = { onOpenChange(false); onOpenTrash() })
            DropdownMenuItem(text = { Text("Einstellungen") }, onClick = { onOpenChange(false); onOpenSettings() })
        }
    }
}

@Composable
private fun SidebarEntry(label: String, icon: ImageVector, onClick: () -> Unit) {
    val design = LocalDesign.current
    FocusableSurface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, tint = design.accent, modifier = Modifier.size(22.dp))
            Text(label, color = design.onSurface, fontSize = 16.sp, fontFamily = design.fontFamily)
        }
    }
}

@Composable
private fun BrowserTopBar(
    state: BrowserUiState,
    vm: BrowserViewModel,
    menuOpen: Boolean,
    onMenuOpenChange: (Boolean) -> Unit,
    onSearchToggle: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenNetwork: () -> Unit,
    onOpenApps: () -> Unit,
    onCreateFolder: () -> Unit
) {
    val design = LocalDesign.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (state.crumbs.size > 1 || state.query.isNotBlank()) {
            IconButton(onClick = { vm.goBack() }) {
                Icon(Icons.Rounded.ArrowBack, "Zurück", tint = design.onBackground)
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
            Text(
                text = state.crumbs.lastOrNull()?.name ?: "DateiBrowser",
                color = design.onBackground,
                fontSize = 20.sp,
                fontWeight = design.titleWeight,
                fontFamily = design.fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${state.visibleItems.size} Einträge",
                color = design.onBackground.copy(alpha = 0.55f),
                fontSize = 11.sp,
                fontFamily = design.fontFamily
            )
        }
        IconButton(onClick = onSearchToggle) { Icon(Icons.Rounded.Search, "Suche", tint = design.onBackground) }
        IconButton(onClick = { vm.cycleSort() }) { Icon(Icons.Rounded.Sort, "Sortieren", tint = design.onBackground) }
        Box {
            IconButton(onClick = { onMenuOpenChange(true) }) {
                Icon(Icons.Rounded.MoreVert, "Mehr", tint = design.onBackground)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { onMenuOpenChange(false) }) {
                DropdownMenuItem(
                    text = { Text("Neuer Ordner") },
                    leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null) },
                    onClick = { onMenuOpenChange(false); onCreateFolder() }
                )
                DropdownMenuItem(
                    text = { Text("Einfügen") },
                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                    enabled = state.clipboard != null,
                    onClick = { onMenuOpenChange(false); vm.paste() }
                )
                DropdownMenuItem(
                    text = { Text("Lesezeichen setzen") },
                    leadingIcon = { Icon(Icons.Rounded.Bookmark, null) },
                    onClick = { onMenuOpenChange(false); vm.toggleBookmark() }
                )
                DropdownMenuItem(
                    text = { Text(if (state.showHidden) "Versteckte ausblenden" else "Versteckte anzeigen") },
                    leadingIcon = { Icon(if (state.showHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null) },
                    onClick = { onMenuOpenChange(false); vm.toggleHidden() }
                )
                DropdownMenuItem(
                    text = { Text(if (state.grid) "Listenansicht" else "Rasteransicht") },
                    leadingIcon = { Icon(if (state.grid) Icons.Rounded.List else Icons.Rounded.GridView, null) },
                    onClick = { onMenuOpenChange(false); vm.toggleGrid() }
                )
                DropdownMenuItem(
                    text = { Text("Lesezeichen") },
                    leadingIcon = { Icon(Icons.Rounded.Bookmark, null) },
                    onClick = { onMenuOpenChange(false); onOpenBookmarks() }
                )
                DropdownMenuItem(
                    text = { Text("Netzwerk & Cloud") },
                    leadingIcon = { Icon(Icons.Rounded.Cloud, null) },
                    onClick = { onMenuOpenChange(false); onOpenNetwork() }
                )
                DropdownMenuItem(
                    text = { Text("Apps") },
                    leadingIcon = { Icon(Icons.Rounded.Android, null) },
                    onClick = { onMenuOpenChange(false); onOpenApps() }
                )
                DropdownMenuItem(
                    text = { Text("Papierkorb") },
                    leadingIcon = { Icon(Icons.Rounded.RestoreFromTrash, null) },
                    onClick = { onMenuOpenChange(false); onOpenTrash() }
                )
                DropdownMenuItem(
                    text = { Text("Einstellungen") },
                    leadingIcon = { Icon(Icons.Rounded.Settings, null) },
                    onClick = { onMenuOpenChange(false); onOpenSettings() }
                )
            }
        }
    }
}

@Composable
private fun Breadcrumbs(state: BrowserUiState, vm: BrowserViewModel) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(state.crumbs) { crumb ->
            DesignChip(
                text = crumb.name,
                active = crumb.uri == state.currentUri,
                onClick = { vm.openCrumb(crumb) }
            )
        }
    }
}

@Composable
private fun SearchRow(state: BrowserUiState, vm: BrowserViewModel) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DesignTextField(
            value = state.query,
            onValueChange = vm::setQuery,
            placeholder = "Suchen…",
            modifier = Modifier.weight(1f)
        )
        DesignChip(text = "Tiefe Suche", onClick = { vm.deepSearch() })
    }
}

@Composable
private fun SortRow(state: BrowserUiState, vm: BrowserViewModel) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item {
            DesignChip(
                text = if (state.ascending) "↑ ${state.sort.label()}" else "↓ ${state.sort.label()}",
                onClick = { vm.toggleSortDirection() }
            )
        }
        item { DesignChip(text = "Name", active = state.sort == SortField.NAME, onClick = { vm.setSort(SortField.NAME) }) }
        item { DesignChip(text = "Datum", active = state.sort == SortField.DATE, onClick = { vm.setSort(SortField.DATE) }) }
        item { DesignChip(text = "Größe", active = state.sort == SortField.SIZE, onClick = { vm.setSort(SortField.SIZE) }) }
        item { DesignChip(text = "Typ", active = state.sort == SortField.TYPE, onClick = { vm.setSort(SortField.TYPE) }) }
    }
}

private fun SortField.label(): String = when (this) {
    SortField.NAME -> "Name"
    SortField.DATE -> "Datum"
    SortField.SIZE -> "Größe"
    SortField.TYPE -> "Typ"
}

@Composable
private fun FileContent(
    state: BrowserUiState,
    isTv: Boolean,
    onClick: (FileItem) -> Unit,
    onLongClick: (FileItem) -> Unit
) {
    val design = LocalDesign.current
    val useGrid = isTv || state.grid
    when {
        state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Lädt…", color = design.onBackground.copy(alpha = 0.7f), fontFamily = design.fontFamily)
        }
        state.visibleItems.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyHint(if (state.query.isNotBlank()) "Keine Treffer" else "Dieser Ordner ist leer")
        }
        useGrid -> LazyVerticalGrid(
            columns = GridCells.Adaptive(if (isTv) design.gridCell * 1.4f else design.gridCell),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(state.visibleItems, key = { it.uri.toString() }) { item ->
                FileGridCell(
                    item = item,
                    selected = item.uri in state.selection,
                    isTv = isTv,
                    onClick = { onClick(item) },
                    onLongClick = { onLongClick(item) }
                )
            }
        }
        else -> LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.visibleItems, key = { it.uri.toString() }) { item ->
                FileListRow(
                    item = item,
                    selected = item.uri in state.selection,
                    isTv = isTv,
                    onClick = { onClick(item) },
                    onLongClick = { onLongClick(item) }
                )
            }
        }
    }
}

@Composable
private fun FileListRow(
    item: FileItem,
    selected: Boolean,
    isTv: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val design = LocalDesign.current
    FocusableSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        selected = selected,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = if (isTv) 16.dp else 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FileIcon(
                isDirectory = item.isDirectory,
                mimeType = item.mimeType,
                name = item.name,
                size = if (isTv) 30.dp else 26.dp
            )
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    color = design.onSurface,
                    fontSize = if (isTv) 18.sp else 15.sp,
                    fontFamily = design.fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (item.isDirectory) "Ordner" else "${formatSize(item.size)} · ${formatDate(item.lastModified)}",
                    color = design.onSurface.copy(alpha = 0.55f),
                    fontSize = if (isTv) 13.sp else 11.sp,
                    fontFamily = design.fontFamily,
                    maxLines = 1
                )
            }
            if (selected) Icon(Icons.Rounded.Check, null, tint = design.accent)
        }
    }
}

@Composable
private fun FileGridCell(
    item: FileItem,
    selected: Boolean,
    isTv: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val design = LocalDesign.current
    FocusableSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        selected = selected,
        modifier = Modifier.fillMaxWidth().height(if (isTv) 150.dp else 120.dp),
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FileIcon(
                isDirectory = item.isDirectory,
                mimeType = item.mimeType,
                name = item.name,
                size = if (isTv) 46.dp else 34.dp
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = item.name,
                color = design.onSurface,
                fontSize = if (isTv) 14.sp else 12.sp,
                fontFamily = design.fontFamily,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SelectionBar(
    state: BrowserUiState,
    vm: BrowserViewModel,
    onRename: (FileItem) -> Unit,
    onProperties: (FileItem) -> Unit,
    onDelete: () -> Unit,
    onShare: (FileItem) -> Unit
) {
    val design = LocalDesign.current
    if (state.selection.isEmpty()) {
        state.clipboard?.let { clip ->
            DesignSurface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${clip.items.size} ${if (clip.cut) "ausgeschnitten" else "kopiert"}",
                        color = design.onSurface,
                        fontSize = 12.sp,
                        fontFamily = design.fontFamily,
                        modifier = Modifier.weight(1f)
                    )
                    DesignChip(text = "Hier einfügen", active = true, onClick = { vm.paste() })
                }
            }
        }
        return
    }
    val single = state.selectedItems.singleOrNull()
    DesignSurface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ActionIcon(Icons.Rounded.ContentCopy, "Kopieren") { vm.copySelected() }
            ActionIcon(Icons.Rounded.ContentCut, "Ausschneiden") { vm.cutSelected() }
            ActionIcon(Icons.Rounded.Delete, "Löschen", onClick = onDelete)
            if (single != null) {
                ActionIcon(Icons.Rounded.Edit, "Umbenennen") { onRename(single) }
                ActionIcon(Icons.Rounded.Share, "Teilen") { onShare(single) }
                ActionIcon(Icons.Rounded.Info, "Info") { onProperties(single) }
                if (single.extension in setOf("zip", "tar", "gz", "tgz")) {
                    ActionIcon(Icons.Rounded.Archive, "Entpacken") { vm.extractArchive(single) }
                }
            }
            ActionIcon(Icons.Rounded.Archive, "Packen") { vm.compressSelected() }
        }
    }
}

@Composable
private fun ActionIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    val design = LocalDesign.current
    FocusableSurface(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, label, tint = design.onSurface, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, color = design.onSurface, fontSize = 9.sp, fontFamily = design.fontFamily)
        }
    }
}

@Composable
private fun NameDialog(
    title: String,
    initial: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            DesignTextField(
                value = value,
                onValueChange = { value = it },
                placeholder = "Name",
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { if (value.isNotBlank()) onConfirm(value.trim()) }) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } }
    )
}

@Composable
private fun PropertiesDialog(item: FileItem, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Eigenschaften") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Name: ${item.name}")
                Text("Typ: ${item.mimeType ?: if (item.isDirectory) "Ordner" else "Unbekannt"}")
                Text("Größe: ${if (item.isDirectory) "–" else formatSize(item.size)}")
                Text("Geändert: ${formatDate(item.lastModified)}")
                Text("Pfad: ${item.uri.lastPathSegment ?: item.uri}")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } }
    )
}
