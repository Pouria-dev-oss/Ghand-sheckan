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
    val CanvasTop = Color(0xFF0B1829)
    val CanvasMid = Color(0xFF0F2238)
    val CanvasBottom = Color(0xFF111026)

    val Panel = Color(0xFF1C2438)
    val PanelLight = Color(0xFF263048)
    val PanelAlpha = 0.72f
    val PanelLightAlpha = 0.55f
    val Hairline = Color(0xFF9BC3EB).copy(alpha = 0.16f)

    val NeonGreen = Color(0xFF22D37A)
    val Emerald = Color(0xFF10B981)
    val Cyan = Color(0xFF38BDF8)
    val CyanSoft = Color(0xFF22D3EE)
    val Gold = Color(0xFFF5C451)
    val GoldDeep = Color(0xFFD99B26)

    val TextBright = Color(0xFFE8F1FB)
    val TextDim = Color(0xFF9FB2C8)

    val RadiusCard = 18.dp
    val RadiusPanel = 20.dp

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
    .shadow(elevation = 18.dp, shape = shape, clip = false)
    // A brighter, highly translucent material with layered specular reflections, rather than
    // the opaque dark card treatment. The real backdrop remains visible through the surface.
    .background(
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = alpha * 0.22f),
                Color(0xFFB8D9F5).copy(alpha = alpha * 0.10f),
                Color(0xFF6D9FC8).copy(alpha = alpha * 0.16f),
                Color(0xFF172B43).copy(alpha = alpha * 0.54f)
            )
        ),
        shape
    )
    .border(
        1.dp,
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.62f),
                Color(0xFFDDF2FF).copy(alpha = 0.22f),
                GhandGlass.Cyan.copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.10f)
            )
        ),
        shape
    )
    .border(
        0.6.dp,
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.28f), Color.Transparent, Color.Black.copy(alpha = 0.10f))
        ),
        shape
    )
