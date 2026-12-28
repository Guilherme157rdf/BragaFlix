package com.ivor.openstream.data.cache

import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response
import java.util.Locale

/**
 * Localizes TMDB title text with the app language. The language is added to the final URL so
 * OkHttp's cache keys answers per language, and never replaces a language chosen by the caller.
 */
class LanguageInterceptor(
    private val savedTag: () -> String?,
    private val systemTag: () -> String = { Locale.getDefault().toLanguageTag() },
    private val isTmdb: (HttpUrl) -> Boolean = MetadataCachePolicy::isTmdb
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        if (!isTmdb(request.url) || !acceptsLanguage(request.url)) return chain.proceed(request)

        val language = resolveLanguageTag(savedTag(), systemTag())
        val url = if (request.url.queryParameter("language") == null) {
            request.url.newBuilder().addQueryParameter("language", language).build()
        } else {
            request.url
        }
        val localized = request.newBuilder()
            .url(url)
            .header("Accept-Language", language)
            .build()
        return chain.proceed(localized)
    }

    private fun acceptsLanguage(url: HttpUrl): Boolean =
        url.pathSegments.none { it in NON_LOCALIZED_SEGMENTS }

    private companion object {
        /** Endpoints with fixed data or no language parameter. */
        val NON_LOCALIZED_SEGMENTS = setOf(
            "configuration",
            "authentication",
            "release_dates",
            "content_ratings",
            "external_ids",
            "images"
        )
    }
}

internal fun resolveLanguageTag(savedTag: String?, systemTag: String?): String {
    val raw = savedTag?.trim()?.takeIf { it.isUsableTag() }
        ?: systemTag?.trim()?.takeIf { it.isUsableTag() }
        ?: "pt-BR"
    return normalizeLanguageTag(raw)
}

private fun String.isUsableTag(): Boolean = isNotEmpty() && !equals("und", ignoreCase = true)

private fun normalizeLanguageTag(raw: String): String {
    val locale = Locale.forLanguageTag(raw.replace('_', '-'))
    if (locale.language.isEmpty() || locale.language == "und") return "pt-BR"
    if (locale.country.isNotEmpty()) return locale.toLanguageTag()
    return REGIONAL_TAGS[locale.language.lowercase(Locale.ROOT)] ?: locale.toLanguageTag()
}

private val REGIONAL_TAGS = mapOf(
    "pt" to "pt-BR",
    "en" to "en-US",
    "es" to "es-ES",
    "fr" to "fr-FR",
    "de" to "de-DE",
    "it" to "it-IT",
    "ru" to "ru-RU",
    "uk" to "uk-UA",
    "ja" to "ja-JP",
    "ko" to "ko-KR",
    "hi" to "hi-IN",
    "ar" to "ar-SA",
    "zh" to "zh-CN"
)
