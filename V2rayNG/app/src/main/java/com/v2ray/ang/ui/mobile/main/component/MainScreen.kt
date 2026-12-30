package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.extension.toTrafficString
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.extension.toastError
import com.v2ray.ang.ui.mobile.compose.QRCodeDialog
import com.v2ray.ang.ui.mobile.compose.SubscriptionUpdateDialog
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.ui.mobile.main.SmartConnectPhase
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.launch

/** The three tabs of the glass dock; the servers live behind the home's server card, not a tab. */
private const val TAB_HOME = 0
private const val TAB_SPEED = 1
private const val TAB_SETTINGS = 2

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
    var selectedTab by rememberSaveable { mutableIntStateOf(TAB_HOME) }
    var showServerSheet by rememberSaveable { mutableStateOf(false) }
    var showImportMenu by remember { mutableStateOf(false) }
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

    // Every profile of every group, flattened for the server sheet.
    val allRows = groups.flatMap { group ->
        mainViewModel.serverGroupState(group.id).collectAsStateWithLifecycle().value.rows
    }
    val sheetRows = allRows.map { row ->
        ServerSheetRow(
            guid = row.guid,
            name = row.remarks,
            type = row.profile.configType.name,
            delayMillis = row.testDelayMillis,
            selected = row.guid == selectedGuid
        )
    }

    // The server the connection will use, and what its plan still allows.
    val selectedRow = allRows.firstOrNull { it.guid == selectedGuid }
    val selectedServerName = selectedRow?.remarks.orEmpty()
    val selectedServerType = selectedRow?.profile?.configType?.name.orEmpty()
    val selectedServerDelay = selectedRow?.testDelayMillis ?: 0L
    val usageInfo = selectedRow?.let {
        MmkvManager.decodeSubscription(it.profile.subscriptionId)?.usageInfo
    }
    val quotaText = usageInfo?.takeIf { it.total > 0 }?.let {
        stringResource(
            R.string.quota_left,
            (it.total - it.used).coerceAtLeast(0L).toTrafficString()
        )
    }
    val daysLeftText = usageInfo?.takeIf { it.expire > 0 }?.let {
        val days = (((it.expire * 1000) - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
        stringResource(R.string.days_left, days.toInt())
    }

    // The live numbers of the telemetry card: the core's speeds from the daemon, once a second,
    // and the ping the last test measured; the download's recent samples draw the sparkline.
    val liveSpeed by mainViewModel.liveSpeed.collectAsStateWithLifecycle()
    val speedTestPhase by mainViewModel.speedTestPhase.collectAsStateWithLifecycle()
    val speedTestHistory by mainViewModel.speedTestHistory.collectAsStateWithLifecycle()
    val downloadHistory = remember { androidx.compose.runtime.mutableStateListOf<Long>() }
    LaunchedEffect(liveSpeed.downBytesPerSecond) {
        val sample = liveSpeed.downBytesPerSecond
        if (sample > 0) {
            downloadHistory.add(sample)
            while (downloadHistory.size > PING_HISTORY_MAX) downloadHistory.removeAt(0)
        }
    }
    val speedTestRunning = speedTestPhase is com.v2ray.ang.handler.SpeedTestManager.Phase.Downloading ||
            speedTestPhase is com.v2ray.ang.handler.SpeedTestManager.Phase.Uploading
    val telemetry = HomeTelemetry(
        downloadBytesPerSecond = liveSpeed.downBytesPerSecond,
        uploadBytesPerSecond = liveSpeed.upBytesPerSecond,
        pingMillis = selectedServerDelay,
        protocol = selectedServerType,
        downloadHistory = downloadHistory.toList(),
        testing = isTesting || speedTestRunning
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
    if (showServerSheet) {
        MainServerSheet(
            rows = sheetRows,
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
            },
            onDismiss = { showServerSheet = false }
        )
    }

    ModalNavigationDrawer(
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
        // The midnight canvas behind everything; the app draws edge to edge.
        val view = androidx.compose.ui.platform.LocalView.current
        androidx.compose.runtime.SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            // The canvas is dark in every theme, so the system bar icons stay light.
            androidx.core.view.WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
        Scaffold(
            modifier = Modifier.background(GhandGlass.canvas()),
            containerColor = Color.Transparent,
            contentColor = GhandGlass.TextBright,
            contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
            topBar = {
                GhandHeader(
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onAddClick = { showImportMenu = true },
                    importMenu = {
                        DropdownMenu(
                            expanded = showImportMenu,
                            onDismissRequest = { showImportMenu = false }
                        ) {
                            ImportMenuContent { action ->
                                showImportMenu = false
                                onAction(action)
                            }
                        }
                    },
                    onSettingsClick = { onNavigate(MainDestination.Settings) }
                )
            },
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
                when (selectedTab) {
                    TAB_HOME -> MainHomeTab(
                        heroState = heroState,
                        selectedServerName = selectedServerName,
                        selectedServerType = selectedServerType,
                        selectedServerDelay = selectedServerDelay,
                        quotaText = quotaText,
                        daysLeftText = daysLeftText,
                        onChangeServer = { showServerSheet = true },
                        onConnectToggle = { onAction(MainAction.ToggleService) },
                        onTestSpeed = {
                            selectedTab = TAB_SPEED
                            mainViewModel.startSpeedTest()
                        },
                        telemetry = telemetry
                    )
                    TAB_SPEED -> MainSpeedTab(
                        phase = speedTestPhase,
                        history = speedTestHistory,
                        onStart = { mainViewModel.startSpeedTest() }
                    )
                    else -> MainSettingsTab(
                        onNavigate = onNavigate,
                        onUpdateSubscriptions = { onAction(MainAction.UpdateSubscriptions) }
                    )
                }
            }
        }
    }
}

