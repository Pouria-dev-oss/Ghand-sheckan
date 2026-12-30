package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import java.util.Locale

/** How the home hero reads the connection: what the ring says and what the caption says. */
data class HeroState(
    val connected: Boolean,
    val busy: Boolean,
    val title: String,
    val subtitle: String,
)

private val HERO_SIZE = 264.dp

/**
 * Ghand Sheckan home: the server card on top, the orbital connect core in the middle — the crystal
 * cube and golden G breathing inside concentric rings — and the status under it. One touch on the
 * core runs the whole smart flow; everything else is one tap away.
 */
@Composable
fun MainHomeTab(
    heroState: HeroState,
    selectedServerName: String,
    selectedServerType: String,
    selectedServerDelay: Long,
    quotaText: String?,
    daysLeftText: String?,
    onChangeServer: () -> Unit,
    onConnectToggle: () -> Unit,
    onOpenSpeedTest: () -> Unit,
    telemetry: HomeTelemetry,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    val infinite = rememberInfiniteTransition(label = "hero")
    val orbitAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (heroState.connected) 360f else 60f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (heroState.connected) 9000 else 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitAngle"
    )
    val breathe by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (heroState.connected) 1.03f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = if (heroState.connected) 0.30f else 0.12f,
        targetValue = if (heroState.connected) 0.55f else 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(6.dp))

        ServerSelectorCard(
            serverName = selectedServerName,
            protocol = selectedServerType,
            ping = selectedServerDelay,
            quotaText = quotaText,
            daysLeftText = daysLeftText,
            onChangeServer = onChangeServer
        )

        Spacer(Modifier.weight(0.12f))

        // The connect core: press it, the whole smart connect flow runs behind it.
        val accent = when {
            heroState.connected -> GhandGlass.NeonGreen
            heroState.busy -> GhandGlass.Gold
            else -> GhandGlass.Cyan
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(HERO_SIZE)
                .graphicsLayer {
                    scaleX = if (pressed) 0.96f else breathe
                    scaleY = if (pressed) 0.96f else breathe
                }
                .clickable(
                    interactionSource = interaction,
                    indication = null
                ) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onConnectToggle()
                }
        ) {
            // Soft radial bloom behind everything, tinted by the state.
            Box(
                modifier = Modifier
                    .size(HERO_SIZE)
                    .graphicsLayer { alpha = glowAlpha }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.5f), Color.Transparent)
                        ),
                        CircleShape
                    )
            )
            androidx.compose.foundation.Canvas(
                modifier = Modifier.size(HERO_SIZE)
            ) {
                // Outer segmented telemetry ring: node-dotted arcs, rotating when connected.
                val stroke = 5.dp.toPx()
                val radiusOuter = size.minDimension / 2 - stroke
                val segments = 12
                val gapDeg = 6f
                val segDeg = 360f / segments - gapDeg
                for (i in 0 until segments) {
                    val start = orbitAngle + i * (segDeg + gapDeg)
                    drawArc(
                        color = if (i % 3 == 0) GhandGlass.CyanSoft else accent.copy(alpha = 0.85f),
                        startAngle = start,
                        sweepAngle = segDeg,
                        useCenter = false,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                // Node dots on the ring.
                val dotRadius = 3.4.dp.toPx()
                for (i in 0 until segments) {
                    val angleDeg = orbitAngle + i * (segDeg + gapDeg) + segDeg / 2
                    val rad = Math.toRadians(angleDeg.toDouble())
                    drawCircle(
                        color = accent,
                        radius = dotRadius,
                        center = Offset(
                            (size.width / 2 + radiusOuter * Math.cos(rad)).toFloat(),
                            (size.height / 2 + radiusOuter * Math.sin(rad)).toFloat()
                        )
                    )
                }
                // Inner glowing ring.
                val radiusInner = size.minDimension / 2 - 34.dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, accent.copy(alpha = 0.9f)),
                        center = center,
                        radius = radiusInner
                    ),
                    radius = radiusInner,
                    center = center,
                    style = Stroke(width = 7.dp.toPx())
                )
            }
            // The emblem, breathing in the middle.
            Image(
                painter = painterResource(R.drawable.ic_emblem),
                contentDescription = stringResource(R.string.acc_start),
                modifier = Modifier
                    .size(148.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0B1829).copy(alpha = 0.35f), CircleShape)
            )
        }

        Spacer(Modifier.height(18.dp))

        Text(
            text = heroState.title,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                letterSpacing = 1.2.sp
            ),
            textAlign = TextAlign.Center,
            color = when {
                heroState.connected -> GhandGlass.NeonGreen
                heroState.busy -> GhandGlass.Gold
                else -> GhandGlass.TextBright
            }
        )
        Text(
            text = heroState.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = GhandGlass.TextDim,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
        )

        Spacer(Modifier.weight(0.12f))

        TelemetryCard(
            downloadText = telemetry.downloadText,
            uploadText = telemetry.uploadText,
            pingText = telemetry.pingText,
            compact = true,
            onOpenSpeedTest = onOpenSpeedTest,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(12.dp))
    }
}

