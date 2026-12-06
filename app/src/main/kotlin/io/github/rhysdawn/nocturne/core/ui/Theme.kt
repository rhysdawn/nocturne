package io.github.rhysdawn.nocturne.core.ui

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import io.github.rhysdawn.nocturne.domain.model.ThemeMode

@Composable
fun NocturneTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) NocturneDarkColors else NocturneLightColors
    // 衬线字体只装进强调字阶，构造一次即可复用。
    val typography = remember { Typography().withSerifDisplay() }
    CompositionLocalProvider(
        // 关掉默认涟漪；按压形变仍然保留。
        LocalIndication provides NoRippleIndication,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = NocturneShapes,
            // expressive 动效是全局唯一来源，不在各处手写 tween 时长。
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}
