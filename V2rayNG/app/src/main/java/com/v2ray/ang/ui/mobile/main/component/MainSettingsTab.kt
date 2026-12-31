package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R

private data class SettingsSection(val title: String, val destinations: List<MainDestination>)

@Composable
fun MainSettingsTab(
    onNavigate: (MainDestination) -> Unit,
    onUpdateSubscriptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sections = listOf(
        SettingsSection("NETWORK & PROFILES", primaryDrawerItems.take(4)),
        SettingsSection("APP PREFERENCES", listOf(MainDestination.Settings)),
        SettingsSection("TOOLS & SUPPORT", drawerItems.drop(primaryDrawerItems.size))
    )
    val infinite = rememberInfiniteTransition(label = "settingsGlow")
    val glow by infinite.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.38f,
        animationSpec = infiniteRepeatable(tween(2400), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "settingsGlowAlpha"
    )

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("CONTROL CENTER", color = GhandGlass.CyanSoft,
                    style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.settings_tab_title), color = GhandGlass.TextBright,
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Manage your secure connection", color = GhandGlass.TextDim,
                    style = MaterialTheme.typography.bodyMedium)
            }
            Box(
                Modifier.size(58.dp).clip(CircleShape)
                    .background(Brush.radialGradient(listOf(GhandGlass.Cyan.copy(alpha = glow), Color.Transparent)))
                    .border(1.dp, GhandGlass.Cyan.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(painterResource(R.drawable.ic_settings_24dp), null,
                    tint = GhandGlass.CyanSoft, modifier = Modifier.size(30.dp))
            }
        }
        Spacer(Modifier.height(20.dp))

        Box(
            Modifier.fillMaxWidth()
                .glassPanel(RoundedCornerShape(26.dp), alpha = 0.72f)
                .border(
                    1.dp,
                    Brush.linearGradient(listOf(
                        Color.White.copy(alpha = 0.42f),
                        GhandGlass.Cyan.copy(alpha = 0.26f),
                        GhandGlass.NeonGreen.copy(alpha = 0.16f)
                    )),
                    RoundedCornerShape(26.dp)
                )
                .clip(RoundedCornerShape(26.dp))
                .clickable(onClick = onUpdateSubscriptions)
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp))
                    .background(GhandGlass.NeonGreen.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_cloud_download_24dp), null,
                        tint = GhandGlass.NeonGreen, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.size(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.settings_tab_update_subscriptions),
                        color = GhandGlass.TextBright, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium)
                    Text("Refresh your server profiles", color = GhandGlass.TextDim,
                        style = MaterialTheme.typography.bodySmall)
                }
                Text("↗", color = GhandGlass.NeonGreen, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }

        sections.forEach { section ->
            Spacer(Modifier.height(24.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.width(3.dp).height(16.dp).clip(RoundedCornerShape(99.dp))
                        .background(Brush.verticalGradient(listOf(GhandGlass.CyanSoft, GhandGlass.NeonGreen)))
                )
                Text(
                    section.title, color = GhandGlass.CyanSoft, letterSpacing = 1.7.sp,
                    fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(start = 9.dp)
                )
                Spacer(Modifier.weight(1f))
                Box(Modifier.width(38.dp).height(1.dp)
                    .background(Brush.horizontalGradient(listOf(GhandGlass.Cyan.copy(alpha = 0.42f), Color.Transparent))))
            }
            Column(
                Modifier.fillMaxWidth()
                    .glassPanel(RoundedCornerShape(26.dp), alpha = 0.58f)
                    .border(1.dp, Brush.linearGradient(listOf(
                        Color.White.copy(alpha = 0.18f),
                        GhandGlass.Cyan.copy(alpha = 0.12f),
                        Color.Transparent
                    )), RoundedCornerShape(26.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                section.destinations.forEachIndexed { index, destination ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .clickable { onNavigate(destination) }
                            .padding(horizontal = 7.dp, vertical = 13.dp)
                    ) {
                        Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(
                                GhandGlass.Cyan.copy(alpha = 0.20f),
                                GhandGlass.Cyan.copy(alpha = 0.06f),
                                GhandGlass.PanelLight.copy(alpha = 0.38f)
                            )))
                            .border(1.dp, GhandGlass.Cyan.copy(alpha = 0.20f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center) {
                            Icon(painterResource(destination.iconRes), null, tint = GhandGlass.CyanSoft,
                                modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.size(13.dp))
                        Text(stringResource(destination.labelRes), color = GhandGlass.TextBright,
                            style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f))
                        Text("›", color = GhandGlass.TextDim, fontSize = 26.sp)
                    }
                    if (index != section.destinations.lastIndex) {
                        Box(Modifier.fillMaxWidth().padding(start = 58.dp, end = 8.dp)
                            .height(1.dp).background(GhandGlass.Hairline))
                    }
                }
            }
        }
        Spacer(Modifier.height(22.dp))
    }
}
