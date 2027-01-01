package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.extension.toTrafficString
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.SpeedTestManager
import com.v2ray.ang.extension.toastError
import com.v2ray.ang.ui.mobile.compose.QRCodeDialog
import com.v2ray.ang.ui.mobile.compose.SubscriptionUpdateDialog
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.ui.mobile.main.SmartConnectPhase
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.launch

/** The four tabs shown in the reference dock. */
private const val TAB_HOME = 0
private const val TAB_SERVERS = 1
private const val TAB_SPEED = 2
private const val TAB_SETTINGS = 3

/** How many ping samples the sparkline keeps. */
private const val PING_HISTORY_MAX = 24

@Composable
fun MainScreen(
    mainViewModel: MainViewModel,
    onAction: (MainAction) -> Unit,
    onNavigate: (MainDestination) -> Unit,
) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val groups = uiState.groups
    val isRunning = uiState.isRunning
    val selectedGuid = uiState.selectedGuid
    val confirmRemove = uiState.confirmRemove
    val shareQRCodeBitmap = uiState.shareQRCodeBitmap
    val smartConnectPhase by mainViewModel.smartConnectPhase.collectAsStateWithLifecycle()
    val speedTestPhase by mainViewModel.speedTestPhase.collectAsStateWithLifecycle()
    val isTesting = uiState.isTesting ||
            smartConnectPhase == SmartConnectPhase.UpdatingSubscriptions ||
            smartConnectPhase == SmartConnectPhase.TestingServers

    // PattNG: a move of a profile the storage refused is told once, each refusal by its number.
    val context = androidx.compose.ui.platform.LocalContext.current
    val failureText = stringResource(R.string.toast_failure)
    val moveRefusal = uiState.moveRefusal
    LaunchedEffect(moveRefusal) {
        if (moveRefusal != null) {
            context.toastError(failureText)
            onAction(MainAction.MoveRefusalShown(moveRefusal))
        }
    }

    val drawerState = rememberDrawerState(androidx.compose.material3.DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showSubscriptionUpdateDialog by remember { mutableStateOf(false) }
    var showRemoveConfirm by rememberSaveable(stateSaver = ServerDeleteTarget.Saver) {
        mutableStateOf<ServerDeleteTarget?>(null)
    }
    var showDonate by rememberSaveable { mutableStateOf(false) }
    var showImportMenu by remember { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableIntStateOf(TAB_HOME) }
    var showDelAllConfirm by remember { mutableStateOf(false) }
    var showDelDuplicateConfirm by remember { mutableStateOf(false) }
    var showDelInvalidConfirm by remember { mutableStateOf(false) }

    var shareTarget by remember { mutableStateOf<Triple<String, ProfileItem, Boolean>?>(null) }
    val removeServer: (String, String) -> Unit = { guid, profileName ->
        if (confirmRemove) {
            showRemoveConfirm = ServerDeleteTarget(guid, profileName)
        } else {
            onAction(MainAction.RemoveServer(guid))
        }
    }

    // Keep subscription identity attached to each profile: different subscriptions must never
    // collapse into one visually indistinguishable server list.
    val groupedRows = groups.map { group ->
        val rows = mainViewModel.serverGroupState(group.id).collectAsStateWithLifecycle().value.rows
        group to rows
    }
    val allRows = groupedRows.flatMap { it.second }
    val sheetRows = groupedRows.flatMap { (group, rows) ->
        rows.map { row ->
            ServerSheetRow(
                guid = row.guid,
                name = row.remarks,
                type = row.profile.configType.name,
                delayMillis = row.testDelayMillis,
                selected = row.guid == selectedGuid,
                subscriptionId = group.id,
                subscriptionName = group.remarks.ifBlank { "Subscription" }
            )
        }
    }

    // The server the connection will use, and what its plan still allows.
    val selectedRow = allRows.firstOrNull { it.guid == selectedGuid }
    val selectedServerName = selectedRow?.remarks.orEmpty()
    val selectedServerType = selectedRow?.profile?.configType?.name.orEmpty()
    val selectedServerDelay = selectedRow?.testDelayMillis ?: 0L
    val usageInfo = selectedRow?.let {
        MmkvManager.decodeSubscription(it.profile.subscriptionId)?.usageInfo
    }
    val quotaText = usageInfo?.let {
        if (it.total > 0L) (it.total - it.used).coerceAtLeast(0L).toTrafficString() else "∞"
    }
    val quotaProgress = usageInfo?.takeIf { it.total > 0L }?.let {
        ((it.total - it.used).coerceAtLeast(0L).toFloat() / it.total.toFloat()).coerceIn(0f, 1f)
    }
    val daysLeftText = usageInfo?.let {
        if (it.expire > 0L) {
            val days = (((it.expire * 1000) - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
            "${days} روز"
        } else "نامحدود"
    }

    // The live numbers of the telemetry card: the core's speeds from the daemon, once a second,
    // and the ping the last test measured; the download's recent samples draw the sparkline.
    val liveSpeed by mainViewModel.liveSpeed.collectAsStateWithLifecycle()
    val downloadHistory = remember { androidx.compose.runtime.mutableStateListOf<Long>() }
    LaunchedEffect(liveSpeed.downBytesPerSecond) {
        val sample = liveSpeed.downBytesPerSecond
        if (sample > 0) {
            downloadHistory.add(sample)
            while (downloadHistory.size > PING_HISTORY_MAX) downloadHistory.removeAt(0)
        }
    }
    val telemetry = HomeTelemetry(
        downloadBytesPerSecond = liveSpeed.downBytesPerSecond,
        uploadBytesPerSecond = liveSpeed.upBytesPerSecond,
        pingMillis = selectedServerDelay,
        protocol = selectedServerType,
        downloadHistory = downloadHistory.toList(),
        testing = isTesting
    )

    // What the hero says: the smart connect narrates its steps, the service status otherwise.
    val heroState = when {
        smartConnectPhase == SmartConnectPhase.UpdatingSubscriptions -> HeroState(
            connected = false, busy = true,
            title = stringResource(R.string.home_state_connecting),
            subtitle = stringResource(R.string.connection_smart_updating_subscriptions)
        )
        smartConnectPhase == SmartConnectPhase.TestingServers -> HeroState(
            connected = false, busy = true,
            title = stringResource(R.string.home_state_connecting),
            subtitle = stringResource(R.string.connection_smart_testing_servers)
        )
        smartConnectPhase == SmartConnectPhase.RequestStart -> HeroState(
            connected = false, busy = true,
            title = stringResource(R.string.home_state_connecting),
            subtitle = stringResource(R.string.connection_smart_starting)
        )
        isRunning -> HeroState(
            connected = true, busy = false,
            title = stringResource(R.string.home_state_connected),
            subtitle = stringResource(R.string.home_sub_connected)
        )
        else -> when (val status = uiState.status) {
            is com.v2ray.ang.ui.mobile.main.MainStatus.Connecting -> HeroState(
                connected = false, busy = true,
                title = stringResource(R.string.home_state_connecting),
                subtitle = status.message
            )
            else -> HeroState(
                connected = false, busy = false,
                title = stringResource(R.string.home_state_disconnected),
                subtitle = stringResource(R.string.home_sub_disconnected)
            )
        }
    }

    MainDialogs(
        showDelAllConfirm = showDelAllConfirm,
        onDismissDelAll = { showDelAllConfirm = false },
        onConfirmDelAll = { showDelAllConfirm = false; onAction(MainAction.RemoveAllServers) },
        showDelDuplicateConfirm = showDelDuplicateConfirm,
        onDismissDelDuplicate = { showDelDuplicateConfirm = false },
        onConfirmDelDuplicate = { showDelDuplicateConfirm = false; onAction(MainAction.RemoveDuplicateServers) },
        showDelInvalidConfirm = showDelInvalidConfirm,
        onDismissDelInvalid = { showDelInvalidConfirm = false },
        onConfirmDelInvalid = { showDelInvalidConfirm = false; onAction(MainAction.RemoveInvalidServers) },
        showRemoveConfirm = showRemoveConfirm,
        onDismissRemove = { showRemoveConfirm = null },
        onConfirmRemove = { guid -> showRemoveConfirm = null; onAction(MainAction.RemoveServer(guid)) },
        showDonate = showDonate,
        onDismissDonate = { showDonate = false },
        onCopyDonationAddress = { address -> onAction(MainAction.CopyDonationAddress(address)) },
        onOpenAuthorTelegram = { onAction(MainAction.OpenAuthorTelegram) }
    )

    if (shareTarget != null) {
        val (guid, profile, more) = shareTarget!!
        ShareMethodDialog(
            guid = guid,
            profile = profile,
            more = more,
            onDismiss = { shareTarget = null },
            onAction = onAction,
            onRemove = removeServer,
        )
    }
    if (shareQRCodeBitmap != null) {
        QRCodeDialog(bitmap = shareQRCodeBitmap, onDismiss = { onAction(MainAction.DismissQRCodeDialog) })
    }
    if (showSubscriptionUpdateDialog) {
        SubscriptionUpdateDialog(
            onLoadingStateChanged = { loading -> mainViewModel.setLoading(loading) },
            onUpdated = {
                onAction(MainAction.RefreshGroups)
                mainViewModel.refreshSelectedGuid()
            },
            onDismiss = { showSubscriptionUpdateDialog = false }
        )
    }
    ModalNavigationDrawer(
        modifier = Modifier.fillMaxSize().background(GhandGlass.canvas()),
        drawerState = drawerState,
        drawerContent = {
            MainDrawerContent(
                drawerState = drawerState,
                onNavigate = { route ->
                    scope.launch { drawerState.close() }
                    onNavigate(route)
                }
            )
        }
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
            topBar = {},
            bottomBar = {
                GhandDock(
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it }
                )
            },
        ) { innerPadding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Box(Modifier.align(Alignment.TopEnd).offset(x = 116.dp, y = (-104).dp).size(350.dp).background(Brush.radialGradient(listOf(Color(0xFF9FCDF6).copy(alpha = 0.18f), Color(0xFF8A9BEB).copy(alpha = 0.075f), Color.Transparent)), CircleShape))
                Box(Modifier.align(Alignment.CenterStart).offset(x = (-176).dp, y = (-12).dp).size(290.dp).background(Brush.radialGradient(listOf(Color(0xFF7CAEE0).copy(alpha = 0.10f), Color.Transparent)), CircleShape))
                Box(Modifier.align(Alignment.BottomStart).offset(x = (-124).dp, y = 110.dp).size(340.dp).background(Brush.radialGradient(listOf(Color(0xFF7ACCB7).copy(alpha = 0.09f), Color(0xFF7289D7).copy(alpha = 0.035f), Color.Transparent)), CircleShape))
                Box(Modifier.fillMaxSize().padding(top = 58.dp)) {
                Crossfade(targetState = selectedTab, animationSpec = tween(280), label = "mainTabTransition") { activeTab ->
                when (activeTab) {
                    TAB_HOME -> MainHomeTab(
                        heroState = heroState,
                        selectedServerName = selectedServerName,
                        selectedServerType = selectedServerType,
                        selectedServerDelay = selectedServerDelay,
                        quotaText = quotaText,
                        daysLeftText = daysLeftText,
                        quotaProgress = quotaProgress,
                        onChangeServer = { selectedTab = TAB_SERVERS },
                        onConnectToggle = { onAction(MainAction.ToggleService) },
                        onTestSpeed = {
                            selectedTab = TAB_SPEED
                        },
                        telemetry = telemetry
                    )
                    TAB_SERVERS -> MainServersTab(
                        rows = sheetRows,
                        groupOptions = groups.map { it.id to it.remarks.ifBlank { "Subscription" } },
                        selectedGroupId = uiState.selectedGroupId,
                        onSelectGroup = { onAction(MainAction.SelectGroup(it)) },
                        onSelectServer = { guid -> onAction(MainAction.SelectServer(guid)) },
                        onEditServer = { guid ->
                            allRows.firstOrNull { it.guid == guid }?.let { row ->
                                shareTarget = Triple(row.guid, row.profile, true)
                            }
                        },
                        onTestAll = { onAction(MainAction.TestAllServers) },
                        onSortByResults = { onAction(MainAction.SortByTestResults) },
                        onUpdateSubscriptions = { onAction(MainAction.UpdateSubscriptions) },
                        onMoreMenuAction = { action ->
                            when (action) {
                                MainMoreMenuAction.RestartService -> onAction(MainAction.RestartService)
                                MainMoreMenuAction.DeleteAll -> showDelAllConfirm = true
                                MainMoreMenuAction.DeleteDuplicate -> showDelDuplicateConfirm = true
                                MainMoreMenuAction.DeleteInvalid -> showDelInvalidConfirm = true
                                MainMoreMenuAction.ExportAll -> onAction(MainAction.ExportAll)
                                MainMoreMenuAction.LocateSelected -> onAction(MainAction.LocateSelectedServer)
                                MainMoreMenuAction.SortByTestResults -> onAction(MainAction.SortByTestResults)
                                MainMoreMenuAction.TestAll -> onAction(MainAction.TestAllServers)
                                MainMoreMenuAction.TestAllRealPing -> onAction(MainAction.TestRealAllServers)
                                MainMoreMenuAction.UpdateSubscriptions -> onAction(MainAction.UpdateSubscriptions)
                                MainMoreMenuAction.UpdateSubscriptionsMore -> showSubscriptionUpdateDialog = true
                            }
                        }
                    )
                    TAB_SPEED -> MainSpeedTab(
                        downloadBytesPerSecond = liveSpeed.downBytesPerSecond,
                        uploadBytesPerSecond = liveSpeed.upBytesPerSecond,
                        pingMillis = selectedServerDelay,
                        protocol = selectedServerType,
                        speedTestPhase = speedTestPhase,
                        onStartSpeedTest = mainViewModel::startSpeedTest,
                        onResetSpeedTest = mainViewModel::resetSpeedTest
                    )
                    else -> MainSettingsTab(
                        onNavigate = onNavigate,
                        onUpdateSubscriptions = { onAction(MainAction.UpdateSubscriptions) }
                    )
                }
                }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GlassIconButton(R.drawable.ic_menu_24dp, stringResource(R.string.acc_open_menu)) {
                        scope.launch { drawerState.open() }
                    }
                    Box {
                        GlassIconButton(R.drawable.ic_add_24dp, stringResource(R.string.menu_item_add_config)) {
                            showImportMenu = true
                        }
                        // Ghand Sheckan: the add-config sheet, the app's own glass, the free configs first.
                        if (showImportMenu) {
                            MainAddSheet(
                                onAction = onAction,
                                onDismiss = { showImportMenu = false }
                            )
                        }
                    }
                    GlassIconButton(R.drawable.ic_settings_24dp, stringResource(R.string.title_settings)) {
                        onNavigate(MainDestination.Settings)
                    }
                }
            }
        }
    }
}

