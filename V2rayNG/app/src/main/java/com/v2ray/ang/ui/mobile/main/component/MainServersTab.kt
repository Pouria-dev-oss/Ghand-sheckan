package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R

@Composable
internal fun MainServersTab(
    rows: List<ServerSheetRow>,
    onSelectServer: (String) -> Unit,
    onEditServer: (String) -> Unit,
    onTestAll: () -> Unit,
    onSortByResults: () -> Unit,
    onUpdateSubscriptions: () -> Unit,
    onMoreMenuAction: (MainMoreMenuAction) -> Unit,
    modifier: Modifier = Modifier
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showMore by remember { mutableStateOf(false) }
    val filtered = if (query.isBlank()) rows else rows.filter { it.name.contains(query, true) }
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(stringResource(R.string.server_sheet_title), style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold, color = GhandGlass.TextBright)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            ServerAction(stringResource(R.string.server_sheet_update), GhandGlass.NeonGreen, onUpdateSubscriptions)
            ServerAction(stringResource(R.string.server_sheet_test_all), GhandGlass.Cyan, onTestAll)
            ServerAction(stringResource(R.string.server_sheet_sort), GhandGlass.Gold, onSortByResults)
            Box {
                ServerAction("⋯", GhandGlass.TextDim) { showMore = true }
                DropdownMenu(showMore, { showMore = false }) {
                    MainMoreMenuAction.entries.forEach { action ->
                        DropdownMenuItem(text = { Text(stringResource(action.labelRes)) },
                            onClick = { showMore = false; onMoreMenuAction(action) })
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(query, { query = it }, modifier = Modifier.fillMaxWidth(),
            singleLine = true, placeholder = { Text(stringResource(R.string.server_sheet_search)) })
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.guid }) { row ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().glassPanel(RoundedCornerShape(GhandGlass.RadiusCard))
                        .clickable { onSelectServer(row.guid) }.padding(horizontal = 14.dp, vertical = 13.dp)
                ) {
                    Box(Modifier.size(9.dp).background(
                        if (row.selected) GhandGlass.NeonGreen else GhandGlass.TextDim.copy(alpha = .35f), CircleShape))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(row.name, color = GhandGlass.TextBright,
                            fontWeight = if (row.selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(row.type.uppercase(), color = GhandGlass.TextDim, style = MaterialTheme.typography.labelSmall)
                    }
                    if (row.delayMillis > 0) Text("${row.delayMillis} ms",
                        color = if (row.delayMillis < 300) GhandGlass.NeonGreen else GhandGlass.Gold,
                        style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(end = 10.dp))
                    Text("✎", color = GhandGlass.Cyan,
                        modifier = Modifier.clickable { onEditServer(row.guid) }.padding(6.dp))
                }
            }
        }
    }
}

@Composable
private fun ServerAction(label: String, color: Color, onClick: () -> Unit) {
    Box(Modifier.background(color.copy(alpha = .16f), RoundedCornerShape(999.dp))
        .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp)) {
        Text(label, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}
