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
    val CanvasTop = Color(0xFF101B30)
    val CanvasMid = Color(0xFF243B59)
    val CanvasBottom = Color(0xFF344F70)

    // Pearl-blue glass palette: restrained accents, soft highlights and deep contrast.
    val Panel = Color(0xFFEAF6FF)
    val PanelLight = Color(0xFFB8D8F1)
    val PanelAlpha = 0.32f
    val PanelLightAlpha = 0.18f
    val Hairline = Color.White.copy(alpha = 0.56f)

    val NeonGreen = Color(0xFF7CE4B7)
    val Emerald = Color(0xFF42CFA0)
    val Cyan = Color(0xFFD2ECFF)
    val CyanSoft = Color(0xFFF0F9FF)
    val Gold = Color(0xFFE8D3A4)
    val GoldDeep = Color(0xFFD6AE68)

    val TextBright = Color(0xFFF4F8FF)
    val TextDim = Color(0xFFD9E7F5)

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
                Color.White.copy(alpha = 0.42f),
                Color(0xFFDDF2FF).copy(alpha = 0.24f),
                accent.copy(alpha = 0.16f),
                Color(0xFF263D5A).copy(alpha = 0.40f)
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
        ambientColor = Color(0xFF9BCBEE).copy(alpha = 0.09f),
        spotColor = Color.Black.copy(alpha = 0.22f)
    )
    .background(
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = alpha * 0.86f),
                Color(0xFFDDF2FF).copy(alpha = alpha * 0.55f),
                Color(0xFF9EC7E8).copy(alpha = alpha * 0.30f),
                Color(0xFF172B46).copy(alpha = alpha * 0.32f)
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
                Color.White.copy(alpha = 0.88f),
                Color(0xFFD5EDFF).copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.18f)
            )
        ),
        shape
    )
