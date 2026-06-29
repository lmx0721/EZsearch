package com.ezsearch.browser

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ezsearch.browser.ui.browser.BrowserScreen
import com.ezsearch.browser.ui.locale.LocaleManager
import com.ezsearch.browser.ui.theme.ThemeManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var themeManager: ThemeManager

    @Inject
    lateinit var localeManager: LocaleManager

    private val zoomPrefs by lazy { getSharedPreferences("ezsearch_zoom", Context.MODE_PRIVATE) }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManager.applyLocale(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            enableEdgeToEdge()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        val zoomLevel = zoomPrefs.getInt("zoom", 100) / 100f
        setContent {
            EZsearchTheme(themeManager = themeManager, textZoom = zoomLevel) {
                BrowserScreen()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Apply pending icon change when app goes to background to prevent crashes
        themeManager.applyPendingIcon()
    }
}
