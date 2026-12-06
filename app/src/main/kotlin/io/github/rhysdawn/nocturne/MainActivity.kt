package io.github.rhysdawn.nocturne

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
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
        val container = (application as NocturneApp).container
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle(null)
            val scope = rememberCoroutineScope()
            var done by remember { mutableStateOf(false) }

            val themeMode = settings?.theme ?: ThemeMode.SYSTEM
            val darkTheme = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // 系统栏图标明暗必须跟 App 主题走，而不是跟系统深色模式走。
            // 手动选了浅色而系统是深色时，无参 enableEdgeToEdge() 会留下白色图标。
            DisposableEffect(darkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (darkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
                onDispose { }
            }

            NocturneTheme(themeMode = themeMode) {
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
                    else -> NocturneNavHost(container)
                }
            }
        }
    }
}
