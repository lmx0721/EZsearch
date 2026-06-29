package com.ezsearch.browser.ui.locale

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocaleManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val PREFS_NAME = "ezsearch_locale"
        private const val KEY_LANGUAGE = "language"
        const val LANG_ZH = "zh"
        const val LANG_EN = "en"

        fun getCurrentLanguage(context: Context): String {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return prefs.getString(KEY_LANGUAGE, LANG_ZH) ?: LANG_ZH
        }

        fun applyLocale(context: Context): Context {
            val lang = getCurrentLanguage(context)
            val locale = when (lang) {
                LANG_EN -> Locale.ENGLISH
                else -> Locale.SIMPLIFIED_CHINESE
            }

            Locale.setDefault(locale)

            val config = Configuration(context.resources.configuration)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                config.setLocale(locale)
                config.setLocales(android.os.LocaleList(locale))
            } else {
                @Suppress("DEPRECATION")
                config.locale = locale
            }

            return context.createConfigurationContext(config)
        }
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val currentLanguage: String
        get() = prefs.getString(KEY_LANGUAGE, LANG_ZH) ?: LANG_ZH

    fun setLanguage(language: String) {
        prefs.edit().putString(KEY_LANGUAGE, language).apply()
    }
}
