package com.b3ta.dateibrowser

import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.b3ta.dateibrowser.ui.browser.BrowserViewModel
import com.b3ta.dateibrowser.ui.design.DateiBrowserTheme
import com.b3ta.dateibrowser.ui.design.designByKey
import com.b3ta.dateibrowser.ui.nav.AppNav

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = (application as DateiBrowserApp).settings
        setContent {
            val designKey by settings.designKey.collectAsState(initial = null)
            DateiBrowserTheme(design = designByKey(designKey)) {
                val vm: BrowserViewModel = viewModel()
                val isTv = remember { detectTv() }
                AppNav(vm = vm, isTv = isTv)
            }
        }
    }

    /** Phones, tablets and Android TV all run the same app. */
    private fun detectTv(): Boolean {
        val uiMode = resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
        return uiMode == Configuration.UI_MODE_TYPE_TELEVISION ||
            packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    }
}
