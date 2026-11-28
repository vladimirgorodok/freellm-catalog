package co.freellm.freeaikeys.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import co.freellm.freeaikeys.AppViewModel
import co.freellm.freeaikeys.data.Provider
import co.freellm.freeaikeys.ui.CopyField
import co.freellm.freeaikeys.ui.DetailScaffold
import co.freellm.freeaikeys.ui.EmptyState
import co.freellm.freeaikeys.ui.ProviderAvatar
import co.freellm.freeaikeys.ui.SectionTitle
import co.freellm.freeaikeys.ui.Tag
import co.freellm.freeaikeys.ui.Util
import co.freellm.freeaikeys.ui.KeyDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderDetailScreen(
    vm: AppViewModel,
    providerId: String,
    onBack: () -> Unit,
    onOpenModel: (String, String) -> Unit,
    onOpenLimits: () -> Unit,
) {
    val context = LocalContext.current
    val providers by vm.providers.collectAsState()
    val keys by vm.keys.collectAsState()
    val allModels by vm.models.collectAsState()
    val announcements by vm.announcements.collectAsState()
    val provider: Provider? = providers.firstOrNull { it.id == providerId }
    val models = remember(providerId, allModels) { allModels.filter { it.platform == providerId } }
    val savedKey = keys.firstOrNull { it.providerId == providerId }
    var showKeyDialog by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }

    if (provider == null) {
        EmptyState("🔍", "Провайдер не найден", "Возможно, каталог обновился.")
        return
    }

    val relatedNotes = remember(providerId, announcements) {
        announcements.filter {
            it.body.contains(provider.name, true) ||
                    it.body.contains("'${provider.id}'", true) ||
                    it.title.contains(provider.name, true)
        }.take(6)
    }

    DetailScaffold(
        title = provider.name,
        onBack = onBack,
        actions = {
            if (provider.keyUrl.isNotBlank()) {
                IconButton(onClick = { Util.openUrl(context, provider.keyUrl) }) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Получить ключ")
                }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ProviderAvatar(provider, size = 60.dp)
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    provider.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    when (provider.category) {
                                        "gateway" -> Tag("шлюз")
                                        "search" -> Tag("поиск", MaterialTheme.colorScheme.secondary)
                                        "media" -> Tag("медиа", MaterialTheme.colorScheme.tertiary)
                                        "embed" -> Tag("эмбеддинги", MaterialTheme.colorScheme.secondary)
                                        else -> Tag("чат")
                                    }
                                    if (provider.keyless) Tag("без ключа", MaterialTheme.colorScheme.tertiary)
                                    Tag("${models.size} моделей", MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (provider.description.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                provider.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                SectionTitle("Подключение")
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        CopyField(
                            label = "Base URL",
                            value = provider.baseUrl.ifBlank { "—" },
                            onCopy = {
                                Util.copyToClipboard(context, "Base URL", provider.baseUrl)
                                vm.emit("Base URL скопирован")
                            },
                            copied = false,
                        )
                        CopyField(
                            label = "API-ключ",
                            value = savedKey?.value ?: (if (provider.keyless) "(не требуется)" else "(добавьте ключ ниже)"),
                            onCopy = {
                                savedKey?.let {
                                    Util.copyToClipboard(context, "API-ключ", it.value)
                                    vm.emit("Ключ скопирован")
                                }
                            },
                            copied = false,
                        )
                        if (models.isNotEmpty()) {
                            CopyField(
                                label = "Модель (пример)",
                                value = models.first().modelId,
                                onCopy = {
                                    Util.copyToClipboard(context, "ID модели", models.first().modelId)
                                    vm.emit("ID модели скопирован")
                                },
                                copied = false,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (provider.keyUrl.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { Util.openUrl(context, provider.keyUrl) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Получить ключ")
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    Util.copyToClipboard(context, "конфигурация", buildConfigSnippet(provider, savedKey?.value, models.firstOrNull()?.modelId))
                                    vm.emit("Конфиг скопирован")
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Скопировать конфиг")
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            item {
                SectionTitle("Мой ключ")
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp)) {
                        if (savedKey != null) {
                            Text(
                                if (showKey) savedKey.value else mask(savedKey.value),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            if (savedKey.label.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    savedKey.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Скрыть" else "Показать") }
                                TextButton(onClick = {
                                    Util.copyToClipboard(context, "API-ключ", savedKey.value)
                                    vm.emit("Ключ скопирован")
                                }) { Text("Копировать") }
                                TextButton(onClick = { showKeyDialog = true }) {
                                    Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Изменить")
                                }
                                TextButton(onClick = {
                                    vm.deleteKeyForProvider(providerId)
                                    vm.emit("Ключ удалён")
                                }) {
                                    Icon(Icons.Rounded.Delete, null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                    Spacer(Modifier.width(4.dp)); Text("Удалить", color = MaterialTheme.colorScheme.error)
                                }
                            }
                        } else {
                            Text(
                                "Ключ ещё не сохранён. Он будет храниться только на этом устройстве в зашифрованном виде.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = { showKeyDialog = true }) {
                                Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Добавить ключ")
                            }
                        }
                    }
                }
            }

            if (models.isNotEmpty()) {
                item { SectionTitle("Модели (${models.size})") }
                items(models, key = { it.modelId }) { m ->
                    Card(
                        onClick = { onOpenModel(m.platform, m.modelId) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    m.displayName.ifBlank { m.modelId },
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    m.modelId,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!m.monthlyTokenBudget.isNullOrBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        m.monthlyTokenBudget,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (m.supportsVision == true) Tag("зрение", MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.width(4.dp))
                            if (m.supportsTools == true) Tag("инструм", MaterialTheme.colorScheme.tertiary)
                        }
                    }
                }
            }

            if (relatedNotes.isNotEmpty()) {
                item {
                    SectionTitle("Лимиты и условия")
                    Column {
                        relatedNotes.forEach { note ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Tag(
                                            if (note.severity == "warning") "внимание" else "инфо",
                                            if (note.severity == "warning") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(note.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        note.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 6,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        TextButton(onClick = onOpenLimits) { Text("Все лимиты и объявления →") }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showKeyDialog) {
        KeyDialog(
            provider = provider,
            existing = savedKey,
            onDismiss = { showKeyDialog = false },
            onSave = { value, label ->
                if (savedKey == null) vm.addKey(providerId, value, label)
                else vm.updateKey(savedKey.id, value, label)
                showKeyDialog = false
                vm.emit("Ключ сохранён")
            },
        )
    }
}

private fun mask(value: String): String {
    if (value.length <= 8) return "•".repeat(value.length.coerceAtLeast(4))
    return value.take(4) + "•".repeat(8) + value.takeLast(4)
}

private fun buildConfigSnippet(provider: Provider, key: String?, model: String?): String {
    val b = StringBuilder()
    b.append("# ${provider.name}\n")
    b.append("base_url: ${provider.baseUrl}\n")
    b.append("api_key: ${key ?: "<ваш ключ>"}\n")
    if (model != null) b.append("model: $model\n")
    b.append("\n# OpenAI-совместимо:\n")
    b.append("OPENAI_BASE_URL=${provider.baseUrl}\n")
    b.append("OPENAI_API_KEY=${key ?: "<ваш ключ>"}\n")
    if (model != null) b.append("OPENAI_MODEL=$model\n")
    return b.toString()
}
