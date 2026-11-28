package co.freellm.freeaikeys

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import co.freellm.freeaikeys.data.Announcement
import co.freellm.freeaikeys.data.BackupFile
import co.freellm.freeaikeys.data.CatalogRepository
import co.freellm.freeaikeys.data.LocalStore
import co.freellm.freeaikeys.data.ModelInfo
import co.freellm.freeaikeys.data.Provider
import co.freellm.freeaikeys.data.SavedKey
import co.freellm.freeaikeys.data.UpdateChecker
import co.freellm.freeaikeys.data.UpdateInfo
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

enum class ImportStatus { NEW, DUPLICATE, CONFLICT }
enum class ImportAction { ADD, REPLACE, SKIP }

data class ImportRow(
    val key: SavedKey,
    val providerName: String,
    val status: ImportStatus,
    val existing: SavedKey? = null,
    val selected: Boolean = true,
    val action: ImportAction = ImportAction.ADD,
)

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data object UpToDate : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(val progress: Int) : UpdateState
    data class ReadyToInstall(val file: String) : UpdateState
    data class Failed(val message: String) : UpdateState
}

sealed interface CatalogState {
    data object Idle : CatalogState
    data object Refreshing : CatalogState
    data object UpToDate : CatalogState
    data class Updated(val providers: Int, val models: Int, val version: Int) : CatalogState
    data class Failed(val message: String) : CatalogState
}

