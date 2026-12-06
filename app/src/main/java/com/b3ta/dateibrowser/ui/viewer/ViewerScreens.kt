package com.b3ta.dateibrowser.ui.viewer

import android.app.Application
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.b3ta.dateibrowser.DateiBrowserApp
import com.b3ta.dateibrowser.core.model.FileItem
import com.b3ta.dateibrowser.ui.browser.BrowserViewModel
import com.b3ta.dateibrowser.ui.components.AppBackground
import com.b3ta.dateibrowser.ui.components.EmptyHint
import com.b3ta.dateibrowser.ui.design.LocalDesign
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ViewerContent {
    data object Loading : ViewerContent
    data class Bytes(val value: ByteArray) : ViewerContent
    data class Error(val message: String) : ViewerContent
}

class ViewerViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = (app as DateiBrowserApp).files

    var content by mutableStateOf<ViewerContent>(ViewerContent.Loading)
        private set

    private var loadedUri: Uri? = null

    fun load(item: FileItem) {
        if (loadedUri == item.uri) return
        loadedUri = item.uri
        content = ViewerContent.Loading
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) { repo.readBytes(item.uri, 1_500_000) }
            content = if (bytes == null) {
                ViewerContent.Error("Konnte Datei nicht lesen")
            } else {
                ViewerContent.Bytes(bytes)
            }
        }
    }
}

@Composable
fun TextViewerScreen(vm: BrowserViewModel, isTv: Boolean, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val item = state.openedFile
    val viewerVm: ViewerViewModel = viewModel()
    LaunchedEffect(item?.uri) { item?.let { viewerVm.load(it) } }

    ViewerScaffold(title = item?.name ?: "Text", isTv = isTv, onBack = onBack) {
        when (val content = viewerVm.content) {
            ViewerContent.Loading -> EmptyHint("Lädt…")
            is ViewerContent.Error -> EmptyHint(content.message)
            is ViewerContent.Bytes -> {
                val text = remember(content) { content.value.toString(Charsets.UTF_8) }
                val lines = remember(text) { text.split('\n') }
                LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    items(lines.size) { index ->
                        Row {
                            Text(
                                text = (index + 1).toString().padStart(4, ' '),
                                color = LocalDesign.current.onSurface.copy(alpha = 0.35f),
                                fontFamily = LocalDesign.current.fontFamily,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "  " + lines[index],
                                color = LocalDesign.current.onSurface,
                                fontFamily = LocalDesign.current.fontFamily,
                                fontSize = if (isTv) 15.sp else 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HexViewerScreen(vm: BrowserViewModel, isTv: Boolean, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val item = state.openedFile
    val viewerVm: ViewerViewModel = viewModel()
    LaunchedEffect(item?.uri) { item?.let { viewerVm.load(it) } }

    ViewerScaffold(title = item?.name ?: "Hex", isTv = isTv, onBack = onBack) {
        when (val content = viewerVm.content) {
            ViewerContent.Loading -> EmptyHint("Lädt…")
            is ViewerContent.Error -> EmptyHint(content.message)
            is ViewerContent.Bytes -> {
                val lines = remember(content) { hexLines(content.value, 8192) }
                LazyColumn(
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
                ) {
                    items(lines) { line ->
                        Text(
                            text = line,
                            color = LocalDesign.current.onSurface,
                            fontFamily = LocalDesign.current.fontFamily,
                            fontSize = if (isTv) 15.sp else 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ImageViewerScreen(vm: BrowserViewModel, isTv: Boolean, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val item = state.openedFile
    ViewerScaffold(title = item?.name ?: "Bild", isTv = isTv, onBack = onBack) {
        if (item != null) {
            AsyncImage(
                model = item.uri,
                contentDescription = item.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(12.dp)
            )
        }
    }
}

@Composable
fun MediaPlayerScreen(vm: BrowserViewModel, isTv: Boolean, onBack: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val item = state.openedFile
    val context = LocalContext.current
    ViewerScaffold(title = item?.name ?: "Medien", isTv = isTv, onBack = onBack) {
        if (item != null) {
            val player = remember(item.uri) {
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(item.uri))
                    prepare()
                    playWhenReady = true
                }
            }
            DisposableEffect(player) {
                onDispose { player.release() }
            }
            AndroidView(
                factory = { ctx -> PlayerView(ctx).apply { this.player = player } },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun ViewerScaffold(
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
                    fontSize = if (isTv) 22.sp else 18.sp,
                    fontFamily = design.fontFamily,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Column(Modifier.weight(1f)) { content() }
        }
    }
}

private fun hexLines(bytes: ByteArray, maxBytes: Int): List<String> {
    val lines = mutableListOf<String>()
    val limit = minOf(bytes.size, maxBytes)
    var offset = 0
    while (offset < limit) {
        val end = minOf(offset + 16, limit)
        val chunk = bytes.copyOfRange(offset, end)
        val hex = chunk.joinToString(" ") { "%02X".format(it) }.padEnd(47)
        val ascii = chunk.joinToString("") { b ->
            val value = b.toInt() and 0xFF
            if (value in 32..126) value.toChar().toString() else "."
        }
        lines += "%08X  %s  %s".format(offset, hex, ascii)
        offset += 16
    }
    return lines
}
