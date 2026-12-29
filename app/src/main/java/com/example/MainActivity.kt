package com.example

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import android.provider.OpenableColumns
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.FileProvider
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.DefaultRosterData
import com.example.notifications.RosterNotificationManager
import com.example.ui.screens.ImportPreviewConfirmDialog
import com.example.domain.RosterImageRenderer
import com.example.ui.AppTab
import com.example.ui.RosterViewModel
import com.example.ui.components.CrmtdLauncherIntro
import com.example.ui.components.DayDetailBottomSheet
import com.example.ui.components.ExportImageDialog
import com.example.ui.components.ProfileAndAlertsDialog
import com.example.ui.components.StaffQuickActionsDialog
import com.example.ui.components.TextReportDialog
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.RosterScreen
import com.example.ui.screens.TeamCalendarScreen
import com.example.ui.theme.AgroRedDark
import com.example.ui.theme.AgroRedSoft
import com.example.ui.theme.AgroRosterTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CloudRosterRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutWithCredentialClear
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var pendingExternalIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            pendingExternalIntent = intent
        }
        enableHighRefreshRate()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            AgroRosterTheme {
                var showLauncherIntro by rememberSaveable { mutableStateOf(true) }
                var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose { Firebase.auth.removeAuthStateListener(listener) }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    val activeUser = currentUser
                    if (activeUser == null) {
                        AuthScreen(
                            onAuthSuccess = {
                                currentUser = Firebase.auth.currentUser
                            }
                        )
                    } else {
                        val uid = activeUser.uid
                        key(uid) {
                            val rosterVm: RosterViewModel = viewModel(
                                key = uid,
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY]) {
                                            "APPLICATION_KEY missing from CreationExtras"
                                        }
                                        val databaseId = app.getString(R.string.firestore_database_id)
                                        val db = FirebaseFirestore.getInstance(databaseId)
                                        RosterViewModel(
                                            app = app,
                                            cloudRepo = CloudRosterRepository(db),
                                            currentUserId = uid,
                                            userEmail = activeUser.email,
                                            isEmailVerified = activeUser.isEmailVerified
                                        )
                                    }
                                }
                            )
                            AgroRosterApp(
                                incomingIntent = pendingExternalIntent,
                                onConsumeIncomingIntent = {
                                    pendingExternalIntent = null
                                    setIntent(Intent(this@MainActivity, MainActivity::class.java))
                                },
                                viewModel = rosterVm
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = showLauncherIntro,
                        exit = fadeOut(animationSpec = tween(durationMillis = 400))
                    ) {
                        CrmtdLauncherIntro(onFinished = { showLauncherIntro = false })
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingExternalIntent = intent
    }

    private fun enableHighRefreshRate() {
        runCatching {
            val activeDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                val dm = getSystemService(DISPLAY_SERVICE) as? DisplayManager
                dm?.getDisplay(Display.DEFAULT_DISPLAY)
            }
            val currentMode = activeDisplay?.mode ?: return
            val modes = activeDisplay.supportedModes
            val sameResolutionModes = modes.filter {
                it.physicalWidth == currentMode.physicalWidth &&
                    it.physicalHeight == currentMode.physicalHeight &&
                    it.refreshRate >= 59.9f
            }
            val bestMode = (if (sameResolutionModes.isNotEmpty()) sameResolutionModes else modes.toList())
                .maxByOrNull { it.refreshRate }
                ?: return
            if (bestMode.modeId != currentMode.modeId) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                }
            }
        }
    }
}

