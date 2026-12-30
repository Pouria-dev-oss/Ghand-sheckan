package com.v2ray.ang.ui.mobile.main.component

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R

/**
 * Live tunnel throughput only. Values come from the core's byte counters; this screen never
 * downloads or uploads test payloads and never runs a background speed test.
 */
@Composable
fun MainSpeedTab(
    downloadBytesPerSecond: Long,
    uploadBytesPerSecond: Long,
    pingMillis: Long,
    protocol: String,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Text("LIVE NETWORK", color = GhandGlass.CyanSoft,
                    style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.tab_speed), color = GhandGlass.TextBright,
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Actual traffic passing through the VPN right now",
                    color = GhandGlass.TextDim, style = MaterialTheme.typography.bodyMedium)
            }
            Box(Modifier.size(52.dp).clip(CircleShape)
                .background(GhandGlass.Cyan.copy(alpha = 0.12f))
                .border(1.dp, GhandGlass.Cyan.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_gauge_24dp), null, tint = GhandGlass.CyanSoft,
                    modifier = Modifier.size(27.dp))
            }
        }
        Spacer(Modifier.height(20.dp))
        Column(
            Modifier.fillMaxWidth().glassPanel(RoundedCornerShape(26.dp), alpha = 0.30f)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("CURRENT THROUGHPUT", color = GhandGlass.CyanSoft,
                style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                LiveRateTile("DOWNLOAD", speedText(downloadBytesPerSecond), "↓",
                    GhandGlass.NeonGreen, Modifier.weight(1f))
                LiveRateTile("UPLOAD", speedText(uploadBytesPerSecond), "↑",
                    GhandGlass.Cyan, Modifier.weight(1f))
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("PING", color = GhandGlass.TextDim, style = MaterialTheme.typography.labelMedium)
                Text(if (pingMillis > 0) "  $pingMillis ms" else "  —",
                    color = GhandGlass.Gold, fontWeight = FontWeight.Bold)
                Spacer(Modifier.size(18.dp))
                Text(protocol.uppercase(), color = GhandGlass.TextDim,
                    style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            "Only bytes currently crossing the VPN tunnel are measured. No test traffic is generated.",
            color = GhandGlass.TextDim, style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 18.dp)
        )
    }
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
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.16f), GhandGlass.Panel.copy(alpha = 0.32f))))
            .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(18.dp))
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
