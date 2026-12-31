package com.v2ray.ang.ui.tv.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.extension.toastError
import com.v2ray.ang.ui.mobile.main.MainAction
import com.v2ray.ang.ui.mobile.main.MainStatus
import com.v2ray.ang.ui.mobile.main.component.MainDestination
import com.v2ray.ang.ui.mobile.main.component.HeroState
import com.v2ray.ang.ui.mobile.main.component.HomeTelemetry
import com.v2ray.ang.ui.mobile.main.component.MainHomeTab
import com.v2ray.ang.ui.mobile.main.component.GhandGlass
import com.v2ray.ang.ui.tv.compose.rememberDpadFocusTargets
import com.v2ray.ang.ui.tv.compose.rememberLazyDpadFocus
import com.v2ray.ang.ui.tv.compose.requestFocusWhenReady
import com.v2ray.ang.vm.MainViewModel
import kotlinx.coroutines.flow.first
import androidx.tv.material3.DrawerValue as TvDrawerValue
import androidx.tv.material3.rememberDrawerState as rememberTvDrawerState

internal sealed interface TvMainFocusTarget {
    sealed interface DrawerOrigin : TvMainFocusTarget {
        companion object {
            val Saver = listSaver<DrawerOrigin?, String>(
                save = { target ->
                    when (target) {
                        null -> emptyList()
                        Toolbar -> listOf("toolbar")
                        is GroupTab -> listOf("tab", target.id)
                        is Profile -> listOf("profile", target.guid, target.action?.name.orEmpty())
                    }
                },
                restore = {
                    when (it[0]) {
                        "toolbar" -> Toolbar
                        "tab" -> GroupTab(it[1])
                        "profile" -> Profile(it[1], it[2].takeIf(String::isNotEmpty)?.let(ProfileRowAction::valueOf))
                        else -> null
                    }
                }
            )
        }
    }

    data object Toolbar : DrawerOrigin
    data class GroupTab(val id: String) : DrawerOrigin
    data class Profile(val guid: String, val action: ProfileRowAction? = null) : DrawerOrigin {
        companion object {
            val Saver = listSaver<Profile?, String>(
                save = { target -> target?.let { listOf(it.guid, it.action?.name.orEmpty()) }.orEmpty() },
                restore = { Profile(it[0], it[1].takeIf(String::isNotEmpty)?.let(ProfileRowAction::valueOf)) }
            )
        }
    }

    data class AfterRemoval(val origin: Profile, val neighbor: String?) : TvMainFocusTarget
}

