package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R
import com.v2ray.ang.ui.mobile.main.MainAction

/** One row the sheet can show: what the screen already knows about a profile. */
internal data class ServerSheetRow(
    val guid: String,
    val name: String,
    val type: String,
    val delayMillis: Long,
    val selected: Boolean,
    val subscriptionId: String = "",
    val subscriptionName: String = "",
)

/**
 * The server list as a bottom sheet, the home's CHANGE SERVER door. Every profile of every group,
 * a tap selects it, the pencil edits, and the sheet's own row of quick actions keeps the old
 * servers-tab tools at hand: update the subscriptions, test them all, sort by the results.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MainServerSheet(
    rows: List<ServerSheetRow>,
    onSelectServer: (String) -> Unit,
    onEditServer: (String) -> Unit,
    onTestAll: () -> Unit,
    onSortByResults: () -> Unit,
    onUpdateSubscriptions: () -> Unit,
    onMoreMenuAction: (MainMoreMenuAction) -> Unit,
    onDismiss: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showOverflow by remember { mutableStateOf(false) }
    val filtered = if (query.isBlank()) rows
    else rows.filter {
        it.name.contains(query, ignoreCase = true) || it.subscriptionName.contains(query, ignoreCase = true)
    }
    val firstInGroup = filtered.groupBy { it.subscriptionId }
        .mapValues { (_, groupRows) -> groupRows.firstOrNull()?.guid }.values.toSet()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = GhandGlass.CanvasMid,
        contentColor = GhandGlass.TextBright
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = stringResource(R.string.server_sheet_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = GhandGlass.TextBright
            )
            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                SheetActionButton(stringResource(R.string.server_sheet_update), GhandGlass.NeonGreen, onUpdateSubscriptions)
                Spacer(Modifier.size(8.dp))
                SheetActionButton(stringResource(R.string.server_sheet_test_all), GhandGlass.Cyan, onTestAll)
                Spacer(Modifier.size(8.dp))
                SheetActionButton(stringResource(R.string.server_sheet_sort), GhandGlass.Gold, onSortByResults)
                Spacer(Modifier.size(8.dp))
                Box {
                    SheetActionButton("⋯", GhandGlass.TextDim) { showOverflow = true }
                    DropdownMenu(
                        expanded = showOverflow,
                        onDismissRequest = { showOverflow = false }
                    ) {
                        MainMoreMenuAction.entries.forEach { action ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(stringResource(action.labelRes)) },
                                onClick = {
                                    showOverflow = false
                                    onMoreMenuAction(action)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            SheetSearchField(query) { query = it }

            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
            ) {
                items(filtered, key = { it.guid }) { row ->
                    Column(Modifier.fillMaxWidth()) {
                        if (row.guid in firstInGroup) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 5.dp, top = 8.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(7.dp).background(GhandGlass.Gold, CircleShape))
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    row.subscriptionName.ifBlank { "LOCAL CONFIGURATIONS" },
                                    color = GhandGlass.Gold,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    ServerSheetRowItem(
                        row = row,
                        onSelect = {
                            onSelectServer(row.guid)
                            onDismiss()
                        },
                        onEdit = { onEditServer(row.guid) }
                    )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SheetActionButton(label: String, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

@Composable
private fun SheetSearchField(query: String, onQuery: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .glassPanel(RoundedCornerShape(14.dp))
    ) {
        androidx.compose.material3.TextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            placeholder = {
                Text(
                    text = stringResource(R.string.server_sheet_search),
                    color = GhandGlass.TextDim,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            colors = androidx.compose.material3.TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedTextColor = GhandGlass.TextBright,
                unfocusedTextColor = GhandGlass.TextBright,
                cursorColor = GhandGlass.Cyan,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ServerSheetRowItem(row: ServerSheetRow, onSelect: () -> Unit, onEdit: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .padding(vertical = 10.dp, horizontal = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(
                    if (row.selected) GhandGlass.NeonGreen else GhandGlass.TextDim.copy(alpha = 0.35f),
                    CircleShape
                )
        )
        Spacer(Modifier.size(10.dp))
        CountryFlag(serverName = row.name)
        Spacer(Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = row.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (row.selected) FontWeight.Bold else FontWeight.Medium,
                color = if (row.selected) GhandGlass.TextBright else GhandGlass.TextBright.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = row.type.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = GhandGlass.TextDim
            )
        }
        if (row.delayMillis > 0) {
            val pingColor = when {
                row.delayMillis < 300 -> GhandGlass.NeonGreen
                row.delayMillis < 800 -> GhandGlass.Gold
                else -> Color(0xFFF43F5E)
            }
            Text(
                text = stringResource(R.string.server_test_delay_value, row.delayMillis),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = pingColor,
                modifier = Modifier.padding(end = 8.dp)
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_edit_24dp),
            contentDescription = stringResource(R.string.menu_item_edit_config),
            tint = GhandGlass.TextDim,
            modifier = Modifier
                .size(18.dp)
                .clickable(onClick = onEdit)
        )
    }
}
