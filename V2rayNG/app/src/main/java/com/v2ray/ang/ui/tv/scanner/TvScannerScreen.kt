package com.v2ray.ang.ui.tv.scanner

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap

@Composable
internal fun TvPhoneImportScreen(
    qr: Bitmap?,
    address: String,
    status: String,
    onBack: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 56.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("افزودن کانفیگ با گوشی", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(12.dp))
        Text(
            "گوشی و تلویزیون را به یک شبکه Wi-Fi وصل کنید؛ سپس QR را با دوربین گوشی اسکن کنید.",
            style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))
        Box(
            Modifier.size(330.dp).background(androidx.compose.ui.graphics.Color.White, RoundedCornerShape(24.dp))
                .border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(24.dp)).padding(18.dp),
            contentAlignment = Alignment.Center
        ) {
            if (qr != null) Image(qr.asImageBitmap(), contentDescription = "QR اتصال گوشی به تلویزیون", modifier = Modifier.fillMaxSize())
            else Text("در حال آماده‌سازی QR…", color = androidx.compose.ui.graphics.Color.DarkGray)
        }
        Spacer(Modifier.height(18.dp))
        Text(status, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (address.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(18.dp))
        Text("پس از اسکن، کانفیگ یا لینک اشتراک را در صفحه گوشی وارد و ارسال کنید.", textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        TextButton(onClick = onBack) { Text("بازگشت") }
    }
}
