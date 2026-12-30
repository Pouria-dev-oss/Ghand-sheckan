package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R

/** One destination row of the settings tab. */
private data class SettingsEntry(val destination: MainDestination)

/**
 * The settings tab: every management screen the drawer had, as glass rows — nothing hidden, no
 * paywall anywhere, the whole app stays free.
 */
@Composable
fun MainSettingsTab(
    onNavigate: (MainDestination) -> Unit,
    onUpdateSubscriptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val entries = drawerItems.map { SettingsEntry(it) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.settings_tab_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = GhandGlass.TextBright
        )
        Spacer(Modifier.height(14.dp))

        // The one live action that belongs beside the servers: update every subscription now.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassPanel(RoundedCornerShape(GhandGlass.RadiusCard))
                .clickable(onClick = onUpdateSubscriptions)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_cloud_download_24dp),
                    contentDescription = null,
                    tint = GhandGlass.NeonGreen,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.size(12.dp))
                Text(
                    text = stringResource(R.string.settings_tab_update_subscriptions),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = GhandGlass.TextBright
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassPanel(RoundedCornerShape(GhandGlass.RadiusCard))
        ) {
            Column {
                entries.forEachIndexed { index, entry ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(entry.destination) }
                            .padding(horizontal = 16.dp, vertical = 13.dp)
                    ) {
                        Icon(
                            painter = painterResource(entry.destination.iconRes),
                            contentDescription = null,
                            tint = GhandGlass.Cyan,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.size(12.dp))
                        Text(
                            text = stringResource(entry.destination.labelRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = GhandGlass.TextBright,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            painter = painterResource(R.drawable.ic_expand_more_24dp),
                            contentDescription = null,
                            tint = GhandGlass.TextDim,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (index != entries.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(1.dp)
                                .background(GhandGlass.Hairline)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