@Composable
fun AgroRosterApp(
    incomingIntent: Intent? = null,
    onConsumeIncomingIntent: () -> Unit = {},
    viewModel: RosterViewModel
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
    val userPrefs by viewModel.userPrefs.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val filteredStaff by viewModel.filteredStaff.collectAsStateWithLifecycle()
    val reportState by viewModel.reportState.collectAsStateWithLifecycle()
    val reportText by viewModel.reportText.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val adminState by viewModel.adminState.collectAsStateWithLifecycle()
    val inspectedDay by viewModel.inspectedDay.collectAsStateWithLifecycle()
    val quickActionStaff by viewModel.quickActionStaff.collectAsStateWithLifecycle()
    val importPreview by viewModel.importPreview.collectAsStateWithLifecycle()
    val isParsingTxt by viewModel.isParsingTxt.collectAsStateWithLifecycle()
    val profileAlertsOpen by viewModel.profileAlertsDialogOpen.collectAsStateWithLifecycle()
    val teamCalendarDateIdx by viewModel.teamCalendarDateIdx.collectAsStateWithLifecycle()
    val cloudSyncState by viewModel.cloudSyncState.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()
    val todayDecIndex = remember { viewModel.detectDec2026Index() }
    val rosterListState = rememberLazyListState()
    val teamCalendarListState = rememberLazyListState()
    val adminListState = rememberLazyListState()

    LaunchedEffect(incomingIntent) {
        val extIntent = incomingIntent ?: return@LaunchedEffect
        when {
            extIntent.action == Intent.ACTION_SEND -> {
                val sharedUri = IntentCompat.getParcelableExtra(extIntent, Intent.EXTRA_STREAM, Uri::class.java)
                val sharedText = extIntent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                onConsumeIncomingIntent()

                if (sharedUri != null) {
                    val readResult = withContext(Dispatchers.IO) {
                        runCatching {
                            val fileName = resolveDisplayName(context, sharedUri)
                            val text = context.contentResolver.openInputStream(sharedUri)?.use { stream ->
                                stream.bufferedReader(Charsets.UTF_8).readText()
                            }.orEmpty()
                            fileName to text
                        }
                    }
                    readResult.onSuccess { (fileName, text) ->
                        if (text.isNotBlank()) {
                            viewModel.parseUploadedTxtFile(text, fileName)
                        } else if (sharedText.isNotBlank()) {
                            viewModel.parseUploadedTxtFile(sharedText, "WhatsApp Shared Chat")
                        } else {
                            viewModel.notifyMessage("Shared file was empty.")
                        }
                    }.onFailure {
                        if (sharedText.isNotBlank()) {
                            viewModel.parseUploadedTxtFile(sharedText, "WhatsApp Shared Chat")
                        } else {
                            viewModel.notifyMessage("Could not read shared WhatsApp file.")
                        }
                    }
                } else if (sharedText.isNotBlank()) {
                    viewModel.parseUploadedTxtFile(sharedText, "WhatsApp Shared Chat")
                }
            }

            extIntent.hasExtra(RosterNotificationManager.EXTRA_NOTIFICATION_ACTION) -> {
                val navAction = extIntent.getStringExtra(RosterNotificationManager.EXTRA_NOTIFICATION_ACTION)
                val staffRow = extIntent.getIntExtra(RosterNotificationManager.EXTRA_STAFF_ROW, -1)
                onConsumeIncomingIntent()
                when (navAction) {
                    RosterNotificationManager.NAV_OPEN_ESS_WA -> {
                        viewModel.openAdminEssFromNotification()
                    }
                    RosterNotificationManager.NAV_OPEN_MY_PROFILE -> {
                        if (staffRow > 0) viewModel.openPinnedProfileFromNotification(staffRow)
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.toastMessages.collect { evt ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = evt.message,
                actionLabel = if (evt.canUndo) "Undo" else null,
                duration = if (evt.canUndo) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && evt.canUndo) {
                viewModel.undoLastChange()
            }
        }
    }

    BackHandler(enabled = currentTab != AppTab.ROSTER) {
        viewModel.selectTab(AppTab.ROSTER)
    }

    // Pending SAF payloads
    var pendingTxtContent by remember { mutableStateOf("") }
    var pendingImageBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val saveTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(pendingTxtContent.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                viewModel.notifyMessage("Saved text report!")
            }.onFailure {
                viewModel.notifyMessage("Could not save text file.")
            }
        }
    }

    val saveImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(exportState.format.mime)
    ) { uri: Uri? ->
        val bmp = pendingImageBitmap
        if (uri != null && bmp != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    bmp.compress(RosterImageRenderer.compressFormat(exportState.format), 94, out)
                }
            }.onSuccess {
                viewModel.notifyMessage("Saved ${exportState.format.ext.uppercase()} image!")
            }.onFailure {
                viewModel.notifyMessage("Could not save image.")
            }
        }
    }

    val openTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val readResult = withContext(Dispatchers.IO) {
                    runCatching {
                        val fileName = resolveDisplayName(context, uri)
                        val text = context.contentResolver.openInputStream(uri)?.use { stream ->
                            stream.bufferedReader(Charsets.UTF_8).readText()
                        }.orEmpty()
                        fileName to text
                    }
                }
                readResult.onSuccess { (fileName, text) ->
                    viewModel.parseUploadedTxtFile(text, fileName)
                }.onFailure {
                    viewModel.notifyMessage("Could not read selected .txt file.")
                }
            }
        }
    }

    // Interactive Day Detail Bottom Sheet
    inspectedDay?.let { info ->
        DayDetailBottomSheet(
            info = info,
            isDateHighlighted = filters.dateIndex == info.dayIndex,
            activeShiftFilter = filters.shiftFilter,
            onToggleDateHighlight = { dIdx ->
                viewModel.selectDateFilter(if (filters.dateIndex == dIdx) null else dIdx)
            },
            onFilterShift = { sh -> viewModel.toggleQuickShiftFilter(sh) },
            onSelectColleagueDay = viewModel::inspectDay,
            onEditInAdmin = { row, dIdx ->
                viewModel.jumpToAdminStaffDay(row, dIdx)
                coroutineScope.launch { adminListState.scrollToItem(0) }
            },
            onDismiss = viewModel::dismissDayDetail
        )
    }

    // Staff Quick Actions Dialog (Long-press or tap card header)
    quickActionStaff?.let { staff ->
        StaffQuickActionsDialog(
            staff = staff,
            isPinned = userPrefs.pinnedStaffRow == staff.row,
            onTogglePinProfile = {
                viewModel.toggleQuickPinProfile(staff.row)
            },
            onFilterStaff = {
                viewModel.selectStaffFilter(staff.row)
                viewModel.dismissQuickActions()
            },
            onCopySchedule = {
                copyText(context, viewModel.buildSingleStaffScheduleText(staff))
                viewModel.dismissQuickActions()
                viewModel.notifyMessage("Copied 31-day schedule for ${staff.cleanName}!")
            },
            onExportCard = {
                viewModel.openExportForSingleStaff(staff.row)
            },
            onEditInAdmin = {
                viewModel.jumpToAdminStaffDay(staff.row)
                coroutineScope.launch { adminListState.scrollToItem(0) }
            },
            onDismiss = viewModel::dismissQuickActions
        )
    }

    if (profileAlertsOpen) {
        ProfileAndAlertsDialog(
            snapshot = snapshot,
            prefs = userPrefs,
            currentFilters = filters,
            onSelectPinnedStaff = viewModel::pinMyProfile,
            onToggleRememberFilters = viewModel::setRememberDefaultFilters,
            onSaveCurrentFiltersAsDefault = viewModel::saveCurrentFiltersAsDefault,
            onResetDefaultFilters = viewModel::resetDefaultFilters,
            onToggleNotifyEss = viewModel::setNotifyEssReminder,
            onToggleNotifyShiftOt = viewModel::setNotifyShiftOt,
            onSelectPreAlertMinutes = viewModel::setPreAlertMinutes,
            onTestEssAlert = viewModel::sendTestEssAlert,
            onTestPersonalAlert = viewModel::sendTestPersonalAlert,
            cloudSyncState = cloudSyncState,
            onSignOut = {
                viewModel.closeProfileAlertsDialog()
                signOutWithCredentialClear(context, coroutineScope)
            },
            onDismiss = viewModel::closeProfileAlertsDialog
        )
    }

    // Text Report Dialog
    if (reportState.isOpen) {
        TextReportDialog(
            state = reportState,
            reportText = reportText,
            onFormatChange = viewModel::setReportFormat,
            onCopy = {
                copyText(context, reportText)
                viewModel.notifyMessage("Text report copied to clipboard!")
            },
            onSaveTxt = {
                pendingTxtContent = reportText
                val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                saveTxtLauncher.launch("Agrobank-${DefaultRosterData.ROSTER_FILE_TAG}-Roster-$stamp.txt")
            },
            onShareTxt = {
                shareTextFile(context, reportText, "Agrobank-${DefaultRosterData.ROSTER_FILE_TAG}-Roster")
            },
            onDismiss = viewModel::closeReportDialog
        )
    }

    // Export Image Dialog
    if (exportState.isOpen) {
        val payload = remember(exportState, snapshot, filteredStaff) {
            viewModel.buildExportPayload()
        }
        val previewBitmap by produceState<Bitmap?>(
            initialValue = null,
            key1 = payload,
            key2 = exportState.columns,
            key3 = exportState.includeLegend
        ) {
            value = if (payload.cards.isEmpty()) {
                null
            } else {
                withContext(Dispatchers.Default) {
                    RosterImageRenderer.renderBitmap(
                        context = context,
                        snapshot = snapshot,
                        payload = payload,
                        columnPreference = exportState.columns,
                        includeLegend = exportState.includeLegend
                    )
                }
            }
        }

        ExportImageDialog(
            state = exportState,
            previewBitmap = previewBitmap,
            cardCount = payload.cards.size,
            onFormatChange = viewModel::setExportFormat,
            onColumnsChange = viewModel::setExportColumns,
            onLegendChange = viewModel::setExportIncludeLegend,
            onShare = {
                previewBitmap?.let { bmp ->
                    RosterImageRenderer.shareBitmap(context, bmp, exportState.format, "Agrobank-${DefaultRosterData.ROSTER_FILE_TAG}-Roster")
                }
            },
            onSave = {
                previewBitmap?.let { bmp ->
                    pendingImageBitmap = bmp
                    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                    saveImageLauncher.launch("Agrobank-${DefaultRosterData.ROSTER_FILE_TAG}-Roster-$stamp.${exportState.format.ext}")
                }
            },
            onDismiss = viewModel::closeExportDialog
        )
    }

    // Jan 2027 Unplanned Leave / OT Import Preview & Confirmation Dialog
    importPreview?.let { preview ->
        ImportPreviewConfirmDialog(
            preview = preview,
            snapshot = snapshot,
            onToggleEntry = viewModel::toggleImportEntrySelection,
            onSelectAllNew = viewModel::setImportSelectAllNewOnly,
            onDeselectAll = viewModel::deselectAllImportEntries,
            onReassignStaff = viewModel::reassignMatchedEntryStaff,
            onUpdateNote = viewModel::updateMatchedEntryNote,
            onUpdateOtTime = viewModel::updateMatchedEntryOtTime,
            onAssignUnmatched = viewModel::assignUnmatchedEntryToStaff,
            onConfirm = viewModel::confirmApplyImport,
            onDismiss = viewModel::dismissImportPreview
        )
    }

    val navItems = listOf(
        Triple(AppTab.ROSTER, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
        Triple(AppTab.TEAM_CALENDAR, Icons.Filled.Groups, Icons.Outlined.Groups),
        Triple(AppTab.ADMIN, Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    val navBarColors = NavigationBarItemDefaults.colors(
                        indicatorColor = AgroRedSoft,
                        selectedIconColor = AgroRedDark,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column {
                        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            navItems.forEach { (tab, activeIcon, inactiveIcon) ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) activeIcon else inactiveIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = navBarColors,
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    val railColors = NavigationRailItemDefaults.colors(
                        indicatorColor = AgroRedSoft,
                        selectedIconColor = AgroRedDark,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navItems.forEach { (tab, activeIcon, inactiveIcon) ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) activeIcon else inactiveIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = railColors,
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                    VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 40 }) togetherWith
                                fadeOut(tween(150))
                        },
                        label = "tabTransition"
                    ) { tab ->
                        when (tab) {
                            AppTab.ROSTER -> {
                                RosterScreen(
                                    snapshot = snapshot,
                                    filteredStaff = filteredStaff,
                                    filters = filters,
                                    clockTextFlow = viewModel.clockText,
                                    todayDecIndex = todayDecIndex,
                                    userPrefs = userPrefs,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onSelectStaffFilter = viewModel::selectStaffFilter,
                                    onSelectGroupFilter = viewModel::selectGroupFilter,
                                    onSelectShiftFilter = viewModel::selectShiftFilter,
                                    onQuickChipClick = viewModel::toggleQuickShiftFilter,
                                    onSelectDateFilter = viewModel::selectDateFilter,
                                    onToggleCompactDaily = viewModel::toggleCompactDailyMode,
                                    onStepDailyDate = viewModel::stepDailyDate,
                                    onResetFilters = viewModel::resetFilters,
                                    onOpenReport = viewModel::openReportDialog,
                                    onOpenExport = viewModel::openExportDialog,
                                    onInspectDay = viewModel::inspectDay,
                                    onOpenQuickActions = viewModel::openQuickActions,
                                    onCopyOtTracker = {
                                        copyText(context, viewModel.buildOtTrackerWhatsAppText())
                                        viewModel.notifyMessage("Copied OT Tracker for WhatsApp!")
                                    },
                                    onOpenProfileAlerts = viewModel::openProfileAlertsDialog,
                                    onTogglePinnedProfileFilter = viewModel::togglePinnedProfileFilter,
                                    listState = rosterListState
                                )
                            }

                            AppTab.TEAM_CALENDAR -> {
                                TeamCalendarScreen(
                                    snapshot = snapshot,
                                    selectedDayIdx = teamCalendarDateIdx,
                                    todayDecIndex = todayDecIndex,
                                    pinnedStaffRow = userPrefs.pinnedStaffRow,
                                    onSelectDay = viewModel::selectTeamCalendarDate,
                                    onStepDay = viewModel::stepTeamCalendarDate,
                                    onInspectDay = viewModel::inspectDay,
                                    onOpenQuickActions = viewModel::openQuickActions,
                                    onCopyDayDeployment = { dIdx ->
                                        copyText(context, viewModel.buildDayDeploymentText(dIdx))
                                        val dt = com.example.data.DefaultRosterData.DATES[dIdx]
                                        viewModel.notifyMessage("Copied ${dt.dateLabel} Team Deployment!")
                                    },
                                    listState = teamCalendarListState
                                )
                            }

                            AppTab.ADMIN -> {
                                val detectedGroups = remember(snapshot, adminState.waDateFilterIdx, adminState.waTypeFilter) {
                                    viewModel.getDetectedUnplannedGroups(snapshot, adminState)
                                }
                                AdminScreen(
                                    snapshot = snapshot,
                                    adminState = adminState,
                                    detectedUnplannedGroups = detectedGroups,
                                    todayDecIndex = todayDecIndex,
                                    onUnlock = viewModel::attemptAdminUnlock,
                                    onLock = viewModel::lockAdmin,
                                    onToggleFmBox = viewModel::toggleFmBox,
                                    onFmDateChange = viewModel::setFmDateIdx,
                                    onApplyFm = viewModel::applyFloorManager,
                                    onResetDefault = viewModel::resetToDefaultData,
                                    onSelectStaff = viewModel::selectAdminStaff,
                                    onStepStaff = viewModel::stepAdminStaff,
                                    onSelectPaintShift = viewModel::setAdminPaintShift,
                                    onDayTapped = viewModel::onAdminDayTapped,
                                    onApplyShift = viewModel::applyAdminShift,
                                    onSwapShifts = viewModel::swapAdminShifts,
                                    onSaveNote = viewModel::saveAdminNote,
                                    onClearNote = viewModel::clearAdminNote,
                                    onWaDateFilterChange = viewModel::setWaDateFilter,
                                    onWaTypeFilterChange = viewModel::setWaTypeFilter,
                                    onWaTargetStaffChange = viewModel::setWaTargetStaff,
                                    onWaTlChange = viewModel::setWaTlLabel,
                                    onWaModeChange = viewModel::setWaMode,
                                    onWaIncludeDetailsChange = viewModel::setWaIncludeHeadcountAndNotes,
                                    onWaMessageChange = viewModel::updateWaMessageText,
                                    onWaRegenerate = viewModel::regenerateWaMessage,
                                    onWaCopy = {
                                        val msg = adminState.waMessage.trim()
                                        val isLeaders = adminState.waMode == com.example.domain.WaMessageMode.LEADERS_REPORT
                                        if (msg.isEmpty()) viewModel.notifyMessage(
                                            if (isLeaders) "No leaders report text to copy." else "No reminder text to copy."
                                        )
                                        else {
                                            copyText(context, msg)
                                            viewModel.notifyMessage(
                                                if (isLeaders) "Leaders Group Report copied!" else "WhatsApp formal reminder copied!"
                                            )
                                        }
                                    },
                                    onWaSend = {
                                        val isLeaders = adminState.waMode == com.example.domain.WaMessageMode.LEADERS_REPORT
                                        sendViaWhatsApp(
                                            context = context,
                                            msg = adminState.waMessage.trim(),
                                            emptyNotice = if (isLeaders) "No leaders report text to send." else "No reminder text to send.",
                                            openingNotice = if (isLeaders) "Opening WhatsApp with Leaders Report..." else "Opening WhatsApp with formal reminder...",
                                            onNotice = viewModel::notifyMessage
                                        )
                                    },
                                    onLogFilterChange = viewModel::setLogFilter,
                                    onCopyLog = {
                                        copyText(context, viewModel.buildAdminLogText())
                                        viewModel.notifyMessage("Change log copied to clipboard!")
                                    },
                                    onSaveLog = {
                                        pendingTxtContent = viewModel.buildAdminLogText()
                                        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
                                        saveTxtLauncher.launch("Agrobank-${DefaultRosterData.ROSTER_FILE_TAG}-ChangeLog-$stamp.txt")
                                    },
                                    onClearLog = viewModel::clearChangeLog,
                                    isParsingTxt = isParsingTxt,
                                    hasPendingImportPreview = importPreview != null,
                                    onUploadTxtClick = {
                                        openTxtLauncher.launch(arrayOf("text/plain", "text/*"))
                                    },
                                    onSaveOt = viewModel::saveAdminOt,
                                    onClearOt = viewModel::clearAdminOt,
                                    onCopyOtTracker = {
                                        copyText(context, viewModel.buildOtTrackerWhatsAppText())
                                        viewModel.notifyMessage("Copied OT Tracker for WhatsApp!")
                                    },
                                    listState = adminListState
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun copyText(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("AgroRoster", text))
}

private fun sendViaWhatsApp(
    context: Context,
    msg: String,
    emptyNotice: String,
    openingNotice: String,
    onNotice: (String) -> Unit
) {
    if (msg.isEmpty()) {
        onNotice(emptyNotice)
        return
    }
    val waIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://wa.me/?text=${Uri.encode(msg)}")
    )
    try {
        context.startActivity(waIntent)
        onNotice(openingNotice)
    } catch (_: ActivityNotFoundException) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, msg)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Send Message"))
    }
}

private fun shareTextFile(context: Context, content: String, prefix: String) {
    val cacheDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
    val file = File(cacheDir, "$prefix-$stamp.txt")
    file.writeText(content, Charsets.UTF_8)
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, content)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Text Report"))
}

private fun resolveDisplayName(context: Context, uri: Uri): String {
    runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    val name = cursor.getString(idx)
                    if (!name.isNullOrBlank()) return name
                }
            }
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "chat.txt" } ?: "chat.txt"
}
