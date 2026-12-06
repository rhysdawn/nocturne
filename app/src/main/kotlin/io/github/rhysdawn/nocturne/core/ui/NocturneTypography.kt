package io.github.rhysdawn.nocturne.core.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.github.rhysdawn.nocturne.R

/**
 * 衬线标题字族（思源宋体子集，OFL 1.1，见 licenses/SourceHanSerif-OFL.txt）。
 *
 * 只服务两处「强调字阶」：倒计时天数、今日完成率。
 * 宋体的横细竖粗让大字号从「App 数字」变成「封面标题」，
 * 正文仍走系统黑体，避免整屏都变重。
 */
internal val NocturneSerif = FontFamily(
    Font(R.font.nocturne_serif_regular, FontWeight.Normal),
    Font(R.font.nocturne_serif_semibold, FontWeight.SemiBold),
)

/**
 * 把衬线字体装进强调字阶。
 *
 * M3 的 `*Emphasized` 是独立字段而不是从基础字阶派生，
 * 所以只改这两个槽位，其余 28 个样式保持默认。
 */
internal fun Typography.withSerifDisplay(): Typography = copy(
    displayLargeEmphasized = displayLargeEmphasized.copy(fontFamily = NocturneSerif),
    displaySmallEmphasized = displaySmallEmphasized.copy(fontFamily = NocturneSerif),
)
