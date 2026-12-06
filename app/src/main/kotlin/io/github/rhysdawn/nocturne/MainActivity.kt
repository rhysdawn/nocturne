package io.github.rhysdawn.nocturne

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.rhysdawn.nocturne.core.ui.NocturneTheme
import io.github.rhysdawn.nocturne.domain.model.ThemeMode
import io.github.rhysdawn.nocturne.feature.onboarding.OnboardingScreen
import io.github.rhysdawn.nocturne.ui.NocturneNavHost
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as NocturneApp).container
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle(null)
            val scope = rememberCoroutineScope()
            var done by remember { mutableStateOf(false) }

            NocturneTheme(themeMode = settings?.theme ?: ThemeMode.SYSTEM) {
                val current = settings
                when {
                    current == null -> Unit
                    !current.onboarded && !done -> OnboardingScreen(
                        initial = current,
                        onFinish = { examDate, targetSchool, threshold ->
                            scope.launch {
                                container.settings.update {
                                    it.copy(
                                        examDate = examDate,
                                        targetSchool = targetSchool,
                                        thresholdPercent = threshold,
                                        onboarded = true,
                                    )
                                }
                                done = true
                            }
                        },
                    )
                    // 调试开关：MIUIX_PREVIEW=1 时进入 miuix 组件验证页。
                    BuildConfig.MIUIX_PREVIEW -> {
                        val vm: io.github.rhysdawn.nocturne.feature.today.TodayViewModel =
                            androidx.lifecycle.viewmodel.compose.viewModel(factory = container.viewModelFactory)
                        io.github.rhysdawn.nocturne.feature.miuix.MiuixTodayScreen(vm)
                    }
                    else -> NocturneNavHost(container)
                }
            }
        }
    }
}