@Composable
internal fun TvMainScreen(
    mainViewModel: MainViewModel,
    onAction: (MainAction) -> Unit,
    onNavigate: (MainDestination) -> Unit,
) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val isLoading by mainViewModel.isLoading.collectAsStateWithLifecycle()

    // PattNG: a move of a profile the storage refused is told once, as on the phone, see MainScreen; the groups are shown
    // anew, as stored.
    val context = LocalContext.current
    val failureText = stringResource(R.string.toast_failure)
    val moveRefusal = uiState.moveRefusal
    LaunchedEffect(moveRefusal) {
        if (moveRefusal != null) {
            context.toastError(failureText)
            onAction(MainAction.MoveRefusalShown(moveRefusal))
        }
    }

    val groups = uiState.groups
    val groupIds = groups.map { it.id }
    val selectedGroupIndex = groups.indexOfFirst { it.id == uiState.selectedGroupId }.coerceAtLeast(0)
    val selectedGroup = groups.getOrNull(selectedGroupIndex)
    val groupScrollStates = rememberSaveableStateHolder()
    val knownGroupIds = remember { mutableSetOf<String>() }
    val lastReveals = remember { mutableMapOf<String, ProfileReveal>() }
    LaunchedEffect(groupIds) {
        val ids = groupIds.toSet()
        (knownGroupIds - ids).forEach(groupScrollStates::removeState)
        knownGroupIds.clear()
        knownGroupIds.addAll(ids)
        lastReveals.keys.retainAll(ids)
    }
    val drawerState = rememberTvDrawerState(TvDrawerValue.Closed)
    val isDrawerOpen = drawerState.currentValue == TvDrawerValue.Open
    var drawerOrigin by rememberSaveable(stateSaver = TvMainFocusTarget.DrawerOrigin.Saver) {
        mutableStateOf<TvMainFocusTarget.DrawerOrigin?>(null)
    }
    var focusToRestore by remember { mutableStateOf<TvMainFocusTarget?>(null) }
    fun openDrawer(origin: TvMainFocusTarget.DrawerOrigin) {
        drawerOrigin = origin
        drawerState.setValue(TvDrawerValue.Open)
    }

    var showSearch by rememberSaveable { mutableStateOf(uiState.searchQuery.isNotEmpty()) }
    var selectedTvTab by rememberSaveable { mutableIntStateOf(0) }
    val liveSpeed by mainViewModel.liveSpeed.collectAsStateWithLifecycle()
    fun closeSearch() {
        onAction(MainAction.Search(""))
        showSearch = false
    }

    val topBarFocus = remember { TvMainTopBarFocus() }
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeFocusGeneration by remember { mutableIntStateOf(0) }
    var profileRevealGeneration by remember { mutableIntStateOf(0) }
    var editorOrigin by rememberSaveable(stateSaver = TvMainFocusTarget.Profile.Saver) {
        mutableStateOf<TvMainFocusTarget.Profile?>(null)
    }

    fun openEditor(action: MainAction.EditServer, origin: TvMainFocusTarget.Profile) {
        editorOrigin = origin
        onAction(action)
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeFocusGeneration++
                // Restore the editor's row instead of scrolling it away to the active profile.
                val origin = editorOrigin
                if (origin == null) profileRevealGeneration++
                else focusToRestore = origin
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    fun closeDrawer() {
        drawerState.setValue(TvDrawerValue.Closed)
    }
    BackHandler(enabled = showSearch, onBack = ::closeSearch)
    BackHandler(enabled = isDrawerOpen, onBack = ::closeDrawer)

    val tabState = if (groups.size > 1) rememberLazyListState(selectedGroupIndex) else null
    val tabTargets = if (tabState != null) rememberDpadFocusTargets(groupIds) { FocusRequester() } else emptyMap()
    val tabOrder = if (tabState != null) groupIds.map(tabTargets::getValue) else emptyList()
    val requestTabFocus = if (tabState != null) {
        rememberLazyDpadFocus(tabOrder.map { listOf(it) }) { tabState.scrollToItem(it) }
    } else null

    fun focusGroupTab(groupId: String): Boolean = tabTargets[groupId]?.let { requestTabFocus?.invoke(it) } ?: false

    var drawerWasOpen by remember { mutableStateOf(isDrawerOpen) }
    LaunchedEffect(isDrawerOpen, showSearch) {
        val justClosed = drawerWasOpen && !isDrawerOpen
        drawerWasOpen = isDrawerOpen
        if (justClosed) {
            focusToRestore = drawerOrigin ?: TvMainFocusTarget.Toolbar
            drawerOrigin = null
        } else if (!isDrawerOpen && !showSearch && editorOrigin == null && focusToRestore == null) {
            focusToRestore = TvMainFocusTarget.Toolbar
        }
    }
    val windowInfo = LocalWindowInfo.current
    val latestTabFocus by rememberUpdatedState(::focusGroupTab)
    LaunchedEffect(isDrawerOpen, focusToRestore) {
        val target = focusToRestore ?: return@LaunchedEffect
        if (isDrawerOpen || target is TvMainFocusTarget.Profile || target is TvMainFocusTarget.AfterRemoval) return@LaunchedEffect
        snapshotFlow { windowInfo.isWindowFocused }.first { it }
        withFrameNanos { }
        if (target !is TvMainFocusTarget.GroupTab || !latestTabFocus(target.id)) requestFocusWhenReady(topBarFocus.start)
        focusToRestore = null
    }

    TvMainDialogs(
        shareQRCodeBitmap = uiState.shareQRCodeBitmap,
        selectedGuid = uiState.selectedGuid,
        onAction = onAction,
        onEdit = ::openEditor,
        onRestoreFocus = { focusToRestore = it }
    ) { dialogs ->
        TvMainNavigationDrawer(
            drawerState = drawerState,
            focusGeneration = resumeFocusGeneration,
            onClose = ::closeDrawer,
            onNavigate = onNavigate
        ) {
            Scaffold(
                containerColor = GhandGlass.CanvasTop,
                contentWindowInsets = ScaffoldDefaults.contentWindowInsets,
                topBar = {
                    TvMainTopBar(
                        isLoading = isLoading,
                        isRunning = uiState.isRunning,
                        showSearch = showSearch,
                        searchQuery = uiState.searchQuery,
                        focusRequesters = topBarFocus,
                        onSearchQueryChange = { onAction(MainAction.Search(it)) },
                        onSearchClose = ::closeSearch,
                        onSearchOpen = { showSearch = true },
                        onOpenDrawer = { openDrawer(TvMainFocusTarget.Toolbar) },
                        onMoveDown = { selectedGroup?.let { focusGroupTab(it.id) } ?: false },
                        onAction = onAction,
                        onBulkDelete = dialogs.bulkDelete
                    )
                },
                bottomBar = {
                    val connection = stringResource(if (uiState.isRunning) R.string.connection_connected_tv else R.string.connection_not_connected)
                    val details = when (uiState.status) {
                        MainStatus.Connected, MainStatus.Disconnected -> ""
                        else -> mainViewModel.formatStatus(uiState.status).replace('\n', ' ')
                    }
                    MainTvStatusBar(connection, details, uiState.isRunning)
                }
            ) { innerPadding ->
                Column(Modifier.fillMaxSize().padding(innerPadding)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 42.dp, vertical = 4.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
                    ) {
                        listOf("HOME", "SERVERS", "SPEED", "SETTINGS").forEachIndexed { index, label ->
                            Button(
                                onClick = {
                                    selectedTvTab = index
                                    if (index == 3) openDrawer(TvMainFocusTarget.Toolbar)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (selectedTvTab == index) GhandGlass.Cyan.copy(alpha = 0.30f) else GhandGlass.Panel.copy(alpha = 0.62f),
                                    contentColor = if (selectedTvTab == index) GhandGlass.TextBright else GhandGlass.TextDim
                                ),
                                modifier = Modifier.weight(1f)
                            ) { Text(label, style = MaterialTheme.typography.titleMedium) }
                        }
                    }
                    when (selectedTvTab) {
                        0 -> MainHomeTab(
                            heroState = HeroState(
                                connected = uiState.isRunning,
                                busy = uiState.status is MainStatus.Connecting,
                                title = if (uiState.isRunning) "VPN CONNECTED" else if (uiState.status is MainStatus.Connecting) "CONNECTING" else "VPN DISCONNECTED",
                                subtitle = mainViewModel.formatStatus(uiState.status).replace('\\n', ' ')
                            ),
                            selectedServerName = selectedGroup?.remarks.orEmpty(),
                            selectedServerType = "",
                            selectedServerDelay = 0L,
                            quotaText = null,
                            daysLeftText = null,
                            quotaProgress = null,
                            onChangeServer = { selectedTvTab = 1 },
                            onConnectToggle = { onAction(MainAction.ToggleService) },
                            onTestSpeed = { selectedTvTab = 2 },
                            telemetry = HomeTelemetry(
                                downloadBytesPerSecond = liveSpeed.downBytesPerSecond,
                                uploadBytesPerSecond = liveSpeed.upBytesPerSecond
                            ),
                            modifier = Modifier.padding(horizontal = 36.dp)
                        )
                        1 -> if (selectedGroup != null) {
                            Column(Modifier.fillMaxSize()) {
                                if (tabState != null && requestTabFocus != null) {
                                    TvGroupTabBar(
                                        groups, mainViewModel, selectedGroupIndex, tabState, tabOrder, requestTabFocus,
                                        onOpenDrawer = { id -> openDrawer(TvMainFocusTarget.GroupTab(id)) },
                                        onMoveUp = { topBarFocus.start.requestFocus() },
                                        onSelectGroup = { onAction(MainAction.SelectGroup(it)) }
                                    )
                                }
                                groupScrollStates.SaveableStateProvider(selectedGroup.id) {
                                    TvProfileGroup(
                                        group = selectedGroup,
                                        mainViewModel = mainViewModel,
                                        uiState = uiState,
                                        scroll = rememberTvProfileScrollState(),
                                        onAction = onAction,
                                        focusToRestore = focusToRestore.takeUnless { isDrawerOpen },
                                        onFocusRestored = { target, restored ->
                                            if (editorOrigin == target) editorOrigin = null
                                            if (focusToRestore == target) focusToRestore = if (restored) null else TvMainFocusTarget.Toolbar
                                        },
                                        revealActiveProfile = editorOrigin == null && drawerOrigin !is TvMainFocusTarget.Profile,
                                        dialogs = dialogs,
                                        revealGeneration = profileRevealGeneration,
                                        lastReveals = lastReveals,
                                        onOpenDrawer = ::openDrawer,
                                        onBackToToolbar = { topBarFocus.start.requestFocus() },
                                        onUpFromFirstRow = if (tabState != null) { { focusGroupTab(selectedGroup.id) } } else null
                                    )
                                }
                            }
                        } else TvHomeDashboard(false, "No subscription selected", "", "—", "—", {}, {}, {})
                        2 -> TvSpeedDashboard(
                            download = com.v2ray.ang.ui.mobile.main.component.speedText(liveSpeed.downBytesPerSecond),
                            upload = com.v2ray.ang.ui.mobile.main.component.speedText(liveSpeed.upBytesPerSecond),
                            ping = selectedGroup?.let { "Select a profile to view ping" } ?: "No profile selected"
                        )
                        else -> TvHomeDashboard(uiState.isRunning, "Open settings from the top-right menu", "", "—", "—", {}, {}, {})
                    }
                }
            }
        }
    }
}


