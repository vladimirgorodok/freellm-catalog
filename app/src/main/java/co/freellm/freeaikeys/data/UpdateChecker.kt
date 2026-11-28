package co.freellm.freeaikeys.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class UpdateChecker(private val repo: String) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun fetchLatest(): UpdateInfo? = withContext(Dispatchers.IO) {
        val conn = (URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "FreeAIKeys-Android")
            connectTimeout = 15000
            readTimeout = 20000
        }
        try {
            if (conn.responseCode !in 200..299) return@withContext null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val obj = json.parseToJsonElement(text).jsonObject
            val tag = obj["tag_name"]?.jsonPrimitive?.contentOrNull ?: return@withContext null
            val assets = obj["assets"]?.jsonArray ?: JsonArray(emptyList())
            val apk = assets.firstOrNull {
                it.jsonObject["name"]?.jsonPrimitive?.contentOrNull?.endsWith(".apk") == true
            }
            UpdateInfo(
                version = tag.trimStart('v', 'V'),
                notes = obj["body"]?.jsonPrimitive?.contentOrNull ?: "",
                releaseUrl = obj["html_url"]?.jsonPrimitive?.contentOrNull ?: "",
                apkUrl = apk?.jsonObject?.get("browser_download_url")?.jsonPrimitive?.contentOrNull ?: "",
                publishedAt = obj["published_at"]?.jsonPrimitive?.contentOrNull ?: "",
            )
        } catch (t: Throwable) {
            null
        } finally {
            runCatching { conn.disconnect() }
        }
    }

    suspend fun downloadApk(url: String, dest: File, onProgress: (Int) -> Unit): Boolean =
        withContext(Dispatchers.IO) {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", "FreeAIKeys-Android")
                connectTimeout = 15000
                readTimeout = 60000
                instanceFollowRedirects = true
            }
            try {
                if (conn.responseCode !in 200..299) return@withContext false
                val total = conn.contentLengthLong
                dest.parentFile?.mkdirs()
                conn.inputStream.use { input ->
                    dest.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        var read: Int
                        var done = 0L
                        while (input.read(buf).also { read = it } > 0) {
                            out.write(buf, 0, read)
                            done += read
                            if (total > 0) onProgress(((done * 100) / total).toInt())
                        }
                    }
                }
                true
            } catch (t: Throwable) {
                false
            } finally {
                runCatching { conn.disconnect() }
            }
        }

    companion object {
        /** Returns true when [candidate] is strictly newer than [current]. */
        fun isNewer(candidate: String, current: String): Boolean {
            val a = candidate.trim().trimStart('v', 'V').split('.', '-', '+')
            val b = current.trim().trimStart('v', 'V').split('.', '-', '+')
            val n = maxOf(a.size, b.size)
            for (i in 0 until n) {
                val x = a.getOrNull(i)?.toIntOrNull() ?: 0
                val y = b.getOrNull(i)?.toIntOrNull() ?: 0
                if (x != y) return x > y
            }
            return false
        }
    }
}
