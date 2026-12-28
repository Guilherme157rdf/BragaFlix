package com.ivor.openstream.data.cache

import com.ivor.openstream.data.remote.model.AnimeDto
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@kotlinx.serialization.Serializable
data class CachedCatalog(val savedAt: Long, val items: List<AnimeDto>)

/** Home, service and genre catalogs held in memory between refreshes. */
@Singleton
class CatalogMemoryCache @Inject constructor() {
    private val entries = ConcurrentHashMap<String, CachedCatalog>()

    fun get(key: String): CachedCatalog? = entries[key]

    fun put(key: String, value: CachedCatalog) {
        entries[key] = value
    }

    fun clear() = entries.clear()
}
