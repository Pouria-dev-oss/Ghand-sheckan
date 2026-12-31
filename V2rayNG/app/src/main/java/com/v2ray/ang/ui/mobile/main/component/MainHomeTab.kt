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
import kotlin.math.cos
import kotlin.math.sin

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
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassPanel(RoundedCornerShape(28.dp), alpha = 0.40f)
                .padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), Color(0xFF6DA7D4).copy(alpha = 0.24f), Color(0xFF122641).copy(alpha = 0.80f))))
                    .border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(17.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(painter = painterResource(R.drawable.ic_emblem), contentDescription = null, modifier = Modifier.size(31.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("GHAND SHECKAN", color = GhandGlass.TextBright, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.8.sp)
                Text("PRIVATE NETWORK", color = GhandGlass.TextDim, fontSize = 9.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.55.sp)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.045f))
                    .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                Box(Modifier.size(6.dp).background(targetAccent, CircleShape))
                Spacer(Modifier.width(7.dp))
                Text(
                    if (heroState.connected) "ONLINE" else if (heroState.busy) "LINKING" else "READY",
                    color = GhandGlass.TextDim, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp
                )
            }
        }

        Spacer(Modifier.height(16.dp))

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
                        Color(0xFFEAF7FF).copy(alpha = 0.20f + glow * 0.30f),
                        Color(0xFF9BC8E8).copy(alpha = 0.13f + glow * 0.16f),
                        Color(0xFF142B42).copy(alpha = 0.78f)
                    )
                )
            )
            .background(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color(0xFF79BCE8).copy(alpha = 0.07f))
                )
            )
            .clickable(onClick = onClick)
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.12f))), RoundedCornerShape(999.dp))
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
        ) { Text("⚡", fontSize = 15.sp, color = Color(0xFFEAF6FF)) }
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
    val infinite = rememberInfiniteTransition(label = "glassConnect")
    val rotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (connected) 42000 else 56000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "glassConnectOrbit"
    )
    val breathe by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (connected) 1.018f else 1.008f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (connected) 3000 else 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glassConnectBreath"
    )
    val light by infinite.animateFloat(
        initialValue = 0.16f,
        targetValue = if (connected) 0.34f else 0.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glassConnectLight"
    )
    val reflectionTravel by infinite.animateFloat(
        initialValue = -46f,
        targetValue = 46f,
        animationSpec = infiniteRepeatable(
            animation = tween(6200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glassLensReflectionTravel"
    )
    val reflectionPulse by infinite.animateFloat(
        initialValue = 0.62f,
        targetValue = 0.94f,
        animationSpec = infiniteRepeatable(
            animation = tween(3100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glassLensReflectionPulse"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(300.dp)
            .graphicsLayer {
                val scale = if (pressed) 0.975f else breathe
                scaleX = scale
                scaleY = scale
            }
            .clickable(interactionSource = interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onConnectToggle()
            }
    ) {
        // A broad, soft bloom sits behind the hardware-like glass rings.
        Box(
            Modifier.size(298.dp).background(
                Brush.radialGradient(
                    listOf(
                        Color.White.copy(alpha = light * 0.78f),
                        accent.copy(alpha = light * 0.62f),
                        Color(0xFF7D9FC8).copy(alpha = 0.07f),
                        Color.Transparent
                    )
                ),
                CircleShape
            )
        )
        Canvas(Modifier.size(282.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 5.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)
                ),
                radius = radius,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = radius - 8.dp.toPx(),
                center = center,
                style = Stroke(width = 0.8.dp.toPx())
            )
            rotate(rotation) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            accent.copy(alpha = 0.08f),
                            accent.copy(alpha = 0.88f),
                            Color.White.copy(alpha = 0.92f),
                            Color.Transparent
                        )
                    ),
                    startAngle = 0f,
                    sweepAngle = 58f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(
                    color = accent.copy(alpha = 0.82f),
                    radius = 2.6.dp.toPx(),
                    center = Offset(center.x, center.y - radius)
                )
            }
            if (connected || busy) {
                val energyAlpha = if (connected) 0.64f else 0.34f
                val orbitRadius = radius - 18.dp.toPx()
                // A single slow, polished highlight replaces the busy sci-fi particle field.
                rotate(rotation * 0.72f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            listOf(Color.Transparent, accent.copy(alpha = 0.06f), accent.copy(alpha = energyAlpha), Color.White.copy(alpha = 0.92f), Color.Transparent)
                        ),
                        startAngle = 8f,
                        sweepAngle = 112f,
                        useCenter = false,
                        topLeft = Offset(center.x - orbitRadius, center.y - orbitRadius),
                        size = androidx.compose.ui.geometry.Size(orbitRadius * 2f, orbitRadius * 2f),
                        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                rotate(-rotation * 0.32f) {
                    drawArc(
                        color = Color.White.copy(alpha = if (connected) 0.24f else 0.12f),
                        startAngle = 154f,
                        sweepAngle = 64f,
                        useCenter = false,
                        topLeft = Offset(center.x - orbitRadius + 10.dp.toPx(), center.y - orbitRadius + 10.dp.toPx()),
                        size = androidx.compose.ui.geometry.Size((orbitRadius - 10.dp.toPx()) * 2f, (orbitRadius - 10.dp.toPx()) * 2f),
                        style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                val glintAngle = Math.toRadians(rotation.toDouble())
                val glint = Offset(
                    center.x + kotlin.math.cos(glintAngle).toFloat() * orbitRadius,
                    center.y + kotlin.math.sin(glintAngle).toFloat() * orbitRadius
                )
                drawCircle(Color.White.copy(alpha = energyAlpha), 2.2.dp.toPx(), glint)
                drawCircle(
                    color = accent.copy(alpha = if (connected) 0.10f else 0.04f),
                    radius = radius * 0.70f,
                    center = center,
                    style = Stroke(width = if (connected) 4.dp.toPx() else 1.5.dp.toPx())
                )
            }
            drawArc(
                color = Color.White.copy(alpha = 0.12f),
                startAngle = 202f,
                sweepAngle = 116f,
                useCenter = false,
                topLeft = Offset(center.x - radius + 12.dp.toPx(), center.y - radius + 12.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(
                    (radius - 12.dp.toPx()) * 2f,
                    (radius - 12.dp.toPx()) * 2f
                ),
                style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Layered lens: a dark outer shell, a cool metallic bevel and a deep optical centre.
        Box(
            Modifier.size(228.dp)
                .graphicsLayer {
                    shadowElevation = if (pressed) 12.dp.toPx() else 30.dp.toPx()
                    shape = CircleShape
                    clip = false
                }
                .background(
                    Brush.linearGradient(
                        if (connected) listOf(Color(0xFFB9FFE0), Color(0xFF42D9A0), Color(0xFF087B69), Color(0xFF31BFA0), Color(0xFF06483F)) else listOf(Color(0xFF26394F), Color(0xFF142338), Color(0xFF081321), Color(0xFF1B2B40), Color(0xFF050B14))
                    ),
                    CircleShape
                )
                .border(1.2.dp, Color.White.copy(alpha = 0.58f), CircleShape)
                .padding(2.dp)
                .background(
                    Brush.radialGradient(
                        if (connected) listOf(Color(0xFF9CFFDA), Color(0xFF1A9F83), Color(0xFF06463F)) else listOf(Color(0xFF30445D), Color(0xFF17283E), Color(0xFF070F1B))
                    ),
                    CircleShape
                )
                .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                .padding(8.dp)
                .background(
                    Brush.radialGradient(
                        if (connected) listOf(Color(0xFF65E8B8), Color(0xFF087D6D), Color(0xFF04372F)) else listOf(Color(0xFF1B2C43), Color(0xFF0C1B2D), Color(0xFF030914))
                    ),
                    CircleShape
                )
                .border(1.dp, Color.White.copy(alpha = 0.11f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 5.dp.toPx()
                drawArc(
                    brush = Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.30f), Color.Transparent)
                    ),
                    startAngle = 202f,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = if (connected) Color(0xFFB9FFE0).copy(alpha = 0.95f) else Color(0xFFFF7185).copy(alpha = 0.82f),
                    startAngle = 25f,
                    sweepAngle = if (busy) 112f else 48f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            // A secondary low-contrast reflection adds depth without obscuring the emblem.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp)
                    .fillMaxWidth(0.52f)
                    .height(18.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.12f),
                                Color.White.copy(alpha = 0.24f)
                            )
                        )
                    )
            )
            // The main specular streak glides continuously across the lens; it never snaps back.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .graphicsLayer {
                        translationX = reflectionTravel.dp.toPx()
                        rotationZ = -11f
                        alpha = reflectionPulse
                    }
                    .fillMaxWidth(0.68f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.48f),
                                Color(0xFFD9F0FF).copy(alpha = 0.20f),
                                Color.Transparent
                            )
                        )
                    )
            )
            // A fine glint on the upper rim completes the polished optical edge.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 5.dp)
                    .fillMaxWidth(0.34f)
                    .height(2.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.88f), Color.Transparent)
                        )
                    )
            )
            Image(
                painter = painterResource(R.drawable.ic_emblem),
                contentDescription = stringResource(R.string.acc_start),
                modifier = Modifier.size(170.dp)
            )
        }

        val statusFill = when {
            busy -> Color(0xFF5A4522)
            connected -> Color(0xFF174B3D)
            else -> Color(0xFF18314A)
        }
        val statusText = when {
            busy -> Color(0xFFFFD99A)
            connected -> Color(0xFFB8F5D9)
            else -> Color(0xFFD5E9FA)
        }
        Box(
            Modifier.align(Alignment.BottomCenter)
                .clip(RoundedCornerShape(999.dp))
                .background(statusFill)
                .border(
                    1.dp,
                    when {
                        busy -> GhandGlass.Gold.copy(alpha = 0.72f)
                        connected -> GhandGlass.NeonGreen.copy(alpha = 0.78f)
                        else -> GhandGlass.Cyan.copy(alpha = 0.52f)
                    },
                    RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 17.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(8.dp)
                        .background(statusText, CircleShape)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        busy -> "CONNECTING"
                        connected -> "VPN CONNECTED"
                        else -> "VPN DISCONNECTED"
                    },
                    color = statusText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.05.sp
                )
            }
        }
    }
}
