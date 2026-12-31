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
                Box(Modifier.align(Alignment.TopEnd).offset(x = 112.dp, y = (-92).dp).size(300.dp).background(Brush.radialGradient(listOf(GhandGlass.Cyan.copy(alpha = 0.13f), GhandGlass.Cyan.copy(alpha = 0.035f), Color.Transparent)), CircleShape))
                Box(Modifier.align(Alignment.BottomStart).offset(x = (-124).dp, y = 110.dp).size(320.dp).background(Brush.radialGradient(listOf(GhandGlass.NeonGreen.copy(alpha = 0.075f), Color.Transparent)), CircleShape))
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
            .shadow(14.dp, RoundedCornerShape(17.dp), clip = false)
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color(0xFFB8DDF8).copy(alpha = 0.12f),
                        Color(0xFF6E9FC5).copy(alpha = 0.18f),
                        Color(0xFF18324C).copy(alpha = 0.34f)
                    )
                ),
                RoundedCornerShape(17.dp)
            )
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.38f), GhandGlass.Cyan.copy(alpha = 0.18f), Color.White.copy(alpha = 0.08f))), RoundedCornerShape(17.dp))
            .border(1.dp, GhandGlass.CanvasTop.copy(alpha = 0.55f), RoundedCornerShape(17.dp))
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
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .shadow(20.dp, RoundedCornerShape(999.dp), clip = false)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.24f),
                                Color(0xFFDCEEFF).copy(alpha = 0.13f),
                                Color(0xFF8CB8D8).copy(alpha = 0.13f),
                                Color(0xFF172B43).copy(alpha = 0.36f)
                            )
                        ),
                        RoundedCornerShape(999.dp)
                    )
                    .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.46f), GhandGlass.Cyan.copy(alpha = 0.20f), Color.White.copy(alpha = 0.10f))), RoundedCornerShape(999.dp))
                    .border(1.dp, GhandGlass.CanvasTop.copy(alpha = 0.58f), RoundedCornerShape(999.dp))
                     .padding(5.dp)
            ) {
                val itemWidth = maxWidth / tabs.size
                val indicatorX by animateDpAsState(targetValue = itemWidth * selectedTab, animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f), label = "dockSlide")
                Box(
                    modifier = Modifier
                        .offset(x = indicatorX)
                        .width(itemWidth)
                         .height(58.dp)
                        .shadow(16.dp, RoundedCornerShape(999.dp), clip = false, ambientColor = Color.White.copy(alpha = 0.18f), spotColor = GhandGlass.Cyan.copy(alpha = 0.20f))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.44f),
                                    Color(0xFFD8EEFF).copy(alpha = 0.25f),
                                    GhandGlass.Cyan.copy(alpha = 0.16f),
                                    Color(0xFF234461).copy(alpha = 0.24f)
                                )
                            ), RoundedCornerShape(999.dp)
                        )
                        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.62f), GhandGlass.Cyan.copy(alpha = 0.28f), Color.White.copy(alpha = 0.08f))), RoundedCornerShape(999.dp))
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    tabs.forEach { (tab, iconRes, labelRes) ->
                        val active = tab == selectedTab
                        val iconScale by animateFloatAsState(
                            targetValue = if (active) 1.16f else 1f,
                            animationSpec = spring(dampingRatio = 0.58f, stiffness = 520f),
                            label = "dockIconScale"
                        )
                        val tint by animateColorAsState(
                            targetValue = if (active) GhandGlass.TextBright else GhandGlass.TextDim,
                            label = "dockTint"
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectTab(tab) }
                                 .padding(vertical = 9.dp)
                        ) {
                            Icon(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(22.dp).graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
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
