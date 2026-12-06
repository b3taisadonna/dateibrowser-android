package com.b3ta.dateibrowser.ui.apps

import android.app.Application
import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppEntry(
    val label: String,
    val packageName: String,
    val version: String,
    val isSystem: Boolean,
    val icon: Drawable
)

/** Lists every installed app (and therefore every installed APK). */
class AppsViewModel(app: Application) : AndroidViewModel(app) {

    var apps by mutableStateOf<List<AppEntry>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var showSystem by mutableStateOf(false)
        private set

    init {
        load()
    }

    fun toggleSystem() {
        showSystem = !showSystem
    }

    private fun load() {
        viewModelScope.launch {
            val pm = getApplication<Application>().packageManager
            val list = withContext(Dispatchers.IO) {
                pm.getInstalledApplications(0).map { info ->
                    val version = runCatching {
                        pm.getPackageInfo(info.packageName, 0).versionName.orEmpty()
                    }.getOrDefault("")
                    AppEntry(
                        label = pm.getApplicationLabel(info).toString(),
                        packageName = info.packageName,
                        version = version,
                        isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                        icon = pm.getApplicationIcon(info)
                    )
                }.sortedBy { it.label.lowercase() }
            }
            apps = list
            loading = false
        }
    }
}
