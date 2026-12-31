package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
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

/** One snapshot of the live numbers under the hero; the speeds come from the core, once a second. */
data class HomeTelemetry(
    val downloadBytesPerSecond: Long = 0,
    val uploadBytesPerSecond: Long = 0,
    val pingMillis: Long = 0,
    val protocol: String = "",
    /** The recent download samples, oldest first, drawn as the sparkline. */
    val downloadHistory: List<Long> = emptyList(),
    val testing: Boolean = false,
)

private val HERO_SIZE = 304.dp

/**
 * Ghand Sheckan home, the reference design: the server card, the orbital connect core with the
 * crystal-and-bolt emblem breathing inside it, the status, and the live telemetry. The column
 * scrolls, so the proportions hold on a short phone as on a tall one.
 */
@Composable
fun MainHomeTab(
    heroState: HeroState,
    selectedServerName: String,
    selectedServerType: String,
    selectedServerDelay: Long,
    quotaText: String?,
    daysLeftText: String?,
    quotaProgress: Float?,
    onChangeServer: () -> Unit,
    onConnectToggle: () -> Unit,
    onTestSpeed: () -> Unit,
    telemetry: HomeTelemetry,
    modifier: Modifier = Modifier
) {
    val targetAccent = when {
        heroState.connected -> GhandGlass.NeonGreen
        heroState.busy -> GhandGlass.Gold
        else -> GhandGlass.Cyan
    }
    val accent by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 650),
        label = "connectionAccent"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(6.dp))

        ServerSelectorCard(
            serverName = selectedServerName,
            protocol = selectedServerType,
            ping = selectedServerDelay,
            quotaText = quotaText,
            daysLeftText = daysLeftText,
            quotaProgress = quotaProgress,
            onChangeServer = onChangeServer
        )

        Spacer(Modifier.height(18.dp))

        HeroCore(
            accent = accent,
            connected = heroState.connected,
            busy = heroState.busy,
            onConnectToggle = onConnectToggle
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = heroState.title,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                letterSpacing = 0.5.sp
            ),
            textAlign = TextAlign.Center,
            color = accent
        )
        Text(
            text = heroState.subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = GhandGlass.TextDim,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
        )

        Spacer(Modifier.height(22.dp))

        // The telemetry card with the test pill riding its bottom edge, as the reference draws it.
        Box(modifier = Modifier.fillMaxWidth()) {
            TelemetryCard(
                downloadText = if (heroState.connected && telemetry.downloadBytesPerSecond <= 0L) "0.0 Mbps" else speedText(telemetry.downloadBytesPerSecond),
                uploadText = if (heroState.connected && telemetry.uploadBytesPerSecond <= 0L) "0.0 Mbps" else speedText(telemetry.uploadBytesPerSecond),
                pingText = if (telemetry.pingMillis > 0) "${telemetry.pingMillis} ms" else "—",
                pingSubLabel = telemetry.protocol.uppercase(Locale.ROOT),
                downloadHistory = telemetry.downloadHistory,
                testing = telemetry.testing,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 22.dp)
            )
            TestSpeedPill(
                text = "LIVE TRAFFIC",
                onClick = onTestSpeed,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}

/** "48.2 Mbps" from bytes per second, "—" before anything moved; the same arithmetic as the daemon's. */
internal fun speedText(bytesPerSecond: Long): String =
    com.v2ray.ang.handler.TrafficSpeedCalculator.format(bytesPerSecond)

/** The gold pill that starts the speed test, the one action under the telemetry. */
@Composable
private fun TestSpeedPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "speedActionGlow")
    val glow by infinite.animateFloat(
        initialValue = 0.12f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "speedActionGlowAlpha"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFEEF8FF).copy(alpha = 0.94f),
                        Color(0xFFC9E5F8).copy(alpha = 0.90f),
                        Color(0xFF8FB9D8).copy(alpha = 0.88f)
                    )
                )
            )
            .clickable(onClick = onClick)
            .border(1.dp, Color.White.copy(alpha = 0.78f), RoundedCornerShape(999.dp))
            .padding(horizontal = 19.dp, vertical = 11.dp)
    ) {
        Box(
            Modifier.size(28.dp).clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.96f), GhandGlass.Gold.copy(alpha = 0.82f),
                            GhandGlass.GoldDeep.copy(alpha = 0.92f))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.72f), CircleShape),
            contentAlignment = Alignment.Center
        ) { Text("⚡", fontSize = 15.sp, color = Color(0xFF10243A)) }
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.7.sp,
            color = Color(0xFF10243A)
        )
        Spacer(Modifier.width(8.dp))
        Text("›", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10243A))
    }
}