@Composable
private fun TvHomeDashboard(
    isRunning: Boolean,
    status: String,
    serverName: String,
    download: String,
    upload: String,
    onToggle: () -> Unit,
    onServers: () -> Unit,
    onPing: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 22.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(18.dp)
    ) {
        Text("GHAND SHECKAN", style = MaterialTheme.typography.headlineLarge, color = GhandGlass.TextBright)
        Text(if (isRunning) "VPN CONNECTED" else "VPN DISCONNECTED",
            style = MaterialTheme.typography.headlineMedium,
            color = if (isRunning) GhandGlass.NeonGreen else GhandGlass.Cyan)
        Button(onClick = onToggle, modifier = Modifier.fillMaxWidth(0.58f).height(76.dp),
            colors = ButtonDefaults.buttonColors(containerColor = if (isRunning) Color(0xFF8B3445) else Color(0xFF087EB5))) {
            Text(if (isRunning) "STOP SERVICE" else "START SERVICE", style = MaterialTheme.typography.headlineSmall)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp)) {
            TvDashboardCard("SELECTED GROUP / SERVER", serverName.ifBlank { "Choose a server" }, Modifier.weight(1f), onServers)
            TvDashboardCard("DOWNLOAD", download, Modifier.weight(1f), onPing)
            TvDashboardCard("UPLOAD", upload, Modifier.weight(1f), onPing)
        }
        Text(status, color = GhandGlass.TextDim, style = MaterialTheme.typography.bodyLarge)
        Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(18.dp)) {
            Button(onClick = onServers) { Text("CHOOSE SERVER") }
            Button(onClick = onPing) { Text("TEST PING") }
        }
    }
}

@Composable
private fun TvSpeedDashboard(download: String, upload: String, ping: String) {
    Column(Modifier.fillMaxSize().padding(64.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(24.dp)) {
        Text("LIVE NETWORK", style = MaterialTheme.typography.headlineLarge, color = GhandGlass.TextBright)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(20.dp)) {
            TvDashboardCard("DOWNLOAD", download, Modifier.weight(1f)) {}
            TvDashboardCard("UPLOAD", upload, Modifier.weight(1f)) {}
            TvDashboardCard("PING", ping, Modifier.weight(1f)) {}
        }
    }
}

@Composable
private fun TvDashboardCard(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.height(116.dp),
        colors = ButtonDefaults.buttonColors(containerColor = GhandGlass.Panel.copy(alpha = 0.76f))
    ) {
        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
            Text(label, color = GhandGlass.CyanSoft, style = MaterialTheme.typography.labelLarge)
            Text(value, color = GhandGlass.TextBright, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        }
    }
}
