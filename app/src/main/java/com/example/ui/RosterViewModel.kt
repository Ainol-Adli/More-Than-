package com.example.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminChangeLog
import com.example.data.CloudRosterRepository
import com.example.data.CloudRosterState
import com.example.data.DefaultRosterData
import com.example.data.OtEntry
import com.example.data.RosterComment
import com.example.data.RosterDatabase
import com.example.data.RosterLogic
import com.example.data.RosterRepository
import com.example.data.RosterSnapshot
import com.example.data.StaffRow
import com.example.data.UnplannedStaffGroup
import com.example.data.UserPreferences
import com.example.data.UserPreferencesRepository
import com.example.domain.ExportCardModel
import com.example.domain.ExportDayState
import com.example.domain.ExportImageFormat
import com.example.domain.ExportPayload
import com.example.domain.ParsedImportEntry
import com.example.domain.ReportFormat
import com.example.domain.RosterReportGenerator
import com.example.domain.WhatsAppImportPreview
import com.example.domain.WhatsAppTxtImporter
import com.example.notifications.RosterNotificationManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AppTab(val label: String) {
    ROSTER("Roster"),
    TEAM_CALENDAR("Calendar"),
    ADMIN("Admin")
}

@Immutable
data class RosterFilterState(
    val searchQuery: String = "",
    val selectedStaffRow: Int? = null,
    val groupFilter: String = "all",
    val shiftFilter: String = "all",
    val dateIndex: Int? = null,
    val isCompactDaily: Boolean = false
)

@Immutable
data class ReportUiState(
    val isOpen: Boolean = false,
    val format: ReportFormat = ReportFormat.SUMMARY
)

@Immutable
data class ExportUiState(
    val isOpen: Boolean = false,
    val format: ExportImageFormat = ExportImageFormat.PNG,
    val columns: Int? = null, // null = Auto
    val includeLegend: Boolean = true
)

@Immutable
data class AdminUiState(
    val isUnlocked: Boolean = false,
    val lockError: String = "",
    val selectedStaffRow: Int = 6,
    val selectedDayIdx: Int = 0,
    val paintShift: String = "",
    val fmExpanded: Boolean = false,
    val fmDateIdx: Int = 0,
    val waDateFilterIdx: Int? = null,
    val waTypeFilter: String = "ALL",
    val waTargetStaffRow: Int? = null,
    val waTlLabel: String = "Team Leader (TL)",
    val waMode: com.example.domain.WaMessageMode = com.example.domain.WaMessageMode.ESS_REMINDER,
    val waIncludeHeadcountAndNotes: Boolean = true,
    val waMessage: String = "",
    val logFilter: String = "ALL"
)

@Immutable
data class DayDetailInfo(
    val staff: StaffRow,
    val dayIndex: Int,
    val shiftCode: String,
    val comment: RosterComment?,
    val otEntry: OtEntry? = null,
    val floorManagers: List<Pair<String, String>>,
    val sameDayColleagues: List<Pair<StaffRow, String>>,
    val sameDayOtColleagues: List<Pair<StaffRow, OtEntry>> = emptyList()
)

@Immutable
data class ToastMessageEvent(
    val message: String,
    val canUndo: Boolean = false
)

@Immutable
data class CloudSyncUiState(
    val userEmail: String = "",
    val isAdmin: Boolean = false,
    val statusText: String = "Connecting to cloud...",
    val lastUpdatedBy: String = "",
    val isError: Boolean = false
)

