package com.b3ta.dateibrowser.ui.browser

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.b3ta.dateibrowser.DateiBrowserApp
import com.b3ta.dateibrowser.core.model.Bookmark
import com.b3ta.dateibrowser.core.model.ClipboardEntry
import com.b3ta.dateibrowser.core.model.Crumb
import com.b3ta.dateibrowser.core.model.FileItem
import com.b3ta.dateibrowser.core.model.RecentEntry
import com.b3ta.dateibrowser.core.model.SortField
import com.b3ta.dateibrowser.core.model.TrashEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BrowserUiState(
    val rootUri: Uri? = null,
    val currentUri: Uri? = null,
    val crumbs: List<Crumb> = emptyList(),
    val items: List<FileItem> = emptyList(),
    val visibleItems: List<FileItem> = emptyList(),
    val sort: SortField = SortField.NAME,
    val ascending: Boolean = true,
    val grid: Boolean = false,
    val showHidden: Boolean = false,
    val query: String = "",
    val loading: Boolean = false,
    val selection: Set<Uri> = emptySet(),
    val clipboard: ClipboardEntry? = null,
    val bookmarks: List<Bookmark> = emptyList(),
    val recent: List<RecentEntry> = emptyList(),
    val trash: List<TrashEntry> = emptyList(),
    val quickAccess: List<FileItem> = emptyList(),
    val designKey: String? = null,
    val openedFile: FileItem? = null,
    val message: String? = null
) {
    val selectedItems: List<FileItem> get() = items.filter { it.uri in selection }
}

class BrowserViewModel(app: Application) : AndroidViewModel(app) {

    private val container = app as DateiBrowserApp
    private val settings = container.settings
    private val repo = container.files
    private val trash = container.trash
    private val archives = container.archives

