package com.v2ray.ang.ui.tv.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.ui.mobile.compose.AppDivider
import com.v2ray.ang.ui.mobile.main.component.GhandGlass

@Composable
internal fun MainTvStatusBar(displayText: String, testDisplayText: String, isRunning: Boolean) {
    val statusDescription = listOf(displayText, testDisplayText)
        .filter { it.isNotBlank() }
        .joinToString(". ")

    Column(modifier = Modifier.fillMaxWidth()) {
        AppDivider()
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 7.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.19f), Color.White.copy(alpha = 0.06f))), RoundedCornerShape(20.dp))
                .height(62.dp)
                .background(Brush.verticalGradient(if (isRunning) listOf(Color(0xFF124C49), Color(0xFF123C43), Color(0xFF102B38)) else listOf(Color(0xFF1B4F78), Color(0xFF153C62), Color(0xFF102D50))), RoundedCornerShape(20.dp)),
            color = Color.Transparent,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .semantics { contentDescription = statusDescription },
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(9.dp).clip(CircleShape)
                        .background(if (isRunning) Color(0xFF69F0AE) else Color(0xFFB8C8D8))
                )
                Column(
                    modifier = Modifier.weight(1f).padding(start = 13.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = GhandGlass.TextBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (testDisplayText.isNotBlank()) {
                        Text(
                            text = testDisplayText,
                            style = MaterialTheme.typography.bodySmall,
                            color = GhandGlass.TextDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = "GHAND",
                    style = MaterialTheme.typography.labelSmall,
                    color = GhandGlass.CyanSoft,
                    letterSpacing = 2.sp
                )
            }
        }
    }
}
