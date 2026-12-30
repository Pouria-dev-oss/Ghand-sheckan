package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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

/**
 * Ghand Sheckan speed tab: a real throughput test. The gauge sweeps while the streams run, the
 * live number counts the bytes moved, and a finished run lands in the three columns and the
 * history below. The measurement goes over the tunnel when the VPN is up.
 */
@Composable
fun MainSpeedTab(
    phase: SpeedTestManager.Phase,
    history: List<SpeedTestManager.Phase.Done>,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val running = phase is SpeedTestManager.Phase.Downloading || phase is SpeedTestManager.Phase.Uploading
    val infinite = rememberInfiniteTransition(label = "gauge")
    val sweep by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "sweep"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.speed_tab_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = GhandGlass.TextBright
        )
        Text(
            text = stringResource(R.string.speed_tab_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = GhandGlass.TextDim,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
        )
        Spacer(Modifier.height(24.dp))

        SpeedGauge(phase = phase, sweep = if (running) sweep else 0f, running = running)

        Spacer(Modifier.height(24.dp))

        val done = phase as? SpeedTestManager.Phase.Done
        ResultColumns(done)

        Spacer(Modifier.height(20.dp))

        when (phase) {
            is SpeedTestManager.Phase.Failed -> Text(
                text = stringResource(R.string.speed_tab_failed),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFF43F5E),
                textAlign = TextAlign.Center
            )
            is SpeedTestManager.Phase.Downloading -> PhaseCaption(stringResource(R.string.speed_tab_downloading))
            is SpeedTestManager.Phase.Uploading -> PhaseCaption(stringResource(R.string.speed_tab_uploading))
            else -> Spacer(Modifier.height(20.dp))
        }

        Spacer(Modifier.height(8.dp))

        GoldPill(
            text = stringResource(if (running) R.string.speed_tab_running else R.string.speed_tab_start),
            enabled = !running,
            onClick = onStart
        )

        if (history.isNotEmpty()) {
            Spacer(Modifier.height(26.dp))
            Text(
                text = stringResource(R.string.speed_tab_history),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = GhandGlass.TextDim,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassPanel(RoundedCornerShape(GhandGlass.RadiusCard))
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    history.forEach { run ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_gauge_24dp),
                                contentDescription = null,
                                tint = GhandGlass.Cyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = stringResource(
                                    R.string.speed_tab_history_row,
                                    fmt(run.downloadMbps), fmt(run.uploadMbps), run.pingMs
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = GhandGlass.TextBright
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}

private fun fmt(mbps: Double): String =
    if (mbps >= 100.0) mbps.toInt().toString() else String.format(Locale.US, "%.1f", mbps)

@Composable
private fun PhaseCaption(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = GhandGlass.Gold
    )
    Spacer(Modifier.height(20.dp))
}

/** The gauge: a dark disc, a sweeping arc while a phase runs, and the live number in the middle. */
@Composable
private fun SpeedGauge(phase: SpeedTestManager.Phase, sweep: Float, running: Boolean) {
    val accent = when (phase) {
        is SpeedTestManager.Phase.Downloading -> GhandGlass.NeonGreen
        is SpeedTestManager.Phase.Uploading -> GhandGlass.Cyan
        is SpeedTestManager.Phase.Done -> GhandGlass.NeonGreen
        is SpeedTestManager.Phase.Failed -> Color(0xFFF43F5E)
        else -> GhandGlass.Cyan
    }
    val centerText = when (phase) {
        is SpeedTestManager.Phase.Downloading -> "${phase.bytesSoFar / 1_000_000} MB"
        is SpeedTestManager.Phase.Uploading -> "${phase.bytesSoFar / 1_000_000} MB"
        is SpeedTestManager.Phase.Done -> fmt(phase.downloadMbps)
        else -> "—"
    }
    val centerUnit = when (phase) {
        is SpeedTestManager.Phase.Done -> "Mbps ↓"
        is SpeedTestManager.Phase.Downloading -> "↓"
        is SpeedTestManager.Phase.Uploading -> "↑"
        else -> ""
    }
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(220.dp)) {
        Canvas(modifier = Modifier.size(220.dp)) {
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent)))
            drawCircle(GhandGlass.Panel.copy(alpha = 0.75f), radius = size.minDimension / 2 - 14.dp.toPx())
            drawCircle(
                GhandGlass.Hairline,
                radius = size.minDimension / 2 - 14.dp.toPx(),
                style = Stroke(1.dp.toPx())
            )
            val arcSize = Size(size.minDimension - 12.dp.toPx() * 2, size.minDimension - 12.dp.toPx() * 2)
            val arcTopLeft = Offset(6.dp.toPx(), 6.dp.toPx())
            drawCircle(accent.copy(alpha = 0.18f), radius = size.minDimension / 2 - 6.dp.toPx(), style = Stroke(6.dp.toPx()))
            if (running) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color.Transparent, accent, accent, Color.Transparent)),
                    startAngle = sweep,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            if (phase is SpeedTestManager.Phase.Done) {
                drawArc(
                    color = accent,
                    startAngle = -90f,
                    sweepAngle = 300f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 34.sp, fontFeatureSettings = "tnum")) { append(centerText) }
                    if (centerUnit.isNotEmpty()) withStyle(SpanStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp)) { append(" $centerUnit") }
                },
                color = GhandGlass.TextBright,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ResultColumns(done: SpeedTestManager.Phase.Done?) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        ResultColumn(stringResource(R.string.telemetry_download), done?.let { "${fmt(it.downloadMbps)} Mbps" } ?: "—", GhandGlass.NeonGreen, Modifier.weight(1f))
        ResultColumn(stringResource(R.string.telemetry_upload), done?.let { "${fmt(it.uploadMbps)} Mbps" } ?: "—", GhandGlass.Cyan, Modifier.weight(1f))
        ResultColumn(stringResource(R.string.telemetry_ping), done?.let { "${it.pingMs} ms" } ?: "—", GhandGlass.Gold, Modifier.weight(1f))
    }
}

@Composable
private fun ResultColumn(label: String, value: String, color: Color, modifier: Modifier) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp, color = GhandGlass.TextDim)
        Spacer(Modifier.height(6.dp))
        Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
    }
}

/** The gold action pill of the tab. */
@Composable
private fun GoldPill(text: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .background(
                if (enabled) Brush.verticalGradient(listOf(GhandGlass.Gold, GhandGlass.GoldDeep))
                else Brush.verticalGradient(listOf(GhandGlass.Gold.copy(alpha = 0.4f), GhandGlass.GoldDeep.copy(alpha = 0.4f)))
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 14.dp)
    ) {
        Text(text = "⚡", fontSize = 15.sp)
        Spacer(Modifier.width(8.dp))
        Text(text = text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color(0xFF062033))
    }
}
