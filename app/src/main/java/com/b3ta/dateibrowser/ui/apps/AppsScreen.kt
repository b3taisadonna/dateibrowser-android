package com.b3ta.dateibrowser.ui.apps

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.viewmodel.compose.viewModel
import com.b3ta.dateibrowser.ui.components.AppBackground
import com.b3ta.dateibrowser.ui.components.DesignChip
import com.b3ta.dateibrowser.ui.components.FocusableSurface
import com.b3ta.dateibrowser.ui.design.LocalDesign

@Composable
fun AppsScreen(isTv: Boolean, onBack: () -> Unit) {
    val vm: AppsViewModel = viewModel()
    val design = LocalDesign.current
    val context = LocalContext.current
    val visible = vm.apps.filter { vm.showSystem || !it.isSystem }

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
                    text = "Installierte Apps",
                    color = design.onBackground,
                    fontSize = if (isTv) 24.sp else 20.sp,
                    fontFamily = design.fontFamily,
                    modifier = Modifier.weight(1f)
                )
                DesignChip(
                    text = if (vm.showSystem) "System: an" else "System: aus",
                    onClick = { vm.toggleSystem() }
                )
            }
            Text(
                text = "${visible.size} Apps · Version und App-Details pro Eintrag",
                color = design.onBackground.copy(alpha = 0.6f),
                fontSize = 11.sp,
                fontFamily = design.fontFamily,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            if (vm.loading) {
                Text(
                    text = "Lade installierte Apps…",
                    color = design.onSurface,
                    fontFamily = design.fontFamily,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(visible, key = { it.packageName }) { app ->
                        FocusableSurface(
                            onClick = { openApp(context, app.packageName) },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AppIcon(app)
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        color = design.onSurface,
                                        fontFamily = design.fontFamily,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = app.packageName + " · v" + app.version +
                                            if (app.isSystem) " · System" else "",
                                        color = design.onSurface.copy(alpha = 0.5f),
                                        fontFamily = design.fontFamily,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { appInfo(context, app.packageName) }) {
                                    Icon(Icons.Rounded.Info, "App-Info", tint = design.accent)
                                }
                                IconButton(onClick = { uninstall(context, app.packageName) }) {
                                    Icon(Icons.Rounded.Delete, "Deinstallieren", tint = design.accent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIcon(app: AppEntry) {
    val bitmap = remember(app.packageName) {
        runCatching { app.icon.toBitmap(96, 96).asImageBitmap() }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = Modifier.size(36.dp)
        )
    }
}

private fun openApp(context: Context, packageName: String) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
    runCatching { context.startActivity(intent) }
}

private fun appInfo(context: Context, packageName: String) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
    runCatching { context.startActivity(intent) }
}

private fun uninstall(context: Context, packageName: String) {
    val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:$packageName"))
    runCatching { context.startActivity(intent) }
}
