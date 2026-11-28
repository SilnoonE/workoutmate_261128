package com.dietapp_1.dietapp2

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import java.util.Locale

object LanguageManager {
    private const val PREFS = "Settings"
    private const val KEY_LANG = "lang"

    val supportedCodes = setOf("ko", "en", "ja", "zh", "vi")

    fun normalizeCode(raw: String?): String {
        val code = raw?.trim()?.lowercase(Locale.ROOT)?.substringBefore("-")?.substringBefore("_")
        return if (code in supportedCodes) code!! else "ko"
    }

    /**
     * Returns the currently active language code ("ko", "en", "ja", "zh", "vi").
     * Prefers AppCompatDelegate.getApplicationLocales() (Android 13+ & autoStoreLocales),
     * falling back to SharedPreferences("Settings").
     */
    fun getCurrentLanguageCode(context: Context): String {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        if (!appLocales.isEmpty) {
            val tag = appLocales[0]?.language
            if (!tag.isNullOrBlank()) {
                return normalizeCode(tag)
            }
        }
        val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANG, null)
        if (!saved.isNullOrBlank()) {
            return normalizeCode(saved)
        }
        return normalizeCode(context.resources.configuration.locales[0]?.language)
    }

    fun getActiveLocale(context: Context): Locale {
        val code = getCurrentLanguageCode(context)
        return Locale.forLanguageTag(code)
    }

    /**
     * Syncs any legacy saved SharedPreferences language into AppCompatDelegate once on startup.
     */
    fun syncSavedLocaleOnStartup(context: Context) {
        val appLocales = AppCompatDelegate.getApplicationLocales()
        if (appLocales.isEmpty) {
            val saved = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_LANG, null)
            if (!saved.isNullOrBlank()) {
                val code = normalizeCode(saved)
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))
            }
        }
    }

    /**
     * Applies and persists the selected in-app language across Android 7 (API 24) to Android 16 (API 36).
     * AppCompatDelegate.setApplicationLocales automatically recreates the Activity with the new resources.
     */
    fun applyLanguage(context: Context, langCode: String) {
        val normalized = normalizeCode(langCode)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANG, normalized)
            .apply()
        Locale.setDefault(Locale.forLanguageTag(normalized))
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(normalized))
    }
}
