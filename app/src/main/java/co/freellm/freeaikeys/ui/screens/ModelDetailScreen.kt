package co.freellm.freeaikeys.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import co.freellm.freeaikeys.AppViewModel
import co.freellm.freeaikeys.ui.CopyField
import co.freellm.freeaikeys.ui.DetailScaffold
import co.freellm.freeaikeys.ui.EmptyState
import co.freellm.freeaikeys.ui.InfoRow
import co.freellm.freeaikeys.ui.ProviderAvatar
import co.freellm.freeaikeys.ui.SectionTitle
import co.freellm.freeaikeys.ui.Tag
import co.freellm.freeaikeys.ui.Util

@Composable
fun ModelDetailScreen(
    vm: AppViewModel,
    platform: String,
    modelId: String,
    onBack: () -> Unit,
    onOpenProvider: (String) -> Unit,
) {
    val context = LocalContext.current
    val providers by vm.providers.collectAsState()
    val keys by vm.keys.collectAsState()
    val allModels by vm.models.collectAsState()
    val announcements by vm.announcements.collectAsState()
    val provider = providers.firstOrNull { it.id == platform }
    val model = remember(platform, modelId, allModels) { allModels.firstOrNull { it.platform == platform && it.modelId == modelId } }
    val savedKey = keys.firstOrNull { it.providerId == platform }

    if (model == null) {
        EmptyState("🔍", "Модель не найдена", "Возможно, каталог обновился.")
        return
    }

    val notes = remember(platform, announcements) {
        announcements.filter { it.body.contains(modelId, true) || it.body.contains(platform, true) }.take(4)
    }

    DetailScaffold(title = model.displayName.ifBlank { model.modelId }, onBack = onBack) { padding ->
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
                            if (provider != null) {
                                ProviderAvatar(provider, size = 52.dp)
                                Spacer(Modifier.width(12.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    model.displayName.ifBlank { model.modelId },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    provider?.name ?: platform,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            model.sizeLabel?.let { if (it.isNotBlank()) Tag(it) }
                            Tag("контекст ${Util.formatContext(model.contextWindow)}", MaterialTheme.colorScheme.onSurfaceVariant)
                            if (model.supportsVision == true) Tag("Зрение", MaterialTheme.colorScheme.secondary)
                            if (model.supportsTools == true) Tag("Инструменты", MaterialTheme.colorScheme.tertiary)
                            when (model.kind) {
                                "audio" -> Tag("Аудио", MaterialTheme.colorScheme.tertiary)
                                "image" -> Tag("Изображение", MaterialTheme.colorScheme.tertiary)
                                "video" -> Tag("Видео", MaterialTheme.colorScheme.tertiary)
                                "embedding" -> Tag("Эмбеддинг", MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }

            item {
                SectionTitle("Параметры")
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        InfoRow("ID модели", model.modelId)
                        InfoRow("Тип", when (model.kind) {
                            "audio" -> "Аудио"
                            "image" -> "Изображение"
                            "video" -> "Видео"
                            "embedding" -> "Эмбеддинг"
                            "gateway" -> "Шлюз"
                            "safety" -> "Безопасность"
                            else -> "Чат"
                        })
                        InfoRow("Провайдер", provider?.name ?: platform)
                        InfoRow("Контекст", Util.formatContext(model.contextWindow))
                        InfoRow("Квота", model.monthlyTokenBudget ?: "—")
                        InfoRow("Класс", model.sizeLabel ?: "—")
                        InfoRow("Рейтинг", model.intelligenceRank?.let { "#$it" } ?: "—")
                        InfoRow("Скорость", model.speedRank?.let { "#$it" } ?: "—")
                        if (!model.quirks.isNullOrBlank()) InfoRow("Особенности", model.quirks!!)
                    }
                }
            }

            item {
                SectionTitle("Для вставки в другое приложение")
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        CopyField(
                            label = "Base URL",
                            value = provider?.baseUrl ?: "",
                            onCopy = {
                                Util.copyToClipboard(context, "Base URL", provider?.baseUrl ?: "")
                                vm.emit("Base URL скопирован")
                            },
                            copied = false,
                        )
                        CopyField(
                            label = "API-ключ",
                            value = savedKey?.value ?: "(добавьте ключ у провайдера)",
                            onCopy = {
                                savedKey?.let {
                                    Util.copyToClipboard(context, "API-ключ", it.value)
                                    vm.emit("Ключ скопирован")
                                }
                            },
                            copied = false,
                        )
                        CopyField(
                            label = "ID модели",
                            value = model.modelId,
                            onCopy = {
                                Util.copyToClipboard(context, "ID модели", model.modelId)
                                vm.emit("ID модели скопирован")
                            },
                            copied = false,
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = {
                                    Util.copyToClipboard(
                                        context, "конфигурация",
                                        Util.buildOpenAiSnippet(provider?.name ?: platform, provider?.baseUrl ?: "", savedKey?.value, model.modelId),
                                    )
                                    vm.emit("Конфиг скопирован")
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Копировать конфиг")
                            }
                            if (provider != null) {
                                OutlinedButton(onClick = { onOpenProvider(provider.id) }) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Провайдер")
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            if (notes.isNotEmpty()) {
                item {
                    SectionTitle("Лимиты и условия")
                    Column {
                        notes.forEach { note ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(note.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                    Spacer(Modifier.height(4.dp))
                                    Text(note.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
