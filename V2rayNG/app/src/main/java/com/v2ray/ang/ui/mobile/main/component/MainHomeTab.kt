package com.v2ray.ang.ui.mobile.main.component

import kotlin.math.sin
import kotlin.math.cos
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
    onChangeServer: () -> Unit,
    onConnectToggle: () -> Unit,
    onTestSpeed: () -> Unit,
    telemetry: HomeTelemetry,
    modifier: Modifier = Modifier
) {
    val accent = when {
        heroState.connected -> GhandGlass.NeonGreen
        heroState.busy -> GhandGlass.Gold
        else -> GhandGlass.Cyan
    }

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
                downloadText = speedText(telemetry.downloadBytesPerSecond),
                uploadText = speedText(telemetry.uploadBytesPerSecond),
                pingText = pingText(telemetry.pingMillis),
                pingSubLabel = telemetry.protocol.uppercase(Locale.ROOT),
                downloadHistory = telemetry.downloadHistory,
                testing = telemetry.testing,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 22.dp)
            )
            TestSpeedPill(
                text = stringResource(
                    if (telemetry.testing) R.string.telemetry_testing else R.string.telemetry_test_speed
                ),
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

/** The latency as the screen prints it, in the app's language; a cross after a failed one, a dash before any. */
@Composable
private fun pingText(millis: Long): String = when {
        millis > 0 -> stringResource(R.string.ping_value, millis.toInt())
        millis < 0 -> "✕"
        else -> stringResource(R.string.telemetry_no_data)
    }

/** The gold pill that starts the speed test, the one action under the telemetry. */
@Composable
private fun TestSpeedPill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Brush.verticalGradient(listOf(GhandGlass.Gold, GhandGlass.GoldDeep)))
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_bolt_24dp),
            contentDescription = null,
            tint = Color(0xFF062033),
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF062033)
        )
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
    onChangeServer: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(GhandGlass.RadiusCard))
                .glassPanel(RoundedCornerShape(GhandGlass.RadiusCard))
                .drawWithContent {
                    drawContent()
                    // The light catching the top and bottom rims of the glass.
                    val glow = Brush.horizontalGradient(
                        listOf(Color.Transparent, GhandGlass.Cyan.copy(alpha = 0.8f), Color.Transparent)
                    )
                    drawRect(glow, size = Size(size.width, 1.5.dp.toPx()))
                    drawRect(glow, topLeft = Offset(0f, size.height - 1.5.dp.toPx()), size = Size(size.width, 1.5.dp.toPx()))
                }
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
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = serverName.ifBlank { stringResource(R.string.home_pick_a_server) },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = GhandGlass.TextBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    val plan = listOfNotNull(quotaText, daysLeftText)
                    if (plan.isNotEmpty()) {
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            plan.forEach { line ->
                                Text(
                                    text = line,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GhandGlass.Gold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        painter = painterResource(R.drawable.ic_expand_more_24dp),
                        contentDescription = stringResource(R.string.home_change_server),
                        tint = GhandGlass.TextDim
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = protocol.uppercase(Locale.ROOT).ifBlank { stringResource(R.string.telemetry_no_data) },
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
        ping < 0 -> Color(0xFFF43F5E)
        ping <= 0 -> GhandGlass.TextDim
        ping < 700 -> GhandGlass.NeonGreen
        ping < 1200 -> GhandGlass.Gold
        else -> Color(0xFFF43F5E)
    }
    val filled = when {
        ping <= 0 -> 0
        ping < 300 -> 4
        ping < 700 -> 3
        ping < 1200 -> 2
        else -> 1
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(color.copy(alpha = 0.18f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (bar in 1..4) {
                Box(
                    modifier = Modifier
                        .size(width = 3.dp, height = (4 + bar * 2.5).dp)
                        .background(
                            if (bar <= filled) color else color.copy(alpha = 0.25f),
                            RoundedCornerShape(1.dp)
                        )
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = pingText(ping),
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
 * The orbital connect core: faint orbits, a segmented outer ring with node dots that turns while
 * connected or connecting, a thick glowing inner ring and the emblem breathing in the middle.
 * One touch runs the whole smart flow.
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
    val pressScale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")

    // The ring keeps its angle when the connection drops, and only runs while there is work to show.
    val orbit = remember { Animatable(0f) }
    LaunchedEffect(connected, busy) {
        if (!connected && !busy) return@LaunchedEffect
        val turnMillis = if (busy) 4_000 else 14_000
        while (true) {
            orbit.animateTo(orbit.value + 360f, tween(turnMillis, easing = LinearEasing))
            orbit.snapTo(orbit.value % 360f)
        }
    }
    val breathe = rememberInfiniteTransition(label = "hero").animateFloat(
        initialValue = 1f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe"
    )
    val heroSize = (LocalConfiguration.current.screenHeightDp * 0.37f).coerceIn(232f, 310f).dp

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(heroSize)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clickable(interactionSource = interaction, indication = null) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onConnectToggle()
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val half = size.minDimension / 2
            val turn = orbit.value
            val cyan = GhandGlass.Cyan

            fun arc(radius: Float, start: Float, sweep: Float, color: Color, width: Float) = drawArc(
                color = color,
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = width, cap = StrokeCap.Round)
            )

            fun dot(radius: Float, degrees: Float, color: Color) {
                val rad = Math.toRadians(degrees.toDouble())
                val at = Offset(
                    center.x + radius * cos(rad).toFloat(),
                    center.y + radius * sin(rad).toFloat()
                )
                drawCircle(color.copy(alpha = 0.3f), radius = 7.dp.toPx(), center = at)
                drawCircle(color, radius = 3.5.dp.toPx(), center = at)
            }

            // The soft light of the core, gone before the edge so no disc shows.
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(accent.copy(alpha = if (connected) 0.28f else 0.14f), Color.Transparent),
                    center = center,
                    radius = half
                ),
                radius = half
            )
            // Faint guide circles and two tilted orbits.
            listOf(0.92f, 0.80f).forEach {
                drawCircle(GhandGlass.Hairline, radius = half * it, style = Stroke(1.dp.toPx()))
            }
            listOf(24f, -24f).forEach { tilt ->
                rotate(tilt) {
                    drawOval(
                        color = cyan.copy(alpha = 0.22f),
                        topLeft = Offset(center.x - half * 0.90f, center.y - half * 0.36f),
                        size = Size(half * 1.80f, half * 0.72f),
                        style = Stroke(1.dp.toPx())
                    )
                }
            }
            // Outer segmented ring with its node dots.
            val outer = half - 8.dp.toPx()
            listOf(150f to 60f, 228f to 38f, 330f to 60f, 48f to 38f).forEachIndexed { i, (start, sweep) ->
                val color = if (i < 2) cyan else accent
                arc(outer, turn + start, sweep, color.copy(alpha = 0.85f), 2.dp.toPx())
                dot(outer, turn + start, color)
                dot(outer, turn + start + sweep, color)
            }
            // The bright counter-turning arcs.
            val middle = half * 0.74f
            arc(middle, 270f - turn, 105f, accent, 4.dp.toPx())
            arc(middle, 100f - turn, 85f, cyan, 4.dp.toPx())
            dot(middle, 270f - turn + 105f, accent)
            dot(middle, 100f - turn, cyan)
            // The thick glowing inner ring.
            val inner = half * 0.63f
            listOf(20.dp to 0.08f, 13.dp to 0.16f, 6.dp to 0.95f).forEach { (width, alpha) ->
                drawCircle(accent.copy(alpha = alpha), radius = inner, style = Stroke(width.toPx()))
            }
            drawCircle(GhandGlass.TextBright.copy(alpha = 0.55f), radius = inner, style = Stroke(1.5.dp.toPx()))
            if (busy) arc(inner, turn * 2f, 90f, GhandGlass.TextBright, 6.dp.toPx())
        }
        // The emblem is cut out of its backdrop, so it floats in the light with no edge around it.
        Image(
            painter = painterResource(R.drawable.ic_emblem),
            contentDescription = stringResource(if (connected) R.string.acc_stop else R.string.acc_start),
            modifier = Modifier
                .size(heroSize * 0.62f)
                .graphicsLayer {
                    scaleX = breathe.value
                    scaleY = breathe.value
                }
        )
    }
}
