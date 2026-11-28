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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import co.freellm.freeaikeys.AppViewModel
import co.freellm.freeaikeys.data.Provider
import co.freellm.freeaikeys.data.SavedKey
import co.freellm.freeaikeys.ui.EmptyState
import co.freellm.freeaikeys.ui.KeyDialog
import co.freellm.freeaikeys.ui.ProviderAvatar
import co.freellm.freeaikeys.ui.ProviderPickerDialog
import co.freellm.freeaikeys.ui.SectionTitle
import co.freellm.freeaikeys.ui.Tag
import co.freellm.freeaikeys.ui.Util

@Composable
fun KeysScreen(vm: AppViewModel, onOpenProvider: (String) -> Unit) {
    val context = LocalContext.current
    val keys by vm.keys.collectAsState()
    val providers by vm.providers.collectAsState()
    val providerMap = remember(providers) { providers.associateBy { it.id } }

    var query by remember { mutableStateOf("") }
    var pickProvider by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Pair<Provider, SavedKey>?>(null) }
    var adding by remember { mutableStateOf<Provider?>(null) }

    val filtered = keys
        .filter { k ->
            query.isBlank() ||
                    (providerMap[k.providerId]?.name?.contains(query, true) == true) ||
                    k.label.contains(query, true) ||
                    k.value.contains(query, true)
        }
        .sortedBy { providerMap[it.providerId]?.name?.lowercase() ?: it.providerId }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { pickProvider = true },
                icon = { Icon(Icons.Rounded.Add, null) },
                text = { Text("Добавить ключ") },
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                placeholder = { Text("Поиск по ключам…") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Clear, null) }
                },
                singleLine = true,
            )

            val keylessProviders = remember(providers) {
                providers.filter { it.keyless }.sortedBy { it.name.lowercase() }
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (keys.isEmpty()) {
                    item {
                        EmptyState(
                            "🔑",
                            "Пока нет ключей",
                            "Добавьте ключ провайдера — он сохранится только на этом устройстве в зашифрованном виде.",
                        )
                    }
                } else {
                    item {
                        Text(
                            "${filtered.size} ключей",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                    items(filtered, key = { it.id }) { key ->
                        val provider = providerMap[key.providerId]
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Column(Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (provider != null) {
                                        ProviderAvatar(provider, size = 40.dp)
                                        Spacer(Modifier.width(12.dp))
                                    } else {
                                        Icon(Icons.Rounded.Key, null, Modifier.width(28.dp))
                                        Spacer(Modifier.width(12.dp))
                                    }
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            provider?.name ?: key.providerId,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            maskKey(key.value),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (key.label.isNotBlank()) {
                                            Text(
                                                key.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(onClick = {
                                        Util.copyToClipboard(context, "API-ключ", key.value)
                                        vm.emit("Ключ скопирован")
                                    }) { Icon(Icons.Rounded.ContentCopy, "Копировать", Modifier.height(20.dp)) }
                                    if (provider != null) {
                                        IconButton(onClick = { editing = provider to key }) {
                                            Icon(Icons.Rounded.Edit, "Изменить", Modifier.height(20.dp))
                                        }
                                    }
                                    IconButton(onClick = {
                                        vm.deleteKey(key.id)
                                        vm.emit("Ключ удалён")
                                    }) {
                                        Icon(Icons.Rounded.Delete, "Удалить", Modifier.height(20.dp), tint = MaterialTheme.colorScheme.error)
                                    }
                                    Spacer(Modifier.weight(1f))
                                    if (provider != null) {
                                        IconButton(onClick = { onOpenProvider(provider.id) }) {
                                            Icon(Icons.Rounded.Key, "Открыть провайдера", Modifier.height(20.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (keylessProviders.isNotEmpty()) {
                    item {
                        SectionTitle("Всегда доступно (ключ не нужен)")
                    }
                    items(keylessProviders, key = { "keyless-" + it.id }) { p ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ProviderAvatar(p, size = 40.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        p.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Tag("Анонимный бесплатный тариф", MaterialTheme.colorScheme.tertiary)
                                }
                                IconButton(onClick = { onOpenProvider(p.id) }) {
                                    Icon(Icons.Rounded.ChevronRight, "Открыть провайдера", Modifier.height(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pickProvider) {
        ProviderPickerDialog(
            providers = providers,
            onDismiss = { pickProvider = false },
            onPick = { p ->
                pickProvider = false
                adding = p
            },
        )
    }
    adding?.let { p ->
        KeyDialog(
            provider = p,
            onDismiss = { adding = null },
            onSave = { value, label ->
                vm.addKey(p.id, value, label)
                adding = null
                vm.emit("Ключ сохранён")
            },
        )
    }
    editing?.let { (p, k) ->
        KeyDialog(
            provider = p,
            existing = k,
            onDismiss = { editing = null },
            onSave = { value, label ->
                vm.updateKey(k.id, value, label)
                editing = null
                vm.emit("Ключ обновлён")
            },
        )
    }
}

private fun maskKey(value: String): String {
    if (value.length <= 10) return "•".repeat(value.length.coerceAtLeast(4))
    return value.take(6) + "•".repeat(6) + value.takeLast(4)
}
