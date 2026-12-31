package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.handler.SpeedTestManager

private val GhandEnglishDisplay = FontFamily(Font(R.font.montserrat_thin, FontWeight.Thin))

/**
 * Separates live VPN tunnel throughput from an explicit internet speed test.
 * Live counters never generate traffic; the test uses the dedicated speed-test service.
 */
@Composable
fun MainSpeedTab(
    downloadBytesPerSecond: Long,
    uploadBytesPerSecond: Long,
    pingMillis: Long,
    protocol: String,
    speedTestPhase: SpeedTestManager.Phase,
    onStartSpeedTest: () -> Unit,
    onResetSpeedTest: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.linearGradient(listOf(
                    Color.White.copy(alpha = 0.075f),
                    GhandGlass.Panel.copy(alpha = 0.34f),
                    Color(0xFF0D1928).copy(alpha = 0.42f)
                )))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text("LIVE NETWORK", color = GhandGlass.CyanSoft,
                    style = MaterialTheme.typography.labelMedium, fontFamily = GhandEnglishDisplay, letterSpacing = 2.4.sp)
                Text(stringResource(R.string.tab_speed), color = GhandGlass.TextBright,
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Actual VPN traffic • updated live",
                    color = GhandGlass.TextDim, style = MaterialTheme.typography.bodyMedium)
            }
            NetworkRadarBadge(
                active = speedTestPhase is SpeedTestManager.Phase.Downloading ||
                    speedTestPhase is SpeedTestManager.Phase.Uploading,
                modifier = Modifier.size(66.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Column(
            Modifier.fillMaxWidth().glassPanel(RoundedCornerShape(28.dp), alpha = 0.36f)
                .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(30.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("CURRENT THROUGHPUT", color = GhandGlass.CyanSoft,
                    style = MaterialTheme.typography.labelMedium, fontFamily = GhandEnglishDisplay, letterSpacing = 2.4.sp)
                Spacer(Modifier.weight(1f))
                LiveStatusPip(active = downloadBytesPerSecond > 0L || uploadBytesPerSecond > 0L)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                LiveRateTile("DOWNLOAD", speedText(downloadBytesPerSecond), "↓",
                    GhandGlass.NeonGreen, Modifier.weight(1f))
                LiveRateTile("UPLOAD", speedText(uploadBytesPerSecond), "↑",
                    GhandGlass.Cyan, Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("PING", color = GhandGlass.TextDim, style = MaterialTheme.typography.labelMedium)
                Text(if (pingMillis > 0) "  $pingMillis ms" else "  —",
                    color = GhandGlass.Gold, fontWeight = FontWeight.Bold)
                Spacer(Modifier.size(18.dp))
                Text(protocol.uppercase(), color = GhandGlass.TextDim,
                    style = MaterialTheme.typography.labelSmall)
            }
        }

        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("INTERNET SPEED TEST", color = GhandGlass.Gold,
                    style = MaterialTheme.typography.labelMedium, fontFamily = GhandEnglishDisplay, letterSpacing = 2.2.sp)
                Text("Separate measurement", color = GhandGlass.TextBright,
                    style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            TestPulse(isRunning = speedTestPhase is SpeedTestManager.Phase.Downloading ||
                speedTestPhase is SpeedTestManager.Phase.Uploading)
        }
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier.fillMaxWidth().glassPanel(RoundedCornerShape(26.dp), alpha = 0.36f)
                .animateContentSize(animationSpec = tween(420, easing = FastOutSlowInEasing))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedContent(targetState = speedTestPhase, label = "speedTestPhase") { phase ->
                when (phase) {
                    SpeedTestManager.Phase.Idle -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(painterResource(R.drawable.ic_gauge_24dp), null,
                            tint = GhandGlass.Gold, modifier = Modifier.size(42.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Measure your internet connection", color = GhandGlass.TextBright,
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Runs a real download, upload and latency test.",
                            color = GhandGlass.TextDim, style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center)
                    }
                    is SpeedTestManager.Phase.Downloading -> TestProgress("DOWNLOADING", phase.bytesSoFar, GhandGlass.NeonGreen)
                    is SpeedTestManager.Phase.Uploading -> TestProgress("UPLOADING", phase.bytesSoFar, GhandGlass.Cyan)
                    is SpeedTestManager.Phase.Done -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("TEST COMPLETE", color = GhandGlass.NeonGreen,
                            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(14.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TestResult("DOWNLOAD", "%.1f".format(phase.downloadMbps), "Mbps", GhandGlass.NeonGreen, Modifier.weight(1f))
                            TestResult("UPLOAD", "%.1f".format(phase.uploadMbps), "Mbps", GhandGlass.Cyan, Modifier.weight(1f))
                            TestResult("PING", phase.pingMs.toString(), "ms", GhandGlass.Gold, Modifier.weight(1f))
                        }
                    }
                    is SpeedTestManager.Phase.Failed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("TEST FAILED", color = Color(0xFFFF7A8A), fontWeight = FontWeight.Bold)
                        Text(phase.reason, color = GhandGlass.TextDim, textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            val running = speedTestPhase is SpeedTestManager.Phase.Downloading ||
                speedTestPhase is SpeedTestManager.Phase.Uploading
            Button(
                onClick = if (running) onResetSpeedTest else if (speedTestPhase is SpeedTestManager.Phase.Done ||
                    speedTestPhase is SpeedTestManager.Phase.Failed) onResetSpeedTest else onStartSpeedTest,
                enabled = true,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (running) Color(0xFF34445C) else Color(0xFFB88C4B),
                    contentColor = Color.White
                ),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                if (running) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(Modifier.size(10.dp))
                    Text("CANCEL TEST", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                } else {
                    Text(if (speedTestPhase is SpeedTestManager.Phase.Done || speedTestPhase is SpeedTestManager.Phase.Failed)
                        "RESET TEST" else "START SPEED TEST", fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Live throughput shows current VPN traffic. The speed test below measures internet capacity separately.",
            color = GhandGlass.TextDim, style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 18.dp))
    }
}

@Composable
private fun TestProgress(label: String, bytes: Long, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CircularProgressIndicator(modifier = Modifier.size(38.dp), color = color, strokeWidth = 3.dp)
        Spacer(Modifier.height(10.dp))
        Text(label, color = color, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Text("%.1f MB transferred".format(bytes / 1_000_000.0), color = GhandGlass.TextBright,
            style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun TestResult(label: String, value: String, unit: String, color: Color, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(16.dp))
        .background(color.copy(alpha = 0.10f)).border(1.dp, color.copy(alpha = 0.30f), RoundedCornerShape(16.dp))
        .padding(vertical = 14.dp, horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = GhandGlass.TextDim, fontSize = 10.sp, letterSpacing = 0.8.sp)
        Text(value, color = GhandGlass.TextBright, style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold, maxLines = 1)
        Text(unit, color = color, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun TestPulse(isRunning: Boolean) {
    val transition = rememberInfiniteTransition(label = "testPulse")
    val alpha by transition.animateFloat(
        initialValue = 0.45f, targetValue = if (isRunning) 1f else 0.72f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "pulse"
    )
    Box(Modifier.size(12.dp).clip(CircleShape).background(
        (if (isRunning) GhandGlass.NeonGreen else GhandGlass.Gold).copy(alpha = alpha)
    ))
}

@Composable
private fun LiveRateTile(
    label: String,
    value: String,
    arrow: String,
    accent: Color,
    modifier: Modifier
) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.07f), GhandGlass.Panel.copy(alpha = 0.30f))))
            .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(18.dp))
            .padding(horizontal = 10.dp, vertical = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(arrow, color = accent, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(label, color = GhandGlass.TextDim, style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp)
        Spacer(Modifier.height(7.dp))
        Text(value, color = GhandGlass.TextBright, style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold, maxLines = 1)
    }
}


@Composable
private fun NetworkRadarBadge(active: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "networkRadar")
    val rotation by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7200, easing = FastOutSlowInEasing)),
        label = "radarRotation"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.68f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "radarBreathe"
    )
    Box(
        modifier.clip(CircleShape)
            .background(Brush.radialGradient(listOf(
                GhandGlass.Cyan.copy(alpha = 0.28f),
                GhandGlass.Cyan.copy(alpha = 0.08f),
                Color.Transparent
            )))
            .border(1.dp, Color.White.copy(alpha = 0.13f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize().padding(5.dp)) {
            val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.43f
            drawCircle(GhandGlass.Cyan.copy(alpha = 0.22f), radius, center, style = Stroke(width = 1.dp.toPx()))
            drawCircle(GhandGlass.Cyan.copy(alpha = 0.12f), radius * 0.62f, center, style = Stroke(width = 1.dp.toPx()))
            rotate(rotation) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(Color.Transparent, GhandGlass.Cyan, GhandGlass.NeonGreen)),
                    startAngle = -82f,
                    sweepAngle = 92f,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(center.x - radius, center.y - radius),
                    size = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            drawCircle(
                color = (if (active) GhandGlass.NeonGreen else GhandGlass.CyanSoft).copy(alpha = breathe),
                radius = 3.2.dp.toPx(),
                center = center
            )
        }
        Icon(
            painterResource(R.drawable.ic_gauge_24dp),
            contentDescription = "Network monitor",
            tint = GhandGlass.TextBright,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun LiveStatusPip(active: Boolean) {
    val transition = rememberInfiniteTransition(label = "liveStatus")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = if (active) 1f else 0.58f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "liveStatusAlpha"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clip(RoundedCornerShape(999.dp))
            .background((if (active) GhandGlass.NeonGreen else GhandGlass.Cyan).copy(alpha = 0.12f))
            .border(1.dp, (if (active) GhandGlass.NeonGreen else GhandGlass.Cyan).copy(alpha = 0.28f), RoundedCornerShape(999.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Box(Modifier.size(6.dp).clip(CircleShape)
            .background((if (active) GhandGlass.NeonGreen else GhandGlass.CyanSoft).copy(alpha = alpha)))
        Spacer(Modifier.size(6.dp))
        Text(if (active) "ACTIVE" else "MONITORING",
            color = if (active) GhandGlass.NeonGreen else GhandGlass.CyanSoft,
            fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
    }
}
