package com.ivor.openstream.data.cache

import android.content.SharedPreferences
import com.ivor.openstream.data.settings.AppLocale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.Cache
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Drops metadata cached in the previous app language after a language change. */
@Singleton
class LanguageCacheCleaner @Inject constructor(
    private val metadataCache: Cache,
    private val catalogMemoryCache: CatalogMemoryCache,
    private val sharedPreferences: SharedPreferences,
    private val languageChangeBus: LanguageChangeBus
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch {
            clearIfLanguageChanged()
            languageChangeBus.events.collect { clear() }
        }
    }

    fun clear() {
        val language = currentLanguage()
        runCatching { metadataCache.evictAll() }
        catalogMemoryCache.clear()
        val editor = sharedPreferences.edit()
        sharedPreferences.all.keys
            .filter { it.startsWith(LEGACY_CATALOG_PREFIX) }
            .forEach { editor.remove(it) }
        editor.putString(KEY_CLEANED_LANGUAGE, language)
        editor.apply()
    }

    private fun clearIfLanguageChanged() {
        val current = currentLanguage()
        if (sharedPreferences.getString(KEY_CLEANED_LANGUAGE, null) != current) clear()
    }

    private fun currentLanguage(): String = resolveLanguageTag(
        sharedPreferences.getString(AppLocale.KEY_APP_LANGUAGE, null),
        Locale.getDefault().toLanguageTag()
    )

    private companion object {
        const val LEGACY_CATALOG_PREFIX = "catalog_cache_"
        const val KEY_CLEANED_LANGUAGE = "language_cache_cleaned_for"
    }
}
