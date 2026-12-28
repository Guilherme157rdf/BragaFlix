package com.ivor.openstream.data.cache

import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class LanguageInterceptorTest {
    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun request(
        path: String,
        savedTag: String?,
        systemTag: String = "en-US",
        isTmdb: (HttpUrl) -> Boolean = { true }
    ): RecordedRequest {
        server.enqueue(MockResponse().setBody("{}"))
        val client = OkHttpClient.Builder()
            .addInterceptor(
                LanguageInterceptor(
                    savedTag = { savedTag },
                    systemTag = { systemTag },
                    isTmdb = isTmdb
                )
            )
            .build()
        client.newCall(Request.Builder().url(server.url(path)).build()).execute().close()
        return server.takeRequest()
    }

    @Test
    fun addsLanguageAndAcceptLanguageToTmdbRequests() {
        val request = request("/3/tv/1399", savedTag = "pt-BR")

        assertEquals("pt-BR", request.getHeader("Accept-Language"))
        assertEquals("/3/tv/1399?language=pt-BR", request.path)
    }

    @Test
    fun keepsAnExplicitLanguageWithoutDuplicatingIt() {
        val request = request("/3/search/movie?query=x&language=pt-PT", savedTag = "pt-BR")

        assertEquals("/3/search/movie?query=x&language=pt-PT", request.path)
        assertEquals("pt-BR", request.getHeader("Accept-Language"))
    }

    @Test
    fun leavesNonTmdbAndNonLocalizedEndpointsAlone() {
        val otherHost = request(
            "/3/search/movie?query=x",
            savedTag = "pt-BR",
            isTmdb = { it.host == "api.themoviedb.org" }
        )
        assertNull(otherHost.getHeader("Accept-Language"))
        assertEquals("/3/search/movie?query=x", otherHost.path)

        val configuration = request("/3/configuration", savedTag = "pt-BR")
        assertNull(configuration.getHeader("Accept-Language"))
        assertEquals("/3/configuration", configuration.path)

        val releaseDates = request("/3/movie/550/release_dates", savedTag = "pt-BR")
        assertNull(releaseDates.getHeader("Accept-Language"))
        assertEquals("/3/movie/550/release_dates", releaseDates.path)
    }

    @Test
    fun usesTheSystemLanguageWhenNoAppLanguageIsSaved() {
        val request = request("/3/tv/1399", savedTag = null, systemTag = "en-US")

        assertEquals("en-US", request.getHeader("Accept-Language"))
        assertEquals("/3/tv/1399?language=en-US", request.path)
    }

    @Test
    fun normalizesBareLanguagesToTmdbRegionalTags() {
        assertEquals("pt-BR", resolveLanguageTag("pt", null))
        assertEquals("en-US", resolveLanguageTag("EN", null))
        assertEquals("es-ES", resolveLanguageTag("es", null))
        assertEquals("zh-CN", resolveLanguageTag("zh", null))
        assertEquals("pt-BR", resolveLanguageTag(null, "pt"))
    }

    @Test
    fun keepsExplicitRegionsAndFallsBackForUnknownValues() {
        assertEquals("pt-PT", resolveLanguageTag("pt-PT", null))
        assertEquals("es-MX", resolveLanguageTag("es_MX", null))
        assertEquals("pt-BR", resolveLanguageTag("und", null))
        assertEquals("pt-BR", resolveLanguageTag("  ", "und"))
    }
}
