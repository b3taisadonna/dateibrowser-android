package com.b3ta.dateibrowser.ui.nav

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.b3ta.dateibrowser.core.model.FileItem
import com.b3ta.dateibrowser.core.util.mimeFor
import com.b3ta.dateibrowser.ui.apps.AppsScreen
import com.b3ta.dateibrowser.ui.browser.BrowserScreen
import com.b3ta.dateibrowser.ui.browser.BrowserViewModel
import com.b3ta.dateibrowser.ui.misc.BookmarksScreen
import com.b3ta.dateibrowser.ui.misc.SettingsScreen
import com.b3ta.dateibrowser.ui.misc.TrashScreen
import com.b3ta.dateibrowser.ui.network.NetworkScreen
import com.b3ta.dateibrowser.ui.viewer.HexViewerScreen
import com.b3ta.dateibrowser.ui.viewer.ImageViewerScreen
import com.b3ta.dateibrowser.ui.viewer.MediaPlayerScreen
import com.b3ta.dateibrowser.ui.viewer.TextViewerScreen

@Composable
fun AppNav(vm: BrowserViewModel, isTv: Boolean) {
    val nav = rememberNavController()
    val context = LocalContext.current

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) vm.setRoot(uri)
    }

    fun openViewer(route: String, item: FileItem) {
        vm.setOpenedFile(item)
        nav.navigate(route)
    }

    NavHost(navController = nav, startDestination = "browser") {
        composable("browser") {
            BrowserScreen(
                vm = vm,
                isTv = isTv,
                onPickFolder = { picker.launch(null) },
                onOpenText = { openViewer("text", it) },
                onOpenImage = { openViewer("image", it) },
                onOpenHex = { openViewer("hex", it) },
                onOpenMedia = { openViewer("media", it) },
                onOpenSettings = { nav.navigate("settings") },
                onOpenBookmarks = { nav.navigate("bookmarks") },
                onOpenTrash = { nav.navigate("trash") },
                onOpenNetwork = { nav.navigate("network") },
                onOpenApps = { nav.navigate("apps") },
                onOpenExternal = { item ->
                    val intent = Intent(Intent.ACTION_VIEW).apply {
                        setDataAndType(item.uri, item.mimeType ?: mimeFor(item.name))
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching { context.startActivity(intent) }
                }
            )
        }
        composable("settings") {
            SettingsScreen(
                vm = vm,
                isTv = isTv,
                onBack = { nav.popBackStack() },
                onPickFolder = { picker.launch(null) }
            )
        }
        composable("bookmarks") {
            BookmarksScreen(vm = vm, isTv = isTv, onBack = { nav.popBackStack() })
        }
        composable("trash") {
            TrashScreen(vm = vm, isTv = isTv, onBack = { nav.popBackStack() })
        }
        composable("network") {
            val browserState by vm.state.collectAsStateWithLifecycle()
            NetworkScreen(
                targetUri = browserState.currentUri,
                targetName = browserState.crumbs.lastOrNull()?.name,
                isTv = isTv,
                onBack = { nav.popBackStack() },
                onPickFolder = { picker.launch(null) }
            )
        }
        composable("apps") {
            AppsScreen(isTv = isTv, onBack = { nav.popBackStack() })
        }
        composable("text") {
            TextViewerScreen(vm = vm, isTv = isTv, onBack = { nav.popBackStack() })
        }
        composable("hex") {
            HexViewerScreen(vm = vm, isTv = isTv, onBack = { nav.popBackStack() })
        }
        composable("image") {
            ImageViewerScreen(vm = vm, isTv = isTv, onBack = { nav.popBackStack() })
        }
        composable("media") {
            MediaPlayerScreen(vm = vm, isTv = isTv, onBack = { nav.popBackStack() })
        }
    }
}
