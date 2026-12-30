package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.handler.SpeedTestManager
import java.util.Locale

@Composable
fun MainSpeedTab(
    phase: SpeedTestManager.Phase,
    history: List<SpeedTestManager.Phase.Done>,
    onStart: () -> Unit,
    currentPingMs: Long,
    pingTesting: Boolean,
    onTestPing: () -> Unit,
    modifier: Modifier = Modifier
) {
    val running = phase is SpeedTestManager.Phase.Downloading || phase is SpeedTestManager.Phase.Uploading
    val infinite = rememberInfiniteTransition(label = "speedScreen")
    val sweep by infinite.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "speedSweep"
    )
    val done = phase as? SpeedTestManager.Phase.Done
    val accent = when (phase) {
        is SpeedTestManager.Phase.Downloading -> GhandGlass.NeonGreen
        is SpeedTestManager.Phase.Uploading -> GhandGlass.Cyan
        is SpeedTestManager.Phase.Failed -> Color(0xFFFF5875)
        else -> GhandGlass.Cyan
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("NETWORK DIAGNOSTICS", color = GhandGlass.CyanSoft,
                    style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.speed_tab_title), color = GhandGlass.TextBright,
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Live connection performance", color = GhandGlass.TextDim,
                    style = MaterialTheme.typography.bodyMedium)
            }
            Box(Modifier.size(52.dp).clip(CircleShape)
                .background(GhandGlass.Cyan.copy(alpha = 0.12f))
                .border(1.dp, GhandGlass.Cyan.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_gauge_24dp), null, tint = GhandGlass.CyanSoft,
                    modifier = Modifier.size(27.dp))
            }
        }
        Spacer(Modifier.height(18.dp))

        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1A354A), Color(0xFF1B2941), Color(0xFF25233E))))
                .border(1.dp, GhandGlass.Cyan.copy(alpha = 0.24f), RoundedCornerShape(26.dp))
                .padding(vertical = 22.dp, horizontal = 16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text(
                    when (phase) {
                        is SpeedTestManager.Phase.Downloading -> "DOWNLOADING"
                        is SpeedTestManager.Phase.Uploading -> "UPLOADING"
                        is SpeedTestManager.Phase.Done -> "TEST COMPLETE"
                        is SpeedTestManager.Phase.Failed -> "TEST FAILED"
                        else -> "READY TO TEST"
                    },
                    color = accent, style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 2.sp, fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(14.dp))
                SpeedGauge(phase = phase, sweep = if (running) sweep else 0f, running = running)
                Spacer(Modifier.height(16.dp))
                Text(
                    text = when (phase) {
                        is SpeedTestManager.Phase.Downloading -> stringResource(R.string.speed_tab_downloading)
                        is SpeedTestManager.Phase.Uploading -> stringResource(R.string.speed_tab_uploading)
                        is SpeedTestManager.Phase.Failed -> stringResource(R.string.speed_tab_failed)
                        else -> stringResource(R.string.speed_tab_subtitle)
                    },
                    style = MaterialTheme.typography.bodySmall, color = GhandGlass.TextDim,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
            ResultTile(stringResource(R.string.telemetry_download), done?.let { "${fmt(it.downloadMbps)} Mbps" } ?: "—",
                GhandGlass.NeonGreen, R.drawable.ic_cloud_download_24dp, Modifier.weight(1f))
            ResultTile(stringResource(R.string.telemetry_upload), done?.let { "${fmt(it.uploadMbps)} Mbps" } ?: "—",
                GhandGlass.Cyan, R.drawable.ic_file_24dp, Modifier.weight(1f))
            ResultTile(stringResource(R.string.telemetry_ping), currentPingMs.takeIf { it > 0 }?.let { "$it ms" }
                ?: done?.let { "${it.pingMs} ms" } ?: "—",
                GhandGlass.Gold, R.drawable.ic_stopwatch_24dp, Modifier.weight(1f))
        }

        Spacer(Modifier.height(16.dp))
        ActionButton(
            title = stringResource(if (running) R.string.speed_tab_running else R.string.speed_tab_start),
            subtitle = "Measure download, upload and latency",
            icon = "⚡",
            accent = GhandGlass.Gold,
            enabled = !running,
            onClick = onStart,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        ActionButton(
            title = if (pingTesting) "CHECKING SERVER PING…" else "TEST SERVER PING",
            subtitle = "Measure latency to the selected VPN server",
            icon = "◉",
            accent = GhandGlass.Cyan,
            enabled = !pingTesting && !running,
            onClick = onTestPing,
            modifier = Modifier.fillMaxWidth()
        )

        if (history.isNotEmpty()) {
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.speed_tab_history), color = GhandGlass.TextBright,
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                Text("LAST 8 TESTS", color = GhandGlass.TextDim, style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(10.dp))
            Column(Modifier.fillMaxWidth().glassPanel(RoundedCornerShape(20.dp), alpha = 0.62f)
                .padding(horizontal = 14.dp, vertical = 6.dp)) {
                history.forEachIndexed { index, run ->
                    Row(verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp)) {
                        Box(Modifier.size(34.dp).clip(CircleShape)
                            .background(GhandGlass.NeonGreen.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                            Text("✓", color = GhandGlass.NeonGreen, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${fmt(run.downloadMbps)} Mbps ↓", color = GhandGlass.TextBright,
                                fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            Text("${fmt(run.uploadMbps)} Mbps ↑  •  ${run.pingMs} ms",
                                color = GhandGlass.TextDim, style = MaterialTheme.typography.labelSmall)
                        }
                        Text("#${index + 1}", color = GhandGlass.TextDim, style = MaterialTheme.typography.labelSmall)
                    }
                    if (index != history.lastIndex) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(GhandGlass.Hairline))
                    }
                }
            }
        }
        Spacer(Modifier.height(22.dp))
    }
}

