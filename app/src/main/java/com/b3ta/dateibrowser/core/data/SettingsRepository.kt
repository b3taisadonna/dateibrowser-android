package com.b3ta.dateibrowser.core.data

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.b3ta.dateibrowser.core.model.Bookmark
import com.b3ta.dateibrowser.core.model.RecentEntry
import com.b3ta.dateibrowser.core.model.SortField
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore by preferencesDataStore(name = "dateibrowser_settings")

class SettingsRepository(context: Context) {

    private val store = context.applicationContext.dataStore

    private object Keys {
        val ROOT = stringPreferencesKey("root_uri")
        val SORT = stringPreferencesKey("sort_field")
        val ASC = booleanPreferencesKey("sort_asc")
        val GRID = booleanPreferencesKey("grid")
        val HIDDEN = booleanPreferencesKey("hidden")
        val BOOKMARKS = stringPreferencesKey("bookmarks")
        val RECENT = stringPreferencesKey("recent")
        val DESIGN = stringPreferencesKey("design_override")
    }

    val rootUri: Flow<Uri?> = store.data.map { it[Keys.ROOT]?.let(Uri::parse) }
    val sortField: Flow<SortField> = store.data.map {
        runCatching { SortField.valueOf(it[Keys.SORT] ?: SortField.NAME.name) }.getOrDefault(SortField.NAME)
    }
    val sortAscending: Flow<Boolean> = store.data.map { it[Keys.ASC] ?: true }
    val gridView: Flow<Boolean> = store.data.map { it[Keys.GRID] ?: false }
    val showHidden: Flow<Boolean> = store.data.map { it[Keys.HIDDEN] ?: false }
    val bookmarks: Flow<List<Bookmark>> = store.data.map { parseBookmarks(it[Keys.BOOKMARKS]) }
    val recent: Flow<List<RecentEntry>> = store.data.map { parseRecent(it[Keys.RECENT]) }
    val designKey: Flow<String?> = store.data.map { it[Keys.DESIGN] }

    suspend fun setRoot(uri: Uri) = store.edit { it[Keys.ROOT] = uri.toString() }

    suspend fun setSort(field: SortField, ascending: Boolean) = store.edit {
        it[Keys.SORT] = field.name
        it[Keys.ASC] = ascending
    }

    suspend fun setGrid(grid: Boolean) = store.edit { it[Keys.GRID] = grid }

    suspend fun setShowHidden(hidden: Boolean) = store.edit { it[Keys.HIDDEN] = hidden }

    suspend fun setDesign(key: String?) = store.edit {
        if (key == null) it.remove(Keys.DESIGN) else it[Keys.DESIGN] = key
    }

    suspend fun toggleBookmark(bookmark: Bookmark) {
        val current = parseBookmarks(store.data.first()[Keys.BOOKMARKS])
        val next = if (current.any { it.uri == bookmark.uri }) {
            current.filterNot { it.uri == bookmark.uri }
        } else {
            current + bookmark
        }
        store.edit { it[Keys.BOOKMARKS] = serializeBookmarks(next) }
    }

    suspend fun addRecent(entry: RecentEntry) {
        val current = parseRecent(store.data.first()[Keys.RECENT])
        val next = (listOf(entry) + current.filterNot { it.uri == entry.uri }).take(40)
        store.edit { it[Keys.RECENT] = serializeRecent(next) }
    }

    suspend fun clearRecent() = store.edit { it.remove(Keys.RECENT) }

    private fun parseBookmarks(json: String?): List<Bookmark> = try {
        val array = JSONArray(json ?: "[]")
        (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            Bookmark(Uri.parse(obj.optString("uri")), obj.optString("name"))
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun serializeBookmarks(list: List<Bookmark>): String {
        val array = JSONArray()
        list.forEach { array.put(JSONObject().put("uri", it.uri.toString()).put("name", it.name)) }
        return array.toString()
    }

    private fun parseRecent(json: String?): List<RecentEntry> = try {
        val array = JSONArray(json ?: "[]")
        (0 until array.length()).mapNotNull { i ->
            val obj = array.optJSONObject(i) ?: return@mapNotNull null
            RecentEntry(Uri.parse(obj.optString("uri")), obj.optString("name"), obj.optLong("at"))
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun serializeRecent(list: List<RecentEntry>): String {
        val array = JSONArray()
        list.forEach {
            array.put(
                JSONObject().put("uri", it.uri.toString()).put("name", it.name).put("at", it.openedAt)
            )
        }
        return array.toString()
    }
}