/**
 * The compact header of the reference, left to right in every language: the menu, the emblem, the
 * brand name with its SECURE VPN pill beneath, and on the right only the add button and settings.
 */
@Composable
private fun GhandHeader(
    onMenuClick: () -> Unit,
    onAddClick: () -> Unit,
    importMenu: @Composable () -> Unit,
    onSettingsClick: () -> Unit
) {
    // The row is forced left to right; the drop-down menu keeps the language's own direction.
    val appDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
    ) {
        Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                GlassIconButton(R.drawable.ic_menu_24dp, stringResource(R.string.acc_open_menu), onMenuClick)
                Spacer(Modifier.width(8.dp))
                Image(
                    painter = painterResource(R.drawable.ic_emblem),
                    contentDescription = null,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = GhandGlass.TextBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .background(GhandGlass.PanelLight, RoundedCornerShape(5.dp))
                            .border(1.dp, GhandGlass.Hairline, RoundedCornerShape(5.dp))
                            .padding(horizontal = 6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.header_secure_tag),
                            style = MaterialTheme.typography.labelSmall,
                            color = GhandGlass.TextDim
                        )
                    }
                }
                Box {
                    GlassIconButton(R.drawable.ic_add_24dp, stringResource(R.string.acc_add), onAddClick)
                    androidx.compose.runtime.CompositionLocalProvider(
                        androidx.compose.ui.platform.LocalLayoutDirection provides appDirection
                    ) { importMenu() }
                }
                Spacer(Modifier.width(8.dp))
                GlassIconButton(R.drawable.ic_settings_24dp, stringResource(R.string.title_settings), onSettingsClick)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(GhandGlass.Hairline))
        }
    }
}

/** A 40dp glass square with a rounded rim, the header's button. */
@Composable
private fun GlassIconButton(iconRes: Int, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .glassPanel(RoundedCornerShape(12.dp), alpha = 0.55f)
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
        Triple(TAB_SPEED, R.drawable.ic_gauge_24dp, R.string.tab_speed),
        Triple(TAB_SETTINGS, R.drawable.ic_settings_24dp, R.string.tab_settings),
    )
    androidx.compose.runtime.CompositionLocalProvider(
        androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
    ) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .glassPanel(RoundedCornerShape(999.dp), alpha = 0.72f)
                    .padding(6.dp)
            ) {
                val itemWidth = maxWidth / tabs.size
                val indicatorX by animateDpAsState(targetValue = itemWidth * selectedTab, label = "dockSlide")
                Box(
                    modifier = Modifier
                        .offset(x = indicatorX)
                        .width(itemWidth)
                        .height(54.dp)
                        .background(GhandGlass.Cyan.copy(alpha = 0.18f), RoundedCornerShape(999.dp))
                        .border(1.dp, GhandGlass.Cyan.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEach { (tab, iconRes, labelRes) ->
                        val active = tab == selectedTab
                        val tint by animateColorAsState(
                            targetValue = if (active) GhandGlass.Cyan else GhandGlass.TextDim,
                            label = "dockTint"
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectTab(tab) }
                                .padding(vertical = 8.dp)
                        ) {
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = tint
                            )
                        }
                    }
                }
            }
            // The iOS-style home indicator, a quiet bar under the dock.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 134.dp, height = 5.dp)
                        .background(GhandGlass.TextBright.copy(alpha = 0.3f), RoundedCornerShape(999.dp))
                )
            }
        }
    }
}
