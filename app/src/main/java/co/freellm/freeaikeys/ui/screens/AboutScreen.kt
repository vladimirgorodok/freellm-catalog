package co.freellm.freeaikeys.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import co.freellm.freeaikeys.AppViewModel
import co.freellm.freeaikeys.BuildConfig
import co.freellm.freeaikeys.UpdateState
import co.freellm.freeaikeys.ui.DetailScaffold
import co.freellm.freeaikeys.ui.Util
import java.io.File

@Composable
fun AboutScreen(vm: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val state by vm.updateState.collectAsState()
    val repoUrl = "https://github.com/${BuildConfig.UPDATE_REPO}"

    DetailScaffold(title = "О приложении", onBack = onBack) { padding ->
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
                        Text("Free AI Keys", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(4.dp))
                        Text("Версия ${BuildConfig.VERSION_NAME} (сборка ${BuildConfig.VERSION_CODE})", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Каталог бесплатных LLM-провайдеров и моделей с описаниями, лимитами и ссылками на получение API-ключей. " +
                                    "Ключи хранятся только на устройстве в зашифрованном виде (Android Keystore, AES-256-GCM).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Обновления", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(10.dp))
                        when (val s = state) {
                            is UpdateState.Idle -> {
                                Text(
                                    "Проверьте наличие новой версии на GitHub.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(10.dp))
                                Button(onClick = { vm.checkForUpdates(manual = true) }) { Text("Проверить обновления") }
                            }
                            is UpdateState.Checking -> {
                                Text("Проверяем…", style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(10.dp))
                                LinearProgressIndicator(Modifier.fillMaxWidth())
                            }
                            is UpdateState.UpToDate -> {
                                Text("✓ У вас последняя версия (${BuildConfig.VERSION_NAME}).", style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(onClick = { vm.checkForUpdates(manual = true) }) { Text("Проверить снова") }
                            }
                            is UpdateState.Available -> {
                                Text("Доступна версия ${s.info.version}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                if (s.info.notes.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        s.info.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .heightIn(max = 200.dp)
                                            .verticalScroll(rememberScrollState()),
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { vm.downloadUpdate(s.info) },
                                        enabled = s.info.apkUrl.isNotBlank(),
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Скачать и установить")
                                    }
                                    OutlinedButton(onClick = { Util.openUrl(context, s.info.releaseUrl.ifBlank { repoUrl }) }) {
                                        Text("Страница релиза")
                                    }
                                }
                            }
                            is UpdateState.Downloading -> {
                                Text("Скачивание… ${s.progress}%", style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { s.progress / 100f },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            is UpdateState.ReadyToInstall -> {
                                Text("Загрузка завершена. Нажмите, чтобы установить.", style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { Util.installApk(context, File(s.file)) }) { Text("Установить") }
                                    OutlinedButton(onClick = { vm.resetUpdateState() }) { Text("Позже") }
                                }
                            }
                            is UpdateState.Failed -> {
                                Text(s.message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                                Spacer(Modifier.height(10.dp))
                                OutlinedButton(onClick = { vm.checkForUpdates(manual = true) }) { Text("Повторить") }
                            }
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Ссылки", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { Util.openUrl(context, repoUrl) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Репозиторий на GitHub")
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { Util.openUrl(context, "https://github.com/${BuildConfig.UPDATE_REPO}/releases") },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Все релизы")
                        }
                    }
                }
            }

            item {
                Text(
                    "Данные о провайдерах, моделях и лимитах собраны из приложения FreeLLMAPI. " +
                            "Лимиты и условия могут меняться — уточняйте у провайдера.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
