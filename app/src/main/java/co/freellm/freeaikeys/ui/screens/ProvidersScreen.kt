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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import co.freellm.freeaikeys.AppViewModel
import co.freellm.freeaikeys.data.Provider
import co.freellm.freeaikeys.ui.ProviderAvatar
import co.freellm.freeaikeys.ui.Tag

private val filters = listOf(
    "all" to "Все",
    "chat" to "Чат",
    "gateway" to "Шлюзы",
    "search" to "Поиск",
    "media" to "Медиа",
    "embed" to "Эмбеддинги",
    "keyless" to "Без ключа",
    "saved" to "С ключом",
)

@Composable
fun ProvidersScreen(vm: AppViewModel, onOpenProvider: (String) -> Unit) {
    val providers by vm.providers.collectAsState()
    val keys by vm.keys.collectAsState()
    val query by vm.providersQuery.collectAsState()
    val filter by vm.providersFilter.collectAsState()

    val keyProviderIds = keys.map { it.providerId }.toSet()
    val filtered = providers.filter { p ->
        val q = query.trim().lowercase()
        val matchesQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.description.lowercase().contains(q) ||
                p.baseUrl.lowercase().contains(q) ||
                p.id.contains(q)
        val matchesFilter = when (filter) {
            "chat" -> p.category == "chat"
            "gateway" -> p.category == "gateway"
            "search" -> p.category == "search"
            "media" -> p.category == "media"
            "embed" -> p.category == "embed"
            "keyless" -> p.keyless
            "saved" -> p.id in keyProviderIds
            else -> true
        }
        matchesQuery && matchesFilter
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = vm::setProvidersQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            placeholder = { Text("Поиск провайдера, URL, модели…") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { vm.setProvidersQuery("") }) { Icon(Icons.Rounded.Clear, null) }
            },
            singleLine = true,
        )
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            filters.forEach { (id, label) ->
                FilterChip(selected = filter == id, onClick = { vm.setProvidersFilter(id) }, label = { Text(label) })
            }
        }
        Text(
            text = "${filtered.size} из ${providers.size} провайдеров",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 4.dp),
        )
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filtered, key = { it.id }) { provider ->
                ProviderCard(provider, hasKey = provider.id in keyProviderIds) { onOpenProvider(provider.id) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProviderCard(provider: Provider, hasKey: Boolean, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProviderAvatar(provider, size = 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        provider.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (hasKey) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "Ключ сохранён",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.height(16.dp),
                        )
                    }
                }
                if (provider.description.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        provider.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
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
                }
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
