package io.github.rhysdawn.nocturne.ui

import androidx.compose.runtime.Composable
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
    @Serializable data object Templates : Route
    @Serializable data object Settings : Route
}
@Composable
fun NocturneNavHost(container: AppContainer) {
    val backStack = rememberNavBackStack(Route.Today)
    val factory = container.viewModelFactory

    fun push(route: Route) {
        if (backStack.lastOrNull() != route) backStack.add(route)
    }

    NavDisplay(
        backStack = backStack,
        onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
        entryProvider = entryProvider {
            entry<Route.Today> {
                val vm: TodayViewModel = viewModel(factory = factory)
                TodayScreen(
                    vm = vm,
                    onOpenStats = { push(Route.Stats) },
                    onOpenTemplates = { push(Route.Templates) },
                    onOpenSettings = { push(Route.Settings) },
                )
            }
            entry<Route.Stats> {
                val vm: StatsViewModel = viewModel(factory = factory)
                StatsScreen(vm, onBack = { backStack.removeAt(backStack.lastIndex) })
            }
            entry<Route.Templates> {
                val vm: TemplatesViewModel = viewModel(factory = factory)
                TemplatesScreen(vm, onBack = { backStack.removeAt(backStack.lastIndex) })
            }
            entry<Route.Settings> {
                val vm: SettingsViewModel = viewModel(factory = factory)
                SettingsScreen(vm, onBack = { backStack.removeAt(backStack.lastIndex) })
            }
        },
    )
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