class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val catalog = CatalogRepository(app)
    private val store = LocalStore(app, catalog.json)
    private val updater = UpdateChecker(BuildConfig.UPDATE_REPO)

    private val _catalogProviders = MutableStateFlow(catalog.loadProviders())
    private val _models = MutableStateFlow(catalog.loadModels())
    val models: StateFlow<List<ModelInfo>> = _models.asStateFlow()
    private val _announcements = MutableStateFlow(catalog.loadAnnouncements())
    val announcements: StateFlow<List<Announcement>> = _announcements.asStateFlow()

    private val _customProviders = MutableStateFlow(store.loadCustomProviders())
    val customProviders: StateFlow<List<Provider>> = _customProviders.asStateFlow()

    private val _providers = MutableStateFlow(emptyList<Provider>())
    val providers: StateFlow<List<Provider>> = _providers.asStateFlow()

    private val _catalogState = MutableStateFlow<CatalogState>(CatalogState.Idle)
    val catalogState: StateFlow<CatalogState> = _catalogState.asStateFlow()

    private val _keys = MutableStateFlow(store.loadKeys())
    val keys: StateFlow<List<SavedKey>> = _keys.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val updateState: StateFlow<UpdateState> = _updateState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _themeMode = MutableStateFlow(store.themeMode)
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    private val _autoCheckUpdates = MutableStateFlow(store.autoCheckUpdates)
    val autoCheckUpdates: StateFlow<Boolean> = _autoCheckUpdates.asStateFlow()

    // Persistent list filters. Held in the ViewModel so they survive opening a
    // detail screen and coming back (previously they reset on navigation).
    private val _providersQuery = MutableStateFlow("")
    val providersQuery: StateFlow<String> = _providersQuery.asStateFlow()
    private val _providersFilter = MutableStateFlow("all")
    val providersFilter: StateFlow<String> = _providersFilter.asStateFlow()
    private val _modelsQuery = MutableStateFlow("")
    val modelsQuery: StateFlow<String> = _modelsQuery.asStateFlow()
    private val _modelsFilter = MutableStateFlow("all")
    val modelsFilter: StateFlow<String> = _modelsFilter.asStateFlow()
    private val _modelsSort = MutableStateFlow("rank")
    val modelsSort: StateFlow<String> = _modelsSort.asStateFlow()
    private val _limitsQuery = MutableStateFlow("")
    val limitsQuery: StateFlow<String> = _limitsQuery.asStateFlow()
    private val _limitsOnlyWarnings = MutableStateFlow(false)
    val limitsOnlyWarnings: StateFlow<Boolean> = _limitsOnlyWarnings.asStateFlow()

    fun setProvidersQuery(v: String) { _providersQuery.value = v }
    fun setProvidersFilter(v: String) { _providersFilter.value = v }
    fun setModelsQuery(v: String) { _modelsQuery.value = v }
    fun setModelsFilter(v: String) { _modelsFilter.value = v }
    fun setModelsSort(v: String) { _modelsSort.value = v }
    fun setLimitsQuery(v: String) { _limitsQuery.value = v }
    fun setLimitsOnlyWarnings(v: Boolean) { _limitsOnlyWarnings.value = v }

    fun setThemeMode(mode: String) {
        _themeMode.value = mode
        store.themeMode = mode
    }

    fun setAutoCheckUpdates(value: Boolean) {
        _autoCheckUpdates.value = value
        store.autoCheckUpdates = value
    }

    fun deleteAllKeys() {
        _keys.value = emptyList()
        store.saveKeys(emptyList())
    }

    fun maybeAutoCheckUpdates() {
        if (!_autoCheckUpdates.value) return
        val now = System.currentTimeMillis()
        if (now - store.lastUpdateCheck > 12 * 60 * 60 * 1000L) {
            checkForUpdates(manual = false)
        }
    }

    init {
        refreshProviders()
    }

    private fun refreshProviders() {
        _providers.value = (_catalogProviders.value + _customProviders.value)
            .distinctBy { it.id }
            .sortedBy { it.name.lowercase() }
    }

    fun providerById(id: String): Provider? = _providers.value.firstOrNull { it.id == id }
    fun modelsFor(providerId: String): List<ModelInfo> = _models.value.filter { it.platform == providerId }
    fun keyFor(providerId: String): SavedKey? = _keys.value.firstOrNull { it.providerId == providerId }

    val catalogSource: String get() = if (catalog.usingCache()) "загружен из сети" else "встроенный в приложение"

    fun maybeAutoRefreshCatalog() {
        val now = System.currentTimeMillis()
        if (now - store.lastCatalogCheck > 24 * 60 * 60 * 1000L) {
            refreshCatalog(manual = false)
        }
    }

    fun refreshCatalog(manual: Boolean) {
        if (_catalogState.value is CatalogState.Refreshing) return
        _catalogState.value = CatalogState.Refreshing
        viewModelScope.launch {
            val current = store.catalogVersion
            val result = runCatching { catalog.remote.refresh(current) }
            store.lastCatalogCheck = System.currentTimeMillis()
            result.onSuccess { version ->
                if (version > current) {
                    _catalogProviders.value = catalog.loadProviders()
                    _models.value = catalog.loadModels()
                    _announcements.value = catalog.loadAnnouncements()
                    store.catalogVersion = version
                    refreshProviders()
                    _catalogState.value = CatalogState.Updated(
                        providers = _catalogProviders.value.size,
                        models = _models.value.size,
                        version = version,
                    )
                } else {
                    _catalogState.value = if (manual) CatalogState.UpToDate else CatalogState.Idle
                }
            }.onFailure {
                _catalogState.value = if (manual) CatalogState.Failed("Не удалось обновить каталог") else CatalogState.Idle
            }
        }
    }

    fun resetCatalogState() {
        _catalogState.value = CatalogState.Idle
    }

    fun emit(msg: String) {
        viewModelScope.launch { _messages.emit(msg) }
    }

    // ---------------- keys ----------------

    fun addKey(providerId: String, value: String, label: String = "") {
        val now = System.currentTimeMillis()
        val key = SavedKey(
            id = UUID.randomUUID().toString(),
            providerId = providerId,
            value = value.trim(),
            label = label.trim(),
            createdAt = now,
            updatedAt = now,
        )
        _keys.value = _keys.value + key
        store.saveKeys(_keys.value)
    }

    fun updateKey(id: String, value: String, label: String) {
        val now = System.currentTimeMillis()
        _keys.value = _keys.value.map {
            if (it.id == id) it.copy(value = value.trim(), label = label.trim(), updatedAt = now) else it
        }
        store.saveKeys(_keys.value)
    }

    fun deleteKey(id: String) {
        _keys.value = _keys.value.filterNot { it.id == id }
        store.saveKeys(_keys.value)
    }

    fun deleteKeyForProvider(providerId: String) {
        _keys.value = _keys.value.filterNot { it.providerId == providerId }
        store.saveKeys(_keys.value)
    }

    // ---------------- custom providers ----------------

    fun addCustomProvider(p: Provider) {
        _customProviders.value = _customProviders.value + p
        store.saveCustomProviders(_customProviders.value)
        refreshProviders()
    }

    fun deleteCustomProvider(id: String) {
        _customProviders.value = _customProviders.value.filterNot { it.id == id }
        store.saveCustomProviders(_customProviders.value)
        refreshProviders()
    }

    // ---------------- import / export ----------------

    fun buildExport(
        selectedKeyIds: Set<String>,
        includeProviders: Boolean,
        includeKeyless: Boolean = false,
    ): String {
        val payload = BackupFile(
            exportedAt = System.currentTimeMillis(),
            appVersion = BuildConfig.VERSION_NAME,
            keys = _keys.value.filter { it.id in selectedKeyIds },
            customProviders = if (includeProviders) _customProviders.value else emptyList(),
            keylessProviders = if (includeKeyless) _catalogProviders.value.filter { it.keyless } else emptyList(),
        )
        return catalog.json.encodeToString(BackupFile.serializer(), payload)
    }

    /** Parses a backup document. Returns null when the payload is not recognised. */
    fun parseBackup(text: String): BackupFile? {
        val trimmed = text.trim()
        return runCatching {
            val obj = catalog.json.decodeFromString(BackupFile.serializer(), trimmed)
            if (obj.app != "free-ai-keys" && obj.keys.isEmpty() && obj.customProviders.isEmpty() && obj.keylessProviders.isEmpty()) null else obj
        }.getOrNull()
    }

    fun analyseImport(backup: BackupFile): List<ImportRow> {
        val existing = _keys.value
        return backup.keys.map { incoming ->
            val sameProvider = existing.filter { it.providerId == incoming.providerId }
            val exact = sameProvider.firstOrNull { it.value == incoming.value }
            val name = providerById(incoming.providerId)?.name ?: incoming.providerId
            when {
                exact != null -> ImportRow(
                    key = incoming, providerName = name, status = ImportStatus.DUPLICATE,
                    existing = exact, selected = false, action = ImportAction.SKIP,
                )
                sameProvider.isNotEmpty() -> ImportRow(
                    key = incoming, providerName = name, status = ImportStatus.CONFLICT,
                    existing = sameProvider.first(), selected = true, action = ImportAction.ADD,
                )
                else -> ImportRow(
                    key = incoming, providerName = name, status = ImportStatus.NEW,
                    selected = true, action = ImportAction.ADD,
                )
            }
        }
    }

    fun applyImport(rows: List<ImportRow>) {
        val now = System.currentTimeMillis()
        var result = _keys.value
        for (row in rows) {
            if (!row.selected) continue
            when (row.action) {
                ImportAction.SKIP -> {}
                ImportAction.REPLACE -> {
                    val target = row.existing
                    if (target != null) {
                        result = result.map {
                            if (it.id == target.id) it.copy(
                                value = row.key.value, label = row.key.label, updatedAt = now
                            ) else it
                        }
                    } else {
                        result = result + row.key.copy(id = UUID.randomUUID().toString(), createdAt = now, updatedAt = now)
                    }
                }
                ImportAction.ADD -> {
                    result = result + row.key.copy(id = UUID.randomUUID().toString(), createdAt = now, updatedAt = now)
                }
            }
        }
        _keys.value = result
        store.saveKeys(result)
    }

    fun importCustomProviders(list: List<Provider>) {
        if (list.isEmpty()) return
        val merged = (_customProviders.value + list).distinctBy { it.id }
        _customProviders.value = merged
        store.saveCustomProviders(merged)
        refreshProviders()
    }

    // ---------------- updates ----------------

    fun checkForUpdates(manual: Boolean) {
        if (_updateState.value is UpdateState.Checking) return
        _updateState.value = UpdateState.Checking
        viewModelScope.launch {
            val info = updater.fetchLatest()
            store.lastUpdateCheck = System.currentTimeMillis()
            when {
                info == null -> _updateState.value =
                    if (manual) UpdateState.Failed("Не удалось проверить обновления") else UpdateState.Idle
                UpdateChecker.isNewer(info.version, BuildConfig.VERSION_NAME) ->
                    _updateState.value = UpdateState.Available(info)
                else -> _updateState.value = if (manual) UpdateState.UpToDate else UpdateState.Idle
            }
        }
    }

    fun downloadUpdate(info: UpdateInfo) {
        val dir = java.io.File(getApplication<Application>().cacheDir, "updates")
        val dest = java.io.File(dir, "free-ai-keys-${info.version}.apk")
        _updateState.value = UpdateState.Downloading(0)
        viewModelScope.launch {
            val ok = updater.downloadApk(info.apkUrl, dest) { p ->
                _updateState.value = UpdateState.Downloading(p)
            }
            _updateState.value = if (ok) UpdateState.ReadyToInstall(dest.absolutePath)
            else UpdateState.Failed("Не удалось скачать APK")
        }
    }

    fun resetUpdateState() {
        _updateState.value = UpdateState.Idle
    }

    fun dismissVersion(version: String) {
        store.dismissedVersion = version
    }
}
