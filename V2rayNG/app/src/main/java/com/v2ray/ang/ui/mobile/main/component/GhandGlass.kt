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
    val CanvasTop = Color(0xFF050A16)
    val CanvasMid = Color(0xFF101A31)
    val CanvasBottom = Color(0xFF1A2944)

    // iOS-inspired optical glass: luminous cool surfaces over a deep, dimensional canvas.
    val Panel = Color(0xFFBBDCF4)
    val PanelLight = Color(0xFF789FC7)
    val PanelAlpha = 0.22f
    val PanelLightAlpha = 0.16f
    val Hairline = Color.White.copy(alpha = 0.20f)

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
                Color.White.copy(alpha = 0.30f),
                Color(0xFFD8F0FF).copy(alpha = 0.17f),
                accent.copy(alpha = 0.12f),
                Color(0xFF263D5A).copy(alpha = 0.48f)
            )
        ),
        shape
    )
    .background(
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.17f), Color(0xFFBCE5FF).copy(alpha = 0.055f), Color.Transparent, Color.Black.copy(alpha = 0.13f))
        ),
        shape
    )
    .border(
        1.dp,
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.72f), accent.copy(alpha = 0.28f), Color.White.copy(alpha = 0.12f))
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
                Color.White.copy(alpha = alpha * 0.52f),
                Color(0xFFC9E8FF).copy(alpha = alpha * 0.31f),
                Color(0xFF719BC2).copy(alpha = alpha * 0.18f),
                Color(0xFF101E35).copy(alpha = alpha * 0.42f)
            )
        ),
        shape
    )
    .background(
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = alpha * 0.22f),
                Color.Transparent,
                Color(0xFF8CCBFA).copy(alpha = alpha * 0.12f)
            )
        ),
        shape
    )
    .border(
        1.15.dp,
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.68f),
                Color(0xFFB9DFFF).copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.12f)
            )
        ),
        shape
    )