/** The compact reference header: menu, emblem and brand, with one settings control. */
@Composable
private fun GhandHeader(
    onMenuClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            GlassIconButton(R.drawable.ic_menu_24dp, stringResource(R.string.acc_open_menu), onMenuClick)
            Spacer(Modifier.width(10.dp))
            Image(
                painter = painterResource(R.drawable.ic_emblem),
                contentDescription = null,
                modifier = Modifier.size(42.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = GhandGlass.TextBright
                )
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .background(GhandGlass.Cyan.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                        .border(1.dp, GhandGlass.Cyan.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = stringResource(R.string.header_secure_tag),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = GhandGlass.CyanSoft
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            GlassIconButton(R.drawable.ic_settings_24dp, stringResource(R.string.title_settings), onSettingsClick)
        }
    }
}

/** A 40dp glass square with a rounded rim, the header's button. */
@Composable
private fun GlassIconButton(iconRes: Int, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(17.dp))
            .glassControl(RoundedCornerShape(17.dp), GhandGlass.Cyan)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = GhandGlass.TextBright,
            modifier = Modifier.size(20.dp)
        )
    }
}

/**
 * The liquid-glass dock of the reference, left to right in every language: Home, Speed Test and
 * Settings, a translucent capsule sliding behind the active tab, and the home indicator beneath.
 */