/**
 * The active server card: what the tunnel uses, how fast it answers, what the plan still allows
 * beside the name, and the door to the server list. The rows read left to right as the reference
 * does, in every language.
 */
@Composable
internal fun ServerSelectorCard(
    serverName: String,
    protocol: String,
    ping: Long,
    quotaText: String?,
    daysLeftText: String?,
    quotaProgress: Float?,
    onChangeServer: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassPanel(RoundedCornerShape(GhandGlass.RadiusCard))
                .clickable(onClick = onChangeServer)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(R.drawable.ic_server_24dp),
                        contentDescription = null,
                        tint = GhandGlass.Cyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    LocationPinGlyph()
                    Spacer(Modifier.width(4.dp))
                    CountryFlag(serverName = serverName)
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = serverName.ifBlank { stringResource(R.string.home_pick_a_server) },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = GhandGlass.TextBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_expand_more_24dp),
                        contentDescription = stringResource(R.string.home_change_server),
                        tint = GhandGlass.TextDim
                    )
                }
                if (quotaText != null || daysLeftText != null) {
                    Spacer(Modifier.height(13.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "حجم باقی‌مانده",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GhandGlass.TextDim,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = quotaText ?: "—",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GhandGlass.Gold,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            if (quotaProgress != null) {
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    Modifier.fillMaxWidth().height(6.dp)
                                        .clip(RoundedCornerShape(99.dp))
                                        .background(Color.White.copy(alpha = 0.09f))
                                ) {
                                    Box(
                                        Modifier.fillMaxWidth(quotaProgress.coerceIn(0f, 1f))
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(GhandGlass.Cyan, GhandGlass.NeonGreen, GhandGlass.Gold)
                                                )
                                            )
                                    )
                                }
                            }
                        }
                        if (daysLeftText != null) {
                            Spacer(Modifier.width(14.dp))
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.width(92.dp)
                            ) {
                                Text(
                                    text = "زمان باقی‌مانده",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GhandGlass.TextDim
                                )
                                Text(
                                    text = daysLeftText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GhandGlass.CyanSoft,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = protocol.uppercase(Locale.ROOT).ifBlank { "VPN" },
                        style = MaterialTheme.typography.labelLarge,
                        color = GhandGlass.TextBright,
                        letterSpacing = 0.5.sp
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(width = 1.dp, height = 16.dp)
                            .background(GhandGlass.Hairline)
                    )
                    Spacer(Modifier.width(12.dp))
                    PingPill(ping)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = stringResource(R.string.home_change_server),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = GhandGlass.TextBright
                    )
                    Spacer(Modifier.width(8.dp))
                    WaveGlyph(color = GhandGlass.Cyan)
                }
            }
        }
    }
}

/**
 * The latency pill with its signal bars; the color tells the quality before the number does. The
 * number is the delay the server was last measured at through its own tunnel, so the grades are
 * those of a proxy's delay: good under 300 ms, usable to 1200, poor beyond. A server that failed
 * its measurement reads as failed, apart from one never measured.
 */
