package com.v2ray.ang.ui.mobile.main.component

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.ui.mobile.main.MainAction

/** The ways a config comes into the app from outside, with the icon the sheet draws for each. */
private val importRows = listOf(
    Triple(ImportMenuAction.QRCode, R.drawable.ic_scan_24dp, R.string.add_qr_desc),
    Triple(ImportMenuAction.Clipboard, R.drawable.ic_copy, R.string.add_clipboard_desc),
    Triple(ImportMenuAction.LocalFile, R.drawable.ic_file_24dp, R.string.add_file_desc),
)

/** The kinds of config made by hand in the app, as the sheet's tiles. */
private val manualTiles = listOf(
    ImportMenuAction.Vmess, ImportMenuAction.Vless, ImportMenuAction.Trojan, ImportMenuAction.Shadowsocks,
    ImportMenuAction.Socks, ImportMenuAction.Http, ImportMenuAction.WireGuard, ImportMenuAction.Hysteria2,
    ImportMenuAction.Masque, ImportMenuAction.Aether, ImportMenuAction.PolicyGroup, ImportMenuAction.ProxyChain,
)

/**
 * Ghand Sheckan: the add-config sheet, in the app's own glass, behind the header's + button. The
 * free configs come first, one tap from a connection; then the three ways of bringing a config in;
 * then the kinds a user makes by hand, as tiles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MainAddSheet(onAction: (MainAction) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = GhandGlass.CanvasMid,
        contentColor = GhandGlass.TextBright
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.add_sheet_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = GhandGlass.TextBright
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.add_sheet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = GhandGlass.TextDim
            )
            Spacer(Modifier.height(16.dp))

            FreeConfigsCard(onConnect = {
                onDismiss()
                onAction(MainAction.UseFreeConfigs)
            })

            Spacer(Modifier.height(20.dp))
            SectionLabel(stringResource(R.string.add_sheet_import))
            Spacer(Modifier.height(8.dp))
            importRows.forEach { (item, iconRes, descRes) ->
                AddRow(
                    iconRes = iconRes,
                    title = stringResource(item.labelRes),
                    description = stringResource(descRes),
                    onClick = {
                        onDismiss()
                        onAction(item.action)
                    }
                )
                Spacer(Modifier.height(8.dp))
            }

            Spacer(Modifier.height(12.dp))
            SectionLabel(stringResource(R.string.add_sheet_manual))
            Spacer(Modifier.height(8.dp))
            manualTiles.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { item ->
                        AddTile(
                            label = manualTileLabel(stringResource(item.labelRes)),
                            modifier = Modifier.weight(1f),
                            onClick = {
                                onDismiss()
                                onAction(item.action)
                            }
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

/** The free configs, the sheet's first offer: what they are, and the one tap that connects. */
@Composable
private fun FreeConfigsCard(onConnect: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(GhandGlass.RadiusCard))
            .background(GhandGlass.glassFill(GhandGlass.PanelAlpha), RoundedCornerShape(GhandGlass.RadiusCard))
            .background(GhandGlass.Gold.copy(alpha = 0.10f), RoundedCornerShape(GhandGlass.RadiusCard))
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .glassControl(CircleShape, GhandGlass.Gold)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_gift_24dp),
                    contentDescription = null,
                    tint = GhandGlass.GoldDeep,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.free_configs_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = GhandGlass.Gold
                )
                Text(
                    text = stringResource(R.string.free_configs_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = GhandGlass.TextDim
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.free_configs_note),
            style = MaterialTheme.typography.labelSmall,
            color = GhandGlass.TextDim.copy(alpha = 0.8f)
        )
        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(999.dp))
                .glassControl(RoundedCornerShape(999.dp), GhandGlass.Gold)
                .background(GhandGlass.Gold.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
                .clickable(onClick = onConnect)
                .padding(vertical = 12.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_play_24dp),
                contentDescription = null,
                tint = GhandGlass.TextBright,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.free_configs_connect),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = GhandGlass.TextBright
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = GhandGlass.Cyan
    )
}

/** One way of bringing a config in: an icon on glass, what it does, and the row that starts it. */
@Composable
private fun AddRow(iconRes: Int, title: String, description: String, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .glassPanel(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .glassControl(CircleShape, GhandGlass.NeonGreen)
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = GhandGlass.NeonGreen,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = GhandGlass.TextBright
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = GhandGlass.TextDim
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_expand_more_24dp),
            contentDescription = null,
            tint = GhandGlass.TextDim,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** A kind of config made by hand, as a tile of glass. */
@Composable
private fun AddTile(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .glassControl(RoundedCornerShape(16.dp), GhandGlass.Cyan)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp)
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
            color = GhandGlass.TextBright
        )
    }
}

/**
 * The tile's name for a kind of config made by hand: what the menu's label puts in brackets,
 * "VMess" out of "Add [VMess]", or the whole label when it has none.
 */
internal fun manualTileLabel(label: String): String {
    val start = label.indexOf('[')
    val end = label.lastIndexOf(']')
    return if (start >= 0 && end > start) label.substring(start + 1, end) else label
}
