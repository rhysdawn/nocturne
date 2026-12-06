package io.github.rhysdawn.nocturne.core.ui

import android.os.Build
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import io.github.rhysdawn.nocturne.domain.model.ThemeMode
import kotlin.math.max
import kotlin.math.min

/** 中度降饱和：保留色相与明度，只把饱和度乘这个系数。 */
private const val SATURATION_FACTOR = 0.55f

@Composable
fun NocturneTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        darkTheme -> darkColorScheme()
        else -> lightColorScheme()
    }
    // 动态取色的饱和度通常偏高；整体压低，让界面安静下来。
    val colorScheme = remember(baseScheme) { baseScheme.desaturated() }
    // 衬线字体只装进强调字阶，构造一次即可复用。
    val typography = remember { Typography().withSerifDisplay() }
    CompositionLocalProvider(
        // 关掉默认涟漪；按压形变仍然保留。
        LocalIndication provides NoRippleIndication,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            // expressive 动效是全局唯一来源，不在各处手写 tween 时长。
            motionScheme = MotionScheme.expressive(),
            content = content,
        )
    }
}

/**
 * 对 ColorScheme 的全部颜色角色做 HSL 降饱和。
 * 明度与色相保持不变，因此对比度关系基本维持。
 */
private fun ColorScheme.desaturated(): ColorScheme = copy(
    primary = primary.desaturate(),
    onPrimary = onPrimary.desaturate(),
    primaryContainer = primaryContainer.desaturate(),
    onPrimaryContainer = onPrimaryContainer.desaturate(),
    inversePrimary = inversePrimary.desaturate(),
    secondary = secondary.desaturate(),
    onSecondary = onSecondary.desaturate(),
    secondaryContainer = secondaryContainer.desaturate(),
    onSecondaryContainer = onSecondaryContainer.desaturate(),
    tertiary = tertiary.desaturate(),
    onTertiary = onTertiary.desaturate(),
    tertiaryContainer = tertiaryContainer.desaturate(),
    onTertiaryContainer = onTertiaryContainer.desaturate(),
    background = background.desaturate(),
    onBackground = onBackground.desaturate(),
    surface = surface.desaturate(),
    onSurface = onSurface.desaturate(),
    surfaceVariant = surfaceVariant.desaturate(),
    onSurfaceVariant = onSurfaceVariant.desaturate(),
    surfaceTint = surfaceTint.desaturate(),
    inverseSurface = inverseSurface.desaturate(),
    inverseOnSurface = inverseOnSurface.desaturate(),
    error = error.desaturate(),
    onError = onError.desaturate(),
    errorContainer = errorContainer.desaturate(),
    onErrorContainer = onErrorContainer.desaturate(),
    outline = outline.desaturate(),
    outlineVariant = outlineVariant.desaturate(),
    scrim = scrim.desaturate(),
    surfaceBright = surfaceBright.desaturate(),
    surfaceDim = surfaceDim.desaturate(),
    surfaceContainer = surfaceContainer.desaturate(),
    surfaceContainerHigh = surfaceContainerHigh.desaturate(),
    surfaceContainerHighest = surfaceContainerHighest.desaturate(),
    surfaceContainerLow = surfaceContainerLow.desaturate(),
    surfaceContainerLowest = surfaceContainerLowest.desaturate(),
)

private fun Color.desaturate(factor: Float = SATURATION_FACTOR): Color {
    val argb = toArgb()
    val a = (argb ushr 24 and 0xFF) / 255f
    val r = (argb ushr 16 and 0xFF) / 255f
    val g = (argb ushr 8 and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val maxC = max(r, max(g, b))
    val minC = min(r, min(g, b))
    val l = (maxC + minC) / 2f
    // 灰阶本身没有饱和度，直接返回，避免浮点误差把纯黑/纯白改掉。
    if (maxC - minC < 0.0001f) return this
    val d = maxC - minC
    val s = if (l > 0.5f) d / (2f - maxC - minC) else d / (maxC + minC)
    val h = when (maxC) {
        r -> ((g - b) / d + if (g < b) 6f else 0f)
        g -> (b - r) / d + 2f
        else -> (r - g) / d + 4f
    } / 6f
    return hsl(h, s * factor, l).copy(alpha = a)
}

private fun hsl(h: Float, s: Float, l: Float): Color {
    val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
    val p = 2f * l - q
    return Color(
        red = hueToRgb(p, q, h + 1f / 3f),
        green = hueToRgb(p, q, h),
        blue = hueToRgb(p, q, h - 1f / 3f),
    )
}

private fun hueToRgb(p: Float, q: Float, t0: Float): Float {
    var t = t0
    if (t < 0f) t += 1f
    if (t > 1f) t -= 1f
    return when {
        t < 1f / 6f -> p + (q - p) * 6f * t
        t < 1f / 2f -> q
        t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
        else -> p
    }
}
