package io.github.rhysdawn.nocturne.core.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * 夜灯配色：一盏暖色台灯下的纸面。
 *
 * 不用动态取色。壁纸的饱和度不可控，而「减压」要求界面整体安静，
 * 所以颜色全部手写，并且预先就压过饱和度——不是取完色再降。
 *
 * 关键一条：`surfaceTint` 设为透明。M3 默认会给抬起的表面叠一层
 * 主色调，在暖色系里会泛出脏黄；关掉后层级只靠 surfaceContainer 区分。
 */
internal val NocturneLightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF8F5233),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBC8),
    onPrimaryContainer = Color(0xFF341100),
    inversePrimary = Color(0xFFFFB68C),

    secondary = Color(0xFF6B5D52),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF2DFD1),
    onSecondaryContainer = Color(0xFF251A11),

    tertiary = Color(0xFF5C6350),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE0E6D2),
    onTertiaryContainer = Color(0xFF191E10),

    background = Color(0xFFFCF8F4),
    onBackground = Color(0xFF201A16),
    surface = Color(0xFFFCF8F4),
    onSurface = Color(0xFF201A16),
    surfaceVariant = Color(0xFFF0E0D6),
    onSurfaceVariant = Color(0xFF52443C),
    surfaceTint = Color.Transparent,

    inverseSurface = Color(0xFF362F2A),
    inverseOnSurface = Color(0xFFFBEEE6),

    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),

    outline = Color(0xFF85736A),
    outlineVariant = Color(0xFFD7C3B8),
    scrim = Color(0xFF000000),

    surfaceBright = Color(0xFFFCF8F4),
    surfaceDim = Color(0xFFDDD5CF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F1EB),
    surfaceContainer = Color(0xFFF1EBE4),
    surfaceContainerHigh = Color(0xFFEBE5DE),
    surfaceContainerHighest = Color(0xFFE5DFD8),
)

internal val NocturneDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFFFFB68C),
    onPrimary = Color(0xFF552007),
    primaryContainer = Color(0xFF71351A),
    onPrimaryContainer = Color(0xFFFFDBC8),
    inversePrimary = Color(0xFF8F5233),

    secondary = Color(0xFFD6C3B4),
    onSecondary = Color(0xFF3A2E25),
    secondaryContainer = Color(0xFF52443A),
    onSecondaryContainer = Color(0xFFF2DFD1),

    tertiary = Color(0xFFC4CBAF),
    onTertiary = Color(0xFF2D3324),
    tertiaryContainer = Color(0xFF434A38),
    onTertiaryContainer = Color(0xFFE0E6D2),

    background = Color(0xFF16120F),
    onBackground = Color(0xFFEDE0D7),
    surface = Color(0xFF16120F),
    onSurface = Color(0xFFEDE0D7),
    surfaceVariant = Color(0xFF52443C),
    onSurfaceVariant = Color(0xFFD6C3B8),
    surfaceTint = Color.Transparent,

    inverseSurface = Color(0xFFEDE0D7),
    inverseOnSurface = Color(0xFF362F2A),

    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),

    outline = Color(0xFF9F8D82),
    outlineVariant = Color(0xFF52443C),
    scrim = Color(0xFF000000),

    surfaceBright = Color(0xFF3D3733),
    surfaceDim = Color(0xFF16120F),
    surfaceContainerLowest = Color(0xFF100D0B),
    surfaceContainerLow = Color(0xFF1E1916),
    surfaceContainer = Color(0xFF221D19),
    surfaceContainerHigh = Color(0xFF2D2723),
    surfaceContainerHighest = Color(0xFF38322D),
)