private fun fmt(mbps: Double): String =
    if (mbps >= 100.0) mbps.toInt().toString() else String.format(Locale.US, "%.1f", mbps)

@Composable
private fun SpeedGauge(phase: SpeedTestManager.Phase, sweep: Float, running: Boolean) {
    val accent = when (phase) {
        is SpeedTestManager.Phase.Downloading -> GhandGlass.NeonGreen
        is SpeedTestManager.Phase.Uploading -> GhandGlass.Cyan
        is SpeedTestManager.Phase.Failed -> Color(0xFFFF5875)
        else -> GhandGlass.Cyan
    }
    val centerText = when (phase) {
        is SpeedTestManager.Phase.Downloading -> "${phase.bytesSoFar / 1_000_000}"
        is SpeedTestManager.Phase.Uploading -> "${phase.bytesSoFar / 1_000_000}"
        is SpeedTestManager.Phase.Done -> fmt(phase.downloadMbps)
        else -> "—"
    }
    val unit = when (phase) {
        is SpeedTestManager.Phase.Downloading -> "MB ↓"
        is SpeedTestManager.Phase.Uploading -> "MB ↑"
        is SpeedTestManager.Phase.Done -> "Mbps ↓"
        else -> "Mbps"
    }
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(224.dp)) {
        Canvas(Modifier.size(224.dp)) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = size.minDimension / 2 - 12.dp.toPx()
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent)), radius = radius + 10.dp.toPx(), center = center)
            drawCircle(GhandGlass.Panel.copy(alpha = 0.8f), radius = radius - 7.dp.toPx(), center = center)
            drawCircle(GhandGlass.Hairline, radius = radius - 7.dp.toPx(), center = center, style = Stroke(1.dp.toPx()))
            drawCircle(accent.copy(alpha = 0.14f), radius = radius, center = center, style = Stroke(7.dp.toPx()))
            if (running) {
                drawArc(Brush.sweepGradient(listOf(Color.Transparent, accent, accent, Color.Transparent)),
                    sweep, 285f, false, Offset(center.x - radius, center.y - radius),
                    Size(radius * 2, radius * 2), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
            } else if (phase is SpeedTestManager.Phase.Done) {
                drawArc(accent, -90f, 290f, false, Offset(center.x - radius, center.y - radius),
                    Size(radius * 2, radius * 2), style = Stroke(7.dp.toPx(), cap = StrokeCap.Round))
            } else {
                for (i in 0 until 36) {
                    val angle = Math.toRadians((i * 10.0) - 90.0)
                    val inner = radius - if (i % 3 == 0) 13.dp.toPx() else 9.dp.toPx()
                    drawLine(GhandGlass.Cyan.copy(alpha = if (i % 3 == 0) 0.8f else 0.25f),
                        Offset(center.x + inner * kotlin.math.cos(angle).toFloat(), center.y + inner * kotlin.math.sin(angle).toFloat()),
                        Offset(center.x + radius * kotlin.math.cos(angle).toFloat(), center.y + radius * kotlin.math.sin(angle).toFloat()),
                        strokeWidth = if (i % 3 == 0) 2.dp.toPx() else 1.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(centerText, color = GhandGlass.TextBright, fontSize = 39.sp,
                fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
            Text(unit, color = GhandGlass.TextDim, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun ResultTile(label: String, value: String, accent: Color, icon: Int, modifier: Modifier) {
    Column(modifier.glassPanel(RoundedCornerShape(18.dp), alpha = 0.62f).padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(painterResource(icon), null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(7.dp))
        Text(label, color = GhandGlass.TextDim, style = MaterialTheme.typography.labelSmall, letterSpacing = 0.7.sp)
        Spacer(Modifier.height(5.dp))
        Text(value, color = GhandGlass.TextBright, style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun ActionButton(
    title: String, subtitle: String, icon: String, accent: Color,
    enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier
        .clip(RoundedCornerShape(18.dp))
        .background(Brush.horizontalGradient(listOf(accent.copy(alpha = if (enabled) 0.19f else 0.08f), GhandGlass.Panel.copy(alpha = 0.82f))))
        .border(1.dp, accent.copy(alpha = if (enabled) 0.42f else 0.16f), RoundedCornerShape(18.dp))
        .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 15.dp, vertical = 13.dp)) {
        Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center) {
            Text(icon, color = accent, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = if (enabled) GhandGlass.TextBright else GhandGlass.TextDim,
                fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, color = GhandGlass.TextDim, style = MaterialTheme.typography.labelSmall)
        }
        Text("›", color = accent, fontSize = 25.sp, fontWeight = FontWeight.Bold)
    }
}
