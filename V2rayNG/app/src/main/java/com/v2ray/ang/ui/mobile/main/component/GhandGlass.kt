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
    val CanvasTop = Color(0xFF070D18)
    val CanvasMid = Color(0xFF101D30)
    val CanvasBottom = Color(0xFF18263A)

    val Panel = Color(0xFF202C3C)
    val PanelLight = Color(0xFF2C3B50)
    val PanelAlpha = 0.54f
    val PanelLightAlpha = 0.40f
    val Hairline = Color.White.copy(alpha = 0.12f)

    val NeonGreen = Color(0xFF5DD6A0)
    val Emerald = Color(0xFF10B981)
    val Cyan = Color(0xFF78BDEB)
    val CyanSoft = Color(0xFF9AD8F5)
    val Gold = Color(0xFFE5C47A)
    val GoldDeep = Color(0xFFD99B26)

    val TextBright = Color(0xFFE8F1FB)
    val TextDim = Color(0xFFA8B5C5)

    val RadiusCard = 24.dp
    val RadiusPanel = 26.dp

    /** The screen canvas: midnight navy fading into indigo, never flat black. */
    fun canvas(): Brush = Brush.verticalGradient(listOf(CanvasTop, CanvasMid, CanvasBottom))

    /** A translucent slate fill, the glass of every panel. */
    fun glassFill(alpha: Float = PanelAlpha): Brush = Brush.verticalGradient(
        listOf(Panel.copy(alpha = alpha), PanelLight.copy(alpha = alpha * 0.76f))
    )
}


/** A small interactive liquid-glass surface for icon buttons, pills and compact actions. */
fun Modifier.glassControl(shape: Shape, accent: Color = GhandGlass.Cyan): Modifier = this
    .shadow(
        elevation = 10.dp,
        shape = shape,
        clip = false,
        ambientColor = accent.copy(alpha = 0.12f),
        spotColor = Color.Black.copy(alpha = 0.22f)
    )
    .background(
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.22f),
                Color(0xFFB8DDF8).copy(alpha = 0.105f),
                accent.copy(alpha = 0.10f),
                Color(0xFF10243A).copy(alpha = 0.62f)
            )
        ),
        shape
    )
    .background(
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Black.copy(alpha = 0.10f))
        ),
        shape
    )
    .border(
        1.dp,
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.48f), accent.copy(alpha = 0.20f), Color.White.copy(alpha = 0.09f))
        ),
        shape
    )

/**
 * A glass panel: translucent slate fill with a hairline rim. The glass reads through the
 * translucency itself; a real backdrop blur is an API 31+ effect the panels do not depend on.
 */
fun Modifier.glassPanel(shape: Shape, alpha: Float = GhandGlass.PanelAlpha): Modifier = this
    .shadow(
        elevation = 22.dp,
        shape = shape,
        clip = false,
        ambientColor = Color(0xFF9BCBEE).copy(alpha = 0.055f),
        spotColor = Color.Black.copy(alpha = 0.18f)
    )
    .background(
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = alpha * 0.31f),
                Color(0xFFB8D7F0).copy(alpha = alpha * 0.15f),
                Color(0xFF6D9CC2).copy(alpha = alpha * 0.10f),
                Color(0xFF0A1625).copy(alpha = alpha * 0.34f)
            )
        ),
        shape
    )
    .background(
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = alpha * 0.10f),
                Color.Transparent,
                Color(0xFF8CCBFA).copy(alpha = alpha * 0.045f)
            )
        ),
        shape
    )
    .border(
        1.15.dp,
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.42f),
                Color(0xFFB9DFFF).copy(alpha = 0.18f),
                Color.White.copy(alpha = 0.075f)
            )
        ),
        shape
    )
