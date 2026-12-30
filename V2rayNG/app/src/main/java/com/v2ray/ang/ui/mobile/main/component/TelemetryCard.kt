package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R

/**
 * The telemetry card of the reference: DOWNLOAD, UPLOAD and PING side by side over the glass,
 * the numbers big with a small unit, a sparkline under the download column, and the protocol under the ping.
 */
@Composable
internal fun TelemetryCard(
    downloadText: String,
    uploadText: String,
    pingText: String,
    pingSubLabel: String,
    downloadHistory: List<Long> = emptyList(),
    testing: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .glassPanel(RoundedCornerShape(GhandGlass.RadiusPanel))
            .padding(horizontal = 12.dp, vertical = 16.dp)
    ) {
        // Download, upload, ping from left to right in every language, as the reference draws them.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                MetricColumn(
                    label = stringResource(R.string.telemetry_download),
                    iconRes = R.drawable.ic_telemetry_down_24dp,
                    iconColor = GhandGlass.Cyan,
                    value = downloadText,
                    modifier = Modifier.weight(1.1f),
                    footer = { Sparkline(downloadHistory, testing) }
                )
                VerticalDivider()
                MetricColumn(
                    label = stringResource(R.string.telemetry_upload),
                    iconRes = R.drawable.ic_telemetry_up_24dp,
                    iconColor = Color(0xFFA78BFA),
                    value = uploadText,
                    modifier = Modifier.weight(1f)
                )
                VerticalDivider()
                MetricColumn(
                    label = stringResource(R.string.telemetry_ping),
                    iconRes = R.drawable.ic_telemetry_ping_24dp,
                    iconColor = GhandGlass.NeonGreen,
                    value = pingText,
                    modifier = Modifier.weight(1f),
                    footer = {
                        Text(
                            text = pingSubLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = GhandGlass.TextDim,
                            maxLines = 1
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun MetricColumn(
    label: String,
    iconRes: Int,
    iconColor: Color,
    value: String,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit = {}
) {
    Column(modifier = modifier.padding(horizontal = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = GhandGlass.TextDim,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(6.dp))
        ValueWithUnit(value, GhandGlass.TextBright)
        Spacer(Modifier.height(4.dp))
        footer()
    }
}

/** "48.2 Mbps" as a big number and a small unit, tabular so the digits do not jump. */
@Composable
private fun ValueWithUnit(text: String, color: Color) {
    val split = text.split(' ', limit = 2)
    val number = split.firstOrNull().orEmpty()
    val unit = split.getOrNull(1)
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 22.sp, fontFeatureSettings = "tnum")) {
                append(number)
            }
            if (unit != null) {
                withStyle(SpanStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp)) { append(" $unit") }
            }
        },
        color = color,
        maxLines = 1
    )
}

@Composable
private fun VerticalDivider() {
    Box(
        modifier = Modifier
            .height(62.dp)
            .width(1.dp)
            .background(GhandGlass.Hairline)
    )
}

/** The recent samples as a smooth line, flat and faint when nothing was measured yet. */
@Composable
private fun Sparkline(history: List<Long>, testing: Boolean) {
    val lineColor = if (testing) GhandGlass.Gold else GhandGlass.NeonGreen
    Canvas(modifier = Modifier.fillMaxWidth().height(24.dp)) {
        if (history.size < 2) {
            drawLine(
                color = lineColor.copy(alpha = 0.35f),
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
            val y = size.height - (value.toFloat() / maxVal) * size.height * 0.8f - 2.dp.toPx()
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = lineColor, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
    }
}