    private val _state = MutableStateFlow(BrowserUiState())
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            settings.rootUri.collect { uri ->
                if (uri != null) {
                    repo.setTree(uri)
                    openRoot(uri)
                } else {
                    _state.update { it.copy(rootUri = null) }
                }
            }
        }
        viewModelScope.launch { settings.bookmarks.collect { list -> _state.update { it.copy(bookmarks = list) } } }
        viewModelScope.launch { settings.recent.collect { list -> _state.update { it.copy(recent = list) } } }
        viewModelScope.launch {
            settings.sortField.collect { field -> _state.update { it.copy(sort = field) }; recompute() }
        }
        viewModelScope.launch {
            settings.sortAscending.collect { asc -> _state.update { it.copy(ascending = asc) }; recompute() }
        }
        viewModelScope.launch {
            settings.gridView.collect { grid -> _state.update { it.copy(grid = grid) } }
        }
        viewModelScope.launch {
            settings.showHidden.collect { hidden -> _state.update { it.copy(showHidden = hidden) }; recompute() }
        }
        viewModelScope.launch {
            settings.designKey.collect { key -> _state.update { it.copy(designKey = key) } }
        }
    }

    fun setRoot(uri: Uri) {
        repo.persistPermission(uri)
        repo.setTree(uri)
        viewModelScope.launch {
            settings.setRoot(uri)
            openRoot(uri)
        }
    }

    private fun openRoot(uri: Uri) {
        val doc = repo.rootDocumentUri(uri)
        val name = repo.displayName(doc) ?: "Speicher"
        _state.update {
            it.copy(
                rootUri = uri,
                currentUri = doc,
                crumbs = listOf(Crumb(doc, name)),
                selection = emptySet(),
                query = ""
            )
        }
        load(doc)
    }

    fun open(item: FileItem) {
        if (!item.isDirectory) return
        _state.update { s ->
            s.copy(
                currentUri = item.uri,
                crumbs = s.crumbs + Crumb(item.uri, item.name),
                selection = emptySet(),
                query = ""
            )
        }
        load(item.uri)
    }

    fun openCrumb(crumb: Crumb) {
        _state.update { s ->
            val index = s.crumbs.indexOfFirst { it.uri == crumb.uri }
            if (index < 0) s else s.copy(
                crumbs = s.crumbs.take(index + 1),
                currentUri = crumb.uri,
                selection = emptySet(),
                query = ""
            )
        }
        _state.value.currentUri?.let { load(it) }
    }

    fun goBack(): Boolean {
        val s = _state.value
        if (s.query.isNotBlank()) {
            setQuery("")
            s.currentUri?.let { load(it) }
            return true
        }
        if (s.crumbs.size > 1) {
            openCrumb(s.crumbs[s.crumbs.size - 2])
            return true
        }
        return false
    }

    fun refresh() {
        _state.value.currentUri?.let { load(it) }
    }

    private fun load(dir: Uri) {
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            val items = withContext(Dispatchers.IO) { repo.list(dir) }
            val isRoot = dir == _state.value.crumbs.firstOrNull()?.uri
            _state.update {
                it.copy(
                    items = items,
                    loading = false,
                    quickAccess = if (isRoot) quickAccessFor(items) else it.quickAccess
                )
            }
            recompute()
        }
    }

    /** Well-known Android folders, shown as shortcuts when present. */
    private fun quickAccessFor(items: List<FileItem>): List<FileItem> {
        val byName = items.filter { it.isDirectory }.associateBy { it.name.lowercase() }
        return quickFolderNames.mapNotNull { name -> byName[name.lowercase()] }
    }

    private val quickFolderNames = listOf(
        "DCIM", "Download", "Documents", "Pictures", "Movies", "Music", "Android"
    )

    private fun recompute() {
        _state.update { s ->
            val filtered = s.items
                .filter { s.showHidden || !it.isHidden }
                .filter { s.query.isBlank() || it.name.contains(s.query, ignoreCase = true) }
                .sortedWith(comparator(s.sort, s.ascending))
            s.copy(visibleItems = filtered)
        }
    }

    private fun comparator(field: SortField, asc: Boolean): Comparator<FileItem> {
        val value = when (field) {
            SortField.NAME -> compareBy<FileItem> { it.name.lowercase() }
            SortField.DATE -> compareBy { it.lastModified }
            SortField.SIZE -> compareBy { it.size }
            SortField.TYPE -> compareBy { it.extension }
        }
        val foldersFirst = compareBy<FileItem> { if (it.isDirectory) 0 else 1 }
        return Comparator { a, b ->
            val f = foldersFirst.compare(a, b)
            if (f != 0) f else {
                val c = value.compare(a, b)
                if (asc) c else -c
            }
        }
    }

    fun setQuery(query: String) {
        _state.update { it.copy(query = query) }
        recompute()
    }

    fun setSort(field: SortField) {
        val s = _state.value
        viewModelScope.launch { settings.setSort(field, s.ascending) }
    }

    fun setOpenedFile(item: FileItem) = _state.update { it.copy(openedFile = item) }

    fun openUri(uri: Uri, name: String) {
        _state.update { s ->
            s.copy(
                currentUri = uri,
                crumbs = s.crumbs + Crumb(uri, name),
                selection = emptySet(),
                query = ""
            )
        }
        load(uri)
    }

    fun deepSearch() {
        val s = _state.value
        val dir = s.currentUri ?: return
        val query = s.query.trim()
        if (query.isEmpty()) return
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) { repo.search(dir, query) }
            _state.update { it.copy(items = found, loading = false) }
            recompute()
        }
    }

    fun toggleGrid() {
        val next = !_state.value.grid
        viewModelScope.launch { settings.setGrid(next) }
    }

    fun toggleHidden() {
        val next = !_state.value.showHidden
        viewModelScope.launch { settings.setShowHidden(next) }
    }

    fun setDesign(key: String?) {
        viewModelScope.launch { settings.setDesign(key) }
    }

    fun cycleSort() {
        val s = _state.value
        val fields = SortField.entries
        val next = fields[(fields.indexOf(s.sort) + 1) % fields.size]
        viewModelScope.launch { settings.setSort(next, s.ascending) }
    }

    fun toggleSortDirection() {
        val s = _state.value
        viewModelScope.launch { settings.setSort(s.sort, !s.ascending) }
    }

    fun toggleSelect(uri: Uri) {
        _state.update { s ->
            val next = if (uri in s.selection) s.selection - uri else s.selection + uri
            s.copy(selection = next)
        }
    }

    fun clearSelection() = _state.update { it.copy(selection = emptySet()) }

    fun selectAll() = _state.update { s -> s.copy(selection = s.visibleItems.map { it.uri }.toSet()) }

    fun createFolder(name: String) {
        val parent = _state.value.currentUri ?: return
        viewModelScope.launch {
            val created = withContext(Dispatchers.IO) { repo.createFolder(parent, name) }
            showMessage(if (created != null) "Ordner erstellt" else "Konnte nicht erstellt werden")
            refresh()
        }
    }

    fun rename(item: FileItem, newName: String) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { repo.rename(item.uri, newName) }
            showMessage(if (ok) "Umbenannt" else "Umbenennen fehlgeschlagen")
            refresh()
        }
    }

    fun deleteSelected() {
        val s = _state.value
        val parent = s.currentUri ?: return
        val items = s.selectedItems
        if (items.isEmpty()) return
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                items.count { trash.trash(it, parent, repo) }
            }
            _state.update { it.copy(selection = emptySet()) }
            refreshTrash()
            showMessage("$ok gelöscht – im Papierkorb")
            refresh()
        }
    }

    fun copySelected() {
        val items = _state.value.selectedItems
        if (items.isEmpty()) return
        _state.update { it.copy(clipboard = ClipboardEntry(items, cut = false), selection = emptySet()) }
        showMessage("${items.size} kopiert")
    }

    fun cutSelected() {
        val items = _state.value.selectedItems
        if (items.isEmpty()) return
        _state.update { it.copy(clipboard = ClipboardEntry(items, cut = true), selection = emptySet()) }
        showMessage("${items.size} ausgeschnitten")
    }

    fun paste() {
        val clipboard = _state.value.clipboard ?: return
        val target = _state.value.currentUri ?: return
        viewModelScope.launch {
            val count = withContext(Dispatchers.IO) {
                clipboard.items.count { item ->
                    if (clipboard.cut) repo.move(item, target) != null else repo.copy(item, target) != null
                }
            }
            if (clipboard.cut) _state.update { it.copy(clipboard = null) }
            showMessage("$count eingefügt")
            refresh()
        }
    }

    fun extractArchive(item: FileItem) {
        val target = _state.value.currentUri ?: return
        viewModelScope.launch {
            showMessage("Entpacke…")
            val count = withContext(Dispatchers.IO) { archives.extract(item, target) }
            showMessage("$count Datei(en) entpackt")
            refresh()
        }
    }

    fun compressSelected() {
        val s = _state.value
        val target = s.currentUri ?: return
        val items = s.selectedItems
        if (items.isEmpty()) return
        val name = if (items.size == 1) items.first().name + ".zip" else "archiv_${System.currentTimeMillis()}.zip"
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { archives.zip(items, target, name) }
            _state.update { it.copy(selection = emptySet()) }
            showMessage(if (result != null) "Archiv erstellt" else "Packen fehlgeschlagen")
            refresh()
        }
    }

    fun toggleBookmark() {
        val s = _state.value
        val uri = s.currentUri ?: return
        val name = s.crumbs.lastOrNull()?.name ?: return
        viewModelScope.launch {
            settings.toggleBookmark(Bookmark(uri, name))
            showMessage("Lesezeichen aktualisiert")
        }
    }

    fun addRecent(item: FileItem) {
        viewModelScope.launch { settings.addRecent(RecentEntry(item.uri, item.name, System.currentTimeMillis())) }
    }

    fun clearRecent() {
        viewModelScope.launch { settings.clearRecent() }
    }

    fun refreshTrash() {
        viewModelScope.launch {
            val entries = withContext(Dispatchers.IO) { trash.entries() }
            _state.update { it.copy(trash = entries) }
        }
    }

    fun restoreTrash(entry: TrashEntry) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) { trash.restore(entry, repo) }
            showMessage(if (ok) "Wiederhergestellt" else "Konnte nicht wiederherstellen")
            refreshTrash()
            refresh()
        }
    }

    fun removeTrash(entry: TrashEntry) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { trash.remove(entry.id) }
            refreshTrash()
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { trash.empty() }
            refreshTrash()
            showMessage("Papierkorb geleert")
        }
    }

    fun showMessage(text: String) = _state.update { it.copy(message = text) }

    fun consumeMessage() = _state.update { it.copy(message = null) }
}
