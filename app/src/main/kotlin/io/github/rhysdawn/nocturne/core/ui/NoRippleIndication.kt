package io.github.rhysdawn.nocturne.core.ui

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.ui.Modifier
import androidx.compose.ui.node.DelegatableNode

/**
 * 不绘制涟漪，但保留点击、长按与拖动产生的交互事件。
 *
 * 默认的 M3 涟漪是一圈灰色扩散，在低饱和的界面里显得脏。
 * 关掉之后，按钮仍有自己的按压形变（ToggleButton 的 shape 切换、
 * IconButton 的容器色），反馈不缺，只是不冒圆圈。
 */
internal object NoRippleIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        object : Modifier.Node() {}

    override fun equals(other: Any?): Boolean = other === this
    override fun hashCode(): Int = 0
}
