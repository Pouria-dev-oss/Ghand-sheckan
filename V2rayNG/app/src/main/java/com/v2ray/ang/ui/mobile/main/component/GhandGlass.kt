package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Ghand Sheckan midnight-glass design tokens: a deep navy-indigo canvas, glass panels with
 * hairline rims, and the neon accents the emblem carries — cyan circuits, emerald health, gold bolt.
 */
object GhandGlass {
    val CanvasTop = Color(0xFF07111F)
    val CanvasMid = Color(0xFF101D32)
    val CanvasBottom = Color(0xFF17172B)

    val Panel = Color(0xFF26364B)
    val PanelLight = Color(0xFF344A62)
    val PanelAlpha = 0.54f
    val PanelLightAlpha = 0.42f
    val Hairline = Color.White.copy(alpha = 0.18f)

    val NeonGreen = Color(0xFF22D37A)
    val Emerald = Color(0xFF10B981)
    val Cyan = Color(0xFF38BDF8)
    val CyanSoft = Color(0xFF22D3EE)
    val Gold = Color(0xFFF5C451)
    val GoldDeep = Color(0xFFD99B26)

    val TextBright = Color(0xFFE8F1FB)
    val TextDim = Color(0xFF9FB2C8)

    val RadiusCard = 26.dp
    val RadiusPanel = 28.dp

    /** The screen canvas: midnight navy fading into indigo, never flat black. */
    fun canvas(): Brush = Brush.verticalGradient(listOf(CanvasTop, CanvasMid, CanvasBottom))

    /** A translucent slate fill, the glass of every panel. */
    fun glassFill(alpha: Float = PanelAlpha): Brush = Brush.verticalGradient(
        listOf(Panel.copy(alpha = alpha), PanelLight.copy(alpha = alpha * 0.76f))
    )
}

/**
 * A glass panel: translucent slate fill with a hairline rim. The glass reads through the
 * translucency itself; a real backdrop blur is an API 31+ effect the panels do not depend on.
 */
fun Modifier.glassPanel(shape: Shape, alpha: Float = GhandGlass.PanelAlpha): Modifier = this
    .shadow(
        elevation = 22.dp,
        shape = shape,
        clip = false,
        ambientColor = Color(0xFF8ACBFF).copy(alpha = 0.10f),
        spotColor = Color.Black.copy(alpha = 0.28f)
    )
    .background(
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = alpha * 0.42f),
                Color(0xFFB9D9F4).copy(alpha = alpha * 0.20f),
                Color(0xFF527A9E).copy(alpha = alpha * 0.15f),
                Color(0xFF14263B).copy(alpha = alpha * 0.54f)
            )
        ),
        shape
    )
    .border(
        1.dp,
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.66f),
                Color(0xFFD8EEFF).copy(alpha = 0.24f),
                GhandGlass.Cyan.copy(alpha = 0.18f),
                Color.White.copy(alpha = 0.08f)
            )
        ),
        shape
    )
    .border(
        0.7.dp,
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.22f), Color.Transparent, Color.Black.copy(alpha = 0.14f))
        ),
        shape
    )
