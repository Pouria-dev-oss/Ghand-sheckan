package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R

/**
 * The speed tab: the same live telemetry, full size, with the test trigger that sweeps while it
 * measures and appends every result to the sparkline.
 */
@Composable
fun MainSpeedTab(
    telemetry: HomeTelemetry,
    onTestSpeed: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.speed_tab_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = GhandGlass.TextBright
        )
        Text(
            text = stringResource(R.string.speed_tab_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = GhandGlass.TextDim
        )
        Spacer(Modifier.height(18.dp))
        TelemetryCard(
            downloadText = telemetry.downloadText,
            uploadText = telemetry.uploadText,
            pingText = telemetry.pingText,
            pingHistory = telemetry.pingHistory,
            testing = telemetry.testing,
            compact = false,
            onTestSpeed = onTestSpeed,
            modifier = Modifier.fillMaxSize()
        )
    }
}
