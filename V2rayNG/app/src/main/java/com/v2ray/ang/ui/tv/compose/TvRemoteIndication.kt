package com.v2ray.ang.ui.tv.compose

import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.unit.dp
import com.v2ray.ang.ui.mobile.main.component.GhandGlass
import kotlinx.coroutines.launch

/**
 * Ghand Sheckan: how a control of the phone's screen, shown on a TV, says where the remote is.
 * Every tappable control of the screen takes its highlight from the composition, so this draws,
 * around the control the remote has moved to, a bright rim and a wash of the design's cyan that
 * read from across the room; a control being pressed by the remote lightens as under a finger.
 * The phone never composes this: its screens keep the ripple they were designed with.
 */
object TvRemoteIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        TvRemoteIndicationNode(interactionSource)

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = -1
}

private class TvRemoteIndicationNode(
    private val interactionSource: InteractionSource,
) : Modifier.Node(), DrawModifierNode {

    private var focused by mutableStateOf(false)
    private var pressed by mutableStateOf(false)

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction: Interaction ->
                when (interaction) {
                    is FocusInteraction.Focus -> focused = true
                    is FocusInteraction.Unfocus -> focused = false
                    is PressInteraction.Press -> pressed = true
                    is PressInteraction.Release,
                    is PressInteraction.Cancel,
                        -> pressed = false
                    else -> Unit
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val rim = 2.dp.toPx()
        val half = rim / 2f
        when {
            focused -> {
                drawRect(color = GhandGlass.Cyan.copy(alpha = 0.24f))
                drawRoundRect(
                    color = GhandGlass.NeonGreen,
                    topLeft = Offset(half, half),
                    size = Size(size.width - rim, size.height - rim),
                    cornerRadius = CornerRadius(10.dp.toPx()),
                    style = Stroke(width = rim),
                )
            }
            pressed -> drawRect(color = Color.White.copy(alpha = 0.18f))
        }
    }
}
