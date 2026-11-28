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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import co.freellm.freeaikeys.AppViewModel
import co.freellm.freeaikeys.CatalogState
import co.freellm.freeaikeys.ui.DetailScaffold
import co.freellm.freeaikeys.ui.InfoRow

@Composable
fun SettingsScreen(vm: AppViewModel, onBack: () -> Unit) {
    val themeMode by vm.themeMode.collectAsState()
    val autoCheck by vm.autoCheckUpdates.collectAsState()
    val keys by vm.keys.collectAsState()
    val providers by vm.providers.collectAsState()
    val models by vm.models.collectAsState()
    val catalogState by vm.catalogState.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }

    DetailScaffold(title = "Настройки", onBack = onBack) { padding ->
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
                        Text("Тема", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("system" to "Системная", "light" to "Светлая", "dark" to "Тёмная").forEach { (id, label) ->
                                FilterChip(
                                    selected = themeMode == id,
                                    onClick = { vm.setThemeMode(id) },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Обновления", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Проверять автоматически", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "При запуске, не чаще раза в 12 часов",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(checked = autoCheck, onCheckedChange = { vm.setAutoCheckUpdates(it) })
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Каталог данных", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Провайдеры, модели и лимиты · источник: ${vm.catalogSource}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        when (val s = catalogState) {
                            is CatalogState.Refreshing -> {
                                Text("Обновляем каталог…", style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(Modifier.fillMaxWidth())
                            }
                            is CatalogState.Updated -> Text(
                                "✓ Каталог обновлён: ${s.providers} провайдеров, ${s.models} моделей (v${s.version}).",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            is CatalogState.UpToDate -> Text(
                                "✓ Каталог уже актуален.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            is CatalogState.Failed -> Text(
                                s.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            else -> Text(
                                "Каталог обновляется автоматически раз в сутки.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { vm.refreshCatalog(manual = true) },
                            enabled = catalogState !is CatalogState.Refreshing,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Обновить каталог")
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Данные", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        InfoRow("Провайдеров", providers.size.toString())
                        InfoRow("Моделей", models.size.toString())
                        InfoRow("Сохранённых ключей", keys.size.toString())
                        InfoRow("Хранилище", "Зашифровано (AES-256-GCM)")
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { confirmDelete = true },
                            enabled = keys.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Удалить все ключи", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            item {
                Text(
                    "Ключи никогда не покидают устройство. Экспорт создаётся только по вашему запросу.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Удалить все ключи?") },
            text = { Text("Будет удалено ключей: ${keys.size}. Действие необратимо.") },
            confirmButton = {
                TextButton(onClick = {
                    vm.deleteAllKeys()
                    confirmDelete = false
                    vm.emit("Все ключи удалены")
                }) { Text("Удалить", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Отмена") } },
        )
    }
}
