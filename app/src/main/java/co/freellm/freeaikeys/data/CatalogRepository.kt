package co.freellm.freeaikeys.data

import android.content.Context
import co.freellm.freeaikeys.BuildConfig
import kotlinx.serialization.json.Json

class CatalogRepository(private val context: Context) {

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        prettyPrint = true
    }

    val remote = RemoteCatalog(context, BuildConfig.CATALOG_BASE_URL)

    /** Reads a catalog file from the downloaded cache when present, otherwise from the bundled assets. */
    private fun read(name: String): String {
        val cached = remote.cachedFile(name)
        if (cached.exists()) {
            val text = runCatching { cached.readText() }.getOrNull()
            if (!text.isNullOrBlank()) return text
        }
        return context.assets.open("catalog/$name").bufferedReader().use { it.readText() }
    }

    fun loadProviders(): List<Provider> =
        runCatching { json.decodeFromString<List<Provider>>(read("providers.json")) }.getOrDefault(emptyList())

    fun loadModels(): List<ModelInfo> =
        runCatching { json.decodeFromString<List<ModelInfo>>(read("models.json")) }.getOrDefault(emptyList())

    fun loadAnnouncements(): List<Announcement> =
        runCatching { json.decodeFromString<List<Announcement>>(read("announcements.json")) }.getOrDefault(emptyList())

    /** True when the catalog is served from the downloaded cache rather than the bundled assets. */
    fun usingCache(): Boolean = remote.hasCache()
}
