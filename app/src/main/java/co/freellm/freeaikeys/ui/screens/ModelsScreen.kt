package co.freellm.freeaikeys.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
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
import co.freellm.freeaikeys.ui.ProviderAvatar
import co.freellm.freeaikeys.ui.Tag
import co.freellm.freeaikeys.ui.Util

private val modelFilters = listOf(
    "all" to "Все",
    "vision" to "Зрение",
    "tools" to "Инструменты",
    "audio" to "Аудио",
    "image" to "Изображения",
    "video" to "Видео",
    "embed" to "Эмбеддинги",
    "big" to "Большой контекст",
    "free" to "С квотой",
)

private val sorts = listOf(
    "rank" to "По рейтингу",
    "name" to "По имени",
    "context" to "По контексту",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelsScreen(
    vm: AppViewModel,
    onOpenModel: (String, String) -> Unit,
    onOpenProvider: (String) -> Unit,
) {
    val providers by vm.providers.collectAsState()
    val models by vm.models.collectAsState()
    val providerMap = remember(providers) { providers.associateBy { it.id } }
    val query by vm.modelsQuery.collectAsState()
    val filter by vm.modelsFilter.collectAsState()
    val sort by vm.modelsSort.collectAsState()
    val filtered = remember(query, filter, sort, providers, models) {
        val q = query.trim().lowercase()
        models.asSequence().filter { m ->
            val matchesQuery = q.isEmpty() ||
                    m.modelId.lowercase().contains(q) ||
                    m.displayName.lowercase().contains(q) ||
                    (providerMap[m.platform]?.name?.lowercase()?.contains(q) == true)
            val matchesFilter = when (filter) {
                "vision" -> m.supportsVision == true
                "tools" -> m.supportsTools == true
                "audio" -> m.kind == "audio"
                "image" -> m.kind == "image"
                "video" -> m.kind == "video"
                "embed" -> m.kind == "embedding"
                "big" -> (m.contextWindow ?: 0) >= 128_000
                "free" -> !m.monthlyTokenBudget.isNullOrBlank()
                else -> true
            }
            matchesQuery && matchesFilter
        }.let { seq ->
            when (sort) {
                "name" -> seq.sortedBy { it.displayName.lowercase() }
                "context" -> seq.sortedByDescending { it.contextWindow ?: 0 }
                else -> seq.sortedBy { it.intelligenceRank ?: 9999 }
            }
        }.toList()
    }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = vm::setModelsQuery,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            placeholder = { Text("Поиск модели или провайдера…") },
            leadingIcon = { Icon(Icons.Rounded.Search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) IconButton(onClick = { vm.setModelsQuery("") }) { Icon(Icons.Rounded.Clear, null) }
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
            modelFilters.forEach { (id, label) ->
                FilterChip(selected = filter == id, onClick = { vm.setModelsFilter(id) }, label = { Text(label) })
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            sorts.forEach { (id, label) ->
                FilterChip(selected = sort == id, onClick = { vm.setModelsSort(id) }, label = { Text(label) })
            }
        }
        Text(
            text = "${filtered.size} моделей",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, top = 10.dp, bottom = 4.dp),
        )
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filtered, key = { it.platform + "/" + it.modelId }) { m ->
                val provider = providerMap[m.platform]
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
                        if (provider != null) {
                            ProviderAvatar(provider, size = 38.dp)
                            Spacer(Modifier.width(12.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                m.displayName.ifBlank { m.modelId },
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "${provider?.name ?: m.platform} · ${m.modelId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Tag("контекст ${Util.formatContext(m.contextWindow)}", MaterialTheme.colorScheme.onSurfaceVariant)
                                if (m.supportsVision == true) Tag("зрение", MaterialTheme.colorScheme.secondary)
                                if (m.supportsTools == true) Tag("инструм", MaterialTheme.colorScheme.tertiary)
                                if (m.kind == "audio") Tag("аудио", MaterialTheme.colorScheme.tertiary)
                                if (m.kind == "image") Tag("изобр", MaterialTheme.colorScheme.tertiary)
                                if (m.kind == "video") Tag("видео", MaterialTheme.colorScheme.tertiary)
                                if (m.kind == "embedding") Tag("эмбед", MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            }
        }
    }
}
