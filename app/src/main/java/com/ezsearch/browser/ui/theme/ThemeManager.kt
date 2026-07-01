package com.ezsearch.browser.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System Follow"),
    MATERIAL_YOU("Material You"),
    OCEAN("Ocean"),
    MIDNIGHT("Midnight"),
    ROSE("Rose"),
    MINT("Mint"),
    LAVENDER("Lavender"),
    SKY("Sky"),
    AMBER("Amber")
}

enum class SettingsUiStyle(val label: String) {
    CARD("Card"),
    COMPACT("Compact"),
    ROUNDED("Rounded"),
    MINIMAL("Minimal")
}

enum class AppIcon(val label: String, val aliasName: String, val drawableName: String) {
    THEME("主题", ".MainActivityDefault", "ic_launcher"),
    STAR("星星", ".MainActivityStar", "ic_launcher_star"),
    TARGET("靶心", ".MainActivityTarget", "ic_launcher_target"),
    MAGNIFY("放大镜", ".MainActivityMagnify", "ic_launcher_magnify")
}

data class ThemeData(
    val currentMode: ThemeMode = ThemeMode.SYSTEM,
    val primaryColor: Color = Color(0xFF1A73E8)
)

@Singleton
class ThemeManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val PREFS_NAME = "ezsearch_theme"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_PRIMARY_COLOR = "primary_color"
        private const val KEY_APP_ICON = "app_icon"
        private const val KEY_SETTINGS_UI_STYLE = "settings_ui_style"
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var themeMode by mutableStateOf(
        ThemeMode.valueOf(
            prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
        )
    )
        private set

    var settingsUiStyle by mutableStateOf(
        try {
            SettingsUiStyle.valueOf(
                prefs.getString(KEY_SETTINGS_UI_STYLE, SettingsUiStyle.CARD.name) ?: SettingsUiStyle.CARD.name
            )
        } catch (_: Exception) { SettingsUiStyle.CARD }
    )
        private set

    var primaryColor by mutableStateOf(
        Color(prefs.getLong(KEY_PRIMARY_COLOR, 0xFF1A73E8))
    )
        private set

    var selectedIcon by mutableStateOf(
        try {
            AppIcon.valueOf(prefs.getString(KEY_APP_ICON, AppIcon.THEME.name) ?: AppIcon.THEME.name)
        } catch (e: Exception) {
            AppIcon.THEME
        }
    )
        private set

    // Icon to apply when app goes to background
    private var pendingIcon: AppIcon? = null

    fun updateThemeMode(mode: ThemeMode) {
        themeMode = mode
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun updateSettingsUiStyle(style: SettingsUiStyle) {
        settingsUiStyle = style
        prefs.edit().putString(KEY_SETTINGS_UI_STYLE, style.name).apply()
    }

    fun updateAppIconManually(icon: AppIcon) {
        selectedIcon = icon
        prefs.edit().putString(KEY_APP_ICON, icon.name).apply()
        // Defer actual icon switch to onStop to prevent app crashes
        pendingIcon = icon
    }

    fun applyPendingIcon() {
        val icon = pendingIcon ?: return
        pendingIcon = null
        val pm = context.packageManager
        AppIcon.entries.forEach { appIcon ->
            pm.setComponentEnabledSetting(
                ComponentName(context, context.packageName + appIcon.aliasName),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
            )
        }
        pm.setComponentEnabledSetting(
            ComponentName(context, context.packageName + icon.aliasName),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
    }

    fun updatePrimaryColor(color: Color) {
        primaryColor = color
        prefs.edit().putLong(KEY_PRIMARY_COLOR, color.value.toLong()).apply()
    }
}