class RosterViewModel(
    private val app: Application,
    private val cloudRepo: CloudRosterRepository,
    private val currentUserId: String,
    private val userEmail: String?,
    private val isEmailVerified: Boolean
) : ViewModel() {

    private val repository = RosterRepository(RosterDatabase.getInstance(app).rosterDao())
    private val prefsRepository = UserPreferencesRepository(app)
    private val clockFormatter = SimpleDateFormat("EEE, dd MMM yyyy • hh:mm:ss a", Locale.US)

    private val _cloudSyncState = MutableStateFlow(
        CloudSyncUiState(
            userEmail = userEmail.orEmpty(),
            isAdmin = false,
            statusText = "Connecting to cloud..."
        )
    )
    val cloudSyncState: StateFlow<CloudSyncUiState> = _cloudSyncState.asStateFlow()

    @Volatile
    private var latestCloudMeta: CloudRosterState? = null
    @Volatile
    private var seededInitialCloud = false

    val snapshot: StateFlow<RosterSnapshot> = repository.snapshotFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DefaultRosterData.defaultSnapshot()
    )

    val userPrefs: StateFlow<UserPreferences> = prefsRepository.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserPreferences()
    )

    private val _currentTab = MutableStateFlow(AppTab.ROSTER)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _clockText = MutableStateFlow(formatDeviceClock())
    val clockText: StateFlow<String> = _clockText.asStateFlow()

    private val _filters = MutableStateFlow(RosterFilterState())
    val filters: StateFlow<RosterFilterState> = _filters.asStateFlow()

    private val _reportState = MutableStateFlow(ReportUiState())
    val reportState: StateFlow<ReportUiState> = _reportState.asStateFlow()

    private val _exportState = MutableStateFlow(ExportUiState())
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _adminState = MutableStateFlow(
        AdminUiState(
            fmDateIdx = detectDec2026Index().takeIf { it >= 0 } ?: 0,
            waDateFilterIdx = detectDec2026Index().takeIf { it >= 0 }
        )
    )
    val adminState: StateFlow<AdminUiState> = _adminState.asStateFlow()

    private val _inspectedDay = MutableStateFlow<DayDetailInfo?>(null)
    val inspectedDay: StateFlow<DayDetailInfo?> = _inspectedDay.asStateFlow()

    private val _quickActionStaff = MutableStateFlow<StaffRow?>(null)
    val quickActionStaff: StateFlow<StaffRow?> = _quickActionStaff.asStateFlow()

    private val _importPreview = MutableStateFlow<WhatsAppImportPreview?>(null)
    val importPreview: StateFlow<WhatsAppImportPreview?> = _importPreview.asStateFlow()

    private val _isParsingTxt = MutableStateFlow(false)
    val isParsingTxt: StateFlow<Boolean> = _isParsingTxt.asStateFlow()

    private val _profileAlertsDialogOpen = MutableStateFlow(false)
    val profileAlertsDialogOpen: StateFlow<Boolean> = _profileAlertsDialogOpen.asStateFlow()

    private val _teamCalendarDateIdx = MutableStateFlow(
        detectDec2026Index().takeIf { it in DefaultRosterData.DATES.indices } ?: 0
    )
    val teamCalendarDateIdx: StateFlow<Int> = _teamCalendarDateIdx.asStateFlow()

    private val _toastMessages = MutableSharedFlow<ToastMessageEvent>(extraBufferCapacity = 8)
    val toastMessages = _toastMessages.asSharedFlow()

    private var lastUndoSnapshot: RosterSnapshot? = null
    private var lastAutoWaMessage: String = ""

    val filteredStaff: StateFlow<List<StaffRow>> = combine(snapshot, _filters) { snap, f ->
        RosterReportGenerator.filterStaff(
            snapshot = snap,
            query = f.searchQuery,
            selectedStaffRow = f.selectedStaffRow,
            groupFilter = f.groupFilter,
            shiftFilter = f.shiftFilter,
            dateIndex = f.dateIndex
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DefaultRosterData.defaultSnapshot().allStaff
    )

    val reportText: StateFlow<String> = combine(snapshot, filteredStaff, _filters, _reportState) { snap, matched, f, r ->
        if (!r.isOpen) "" else RosterReportGenerator.buildSearchReport(
            snapshot = snap,
            matchedStaff = matched,
            query = f.searchQuery,
            selectedStaffRow = f.selectedStaffRow,
            groupFilter = f.groupFilter,
            shiftFilter = f.shiftFilter,
            dateIndex = f.dateIndex,
            format = r.format
        )
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    init {
        viewModelScope.launch {
            val savedPrefs = prefsRepository.preferencesFlow.first()
            if (savedPrefs.rememberDefaultFilters) {
                val todayIdx = detectDec2026Index().takeIf { it in DefaultRosterData.DATES.indices }
                _filters.update { cur ->
                    cur.copy(
                        groupFilter = savedPrefs.defaultGroupFilter,
                        shiftFilter = savedPrefs.defaultShiftFilter,
                        isCompactDaily = savedPrefs.defaultCompactDaily,
                        dateIndex = if (savedPrefs.defaultCompactDaily && cur.dateIndex == null) {
                            todayIdx ?: 0
                        } else {
                            cur.dateIndex
                        }
                    )
                }
            }
        }
        viewModelScope.launch {
            while (true) {
                _clockText.value = formatDeviceClock()
                delay(1000)
            }
        }
        viewModelScope.launch {
            snapshot.collect { snap ->
                refreshWaMessageInternal(snap, _adminState.value)
            }
        }
        viewModelScope.launch {
            combine(snapshot, userPrefs) { snap, prefs -> snap to prefs }
                .collect { (snap, prefs) ->
                    RosterNotificationManager.syncSchedules(app, snap, prefs)
                }
        }
        startCloudSync()
    }

    private fun startCloudSync() {
        if (currentUserId.isBlank()) return
        val editorLabel = userEmail?.takeIf { it.isNotBlank() } ?: currentUserId.take(12)

        viewModelScope.launch {
            val adminStatus = cloudRepo.checkIsAdmin(currentUserId, userEmail, isEmailVerified)
            _cloudSyncState.update {
                it.copy(
                    isAdmin = adminStatus,
                    statusText = if (it.isError) it.statusText else if (adminStatus) "Live Cloud Sync (Admin)" else "Live Cloud Sync (Read-Only)"
                )
            }
            val meta = latestCloudMeta
            if (adminStatus && meta != null && !meta.exists && !seededInitialCloud) {
                seededInitialCloud = true
                val seedSnap = repository.snapshotFlow.first()
                cloudRepo.saveRoster(seedSnap, editorLabel, meta).onFailure { err ->
                    _cloudSyncState.update {
                        it.copy(isError = true, statusText = err.localizedMessage ?: "Cloud seed failed")
                    }
                }
            }
        }

        viewModelScope.launch {
            cloudRepo.observeRoster(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    _cloudSyncState.update {
                        it.copy(
                            isError = true,
                            statusText = rootError.message ?: "Offline • Using cached roster"
                        )
                    }
                }
                .collect { state ->
                    latestCloudMeta = state
                    if (state.exists && state.snapshot != null) {
                        repository.saveSnapshot(state.snapshot)
                        _cloudSyncState.update { cur ->
                            cur.copy(
                                isError = false,
                                lastUpdatedBy = state.updatedBy,
                                statusText = if (cur.isAdmin) "Live Cloud Sync (Admin)" else "Live Cloud Sync (Read-Only)"
                            )
                        }
                    } else if (_cloudSyncState.value.isAdmin && !seededInitialCloud) {
                        seededInitialCloud = true
                        val seedSnap = repository.snapshotFlow.first()
                        cloudRepo.saveRoster(seedSnap, editorLabel, state).onFailure { err ->
                            _cloudSyncState.update {
                                it.copy(isError = true, statusText = err.localizedMessage ?: "Cloud seed failed")
                            }
                        }
                    } else {
                        _cloudSyncState.update { cur ->
                            cur.copy(
                                isError = false,
                                statusText = if (cur.isAdmin) "Ready to publish roster" else "Waiting for admin to publish"
                            )
                        }
                    }
                }
        }

        viewModelScope.launch {
            cloudRepo.observeUserPreferences(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                }
                .collect { remote ->
                    if (remote != null) {
                        val row = remote.pinnedStaffRow?.toInt()?.takeIf { it in 1..500 }
                        prefsRepository.setPinnedStaffRow(row)
                        prefsRepository.setRememberDefaultFilters(remote.rememberDefaultFilters)
                        prefsRepository.saveDefaultFilters(
                            groupFilter = remote.defaultGroupFilter,
                            shiftFilter = remote.defaultShiftFilter,
                            compactDaily = remote.defaultCompactDaily
                        )
                    }
                }
        }
    }

    private fun persistSnapshot(nextSnap: RosterSnapshot) {
        viewModelScope.launch {
            repository.saveSnapshot(nextSnap)
            if (_cloudSyncState.value.isAdmin) {
                val editorLabel = userEmail?.takeIf { it.isNotBlank() } ?: currentUserId.take(12)
                cloudRepo.saveRoster(nextSnap, editorLabel, latestCloudMeta)
                    .onSuccess {
                        _cloudSyncState.update {
                            it.copy(
                                isError = false,
                                lastUpdatedBy = editorLabel,
                                statusText = "Synced to cloud just now"
                            )
                        }
                    }
                    .onFailure { err ->
                        _cloudSyncState.update {
                            it.copy(
                                isError = true,
                                statusText = err.localizedMessage ?: "Cloud sync failed"
                            )
                        }
                        emitToast("Saved locally; cloud sync failed.")
                    }
            } else {
                emitToast("Saved on this device only (admin Google account needed for cloud sync).")
            }
        }
    }

    private fun persistResetToDefault() {
        viewModelScope.launch {
            repository.resetToDefault()
            if (_cloudSyncState.value.isAdmin) {
                val editorLabel = userEmail?.takeIf { it.isNotBlank() } ?: currentUserId.take(12)
                val baseSnap = DefaultRosterData.defaultSnapshot()
                cloudRepo.saveRoster(baseSnap, editorLabel, latestCloudMeta)
                    .onSuccess {
                        _cloudSyncState.update {
                            it.copy(isError = false, lastUpdatedBy = editorLabel, statusText = "Reset synced to cloud")
                        }
                    }
                    .onFailure { err ->
                        _cloudSyncState.update {
                            it.copy(isError = true, statusText = err.localizedMessage ?: "Cloud reset failed")
                        }
                    }
            }
        }
    }

    private fun syncPrefsToCloud() {
        viewModelScope.launch {
            val latest = prefsRepository.preferencesFlow.first()
            cloudRepo.saveUserPreferences(latest)
        }
    }

    fun detectDec2026Index(): Int {
        val cal = Calendar.getInstance()
        return if (cal.get(Calendar.YEAR) == DefaultRosterData.ROSTER_YEAR &&
            cal.get(Calendar.MONTH) == DefaultRosterData.ROSTER_MONTH_CALENDAR
        ) {
            cal.get(Calendar.DAY_OF_MONTH) - 1
        } else {
            -1
        }
    }

    private fun formatDeviceClock(): String {
        return clockFormatter.format(Date())
    }

    private fun emitToast(msg: String, canUndo: Boolean = false) {
        _toastMessages.tryEmit(ToastMessageEvent(message = msg, canUndo = canUndo))
    }

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun selectTeamCalendarDate(dayIndex: Int) {
        _teamCalendarDateIdx.value = dayIndex.coerceIn(0, DefaultRosterData.DATES.lastIndex)
    }

    fun stepTeamCalendarDate(delta: Int) {
        val total = DefaultRosterData.DATES.size
        _teamCalendarDateIdx.update { cur -> (cur + delta + total) % total }
    }

    fun buildDayDeploymentText(dayIndex: Int): String {
        return RosterReportGenerator.buildDayDeploymentWhatsAppText(snapshot.value, dayIndex)
    }

    fun inspectDay(staffRow: StaffRow, dayIndex: Int) {
        val snap = snapshot.value
        val latestStaff = snap.allStaff.find { it.row == staffRow.row } ?: staffRow
        val coord = DefaultRosterData.COL_LETTERS.getOrNull(dayIndex)?.plus(latestStaff.row)
        val comment = coord?.let { snap.comments[it] }
        val otEntry = coord?.let { snap.otEntries[it] }
        val shiftCode = latestStaff.days.getOrElse(dayIndex) { "" }.trim()
        val floorManagers = snap.floorManagerRows.mapNotNull { fm ->
            val person = fm.days.getOrElse(dayIndex) { "" }.trim()
            if (person.isNotEmpty()) {
                fm.label.replace("Floor Manager ", "") to person
            } else null
        }
        val colleagues = snap.allStaff
            .filter { it.row != latestStaff.row }
            .map { it to it.days.getOrElse(dayIndex) { "" }.trim() }
            .sortedWith(
                compareByDescending<Pair<StaffRow, String>> { it.second == shiftCode }
                    .thenByDescending { RosterLogic.isOnDutyShift(it.second) }
                    .thenBy { it.first.cleanName }
            )
        val sameDayOtColleagues = snap.allStaff
            .filter { it.row != latestStaff.row }
            .mapNotNull { colleague ->
                val ot = snap.otEntryFor(colleague.row, dayIndex) ?: return@mapNotNull null
                colleague to ot
            }
            .sortedByDescending { it.second.hours }
        _inspectedDay.value = DayDetailInfo(
            staff = latestStaff,
            dayIndex = dayIndex,
            shiftCode = shiftCode,
            comment = comment,
            otEntry = otEntry,
            floorManagers = floorManagers,
            sameDayColleagues = colleagues,
            sameDayOtColleagues = sameDayOtColleagues
        )
    }

    fun dismissDayDetail() {
        _inspectedDay.value = null
    }

    fun openQuickActions(staff: StaffRow) {
        _quickActionStaff.value = staff
    }

    fun dismissQuickActions() {
        _quickActionStaff.value = null
    }

    fun jumpToAdminStaffDay(staffRow: Int, dayIndex: Int? = null) {
        _adminState.update { cur ->
            cur.copy(
                selectedStaffRow = staffRow,
                selectedDayIdx = dayIndex?.coerceIn(0, 30) ?: cur.selectedDayIdx
            )
        }
        _inspectedDay.value = null
        _quickActionStaff.value = null
        _currentTab.value = AppTab.ADMIN
    }

    fun buildSingleStaffScheduleText(staff: StaffRow): String {
        val snap = snapshot.value
        val totalOt = snap.totalOtHoursForStaff(staff.row)
        val otSummary = if (totalOt > 0.0) " | OT: ${RosterLogic.formatOtHours(totalOt)}" else ""
        val idSuffix = staff.staffId.takeIf { it.isNotEmpty() }?.let { " ($it)" }.orEmpty()
        val lines = mutableListOf<String>().apply {
            add("${staff.reportName}$idSuffix [${staff.group}] — ${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL} Schedule")
            if (staff.fullName.isNotEmpty()) add("Full Name: ${staff.fullName}")
            add("Work: ${staff.workDays}d | Off: ${staff.offDays}d | Leave: ${staff.leaveDays}d$otSummary")
            add("----------------------------------------")
        }
        DefaultRosterData.DATES.forEachIndexed { idx, dt ->
            val sh = staff.days.getOrElse(idx) { "" }.trim()
            val ot = snap.otEntryFor(staff.row, idx)
            val otPart = if (ot != null) " [OT: ${ot.timeRange} (${RosterLogic.formatOtHours(ot.hours)})]" else ""
            lines.add("${dt.dateLabel} (${dt.dayOfWeek}): $sh$otPart")
        }
        return lines.joinToString("\n")
    }

    fun openExportForSingleStaff(staffRow: Int) {
        _quickActionStaff.value = null
        _filters.update { it.copy(selectedStaffRow = staffRow, searchQuery = "") }
        val snap = snapshot.value
        val staff = snap.allStaff.find { it.row == staffRow } ?: return
        val payload = buildExportPayloadForStaffList(listOf(staff), "Single Staff: ${staff.reportName}")
        if (payload.cards.isNotEmpty()) {
            _exportState.update { it.copy(isOpen = true) }
        }
    }

    // --- Main Roster Filters ---
    fun updateSearchQuery(query: String) {
        _filters.update {
            it.copy(
                searchQuery = query,
                selectedStaffRow = if (query.isNotBlank()) null else it.selectedStaffRow
            )
        }
    }

    fun selectStaffFilter(row: Int?) {
        _filters.update {
            it.copy(
                selectedStaffRow = row,
                searchQuery = if (row != null) "" else it.searchQuery
            )
        }
    }

    fun selectGroupFilter(group: String) {
        _filters.update { it.copy(groupFilter = group) }
    }

    fun selectShiftFilter(shift: String) {
        _filters.update { it.copy(shiftFilter = shift) }
    }

    fun toggleQuickShiftFilter(shift: String) {
        _filters.update {
            it.copy(shiftFilter = if (it.shiftFilter == shift) "all" else shift)
        }
    }

    fun selectDateFilter(dateIndex: Int?) {
        _filters.update { it.copy(dateIndex = dateIndex) }
    }

    fun toggleCompactDailyMode() {
        _filters.update { cur ->
            val enteringCompact = !cur.isCompactDaily
            val nextDate = if (enteringCompact && cur.dateIndex == null) {
                detectDec2026Index().takeIf { it in DefaultRosterData.DATES.indices } ?: 0
            } else {
                cur.dateIndex
            }
            cur.copy(isCompactDaily = enteringCompact, dateIndex = nextDate)
        }
    }

    fun stepDailyDate(delta: Int) {
        _filters.update { cur ->
            val base = cur.dateIndex ?: (detectDec2026Index().takeIf { it in DefaultRosterData.DATES.indices } ?: 0)
            val total = DefaultRosterData.DATES.size
            val next = (base + delta + total) % total
            cur.copy(dateIndex = next)
        }
    }

    fun resetFilters() {
        _filters.value = RosterFilterState()
        emitToast("All filters reset.")
    }

    // --- Text Report ---
    fun openReportDialog() {
        _reportState.update { it.copy(isOpen = true) }
    }

    fun closeReportDialog() {
        _reportState.update { it.copy(isOpen = false) }
    }

    fun setReportFormat(format: ReportFormat) {
        _reportState.update { it.copy(format = format) }
    }

    // --- Export Image ---
    fun openExportDialog() {
        val payload = buildExportPayload()
        if (payload.cards.isEmpty()) {
            emitToast("No matching staff to export.")
            return
        }
        _exportState.update { it.copy(isOpen = true) }
    }

    fun closeExportDialog() {
        _exportState.update { it.copy(isOpen = false) }
    }

    fun setExportFormat(format: ExportImageFormat) {
        _exportState.update { it.copy(format = format) }
    }

    fun setExportColumns(columns: Int?) {
        _exportState.update { it.copy(columns = columns) }
    }

    fun setExportIncludeLegend(include: Boolean) {
        _exportState.update { it.copy(includeLegend = include) }
    }

    fun buildExportPayload(): ExportPayload {
        val f = _filters.value
        val matched = filteredStaff.value
        val snap = snapshot.value
        val filterDesc = mutableListOf<String>()
        if (f.selectedStaffRow != null) {
            snap.allStaff.find { it.row == f.selectedStaffRow }?.let { filterDesc.add("Staff: ${it.reportName}") }
        }
        if (f.searchQuery.isNotBlank()) filterDesc.add("Name: \"${f.searchQuery.trim()}\"")
        if (f.groupFilter != "all") filterDesc.add("Unit: ${f.groupFilter}")
        if (f.shiftFilter != "all") {
            val label = when (f.shiftFilter) {
                "WORKING" -> "All Shifts (Excl. Leave/OFF)"
                "OT" -> "Overtime (OT)"
                else -> f.shiftFilter
            }
            filterDesc.add("Shift: $label")
        }
        if (f.dateIndex != null) {
            val dt = DefaultRosterData.DATES[f.dateIndex]
            filterDesc.add("Date: ${dt.dateLabel} (${dt.dayOfWeek})")
        }

        val subtitle = if (filterDesc.isNotEmpty()) filterDesc.joinToString(" • ") else "All Staff (Full Roster)"
        return buildExportPayloadForStaffList(matched, subtitle)
    }

    private fun buildExportPayloadForStaffList(
        matched: List<StaffRow>,
        filterSummary: String
    ): ExportPayload {
        val f = _filters.value
        val snap = snapshot.value

        val cards = matched.map { item ->
            val dayStates = DefaultRosterData.DATES.indices.map { idx ->
                val dateMatches = f.dateIndex == null || f.dateIndex == idx
                when {
                    f.shiftFilter == "OT" -> {
                        if (dateMatches && snap.otEntryFor(item.row, idx) != null) {
                            ExportDayState(dim = false, highlight = "match")
                        } else {
                            ExportDayState(dim = true, highlight = "")
                        }
                    }
                    f.shiftFilter != "all" -> {
                        if (dateMatches && RosterLogic.matchesShiftFilter(item.days.getOrElse(idx) { "" }, f.shiftFilter)) {
                            ExportDayState(dim = false, highlight = "match")
                        } else {
                            ExportDayState(dim = true, highlight = "")
                        }
                    }
                    f.dateIndex != null -> {
                        if (dateMatches) ExportDayState(dim = false, highlight = "date")
                        else ExportDayState(dim = true, highlight = "")
                    }
                    else -> ExportDayState(dim = false, highlight = "")
                }
            }
            ExportCardModel(item, dayStates)
        }
        return ExportPayload(
            title = "${DefaultRosterData.ROSTER_MONTH_LABEL.uppercase()} CONTACT CENTRE SHIFT ROSTER",
            subtitle = "Matched: ${matched.size} staff • $filterSummary",
            cards = cards
        )
    }

    // --- Admin View ---
    fun attemptAdminUnlock(password: String) {
        if (password == RosterLogic.ADMIN_PASSWORD) {
            _adminState.update { it.copy(isUnlocked = true, lockError = "") }
            refreshWaMessageInternal(snapshot.value, _adminState.value)
            emitToast("Admin mode unlocked!")
        } else {
            _adminState.update { it.copy(lockError = "Wrong password. Please try again.") }
        }
    }

    fun lockAdmin() {
        _adminState.update { it.copy(isUnlocked = false, lockError = "") }
        emitToast("Admin mode locked.")
    }

    fun selectAdminStaff(row: Int) {
        _adminState.update { it.copy(selectedStaffRow = row) }
    }

    fun stepAdminStaff(delta: Int) {
        val all = snapshot.value.allStaff
        if (all.isEmpty()) return
        val curIdx = all.indexOfFirst { it.row == _adminState.value.selectedStaffRow }.coerceAtLeast(0)
        val nextIdx = (curIdx + delta + all.size) % all.size
        _adminState.update { it.copy(selectedStaffRow = all[nextIdx].row) }
    }

    fun setAdminPaintShift(shift: String) {
        _adminState.update { it.copy(paintShift = shift) }
    }

    fun onAdminDayTapped(dayIdx: Int) {
        val paint = _adminState.value.paintShift
        if (paint.isNotEmpty()) {
            applyAdminShift(dayIdx, paint)
        } else {
            _adminState.update { it.copy(selectedDayIdx = dayIdx) }
        }
    }

    fun applyAdminShift(dayIdx: Int, newShiftRaw: String) {
        val newShift = newShiftRaw.trim()
        if (newShift.isEmpty()) {
            emitToast("Please enter a shift code.")
            return
        }
        val snap = snapshot.value
        val targetRow = _adminState.value.selectedStaffRow
        val staff = snap.allStaff.find { it.row == targetRow } ?: return
        val oldShift = staff.days.getOrElse(dayIdx) { "" }

        _adminState.update { it.copy(selectedDayIdx = dayIdx) }
        if (oldShift == newShift) {
            emitToast("${staff.cleanName} (${DefaultRosterData.DATES[dayIdx].dateLabel}): $newShift")
            return
        }

        val updatedDays = staff.days.toMutableList().apply { this[dayIdx] = newShift }
        val updatedStaff = RosterLogic.withUpdatedStatDelta(staff, oldShift, newShift, updatedDays)
        val newMain = snap.mainRows.map { if (it.row == targetRow) updatedStaff else it }
        val newCcs = snap.ccsTlRows.map { if (it.row == targetRow) updatedStaff else it }

        val dt = DefaultRosterData.DATES[dayIdx]
        val log = createLogEntry(
            type = "SHIFT",
            staff = staff.cleanName,
            unit = staff.group,
            date = "${dt.dateLabel} (${dt.dayOfWeek})",
            from = oldShift,
            to = newShift
        )
        lastUndoSnapshot = snap
        val nextSnap = snap.copy(
            mainRows = newMain,
            ccsTlRows = newCcs,
            changeLogs = (listOf(log) + snap.changeLogs).take(500)
        )
        persistSnapshot(nextSnap)
        emitToast("${staff.cleanName} (${dt.dateLabel}): $oldShift → $newShift", canUndo = true)
    }

    fun swapAdminShifts(dayIdx: Int, staffARow: Int, staffBRow: Int, addNote: Boolean) {
        if (staffARow == staffBRow) {
            emitToast("Please choose two different staff to swap.")
            return
        }
        val snap = snapshot.value
        val staffA = snap.allStaff.find { it.row == staffARow } ?: return
        val staffB = snap.allStaff.find { it.row == staffBRow } ?: return
        val shiftA = staffA.days.getOrElse(dayIdx) { "" }
        val shiftB = staffB.days.getOrElse(dayIdx) { "" }
        if (shiftA == shiftB) {
            emitToast("${staffA.cleanName} and ${staffB.cleanName} already have the same shift ($shiftA).")
            return
        }

        lastUndoSnapshot = snap
        val updatedA = RosterLogic.withUpdatedStatDelta(
            staff = staffA,
            oldVal = shiftA,
            newVal = shiftB,
            newDays = staffA.days.toMutableList().apply { this[dayIdx] = shiftB }
        )
        val updatedB = RosterLogic.withUpdatedStatDelta(
            staff = staffB,
            oldVal = shiftB,
            newVal = shiftA,
            newDays = staffB.days.toMutableList().apply { this[dayIdx] = shiftA }
        )

        val newMain = snap.mainRows.map {
            when (it.row) {
                staffARow -> updatedA
                staffBRow -> updatedB
                else -> it
            }
        }
        val newCcs = snap.ccsTlRows.map {
            when (it.row) {
                staffARow -> updatedA
                staffBRow -> updatedB
                else -> it
            }
        }

        val dt = DefaultRosterData.DATES[dayIdx]
        val updatedComments = snap.comments.toMutableMap()
        if (addNote) {
            val col = DefaultRosterData.COL_LETTERS[dayIdx]
            updatedComments["$col${staffA.row}"] = RosterComment(
                author = RosterLogic.DEFAULT_AUTHOR,
                staff = "${staffA.cleanName} (${dt.dateLabel})",
                text = "SWAP WITH ${staffB.cleanName.uppercase()} ($shiftA ↔ $shiftB)"
            )
            updatedComments["$col${staffB.row}"] = RosterComment(
                author = RosterLogic.DEFAULT_AUTHOR,
                staff = "${staffB.cleanName} (${dt.dateLabel})",
                text = "SWAP WITH ${staffA.cleanName.uppercase()} ($shiftB ↔ $shiftA)"
            )
        }

        val log = createLogEntry(
            type = "SWAP",
            staff = "${staffA.cleanName} ↔ ${staffB.cleanName}",
            date = "${dt.dateLabel} (${dt.dayOfWeek})",
            detail = "${staffA.cleanName}: $shiftA → $shiftB | ${staffB.cleanName}: $shiftB → $shiftA"
        )
        val nextSnap = snap.copy(
            comments = updatedComments,
            mainRows = newMain,
            ccsTlRows = newCcs,
            changeLogs = (listOf(log) + snap.changeLogs).take(500)
        )
        persistSnapshot(nextSnap)
        emitToast("Swapped ${staffA.cleanName} ($shiftA) ↔ ${staffB.cleanName} ($shiftB)", canUndo = true)
    }

    fun undoLastChange() {
        val prev = lastUndoSnapshot ?: return
        lastUndoSnapshot = null
        if (prev.updatedAt == 0L && prev.changeLogs.isEmpty() && prev == DefaultRosterData.defaultSnapshot()) {
            persistResetToDefault()
        } else {
            persistSnapshot(prev)
        }
        emitToast("Reverted last change.")
    }

    fun saveAdminNote(dayIdx: Int, noteTextRaw: String, authorRaw: String) {
        val snap = snapshot.value
        val staff = snap.allStaff.find { it.row == _adminState.value.selectedStaffRow } ?: return
        val coord = DefaultRosterData.COL_LETTERS[dayIdx] + staff.row
        val dt = DefaultRosterData.DATES[dayIdx]
        val noteText = noteTextRaw.trim()
        val author = authorRaw.trim().ifEmpty { RosterLogic.DEFAULT_AUTHOR }
        val updatedComments = snap.comments.toMutableMap()

        val logDetail = if (noteText.isEmpty()) {
            updatedComments.remove(coord)
            "Cleared note"
        } else {
            updatedComments[coord] = RosterComment(
                author = author,
                staff = "${staff.cleanName} (${dt.dateLabel})",
                text = noteText
            )
            "Set note: \"$noteText\""
        }

        val log = createLogEntry(
            type = "NOTE",
            staff = staff.cleanName,
            date = "${dt.dateLabel} (${dt.dayOfWeek})",
            detail = logDetail
        )
        lastUndoSnapshot = snap
        val nextSnap = snap.copy(
            comments = updatedComments,
            changeLogs = (listOf(log) + snap.changeLogs).take(500)
        )
        persistSnapshot(nextSnap)
        emitToast(if (noteText.isEmpty()) "Empty note removed." else "Note saved for ${staff.cleanName} (${dt.dateLabel})", canUndo = true)
    }

    fun clearAdminNote(dayIdx: Int) {
        val snap = snapshot.value
        val staff = snap.allStaff.find { it.row == _adminState.value.selectedStaffRow } ?: return
        val coord = DefaultRosterData.COL_LETTERS[dayIdx] + staff.row
        val dt = DefaultRosterData.DATES[dayIdx]
        if (snap.comments.containsKey(coord)) {
            lastUndoSnapshot = snap
            val updatedComments = snap.comments.toMutableMap().apply { remove(coord) }
            val log = createLogEntry(
                type = "NOTE",
                staff = staff.cleanName,
                date = "${dt.dateLabel} (${dt.dayOfWeek})",
                detail = "Cleared note"
            )
            val nextSnap = snap.copy(
                comments = updatedComments,
                changeLogs = (listOf(log) + snap.changeLogs).take(500)
            )
            persistSnapshot(nextSnap)
            emitToast("Note cleared.", canUndo = true)
        } else {
            emitToast("No note to clear.")
        }
    }

    fun saveAdminOt(dayIdx: Int, timeRangeRaw: String, manualHoursRaw: String, authorRaw: String) {
        val snap = snapshot.value
        val staff = snap.allStaff.find { it.row == _adminState.value.selectedStaffRow } ?: return
        val coord = DefaultRosterData.COL_LETTERS[dayIdx] + staff.row
        val dt = DefaultRosterData.DATES[dayIdx]
        val timeRange = timeRangeRaw.trim()
        val parsedHours = manualHoursRaw.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
            ?: RosterLogic.parseOtHours(timeRange)

        if (timeRange.isEmpty() && manualHoursRaw.trim().isEmpty()) {
            clearAdminOt(dayIdx)
            return
        }
        if (timeRange.isEmpty()) {
            emitToast("Please enter OT time range (e.g. 5pm-7pm).")
            return
        }

        val author = authorRaw.trim().ifEmpty { RosterLogic.DEFAULT_AUTHOR }
        val updatedOt = snap.otEntries.toMutableMap()
        updatedOt[coord] = OtEntry(
            timeRange = timeRange,
            hours = parsedHours,
            updatedBy = author
        )
        val hoursLabel = RosterLogic.formatOtHours(parsedHours)
        val log = createLogEntry(
            type = "OT",
            staff = staff.cleanName,
            unit = staff.group,
            date = "${dt.dateLabel} (${dt.dayOfWeek})",
            detail = "Set OT: $timeRange ($hoursLabel)"
        )
        lastUndoSnapshot = snap
        val nextSnap = snap.copy(
            otEntries = updatedOt,
            changeLogs = (listOf(log) + snap.changeLogs).take(500)
        )
        persistSnapshot(nextSnap)
        emitToast("Saved OT ($hoursLabel) for ${staff.cleanName} on ${dt.dateLabel}", canUndo = true)
    }

    fun clearAdminOt(dayIdx: Int) {
        val snap = snapshot.value
        val staff = snap.allStaff.find { it.row == _adminState.value.selectedStaffRow } ?: return
        val coord = DefaultRosterData.COL_LETTERS[dayIdx] + staff.row
        val dt = DefaultRosterData.DATES[dayIdx]
        val existing = snap.otEntries[coord]
        if (existing != null) {
            lastUndoSnapshot = snap
            val updatedOt = snap.otEntries.toMutableMap().apply { remove(coord) }
            val log = createLogEntry(
                type = "OT",
                staff = staff.cleanName,
                unit = staff.group,
                date = "${dt.dateLabel} (${dt.dayOfWeek})",
                detail = "Cleared OT (${existing.timeRange})"
            )
            val nextSnap = snap.copy(
                otEntries = updatedOt,
                changeLogs = (listOf(log) + snap.changeLogs).take(500)
            )
            persistSnapshot(nextSnap)
            emitToast("OT cleared for ${staff.cleanName} (${dt.dateLabel}).", canUndo = true)
        } else {
            emitToast("No OT entry to clear.")
        }
    }

    fun buildOtTrackerWhatsAppText(): String {
        return RosterReportGenerator.buildOtTrackerWhatsAppText(snapshot.value)
    }

    fun toggleFmBox() {
        _adminState.update { it.copy(fmExpanded = !it.fmExpanded) }
    }

    fun setFmDateIdx(idx: Int) {
        _adminState.update { it.copy(fmDateIdx = idx) }
    }

    fun applyFloorManager(dayIdx: Int, fullVal: String, temp57Val: String, temp67Val: String) {
        val snap = snapshot.value
        val updatedFm = snap.floorManagerRows.mapIndexed { index, fmRow ->
            val newDays = fmRow.days.toMutableList()
            when (index) {
                0 -> newDays[dayIdx] = fullVal
                3 -> newDays[dayIdx] = temp57Val
                4 -> newDays[dayIdx] = temp67Val
            }
            fmRow.copy(days = newDays)
        }
        val dt = DefaultRosterData.DATES[dayIdx]
        val log = createLogEntry(
            type = "FM",
            date = "${dt.dateLabel} (${dt.dayOfWeek})",
            detail = "Full: ${fullVal.ifEmpty { "None" }} | 5-7pm: ${temp57Val.ifEmpty { "None" }} | 6-7pm: ${temp67Val.ifEmpty { "None" }}"
        )
        lastUndoSnapshot = snap
        val nextSnap = snap.copy(
            floorManagerRows = updatedFm,
            changeLogs = (listOf(log) + snap.changeLogs).take(500)
        )
        persistSnapshot(nextSnap)
        emitToast("Floor Manager updated for ${dt.dateLabel}", canUndo = true)
    }

    fun resetToDefaultData() {
        lastUndoSnapshot = snapshot.value
        persistResetToDefault()
        emitToast("Restored original file data.", canUndo = true)
    }

    // --- WhatsApp Reminder ---
    fun setWaDateFilter(idx: Int?) {
        _adminState.update {
            val next = it.copy(waDateFilterIdx = idx)
            refreshWaMessageInto(next)
        }
    }

    fun setWaTypeFilter(type: String) {
        _adminState.update {
            val next = it.copy(waTypeFilter = type)
            refreshWaMessageInto(next)
        }
    }

    fun setWaTargetStaff(row: Int?) {
        _adminState.update {
            val next = it.copy(waTargetStaffRow = row)
            refreshWaMessageInto(next)
        }
    }

    fun setWaTlLabel(label: String) {
        _adminState.update {
            val next = it.copy(waTlLabel = label)
            refreshWaMessageInto(next)
        }
    }

    fun setWaMode(mode: com.example.domain.WaMessageMode) {
        _adminState.update {
            val next = it.copy(waMode = mode)
            refreshWaMessageInto(next)
        }
    }

    fun setWaIncludeHeadcountAndNotes(include: Boolean) {
        _adminState.update {
            val next = it.copy(waIncludeHeadcountAndNotes = include)
            refreshWaMessageInto(next)
        }
    }

    fun updateWaMessageText(text: String) {
        _adminState.update { it.copy(waMessage = text) }
    }

    fun regenerateWaMessage() {
        _adminState.update { refreshWaMessageInto(it) }
        val label = if (_adminState.value.waMode == com.example.domain.WaMessageMode.LEADERS_REPORT) {
            "Leaders Group Report regenerated."
        } else {
            "WhatsApp reminder regenerated."
        }
        emitToast(label)
    }

    fun getDetectedUnplannedGroups(
        snap: RosterSnapshot = snapshot.value,
        admin: AdminUiState = _adminState.value
    ): List<UnplannedStaffGroup> {
        return RosterLogic.getDetectedUnplannedStaffGroups(
            staffList = snap.allStaff,
            dateFilterIndex = admin.waDateFilterIdx,
            typeFilter = admin.waTypeFilter
        )
    }

    private fun buildWaMessageForMode(
        snap: RosterSnapshot,
        admin: AdminUiState,
        groups: List<UnplannedStaffGroup>,
        validTarget: Int?
    ): String {
        return when (admin.waMode) {
            com.example.domain.WaMessageMode.ESS_REMINDER -> RosterReportGenerator.buildWhatsAppFormalReminder(
                groups = groups,
                targetRow = validTarget,
                dateFilterIndex = admin.waDateFilterIdx,
                tlLabel = admin.waTlLabel
            )
            com.example.domain.WaMessageMode.LEADERS_REPORT -> RosterReportGenerator.buildWhatsAppLeadersReport(
                snapshot = snap,
                groups = groups,
                targetRow = validTarget,
                dateFilterIndex = admin.waDateFilterIdx,
                tlLabel = admin.waTlLabel,
                includeHeadcountAndNotes = admin.waIncludeHeadcountAndNotes
            )
        }
    }

    private fun refreshWaMessageInternal(snap: RosterSnapshot, admin: AdminUiState) {
        val groups = getDetectedUnplannedGroups(snap, admin)
        val validTarget = if (admin.waTargetStaffRow != null && groups.any { it.row == admin.waTargetStaffRow }) {
            admin.waTargetStaffRow
        } else null
        val msg = buildWaMessageForMode(snap, admin, groups, validTarget)
        val shouldOverwrite = admin.waMessage.isBlank() || admin.waMessage == lastAutoWaMessage
        lastAutoWaMessage = msg
        _adminState.update {
            it.copy(
                waTargetStaffRow = validTarget,
                waMessage = if (shouldOverwrite) msg else it.waMessage
            )
        }
    }

    private fun refreshWaMessageInto(admin: AdminUiState): AdminUiState {
        val snap = snapshot.value
        val groups = getDetectedUnplannedGroups(snap, admin)
        val validTarget = if (admin.waTargetStaffRow != null && groups.any { it.row == admin.waTargetStaffRow }) {
            admin.waTargetStaffRow
        } else null
        val msg = buildWaMessageForMode(snap, admin, groups, validTarget)
        lastAutoWaMessage = msg
        return admin.copy(waTargetStaffRow = validTarget, waMessage = msg)
    }

    // --- Change Log ---
    fun setLogFilter(filter: String) {
        _adminState.update { it.copy(logFilter = filter) }
    }

    fun clearChangeLog() {
        val snap = snapshot.value
        if (snap.changeLogs.isEmpty()) {
            emitToast("Change log is already empty.")
            return
        }
        persistSnapshot(snap.copy(changeLogs = emptyList()))
        emitToast("Change log cleared.")
    }

    fun buildAdminLogText(): String {
        return RosterReportGenerator.buildAdminLogText(snapshot.value.changeLogs, _adminState.value.logFilter)
    }

    private fun createLogEntry(
        type: String,
        staff: String = "",
        unit: String = "",
        date: String = "",
        from: String = "",
        to: String = "",
        detail: String = ""
    ): AdminChangeLog {
        val now = System.currentTimeMillis()
        val timeFmt = SimpleDateFormat("dd MMM yyyy, hh:mm:ss a", Locale.US)
        return AdminChangeLog(
            timestamp = now,
            timeText = timeFmt.format(Date(now)),
            type = type,
            staff = staff,
            unit = unit,
            date = date,
            from = from,
            to = to,
            detail = detail
        )
    }

    // --- WhatsApp .txt Unplanned Leave Import (January 2027 Only) ---
    fun parseUploadedTxtFile(rawText: String, fileName: String) {
        if (rawText.isBlank()) {
            emitToast("Selected .txt file is empty.")
            return
        }
        val currentSnap = snapshot.value
        viewModelScope.launch {
            _isParsingTxt.value = true
            val preview = withContext(Dispatchers.Default) {
                WhatsAppTxtImporter.parseWhatsAppChatTxt(
                    rawText = rawText,
                    fileName = fileName,
                    snapshot = currentSnap
                )
            }
            _isParsingTxt.value = false
            _importPreview.value = preview
            if (preview.matchedEntries.isEmpty() && preview.unmatchedEntries.isEmpty()) {
                emitToast("No ${DefaultRosterData.ROSTER_MONTH_LABEL} unplanned leave or OT entries found in $fileName.")
            } else {
                emitToast(
                    "Scanned ${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL}: ${preview.matchedEntries.size} matched, ${preview.unmatchedEntries.size} unmatched."
                )
            }
        }
    }

    fun dismissImportPreview() {
        _importPreview.value = null
    }

    fun toggleImportEntrySelection(entryId: String) {
        _importPreview.update { prev ->
            prev?.copy(
                matchedEntries = prev.matchedEntries.map { entry ->
                    if (entry.id == entryId) entry.copy(isSelected = !entry.isSelected) else entry
                }
            )
        }
    }

    fun setImportSelectAllNewOnly(onlyUnsynced: Boolean) {
        _importPreview.update { prev ->
            prev?.copy(
                matchedEntries = prev.matchedEntries.map { entry ->
                    entry.copy(isSelected = if (onlyUnsynced) !entry.isAlreadySynced else true)
                }
            )
        }
    }

    fun deselectAllImportEntries() {
        _importPreview.update { prev ->
            prev?.copy(
                matchedEntries = prev.matchedEntries.map { it.copy(isSelected = false) }
            )
        }
    }

    fun reassignMatchedEntryStaff(entryId: String, newStaffRow: Int) {
        val snap = snapshot.value
        val newStaff = snap.allStaff.find { it.row == newStaffRow } ?: return
        _importPreview.update { prev ->
            prev?.copy(
                matchedEntries = prev.matchedEntries.map { entry ->
                    if (entry.id != entryId) {
                        entry
                    } else {
                        val dIdx = entry.dayIndex
                        val coord = DefaultRosterData.COL_LETTERS[dIdx] + newStaff.row
                        val curShift = newStaff.days.getOrElse(dIdx) { "" }.trim()
                        val existingNote = snap.comments[coord]?.text.orEmpty().trim()
                        if (entry.isOt) {
                            val existingOt = snap.otEntries[coord]
                            val synced = existingOt != null &&
                                existingOt.timeRange.equals(entry.otTimeRange, ignoreCase = true) &&
                                kotlin.math.abs(existingOt.hours - entry.otHours) < 0.01
                            entry.copy(
                                matchedStaffRow = newStaff.row,
                                matchedRosterName = newStaff.cleanName,
                                matchedUnit = newStaff.group,
                                currentShift = curShift,
                                proposedShift = curShift,
                                existingNote = existingNote,
                                isAlreadySynced = synced,
                                isSelected = true
                            )
                        } else {
                            val proposed = if (entry.isTimeslip) curShift else entry.leaveCode
                            val synced = curShift.equals(proposed, ignoreCase = true) &&
                                (entry.noteToApply.isEmpty() || existingNote.contains(entry.noteToApply, ignoreCase = true))
                            entry.copy(
                                matchedStaffRow = newStaff.row,
                                matchedRosterName = newStaff.cleanName,
                                matchedUnit = newStaff.group,
                                currentShift = curShift,
                                proposedShift = proposed,
                                existingNote = existingNote,
                                isAlreadySynced = synced,
                                isSelected = true
                            )
                        }
                    }
                }
            )
        }
    }

    fun updateMatchedEntryNote(entryId: String, newNote: String) {
        _importPreview.update { prev ->
            prev?.copy(
                matchedEntries = prev.matchedEntries.map { entry ->
                    if (entry.id == entryId) entry.copy(noteToApply = newNote) else entry
                }
            )
        }
    }

    fun updateMatchedEntryOtTime(entryId: String, newTimeRange: String) {
        val snap = snapshot.value
        _importPreview.update { prev ->
            prev?.copy(
                matchedEntries = prev.matchedEntries.map { entry ->
                    if (entry.id == entryId && entry.isOt) {
                        val parsedHours = RosterLogic.parseOtHours(newTimeRange)
                        val rowNum = entry.matchedStaffRow
                        val existingOt = if (rowNum != null) snap.otEntryFor(rowNum, entry.dayIndex) else null
                        val synced = existingOt != null &&
                            existingOt.timeRange.equals(newTimeRange.trim(), ignoreCase = true) &&
                            kotlin.math.abs(existingOt.hours - parsedHours) < 0.01
                        entry.copy(
                            otTimeRange = newTimeRange,
                            otHours = parsedHours,
                            isAlreadySynced = synced,
                            isSelected = true
                        )
                    } else {
                        entry
                    }
                }
            )
        }
    }

    fun assignUnmatchedEntryToStaff(unmatchedId: String, staffRow: Int) {
        val snap = snapshot.value
        val targetStaff = snap.allStaff.find { it.row == staffRow } ?: return
        _importPreview.update { prev ->
            if (prev == null) return@update null
            val target = prev.unmatchedEntries.find { it.id == unmatchedId } ?: return@update prev
            val promoted = if (target.isOt) {
                val timeParts = target.otTimeSummary.split(" | ")
                target.dayIndices.mapIndexed { idx, dIdx ->
                    val dt = DefaultRosterData.DATES[dIdx]
                    val curShift = targetStaff.days.getOrElse(dIdx) { "" }.trim()
                    val coord = DefaultRosterData.COL_LETTERS[dIdx] + targetStaff.row
                    val existingNote = snap.comments[coord]?.text.orEmpty().trim()
                    val timePart = timeParts.getOrNull(idx)?.substringAfter(": ")?.trim().orEmpty()
                    val parsedHrs = RosterLogic.parseOtHours(timePart)
                    ParsedImportEntry(
                        id = "matched_ot_${targetStaff.row}_${dIdx}_manual_${unmatchedId}",
                        chatName = target.chatName,
                        senderLabel = target.senderLabel,
                        matchedStaffRow = targetStaff.row,
                        matchedRosterName = targetStaff.cleanName,
                        matchedUnit = targetStaff.group,
                        dayIndex = dIdx,
                        dateLabel = "${dt.dateLabel} (${dt.dayOfWeek})",
                        leaveCode = "OT",
                        isTimeslip = false,
                        isOt = true,
                        otTimeRange = timePart,
                        otHours = parsedHrs,
                        reason = "",
                        noteToApply = "",
                        currentShift = curShift,
                        proposedShift = curShift,
                        existingNote = existingNote,
                        isAlreadySynced = false,
                        isSelected = true
                    )
                }
            } else {
                val isTimeslip = target.leaveType.equals("Timeslip", ignoreCase = true)
                val code = if (isTimeslip) "" else target.leaveType.split("/").lastOrNull()?.trim().orEmpty().ifEmpty { "EL" }
                target.dayIndices.map { dIdx ->
                    val dt = DefaultRosterData.DATES[dIdx]
                    val coord = DefaultRosterData.COL_LETTERS[dIdx] + targetStaff.row
                    val curShift = targetStaff.days.getOrElse(dIdx) { "" }.trim()
                    val existingNote = snap.comments[coord]?.text.orEmpty().trim()
                    val proposedShift = if (isTimeslip) curShift else code
                    val noteText = target.reason.ifBlank { target.leaveType }
                    ParsedImportEntry(
                        id = "matched_${targetStaff.row}_${dIdx}_manual_${unmatchedId}",
                        chatName = target.chatName,
                        senderLabel = target.senderLabel,
                        matchedStaffRow = targetStaff.row,
                        matchedRosterName = targetStaff.cleanName,
                        matchedUnit = targetStaff.group,
                        dayIndex = dIdx,
                        dateLabel = "${dt.dateLabel} (${dt.dayOfWeek})",
                        leaveCode = if (isTimeslip) "Timeslip" else code,
                        isTimeslip = isTimeslip,
                        isOt = false,
                        reason = target.reason,
                        noteToApply = noteText,
                        currentShift = curShift,
                        proposedShift = proposedShift,
                        existingNote = existingNote,
                        isAlreadySynced = false,
                        isSelected = true
                    )
                }
            }
            val merged = (prev.matchedEntries + promoted)
                .sortedWith(compareBy<ParsedImportEntry> { it.dayIndex }.thenBy { it.isOt }.thenBy { it.matchedStaffRow ?: 999 })
            prev.copy(
                matchedEntries = merged,
                unmatchedEntries = prev.unmatchedEntries.filterNot { it.id == unmatchedId }
            )
        }
    }

    fun confirmApplyImport(authorRaw: String) {
        val preview = _importPreview.value ?: return
        val selected = preview.matchedEntries.filter { it.isSelected && it.matchedStaffRow != null }
        if (selected.isEmpty()) {
            emitToast("No entries selected to update.")
            return
        }

        val snap = snapshot.value
        val author = authorRaw.trim().ifEmpty { RosterLogic.DEFAULT_AUTHOR }
        val updatedComments = snap.comments.toMutableMap()
        val updatedOt = snap.otEntries.toMutableMap()
        val mainMutable = snap.mainRows.toMutableList()
        val ccsMutable = snap.ccsTlRows.toMutableList()
        val newLogs = mutableListOf<AdminChangeLog>()

        var shiftUpdateCount = 0
        var noteUpdateCount = 0
        var otUpdateCount = 0

        selected.forEach { entry ->
            val staffRowNum = entry.matchedStaffRow ?: return@forEach
            val dIdx = entry.dayIndex.coerceIn(0, 30)
            val dt = DefaultRosterData.DATES[dIdx]

            val mainIdx = mainMutable.indexOfFirst { it.row == staffRowNum }
            val ccsIdx = if (mainIdx == -1) ccsMutable.indexOfFirst { it.row == staffRowNum } else -1
            val currentStaff = when {
                mainIdx >= 0 -> mainMutable[mainIdx]
                ccsIdx >= 0 -> ccsMutable[ccsIdx]
                else -> null
            } ?: return@forEach

            val coord = DefaultRosterData.COL_LETTERS[dIdx] + currentStaff.row

            if (entry.isOt) {
                val cleanTime = entry.otTimeRange.trim()
                if (cleanTime.isNotEmpty()) {
                    val hrs = RosterLogic.parseOtHours(cleanTime).takeIf { it > 0.0 } ?: entry.otHours
                    val existingOt = updatedOt[coord]
                    if (existingOt == null ||
                        !existingOt.timeRange.equals(cleanTime, ignoreCase = true) ||
                        kotlin.math.abs(existingOt.hours - hrs) >= 0.01
                    ) {
                        updatedOt[coord] = OtEntry(
                            timeRange = cleanTime,
                            hours = hrs,
                            updatedBy = author,
                            note = if (entry.wasOverwrittenInChat) "Recovered from chat edit" else ""
                        )
                        otUpdateCount++
                        newLogs.add(
                            createLogEntry(
                                type = "OT",
                                staff = currentStaff.cleanName,
                                unit = currentStaff.group,
                                date = "${dt.dateLabel} (${dt.dayOfWeek})",
                                detail = "Imported OT: $cleanTime (${RosterLogic.formatOtHours(hrs)})"
                            )
                        )
                    }
                }
                return@forEach
            }

            val oldShift = currentStaff.days.getOrElse(dIdx) { "" }.trim()
            val targetShift = entry.proposedShift.trim()
            if (!entry.isTimeslip && targetShift.isNotEmpty() && oldShift != targetShift) {
                val updatedDays = currentStaff.days.toMutableList().apply { this[dIdx] = targetShift }
                val updatedStaff = RosterLogic.withUpdatedStatDelta(currentStaff, oldShift, targetShift, updatedDays)
                if (mainIdx >= 0) mainMutable[mainIdx] = updatedStaff else ccsMutable[ccsIdx] = updatedStaff
                shiftUpdateCount++
                newLogs.add(
                    createLogEntry(
                        type = "SHIFT",
                        staff = currentStaff.cleanName,
                        unit = currentStaff.group,
                        date = "${dt.dateLabel} (${dt.dayOfWeek})",
                        from = oldShift,
                        to = targetShift
                    )
                )
            }

            val noteClean = entry.noteToApply.trim()
            if (noteClean.isNotEmpty()) {
                val existingText = updatedComments[coord]?.text.orEmpty().trim()
                if (existingText != noteClean) {
                    updatedComments[coord] = RosterComment(
                        author = author,
                        staff = "${currentStaff.cleanName} (${dt.dateLabel})",
                        text = noteClean
                    )
                    noteUpdateCount++
                    newLogs.add(
                        createLogEntry(
                            type = "NOTE",
                            staff = currentStaff.cleanName,
                            unit = currentStaff.group,
                            date = "${dt.dateLabel} (${dt.dayOfWeek})",
                            detail = "Imported note (${entry.leaveCode}): \"$noteClean\""
                        )
                    )
                }
            }
        }

        if (shiftUpdateCount == 0 && noteUpdateCount == 0 && otUpdateCount == 0) {
            _importPreview.value = null
            emitToast("Roster already matches all selected entries.")
            return
        }

        val summaryLog = createLogEntry(
            type = "IMPORT",
            date = "${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL} (${preview.fileName})",
            detail = "Confirmed ${selected.size} entries: $shiftUpdateCount shift(s), $noteUpdateCount note(s), $otUpdateCount OT"
        )

        lastUndoSnapshot = snap
        val nextSnap = snap.copy(
            comments = updatedComments,
            otEntries = updatedOt,
            mainRows = mainMutable,
            ccsTlRows = ccsMutable,
            changeLogs = (listOf(summaryLog) + newLogs + snap.changeLogs).take(500)
        )
        _importPreview.value = null
        persistSnapshot(nextSnap)
        val parts = buildList {
            if (shiftUpdateCount > 0) add("$shiftUpdateCount shift(s)")
            if (noteUpdateCount > 0) add("$noteUpdateCount note(s)")
            if (otUpdateCount > 0) add("$otUpdateCount OT")
        }.joinToString(", ")
        emitToast(
            "Updated $parts from ${preview.fileName}!",
            canUndo = true
        )
    }

    fun notifyMessage(msg: String) {
        emitToast(msg)
    }

    // --- Pinned Profile, Default Filter Memory & Local Notifications ---
    fun openProfileAlertsDialog() {
        _profileAlertsDialogOpen.value = true
    }

    fun closeProfileAlertsDialog() {
        _profileAlertsDialogOpen.value = false
    }

    fun pinMyProfile(staffRow: Int?) {
        viewModelScope.launch {
            prefsRepository.setPinnedStaffRow(staffRow)
            syncPrefsToCloud()
        }
        val staffName = staffRow?.let { r -> snapshot.value.allStaff.find { it.row == r }?.cleanName }
        emitToast(
            if (staffName != null) "Pinned $staffName as My Profile!"
            else "My Profile unpinned."
        )
    }

    fun toggleQuickPinProfile(staffRow: Int) {
        val currentPinned = userPrefs.value.pinnedStaffRow
        if (currentPinned == staffRow) {
            pinMyProfile(null)
        } else {
            pinMyProfile(staffRow)
        }
        _quickActionStaff.value = null
    }

    fun togglePinnedProfileFilter() {
        val pinnedRow = userPrefs.value.pinnedStaffRow ?: return
        _filters.update { cur ->
            val nextRow = if (cur.selectedStaffRow == pinnedRow) null else pinnedRow
            cur.copy(selectedStaffRow = nextRow, searchQuery = "")
        }
    }

    fun setRememberDefaultFilters(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setRememberDefaultFilters(enabled)
            syncPrefsToCloud()
        }
        emitToast(
            if (enabled) "Default launch filters enabled."
            else "Launch filter memory paused."
        )
    }

    fun saveCurrentFiltersAsDefault() {
        val cur = _filters.value
        viewModelScope.launch {
            prefsRepository.saveDefaultFilters(
                groupFilter = cur.groupFilter,
                shiftFilter = cur.shiftFilter,
                compactDaily = cur.isCompactDaily
            )
            prefsRepository.setRememberDefaultFilters(true)
            syncPrefsToCloud()
        }
        emitToast("Saved current filters as default launch view!")
    }

    fun resetDefaultFilters() {
        viewModelScope.launch {
            prefsRepository.saveDefaultFilters(
                groupFilter = "all",
                shiftFilter = "all",
                compactDaily = false
            )
            syncPrefsToCloud()
        }
        _filters.value = RosterFilterState()
        emitToast("Default launch filters cleared.")
    }

    fun setNotifyEssReminder(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setNotifyEssReminder(enabled)
        }
        emitToast(
            if (enabled) "10:30 AM ESS reminder scheduled!"
            else "10:30 AM ESS reminder turned off."
        )
    }

    fun setNotifyShiftOt(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setNotifyShiftOt(enabled)
        }
        val msg = when {
            !enabled -> "Personal Shift & OT alerts turned off."
            userPrefs.value.pinnedStaffRow == null -> "Enabled! Pin your staff profile above to schedule alerts."
            else -> "Personal Shift & OT alerts scheduled (${userPrefs.value.preAlertMinutes}m before)."
        }
        emitToast(msg)
    }

    fun setPreAlertMinutes(minutes: Int) {
        viewModelScope.launch {
            prefsRepository.setPreAlertMinutes(minutes)
        }
        emitToast("Pre-shift & OT lead time set to ${minutes}m.")
    }

    fun sendTestEssAlert() {
        val posted = RosterNotificationManager.postEssNotification(
            context = app,
            snapshot = snapshot.value,
            isTest = true
        )
        emitToast(
            if (posted) "Test ESS alert sent to notification shade!"
            else "Allow notification permission to send alerts."
        )
    }

    fun sendTestPersonalAlert() {
        val posted = RosterNotificationManager.sendTestPersonalNotification(
            context = app,
            snapshot = snapshot.value,
            prefs = userPrefs.value
        )
        emitToast(
            if (posted) "Test Shift / OT alert sent!"
            else "Pin your profile & allow notifications first."
        )
    }

    fun openAdminEssFromNotification() {
        val todayIdx = detectDec2026Index().takeIf { it in DefaultRosterData.DATES.indices }
        _adminState.update {
            val next = it.copy(waDateFilterIdx = todayIdx ?: it.waDateFilterIdx)
            refreshWaMessageInto(next)
        }
        _currentTab.value = AppTab.ADMIN
    }

    fun openPinnedProfileFromNotification(staffRow: Int) {
        _currentTab.value = AppTab.ROSTER
        _filters.update {
            it.copy(selectedStaffRow = staffRow, searchQuery = "")
        }
    }
}
