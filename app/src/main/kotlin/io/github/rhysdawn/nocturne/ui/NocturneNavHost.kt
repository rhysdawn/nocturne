package io.github.rhysdawn.nocturne.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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

/** dock 在页面内容之上的总占位高度（含底部安全区）。 */
private val DockClearance = 84.dp

@Composable
fun NocturneNavHost(container: AppContainer) {
    val backStack = rememberNavBackStack(Route.Today)
    val factory = container.viewModelFactory
    val current = backStack.lastOrNull()

    val routes = listOf(Route.Today, Route.Stats, Route.Repeating, Route.Settings)
    val dockItems = listOf(
        DockItem("今日", Icons.Filled.Today),
        DockItem("统计", Icons.Filled.BarChart),
        DockItem("重复", Icons.Filled.Repeat),
        DockItem("设置", Icons.Filled.Settings),
    )

    fun select(route: Route) {
        if (backStack.lastOrNull() != route) {
            backStack.clear()
            backStack.add(route)
        }
    }

    Scaffold(
        // dock 是浮动的，不占 Scaffold 的 bottomBar；
        // 但状态栏区域必须由 Scaffold 处理，否则今日页（无 TopAppBar）会顶到状态栏下面。
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top),
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            NavDisplay(
                backStack = backStack,
                modifier = Modifier.fillMaxSize(),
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
            FloatingDock(
                items = dockItems,
                selectedIndex = routes.indexOfFirst { it == current }.coerceAtLeast(0),
                onSelect = { select(routes[it]) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 12.dp),
            )
        }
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
