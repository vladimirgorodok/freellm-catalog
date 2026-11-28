package co.freellm.freeaikeys.data

import android.content.Context
import kotlinx.serialization.json.Json

class CatalogRepository(private val context: Context) {

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
        prettyPrint = true
    }

    private fun readAsset(name: String): String =
        context.assets.open(name).bufferedReader().use { it.readText() }

    val providers: List<Provider> by lazy {
        runCatching { json.decodeFromString<List<Provider>>(readAsset("catalog/providers.json")) }
            .getOrDefault(emptyList())
    }

    val models: List<ModelInfo> by lazy {
        runCatching { json.decodeFromString<List<ModelInfo>>(readAsset("catalog/models.json")) }
            .getOrDefault(emptyList())
    }

    val announcements: List<Announcement> by lazy {
        runCatching { json.decodeFromString<List<Announcement>>(readAsset("catalog/announcements.json")) }
            .getOrDefault(emptyList())
    }
}
