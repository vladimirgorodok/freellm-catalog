package co.freellm.freeaikeys.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Util {

    fun copyToClipboard(context: Context, label: String, text: String) {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText(label, text))
        }
    }

    fun openUrl(context: Context, url: String) {
        if (url.isBlank()) return
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    fun shareText(context: Context, text: String, subject: String = "Free AI Keys") {
        runCatching {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(intent, "Поделиться").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun shareFile(context: Context, file: File, mime: String = "application/json") {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Экспорт").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun installApk(context: Context, apk: File) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun formatContext(tokens: Long?): String {
        if (tokens == null || tokens <= 0) return "—"
        return when {
            tokens >= 1_000_000 -> String.format(Locale.US, "%.0fM", tokens / 1_000_000.0)
            tokens >= 1_000 -> String.format(Locale.US, "%.0fK", tokens / 1_000.0)
            else -> tokens.toString()
        }
    }

    fun formatDate(epochMs: Long): String {
        if (epochMs <= 0) return ""
        val fmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        return fmt.format(Date(epochMs))
    }

    fun formatDateIso(iso: String): String {
        if (iso.isBlank()) return ""
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            val d = parser.parse(iso) ?: Date()
            SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(d)
        }.getOrDefault(iso)
    }

    fun buildOpenAiSnippet(name: String, baseUrl: String, key: String?, model: String?): String {
        val b = StringBuilder()
        b.append("# ").append(name).append('\n')
        b.append("base_url: ").append(baseUrl).append('\n')
        b.append("api_key: ").append(key ?: "<ваш ключ>").append('\n')
        if (!model.isNullOrBlank()) b.append("model: ").append(model).append('\n')
        b.append("\n# OpenAI-совместимые переменные:\n")
        b.append("OPENAI_BASE_URL=").append(baseUrl).append('\n')
        b.append("OPENAI_API_KEY=").append(key ?: "<ваш ключ>").append('\n')
        if (!model.isNullOrBlank()) b.append("OPENAI_MODEL=").append(model).append('\n')
        return b.toString()
    }
}
