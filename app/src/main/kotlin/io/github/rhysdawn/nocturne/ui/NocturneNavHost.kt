package io.github.rhysdawn.nocturne.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import io.github.rhysdawn.nocturne.AppContainer
import io.github.rhysdawn.nocturne.feature.settings.SettingsScreen
import io.github.rhysdawn.nocturne.feature.settings.SettingsViewModel
import io.github.rhysdawn.nocturne.feature.stats.StatsScreen
import io.github.rhysdawn.nocturne.feature.stats.StatsViewModel
import io.github.rhysdawn.nocturne.feature.templates.TemplatesScreen
import io.github.rhysdawn.nocturne.feature.templates.TemplatesViewModel
import io.github.rhysdawn.nocturne.feature.today.TodayScreen
import io.github.rhysdawn.nocturne.feature.today.TodayViewModel
import kotlinx.serialization.Serializable

@Serializable
sealed interface Route : NavKey {
    @Serializable data object Today : Route
    @Serializable data object Stats : Route
    @Serializable data object Repeating : Route
    @Serializable data object Settings : Route
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun NocturneNavHost(container: AppContainer) {
    val backStack = rememberNavBackStack(Route.Today)
    val factory = container.viewModelFactory
    val current = backStack.lastOrNull()

    fun select(route: Route) {
        if (backStack.lastOrNull() != route) {
            backStack.clear()
            backStack.add(route)
        }
    }

    Scaffold(
        bottomBar = {
            ShortNavigationBar {
                ShortNavigationBarItem(
                    selected = current == Route.Today,
                    onClick = { select(Route.Today) },
                    icon = { Icon(Icons.Filled.Today, contentDescription = null) },
                    label = { Text("今日") },
                )
                ShortNavigationBarItem(
                    selected = current == Route.Stats,
                    onClick = { select(Route.Stats) },
                    icon = { Icon(Icons.Filled.BarChart, contentDescription = null) },
                    label = { Text("统计") },
                )
                ShortNavigationBarItem(
                    selected = current == Route.Repeating,
                    onClick = { select(Route.Repeating) },
                    icon = { Icon(Icons.Filled.Repeat, contentDescription = null) },
                    label = { Text("重复") },
                )
                ShortNavigationBarItem(
                    selected = current == Route.Settings,
                    onClick = { select(Route.Settings) },
                    icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                    label = { Text("设置") },
                )
            }
        },
    ) { padding ->
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.padding(padding),
            onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
            entryProvider = entryProvider {
                entry<Route.Today> {
                    val vm: TodayViewModel = viewModel(factory = factory)
                    TodayScreen(vm)
                }
                entry<Route.Stats> {
                    val vm: StatsViewModel = viewModel(factory = factory)
                    StatsScreen(vm)
                }
                entry<Route.Repeating> {
                    val vm: TemplatesViewModel = viewModel(factory = factory)
                    TemplatesScreen(vm)
                }
                entry<Route.Settings> {
                    val vm: SettingsViewModel = viewModel(factory = factory)
                    SettingsScreen(vm)
                }
            },
        )
    }
}

/** 手动 DI 的唯一入口：新增 ViewModel 时在这里登记一行。 */
class AppViewModelFactory(private val c: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
        modelClass.isAssignableFrom(TodayViewModel::class.java) -> TodayViewModel(c)
        modelClass.isAssignableFrom(StatsViewModel::class.java) -> StatsViewModel(c)
        modelClass.isAssignableFrom(TemplatesViewModel::class.java) -> TemplatesViewModel(c)
        modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(c)
        else -> error("Unknown ViewModel: $modelClass")
    } as T
}
