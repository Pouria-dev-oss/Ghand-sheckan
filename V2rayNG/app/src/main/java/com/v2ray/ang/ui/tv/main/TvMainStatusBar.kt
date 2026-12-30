package com.v2ray.ang.ui.tv.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.v2ray.ang.ui.mobile.compose.AppDivider
import com.v2ray.ang.ui.mobile.main.component.GhandGlass

@Composable
internal fun MainTvStatusBar(displayText: String, testDisplayText: String) {
    val statusDescription = listOf(displayText, testDisplayText)
        .filter { it.isNotBlank() }
        .joinToString(". ")

    Column(modifier = Modifier.fillMaxWidth()) {
        AppDivider()
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(64.dp),
            color = GhandGlass.Panel,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp)
                    .semantics { contentDescription = statusDescription },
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
        }
    }
}
