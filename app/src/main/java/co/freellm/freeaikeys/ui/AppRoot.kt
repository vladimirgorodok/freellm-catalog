package co.freellm.freeaikeys.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import co.freellm.freeaikeys.AppViewModel
import co.freellm.freeaikeys.ui.screens.AboutScreen
import co.freellm.freeaikeys.ui.screens.KeysScreen
import co.freellm.freeaikeys.ui.screens.LimitsScreen
import co.freellm.freeaikeys.ui.screens.ModelDetailScreen
import co.freellm.freeaikeys.ui.screens.ModelsScreen
import co.freellm.freeaikeys.ui.screens.MoreScreen
import co.freellm.freeaikeys.ui.screens.ProviderDetailScreen
import co.freellm.freeaikeys.ui.screens.ProvidersScreen
import co.freellm.freeaikeys.ui.screens.SettingsScreen
import co.freellm.freeaikeys.ui.screens.TransferScreen

sealed interface Route {
    data object Providers : Route
    data object Models : Route
    data object Keys : Route
    data object Transfer : Route
    data object More : Route
    data object Limits : Route
    data object About : Route
    data object Settings : Route
    data class ProviderDetail(val id: String) : Route
    data class ModelDetail(val platform: String, val modelId: String) : Route
}

private data class Tab(val route: Route, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Route.Providers, "Провайдеры", Icons.Rounded.Cloud),
    Tab(Route.Models, "Модели", Icons.Rounded.Memory),
    Tab(Route.Keys, "Ключи", Icons.Rounded.Key),
    Tab(Route.Transfer, "Обмен", Icons.Rounded.SwapVert),
    Tab(Route.More, "Ещё", Icons.Rounded.MoreHoriz),
)

@Composable
fun AppRoot(vm: AppViewModel) {
    val backStack = remember { mutableStateListOf<Route>(Route.Providers) }
    val current = backStack.last()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        vm.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    BackHandler(enabled = backStack.size > 1) {
        backStack.removeAt(backStack.lastIndex)
    }

    val showBottomBar = current is Route.Providers || current is Route.Models ||
            current is Route.Keys || current is Route.Transfer || current is Route.More

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        val selected = current::class == tab.route::class
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    backStack.clear()
                                    backStack.add(tab.route)
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val push: (Route) -> Unit = { backStack.add(it) }
            val pop: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
            when (current) {
                is Route.Providers -> ProvidersScreen(vm, onOpenProvider = { push(Route.ProviderDetail(it)) })
                is Route.Models -> ModelsScreen(
                    vm,
                    onOpenModel = { p, m -> push(Route.ModelDetail(p, m)) },
                    onOpenProvider = { push(Route.ProviderDetail(it)) },
                )
                is Route.Keys -> KeysScreen(vm, onOpenProvider = { push(Route.ProviderDetail(it)) })
                is Route.Transfer -> TransferScreen(vm)
                is Route.More -> MoreScreen(
                    vm,
                    onOpenLimits = { push(Route.Limits) },
                    onOpenAbout = { push(Route.About) },
                    onOpenSettings = { push(Route.Settings) },
                )
                is Route.Limits -> LimitsScreen(vm, onBack = pop)
                is Route.About -> AboutScreen(vm, onBack = pop)
                is Route.Settings -> SettingsScreen(vm, onBack = pop)
                is Route.ProviderDetail -> ProviderDetailScreen(
                    vm, current.id,
                    onBack = pop,
                    onOpenModel = { p, m -> push(Route.ModelDetail(p, m)) },
                    onOpenLimits = { push(Route.Limits) },
                )
                is Route.ModelDetail -> ModelDetailScreen(
                    vm, current.platform, current.modelId,
                    onBack = pop,
                    onOpenProvider = { push(Route.ProviderDetail(it)) },
                )
            }
        }
    }
}
