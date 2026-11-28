package co.freellm.freeaikeys.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.freellm.freeaikeys.AppViewModel
import co.freellm.freeaikeys.ImportAction
import co.freellm.freeaikeys.ImportRow
import co.freellm.freeaikeys.ImportStatus
import co.freellm.freeaikeys.ui.Tag
import co.freellm.freeaikeys.ui.Util
import java.io.File

@Composable
fun TransferScreen(vm: AppViewModel) {
    var tab by remember { mutableStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Экспорт") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Импорт") })
        }
        if (tab == 0) ExportTab(vm) else ImportTab(vm)
    }
}

// ---------------------------------------------------------------- export

@Composable
private fun ExportTab(vm: AppViewModel) {
    val context = LocalContext.current
    val keys by vm.keys.collectAsState()
    val providers by vm.providers.collectAsState()
    val providerMap = remember(providers) { providers.associateBy { it.id } }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var includeProviders by remember { mutableStateOf(false) }
    var includeKeyless by remember { mutableStateOf(false) }
    val keylessCount = providers.count { it.keyless }

    LaunchedEffect(keys) {
        selected = selected.intersect(keys.map { it.id }.toSet()).ifEmpty { keys.map { it.id }.toSet() }
    }

    val json = remember(selected, includeProviders, includeKeyless, keys) {
        vm.buildExport(selected, includeProviders, includeKeyless)
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Выбрано ${selected.size} из ${keys.size}",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { selected = keys.map { it.id }.toSet() }) { Text("Все") }
            TextButton(onClick = { selected = emptySet() }) { Text("Ничего") }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Включить пользовательских провайдеров", modifier = Modifier.weight(1f))
            Switch(checked = includeProviders, onCheckedChange = { includeProviders = it })
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Включить провайдеров без ключа ($keylessCount)", modifier = Modifier.weight(1f))
            Switch(checked = includeKeyless, onCheckedChange = { includeKeyless = it })
        }
        if (keys.isEmpty()) {
            Text(
                "Ключей пока нет — можно экспортировать провайдеров без ключа.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
        LazyColumn(
            Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(keys, key = { it.id }) { key ->
                val provider = providerMap[key.providerId]
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = key.id in selected,
                            onCheckedChange = { checked ->
                                selected = if (checked) selected + key.id else selected - key.id
                            },
                        )
                        Column(Modifier.weight(1f)) {
                            Text(provider?.name ?: key.providerId, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (key.label.isNotBlank()) key.label else provider?.id ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        Column(Modifier.padding(16.dp)) {
            Text(
                "Предпросмотр (${json.length} символов)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 140.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                    .padding(10.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(json, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        Util.copyToClipboard(context, "резервная копия", json)
                        vm.emit("JSON скопирован в буфер")
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.ContentCopy, null, Modifier.height(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Копировать")
                }
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val dir = File(context.filesDir, "exports").apply { mkdirs() }
                            val f = File(dir, "free-ai-keys-backup.json")
                            f.writeText(json)
                            Util.shareFile(context, f)
                        }
                        vm.emit("Файл экспортирован")
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.Share, null, Modifier.height(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Файл")
                }
            }
        }
    }
}

// ---------------------------------------------------------------- import

@Composable
private fun ImportTab(vm: AppViewModel) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    var rows by remember { mutableStateOf<List<ImportRow>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()?.let { content ->
                text = content
                val parsed = vm.parseBackup(content)
                if (parsed == null) {
                    error = "Файл не распознан как резервная копия Free AI Keys"
                    rows = null
                } else {
                    error = null
                    rows = vm.analyseImport(parsed)
                }
            }
        }
    }

    fun parseText() {
        val parsed = vm.parseBackup(text)
        if (parsed == null) {
            error = "Не удалось разобрать данные. Проверьте формат JSON."
            rows = null
        } else {
            error = null
            rows = vm.analyseImport(parsed)
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            "Вставьте JSON резервной копии или откройте файл.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 100.dp, max = 200.dp),
            placeholder = { Text("{ \"app\": \"free-ai-keys\", \"keys\": [ … ] }") },
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val clip = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    val s = clip.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                    if (s != null) { text = s; parseText() }
                },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.ContentPaste, null, Modifier.height(18.dp)); Spacer(Modifier.width(6.dp)); Text("Вставить")
            }
            OutlinedButton(
                onClick = { fileLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Rounded.FileOpen, null, Modifier.height(18.dp)); Spacer(Modifier.width(6.dp)); Text("Открыть")
            }
            Button(onClick = { parseText() }, modifier = Modifier.weight(1f)) { Text("Разобрать") }
        }

        error?.let {
            Spacer(Modifier.height(10.dp))
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                Text(it, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }

        rows?.let { list ->
            Spacer(Modifier.height(12.dp))
            val newCount = list.count { it.status == ImportStatus.NEW }
            val conflict = list.count { it.status == ImportStatus.CONFLICT }
            val dup = list.count { it.status == ImportStatus.DUPLICATE }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Найдено: ${list.size}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Tag("новые $newCount", MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(6.dp))
                Tag("конфликты $conflict", MaterialTheme.colorScheme.tertiary)
                Spacer(Modifier.width(6.dp))
                Tag("дубли $dup", MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { rows = list.map { it.copy(selected = true) } }) { Text("Выбрать всё") }
                TextButton(onClick = { rows = list.map { it.copy(selected = false) } }) { Text("Снять всё") }
                TextButton(onClick = { rows = list.map { if (it.status == ImportStatus.DUPLICATE) it.copy(selected = false) else it.copy(selected = true) } }) { Text("Только новые") }
            }
            LazyColumn(
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(list, key = { it.key.id }) { row ->
                    ImportRowCard(row) { updated ->
                        rows = list.map { if (it.key.id == row.key.id) updated else it }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    val chosen = rows ?: emptyList()
                    vm.applyImport(chosen)
                    val applied = chosen.count { it.selected && it.action != ImportAction.SKIP }
                    rows = null
                    text = ""
                    vm.emit("Импортировано ключей: $applied")
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = list.any { it.selected && it.action != ImportAction.SKIP },
            ) { Text("Применить выбранное") }
        }
    }
}

@Composable
private fun ImportRowCard(row: ImportRow, onChange: (ImportRow) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = row.selected, onCheckedChange = { onChange(row.copy(selected = it)) })
                Column(Modifier.weight(1f)) {
                    Text(row.providerName, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        row.key.label.ifBlank { maskKeyPublic(row.key.value) },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                when (row.status) {
                    ImportStatus.NEW -> Tag("новый", MaterialTheme.colorScheme.primary)
                    ImportStatus.CONFLICT -> Tag("конфликт", MaterialTheme.colorScheme.tertiary)
                    ImportStatus.DUPLICATE -> Tag("дубликат", MaterialTheme.colorScheme.error)
                }
            }
            if (row.status != ImportStatus.NEW) {
                Row(
                    Modifier.padding(start = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = row.action == ImportAction.ADD,
                        onClick = { onChange(row.copy(action = ImportAction.ADD)) },
                        label = { Text(if (row.status == ImportStatus.DUPLICATE) "Добавить копию" else "Добавить") },
                    )
                    FilterChip(
                        selected = row.action == ImportAction.REPLACE,
                        onClick = { onChange(row.copy(action = ImportAction.REPLACE, selected = true)) },
                        label = { Text("Заменить существующий") },
                    )
                }
            }
        }
    }
}

private fun maskKeyPublic(value: String): String {
    if (value.length <= 10) return "•".repeat(value.length.coerceAtLeast(4))
    return value.take(6) + "•".repeat(6) + value.takeLast(4)
}
