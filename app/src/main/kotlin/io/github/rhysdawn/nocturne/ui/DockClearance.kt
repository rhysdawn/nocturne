package io.github.rhysdawn.nocturne.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * 悬浮 dock 在页面底部占用的高度。
 *
 * dock 本身 48dp + 上下内边距 12dp + 距屏幕底 12dp ≈ 84dp，
 * 再加 16dp 呼吸空间，避免最后一项紧贴 dock 边缘。
 * 页面把它作为滚动内容的内边距，而不是给 dock 让出布局位置——
 * dock 是浮层，内容应该能从它下面滑过。
 */
val DockHeight = 100.dp

fun Modifier.dockClearance(): Modifier = this.padding(bottom = DockHeight)
