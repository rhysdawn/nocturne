package io.github.rhysdawn.nocturne.core.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * 形状比 M3 默认更圆一档。
 *
 * 参考 MusicOne 的做法：卡片用 16–28dp 而不是 M3 的 12dp，
 * 圆角一大，界面就从「系统控件」变成「纸片」，
 * 配合低饱和配色会更安静。
 */
internal val NocturneShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)