@Composable
private fun GhandDock(selectedTab: Int, onSelectTab: (Int) -> Unit) {
    val tabs = listOf(
        Triple(TAB_HOME, R.drawable.ic_home_24dp, R.string.tab_home),
        Triple(TAB_SERVERS, R.drawable.ic_server_24dp, R.string.server_sheet_title),
        Triple(TAB_SPEED, R.drawable.ic_gauge_24dp, R.string.tab_speed),
        Triple(TAB_SETTINGS, R.drawable.ic_settings_24dp, R.string.tab_settings),
    )
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
    ) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .shadow(24.dp, RoundedCornerShape(32.dp), ambientColor = Color(0xFFB8DFFF).copy(alpha = 0.22f), spotColor = Color.Black.copy(alpha = 0.28f))
                    .clip(RoundedCornerShape(32.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFFFFFFF).copy(alpha = 0.48f),
                                Color(0xFFEAF7FF).copy(alpha = 0.30f),
                                Color(0xFFB8D9F2).copy(alpha = 0.27f),
                                Color(0xFF6D91B2).copy(alpha = 0.42f)
                            )
                        )
                    )
                    .background(
                        Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.30f), Color(0xFFE9F7FF).copy(alpha = 0.12f), Color.Transparent, Color(0xFF8FC8F2).copy(alpha = 0.13f))
                        )
                    )
                    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.82f), Color(0xFFD5EDFF).copy(alpha = 0.38f), Color.White.copy(alpha = 0.16f))), RoundedCornerShape(32.dp))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { (tab, iconRes, labelRes) ->
                    val active = tab == selectedTab
                    val tint by animateColorAsState(
                        targetValue = if (active) Color(0xFF10263E) else Color(0xFFF4FAFF).copy(alpha = 0.96f),
                        animationSpec = tween(260),
                        label = "dockTint"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (active) 1.13f else 0.94f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
                        label = "dockIconScale"
                    )
                    val activeShape = RoundedCornerShape(27.dp)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(activeShape)
                             .then(
                                if (active) Modifier
                                    .shadow(10.dp, activeShape, ambientColor = Color.White.copy(alpha = 0.22f))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color(0xFFFFFFFF).copy(alpha = 0.94f),
                                                Color(0xFFEAF6FF).copy(alpha = 0.88f),
                                                Color(0xFFB9D7EF).copy(alpha = 0.82f)
                                            )
                                        ),
                                        activeShape
                                    )
                                    .border(1.dp, Color.White.copy(alpha = 0.92f), activeShape)
                                else Modifier
                            )
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 9.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(Modifier.size(29.dp), contentAlignment = Alignment.Center) {
                            if (active) {
                                Box(
                                    Modifier.size(36.dp)
                                        .background(
                                            Brush.radialGradient(listOf(Color.White.copy(alpha = 0.62f), Color(0xFFB9E0FF).copy(alpha = 0.18f), Color.Transparent)),
                                            CircleShape
                                        )
                                )
                            }
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(21.dp).graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = stringResource(labelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 5.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(width = 34.dp, height = 4.dp).clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.56f), Color.White.copy(alpha = 0.12f)))))
            }
        }
    }
}
