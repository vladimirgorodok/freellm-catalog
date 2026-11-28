package co.freellm.freeaikeys.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Downloads the catalog (providers / models / announcements) from the project's
 * GitHub repository and caches it in the app's private files directory. This lets
 * new providers and limits arrive without shipping a new APK.
 */
class RemoteCatalog(private val context: Context, private val baseUrl: String) {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val dir = File(context.filesDir, "catalog")

    val fileNames = listOf("providers.json", "models.json", "announcements.json")

    fun cachedFile(name: String): File = File(dir, name)

    fun hasCache(): Boolean = fileNames.all { cachedFile(it).let { f -> f.exists() && f.length() > 2 } }

    fun clearCache() {
        runCatching { dir.deleteRecursively() }
    }

    /**
     * Fetches the manifest and, when it advertises a newer version, downloads and
     * validates the three data files. Returns the effective catalog version.
     */
    suspend fun refresh(currentVersion: Int): Int = withContext(Dispatchers.IO) {
        val manifestText = fetch("$baseUrl/manifest.json")
        val version = runCatching {
            json.parseToJsonElement(manifestText).jsonObject["version"]?.jsonPrimitive?.intOrNull
        }.getOrNull() ?: 0

        if (version <= currentVersion && hasCache()) return@withContext currentVersion

        val downloaded = fileNames.associateWith { fetch("$baseUrl/$it") }
        downloaded.forEach { (name, text) ->
            val arr = json.parseToJsonElement(text)
            require(arr is JsonArray && arr.size > 0) { "Некорректный файл $name" }
        }
        dir.mkdirs()
        downloaded.forEach { (name, text) -> cachedFile(name).writeText(text) }
        version
    }

    private fun fetch(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("User-Agent", "FreeAIKeys-Android")
            setRequestProperty("Accept", "application/json")
            connectTimeout = 15000
            readTimeout = 30000
            instanceFollowRedirects = true
        }
        try {
            if (conn.responseCode !in 200..299) error("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            runCatching { conn.disconnect() }
        }
    }
}
