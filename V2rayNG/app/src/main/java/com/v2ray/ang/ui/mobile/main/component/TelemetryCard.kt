package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R

/** One snapshot of live numbers: what the tunnel moved, how fast it answered. */
data class HomeTelemetry(
    val downloadText: String,
    val uploadText: String,
    val pingText: String,
    /** The last ping samples, oldest first, drawn as the sparkline. */
    val pingHistory: List<Long> = emptyList(),
    val testing: Boolean = false,
)

/**
 * The telemetry panel: three tabular columns over the glass, a sparkline of the recent pings, and
 * the speed-test trigger; compact on the home, full on the speed tab.
 */
@Composable
internal fun TelemetryCard(
    downloadText: String,
    uploadText: String,
    pingText: String,
    pingHistory: List<Long> = emptyList(),
    testing: Boolean = false,
    compact: Boolean,
    onOpenSpeedTest: (() -> Unit)? = null,
    onTestSpeed: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .glassPanel(RoundedCornerShape(GhandGlass.RadiusPanel))
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TelemetryColumn(
                    label = stringResource(R.string.telemetry_download),
                    value = downloadText,
                    iconRes = R.drawable.ic_cloud_download_24dp,
                    iconColor = GhandGlass.NeonGreen,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider()
                TelemetryColumn(
                    label = stringResource(R.string.telemetry_upload),
                    value = uploadText,
                    iconRes = R.drawable.ic_file_24dp,
                    iconColor = GhandGlass.Cyan,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider()
                TelemetryColumn(
                    label = stringResource(R.string.telemetry_ping),
                    value = pingText,
                    iconRes = R.drawable.ic_stopwatch_24dp,
                    iconColor = GhandGlass.Gold,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            Sparkline(pingHistory, testing)

            if (!compact && onTestSpeed != null) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(goldGradient(), RoundedCornerShape(14.dp))
                        .clickable(enabled = !testing, onClick = onTestSpeed)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (testing) stringResource(R.string.telemetry_testing)
                            else stringResource(R.string.telemetry_test_speed),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = spCompat(),
                            color = Color(0xFF062033)
                        )
                    }
                }
            }
            if (compact && onOpenSpeedTest != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.telemetry_open_speed_test),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = GhandGlass.Cyan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSpeedTest)
                        .padding(vertical = 6.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

private fun goldGradient(): Brush =
    Brush.verticalGradient(listOf(GhandGlass.Gold, GhandGlass.GoldDeep))

private fun spCompat(): androidx.compose.ui.unit.TextUnit =
    androidx.compose.ui.unit.TextUnit(1.1f, androidx.compose.ui.unit.TextUnitType.Sp)

@Composable
private fun TelemetryColumn(
    label: String,
    value: String,
    iconRes: Int,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.size(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = spCompat(),
                color = GhandGlass.TextDim
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = GhandGlass.TextBright,
            maxLines = 1
        )
    }
}

@Composable
private fun VerticalDivider() {
    Box(
        modifier = Modifier
            .height(44.dp)
            .background(GhandGlass.Hairline)
            .padding(0.5.dp)
    )
}

/** The recent pings as a smooth line, flat when nothing was measured yet. */
@Composable
private fun Sparkline(history: List<Long>, testing: Boolean) {
    val lineColor = if (testing) GhandGlass.Gold else GhandGlass.NeonGreen
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        if (history.size < 2) {
            drawLine(
                color = lineColor.copy(alpha = 0.4f),
                start = Offset(0f, size.height / 2),
                end = Offset(size.width, size.height / 2),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            return@Canvas
        }
        val maxVal = (history.maxOrNull() ?: 1L).coerceAtLeast(1L)
        val stepX = size.width / (history.size - 1)
        val path = Path()
        history.forEachIndexed { index, value ->
            val x = index * stepX
            val y = size.height - (value / maxVal.toFloat()) * size.height * 0.85f
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = lineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
    }
}