/**
 * The active server card: what the tunnel uses, how fast it answers, what the plan still allows,
 * and the door to the server list.
 */
@Composable
internal fun ServerSelectorCard(
    serverName: String,
    protocol: String,
    ping: Long,
    quotaText: String?,
    daysLeftText: String?,
    onChangeServer: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassPanel(RoundedCornerShape(GhandGlass.RadiusCard))
            .clickable(onClick = onChangeServer)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.ic_emblem),
                    contentDescription = null,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(7.dp))
                )
                Spacer(Modifier.size(10.dp))
                Text(
                    text = serverName.ifBlank { stringResource(R.string.home_pick_a_server) },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = GhandGlass.TextBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (quotaText != null || daysLeftText != null) {
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = listOfNotNull(quotaText, daysLeftText).joinToString("  •  "),
                        style = MaterialTheme.typography.labelSmall,
                        color = GhandGlass.Gold,
                        maxLines = 1
                    )
                }
                Spacer(Modifier.size(6.dp))
                Icon(
                    painter = painterResource(R.drawable.ic_expand_more_24dp),
                    contentDescription = stringResource(R.string.home_change_server),
                    tint = GhandGlass.TextDim
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = protocol.uppercase(Locale.ROOT).ifBlank { "VPN" },
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.2.sp,
                    color = GhandGlass.TextDim
                )
                Spacer(Modifier.size(10.dp))
                Text("•", color = GhandGlass.TextDim.copy(alpha = 0.5f))
                Spacer(Modifier.size(10.dp))
                if (ping > 0) {
                    val pingColor = when {
                        ping < 300 -> GhandGlass.NeonGreen
                        ping < 800 -> GhandGlass.Gold
                        else -> Color(0xFFF43F5E)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(pingColor.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        // Signal bars: three steps of the measured latency.
                        val filled = when {
                            ping < 300 -> 3
                            ping < 800 -> 2
                            else -> 1
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (bar in 1..3) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 3.dp, height = (4 + bar * 3).dp)
                                        .background(
                                            if (bar <= filled) pingColor else pingColor.copy(alpha = 0.25f),
                                            RoundedCornerShape(1.dp)
                                        )
                                )
                            }
                        }
                        Spacer(Modifier.size(6.dp))
                        Text(
                            text = stringResource(R.string.server_test_delay_value, ping),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = pingColor
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.home_change_server),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.2.sp,
                        color = GhandGlass.Cyan
                    )
                    Spacer(Modifier.size(4.dp))
                    // The live wave beside the trigger.
                    WaveGlyph(color = GhandGlass.Cyan)
                }
            }
        }
    }
}

/** A tiny animated wave, the live pulse beside CHANGE SERVER. */
@Composable
private fun WaveGlyph(color: Color) {
    val infinite = rememberInfiniteTransition(label = "wave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase"
    )
    androidx.compose.foundation.Canvas(modifier = Modifier.size(width = 16.dp, height = 12.dp)) {
        val bars = 4
        val barWidth = 2.dp.toPx()
        val gap = 2.dp.toPx()
        for (i in 0 until bars) {
            val t = (phase + i / bars.toFloat()) % 1f
            val heightPx = size.height * (0.35f + 0.65f * kotlin.math.sin(t * Math.PI).toFloat().let { kotlin.math.abs(it) })
            drawLine(
                color = color,
                start = Offset(i * (barWidth + gap) + barWidth / 2, size.height),
                end = Offset(i * (barWidth + gap) + barWidth / 2, (size.height - heightPx).coerceAtLeast(0f)),
                strokeWidth = barWidth,
                cap = StrokeCap.Round
            )
        }
    }
}