@Composable
private fun PingPill(ping: Long) {
    val color = when {
        ping == -1L -> Color(0xFFFF4B55)
        ping == 0L -> GhandGlass.TextDim
        ping <= 200L -> Color(0xFF20D987)
        ping <= 300L -> Color(0xFFF4D34E)
        ping <= 400L -> Color(0xFFFF9B42)
        else -> Color(0xFFFF4B55)
    }
    val filled = when {
        ping <= 0L -> 0
        ping <= 200L -> 4
        ping <= 300L -> 3
        ping <= 400L -> 2
        else -> 1
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(color.copy(alpha = 0.20f), color.copy(alpha = 0.08f))))
            .border(1.dp, color.copy(alpha = 0.30f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                for (bar in 1..4) {
                    Box(
                        modifier = Modifier
                            .size(width = 3.dp, height = (4 + bar * 2.5).dp)
                            .background(
                                if (bar <= filled) color else color.copy(alpha = 0.16f),
                                RoundedCornerShape(2.dp)
                            )
                    )
                }
            }
            if (ping == 0L) {
                Box(
                    Modifier.width(22.dp).height(2.dp)
                        .graphicsLayer { rotationZ = -32f }
                        .background(GhandGlass.TextBright, RoundedCornerShape(99.dp))
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = when {
                ping == -1L -> "FAILED"
                ping > 0L -> "$ping ms"
                else -> "—"
            },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = color
        )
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
    Canvas(modifier = Modifier.size(width = 20.dp, height = 14.dp)) {
        val bars = 4
        val barWidth = 2.5.dp.toPx()
        val gap = 2.5.dp.toPx()
        for (i in 0 until bars) {
            val t = (phase + i / bars.toFloat()) % 1f
            val heightPx = size.height * (0.35f + 0.65f * kotlin.math.abs(kotlin.math.sin(t * Math.PI)).toFloat())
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

/**
 * The orbital connect core: a segmented telemetry ring with node dots that turns while connected,
 * a faint dashed ring, a thick inner glow ring, and the emblem breathing in the middle. One touch
 * runs the whole smart flow.
 */
@Composable
private fun HeroCore(
    accent: Color,
    connected: Boolean,
    busy: Boolean,
    onConnectToggle: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val infinite = rememberInfiniteTransition(label = "hero")
    val orbit by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (connected) 12_000 else 26_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )
    val breathe by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (connected) 1.04f else if (busy) 1.025f else 1.012f,
        animationSpec = infiniteRepeatable(tween(if (connected) 2200 else 3600, easing = LinearEasing), RepeatMode.Reverse),
        label = "breathe"
    )
    val bloom by infinite.animateFloat(
        initialValue = if (connected) 0.35f else 0.14f,
        targetValue = if (connected) 0.6f else 0.24f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "bloom"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(HERO_SIZE)
            .graphicsLayer {
                val scale = if (pressed) 0.96f else breathe
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onConnectToggle()
            }
    ) {
        // The radial bloom behind the rings, breathing with the state.
        Box(
            modifier = Modifier
                .size(HERO_SIZE)
                .graphicsLayer { alpha = bloom }
                .background(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0.12f), Color.Transparent)
                    ),
                    CircleShape
                )
        )
        Canvas(modifier = Modifier.size(HERO_SIZE)) {
            val centerOffset = Offset(size.width / 2, size.height / 2)
            // Outer segmented telemetry ring with node dots.
            val rOuter = size.minDimension / 2 - 6.dp.toPx()
            val segments = if (connected) 14 else 10
            val gapDeg = if (connected) 7f else 13f
            val segDeg = 360f / segments - gapDeg
            val strokeOuter = 4.dp.toPx()
            for (i in 0 until segments) {
                val start = orbit + i * (segDeg + gapDeg)
                val color = if (connected) {
                    if (i % 3 == 0) GhandGlass.CyanSoft else accent
                } else {
                    if (i % 4 == 0) GhandGlass.Gold.copy(alpha = 0.68f)
                    else GhandGlass.Cyan.copy(alpha = 0.52f)
                }
                drawArc(
                    color = color,
                    startAngle = start,
                    sweepAngle = segDeg,
                    useCenter = false,
                    topLeft = Offset(centerOffset.x - rOuter, centerOffset.y - rOuter),
                    size = androidx.compose.ui.geometry.Size(rOuter * 2, rOuter * 2),
                    style = Stroke(width = strokeOuter, cap = StrokeCap.Round)
                )
                val nodeRad = Math.toRadians((start + segDeg / 2).toDouble())
                drawCircle(
                    color = color.copy(alpha = 0.9f),
                    radius = if (connected) 4.dp.toPx() else 2.5.dp.toPx(),
                    center = Offset(
                        (centerOffset.x + rOuter * kotlin.math.cos(nodeRad)).toFloat(),
                        (centerOffset.y + rOuter * kotlin.math.sin(nodeRad)).toFloat()
                    )
                )
            }
            // Faint dashed ring between the two.
            val rDash = size.minDimension / 2 - 26.dp.toPx()
            drawCircle(
                color = accent.copy(alpha = 0.25f),
                radius = rDash,
                center = centerOffset,
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 8.dp.toPx()), -orbit * 0.6f)
                )
            )
            // Three orbital ellipses and moving signal nodes, visible in both VPN states.
            val orbitWidth = size.width * 0.88f
            val orbitHeight = size.height * 0.34f
            for (index in 0..2) {
                val tilt = orbit * (if (connected) 0.42f else 0.18f) + index * 60f
                rotate(degrees = tilt, pivot = centerOffset) {
                    drawOval(
                        color = if (connected && index == 1) GhandGlass.NeonGreen.copy(alpha = 0.34f)
                        else if (connected) GhandGlass.Cyan.copy(alpha = 0.30f)
                        else GhandGlass.Cyan.copy(alpha = 0.16f),
                        topLeft = Offset(centerOffset.x - orbitWidth / 2, centerOffset.y - orbitHeight / 2),
                        size = androidx.compose.ui.geometry.Size(orbitWidth, orbitHeight),
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                    val nodeAngle = Math.toRadians((orbit * (if (connected) 1.2f else 0.32f) + index * 113f).toDouble())
                    drawCircle(
                        color = if (connected && index == 1) GhandGlass.NeonGreen
                        else if (connected) GhandGlass.CyanSoft else GhandGlass.Gold.copy(alpha = 0.7f),
                        radius = if (connected) 4.dp.toPx() else 2.5.dp.toPx(),
                        center = Offset(
                            (centerOffset.x + orbitWidth / 2 * kotlin.math.cos(nodeAngle)).toFloat(),
                            (centerOffset.y + orbitHeight / 2 * kotlin.math.sin(nodeAngle)).toFloat()
                        )
                    )
                }
            }
            // Fine circuit particles around the core.
            for (index in 0 until 18) {
                val angle = Math.toRadians((orbit * 0.7f + index * 20f).toDouble())
                val radius = size.minDimension * (0.39f + (index % 3) * 0.025f)
                drawCircle(
                    color = GhandGlass.CyanSoft.copy(alpha = if (connected) {
                        if (index % 3 == 0) 0.65f else 0.22f
                    } else if (index % 5 == 0) 0.30f else 0.08f),
                    radius = if (connected && index % 3 == 0) 1.8.dp.toPx() else 1.dp.toPx(),
                    center = Offset(
                        (centerOffset.x + radius * kotlin.math.cos(angle)).toFloat(),
                        (centerOffset.y + radius * kotlin.math.sin(angle)).toFloat()
                    )
                )
            }
            // The thick inner glow ring.
            val rInner = size.minDimension / 2 - 40.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, accent.copy(alpha = 0.25f), accent),
                    center = centerOffset,
                    radius = rInner
                ),
                radius = rInner,
                center = centerOffset,
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            )
            if (busy) {
                drawArc(
                    color = GhandGlass.Gold,
                    startAngle = orbit * 4f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(centerOffset.x - rInner, centerOffset.y - rInner),
                    size = androidx.compose.ui.geometry.Size(rInner * 2, rInner * 2),
                    style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        // Floating telemetry labels stay upright outside the rotating emblem.
        Box(Modifier.size(HERO_SIZE), contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier.align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF0C1B2D).copy(alpha = 0.78f))
                    .border(1.dp, accent.copy(alpha = 0.38f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 11.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(5.dp).clip(CircleShape).background(accent))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = when { busy -> "ESTABLISHING LINK"; connected -> "SECURE TUNNEL"; else -> "SYSTEM STANDBY" },
                    color = GhandGlass.TextBright,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.25.sp
                )
            }
            Row(
                modifier = Modifier.align(Alignment.BottomCenter)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFF0C1B2D).copy(alpha = 0.76f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (connected) "ENCRYPTED • ONLINE" else if (busy) "NEGOTIATING" else "TAP TO CONNECT",
                    color = accent.copy(alpha = 0.96f),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.05.sp
                )
            }
        }
        // The emblem remains upright; only the fine optical rings orbit around it.
        Box(Modifier.size(196.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(196.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 3.dp.toPx()
                rotate(orbit, center) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(Color.Transparent, GhandGlass.CyanSoft, Color.White, accent, GhandGlass.Gold, Color.Transparent)
                        ),
                        startAngle = 12f,
                        sweepAngle = 286f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = Color.White.copy(alpha = 0.48f),
                        startAngle = 195f,
                        sweepAngle = 42f,
                        useCenter = false,
                        topLeft = Offset(center.x - radius + 7.dp.toPx(), center.y - radius + 7.dp.toPx()),
                        size = androidx.compose.ui.geometry.Size((radius - 7.dp.toPx()) * 2f, (radius - 7.dp.toPx()) * 2f),
                        style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }
            // The connection control is built as a luminous glass instrument, not a flat icon.
            Box(
                modifier = Modifier.size(180.dp)
                    .graphicsLayer {
                        shadowElevation = if (pressed) 12.dp.toPx() else 30.dp.toPx()
                        shape = CircleShape
                        clip = false
                    }
                    .background(
                        Brush.sweepGradient(
                            listOf(
                                Color.White.copy(alpha = 0.96f),
                                GhandGlass.CyanSoft.copy(alpha = 0.92f),
                                accent.copy(alpha = 0.94f),
                                GhandGlass.Gold.copy(alpha = 0.82f),
                                Color.White.copy(alpha = 0.72f),
                                GhandGlass.CyanSoft.copy(alpha = 0.92f)
                            )
                        ), CircleShape
                    )
                    .padding(2.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF345A78).copy(alpha = 0.98f),
                                Color(0xFF172A43).copy(alpha = 0.99f),
                                Color(0xFF091522))
                        ), CircleShape
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.42f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(170.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.10f), Color.Transparent)
                            ), CircleShape
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_emblem),
                        contentDescription = stringResource(R.string.acc_start),
                        modifier = Modifier.size(150.dp)
                    )
                    // Moving glass reflections and tiny instrument marks add depth without
                    // rotating or distorting the brand emblem itself.
                    Canvas(Modifier.size(170.dp)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f - 5.dp.toPx()
                        rotate(-orbit * 1.35f, c) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(Color.Transparent, Color.White.copy(alpha = 0.82f),
                                        GhandGlass.CyanSoft.copy(alpha = 0.65f), Color.Transparent)
                                ),
                                startAngle = 205f,
                                sweepAngle = 92f,
                                useCenter = false,
                                topLeft = Offset(c.x - r, c.y - r),
                                size = androidx.compose.ui.geometry.Size(r * 2f, r * 2f),
                                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            )
                            for (i in 0..5) {
                                val angle = Math.toRadians((i * 60.0) - 90.0)
                                drawCircle(
                                    color = if (connected) GhandGlass.NeonGreen.copy(alpha = 0.9f)
                                    else Color.White.copy(alpha = 0.72f),
                                    radius = if (i % 2 == 0) 2.dp.toPx() else 1.dp.toPx(),
                                    center = Offset(
                                        (c.x + r * kotlin.math.cos(angle)).toFloat(),
                                        (c.y + r * kotlin.math.sin(angle)).toFloat()
                                    )
                                )
                            }
                        }
                        // A narrow specular streak glides over the upper glass surface.
                        drawArc(
                            color = Color.White.copy(alpha = if (pressed) 0.62f else 0.30f),
                            startAngle = 218f + orbit * 0.18f,
                            sweepAngle = 38f,
                            useCenter = false,
                            topLeft = Offset(c.x - r * 0.82f, c.y - r * 0.82f),
                            size = androidx.compose.ui.geometry.Size(r * 1.64f, r * 1.64f),
                            style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }
    }
}
