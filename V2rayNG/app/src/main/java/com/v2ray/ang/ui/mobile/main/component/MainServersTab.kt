package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R

@Composable
internal fun MainServersTab(
    rows: List<ServerSheetRow>,
    groupOptions: List<Pair<String, String>>,
    selectedGroupId: String,
    onSelectGroup: (String) -> Unit,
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
    val groupRows = rows.filter { it.subscriptionId == selectedGroupId }
    val filtered = if (query.isBlank()) groupRows else groupRows.filter {
        it.name.contains(query, true) || it.subscriptionName.contains(query, true)
    }
    val selected = rows.firstOrNull { it.selected }
    val firstInGroup = filtered.groupBy { it.subscriptionId }.mapValues { (_, groupRows) -> groupRows.firstOrNull()?.guid }.values.toSet()

    Column(modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("SECURE LOCATIONS", color = GhandGlass.CyanSoft,
                    style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.server_sheet_title), color = GhandGlass.TextBright,
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("${groupRows.size} profiles in this group", color = GhandGlass.TextDim,
                    style = MaterialTheme.typography.bodySmall)
            }
            Box(Modifier.size(50.dp).clip(CircleShape)
                .background(GhandGlass.Cyan.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_server_24dp), null, tint = GhandGlass.CyanSoft,
                    modifier = Modifier.size(26.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            groupOptions.forEach { (groupId, groupName) ->
                val active = groupId == selectedGroupId
                Box(Modifier.clip(RoundedCornerShape(999.dp)).background(if (active) GhandGlass.Cyan.copy(alpha = 0.22f) else GhandGlass.Panel.copy(alpha = 0.48f)).border(1.dp, if (active) GhandGlass.Cyan else Color.White.copy(alpha = 0.13f), RoundedCornerShape(999.dp)).clickable { onSelectGroup(groupId) }.padding(horizontal = 15.dp, vertical = 10.dp)) {
                    Text(groupName.ifBlank { "Subscription" }, color = if (active) GhandGlass.CyanSoft else GhandGlass.TextDim, style = MaterialTheme.typography.labelLarge, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            ServerMetricChip("TOTAL", groupRows.size.toString(), GhandGlass.Cyan, Modifier.weight(1f))
            ServerMetricChip("RESPONDING", groupRows.count { it.delayMillis > 0L }.toString(), GhandGlass.NeonGreen, Modifier.weight(1f))
            ServerMetricChip("FAILED", groupRows.count { it.delayMillis < 0L }.toString(), Color(0xFFFF8292), Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))

        if (selected != null) {
            Column(Modifier.fillMaxWidth()
                .glassPanel(RoundedCornerShape(22.dp), alpha = 0.42f)
                .padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(GhandGlass.NeonGreen, CircleShape))
                    Spacer(Modifier.width(7.dp))
                    Text("ACTIVE SERVER", color = GhandGlass.NeonGreen,
                        style = MaterialTheme.typography.labelSmall, letterSpacing = 1.4.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("CONNECTED PROFILE", color = GhandGlass.TextDim,
                        style = MaterialTheme.typography.labelSmall)
                }
                Spacer(Modifier.height(9.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CountryFlag(serverName = selected.name)
                    Spacer(Modifier.width(9.dp))
                    Text(selected.name, color = GhandGlass.TextBright,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(selected.type.uppercase(), color = GhandGlass.CyanSoft,
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text(if (selected.delayMillis > 0) "${selected.delayMillis} ms" else "PING NOT TESTED",
                        color = if (selected.delayMillis in 1L..299L) GhandGlass.NeonGreen else GhandGlass.Gold,
                        style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(14.dp))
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
        Spacer(Modifier.height(12.dp))
        TextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(22.dp)),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.server_sheet_search), color = GhandGlass.TextDim) },
            leadingIcon = { Text("⌕", color = GhandGlass.Cyan, fontSize = 23.sp) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = GhandGlass.Panel.copy(alpha = 0.75f),
                unfocusedContainerColor = GhandGlass.Panel.copy(alpha = 0.58f),
                focusedTextColor = GhandGlass.TextBright,
                unfocusedTextColor = GhandGlass.TextBright,
                cursorColor = GhandGlass.Cyan,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )
        Spacer(Modifier.height(10.dp))
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text("No matching servers", color = GhandGlass.TextDim)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(filtered, key = { it.guid }) { row ->
                    Column(Modifier.fillMaxWidth()) {
                        if (row.guid in firstInGroup) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 5.dp, top = 7.dp, bottom = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(7.dp).background(GhandGlass.Gold, CircleShape)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    row.subscriptionName.ifBlank { "LOCAL CONFIGURATIONS" },
                                    color = GhandGlass.Gold,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(8.dp))
                                Box(Modifier.weight(1f).height(1.dp).background(Color.White.copy(alpha = 0.13f)))
                            }
                        }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(23.dp))
                            .glassPanel(
                                RoundedCornerShape(23.dp),
                                alpha = if (row.selected) 0.48f else 0.27f
                            )
                            .border(
                                width = if (row.selected) 1.35.dp else 0.8.dp,
                                brush = Brush.linearGradient(
                                    if (row.selected) listOf(
                                        GhandGlass.Cyan.copy(alpha = 0.62f),
                                        Color.White.copy(alpha = 0.24f),
                                        GhandGlass.NeonGreen.copy(alpha = 0.20f)
                                    ) else listOf(
                                        Color.White.copy(alpha = 0.16f),
                                        Color.White.copy(alpha = 0.045f)
                                    )
                                ),
                                shape = RoundedCornerShape(23.dp)
                            )
                            .clickable { onSelectServer(row.guid) }
                            .padding(start = 13.dp, end = 9.dp, top = 11.dp, bottom = 11.dp)
                    ) {
                        Box(
                            Modifier.size(45.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = if (row.selected) 0.24f else 0.14f),
                                            GhandGlass.Cyan.copy(alpha = if (row.selected) 0.18f else 0.09f)
                                        )
                                    )
                                )
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = if (row.selected) 0.34f else 0.16f),
                                    RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            CountryFlag(serverName = row.name)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    row.name,
                                    color = GhandGlass.TextBright,
                                    fontWeight = if (row.selected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (row.selected) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        Modifier.size(7.dp)
                                            .background(GhandGlass.NeonGreen, CircleShape)
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                row.type.uppercase(),
                                color = GhandGlass.TextDim,
                                style = MaterialTheme.typography.labelSmall,
                                letterSpacing = 0.9.sp
                            )
                        }
                        ServerLatencyBadge(row.delayMillis, Modifier.padding(start = 5.dp, end = 7.dp))
                        IconButton(
                            onClick = { onEditServer(row.guid) },
                            modifier = Modifier.size(35.dp)
                                .glassControl(CircleShape, if (row.selected) GhandGlass.Cyan else GhandGlass.TextDim)
                        ) {
                            Icon(
                                painterResource(R.drawable.ic_edit_24dp),
                                null,
                                tint = if (row.selected) GhandGlass.CyanSoft else GhandGlass.TextDim,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerAction(label: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .glassControl(RoundedCornerShape(999.dp), color)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(label, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
    }
}


@Composable
private fun ServerMetricChip(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(15.dp))
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.13f), GhandGlass.Panel.copy(alpha = 0.34f))))
            .border(1.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(15.dp))
            .padding(horizontal = 11.dp, vertical = 10.dp)
    ) {
        Text(label, color = GhandGlass.TextDim, fontSize = 9.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(3.dp))
        Text(value, color = accent, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ServerLatencyBadge(delayMillis: Long, modifier: Modifier = Modifier) {
    val accent = when {
        delayMillis < 0L -> Color(0xFFFF8292)
        delayMillis == 0L -> GhandGlass.TextDim
        delayMillis < 120L -> GhandGlass.NeonGreen
        delayMillis < 260L -> GhandGlass.Cyan
        else -> GhandGlass.Gold
    }
    Column(
        modifier.clip(RoundedCornerShape(11.dp))
            .background(accent.copy(alpha = 0.11f))
            .border(1.dp, accent.copy(alpha = 0.24f), RoundedCornerShape(11.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            when {
                delayMillis < 0L -> "FAIL"
                delayMillis == 0L -> "—"
                else -> "${delayMillis}ms"
            },
            color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1
        )
        Spacer(Modifier.height(3.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
            repeat(4) { index ->
                val lit = delayMillis > 0L && delayMillis < (420L - index * 90L)
                Box(
                    Modifier.width(3.dp).height((4 + index * 2).dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (lit) accent else accent.copy(alpha = 0.18f))
                )
            }
        }
    }
}
