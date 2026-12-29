package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarViewMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DefaultRosterData
import com.example.data.OtEntry
import com.example.data.RosterComment
import com.example.data.RosterLogic
import com.example.data.RosterSnapshot
import com.example.data.StaffRow
import com.example.data.UserPreferences
import kotlinx.coroutines.launch
import com.example.ui.RosterFilterState
import com.example.ui.components.AgroCalendarDatePickerField
import com.example.ui.components.AgroDropdownSelector
import com.example.ui.components.AgroLogoMark
import com.example.ui.components.CrmtdAccentBar
import com.example.ui.components.DayVisualHighlight
import com.example.ui.components.DropdownOption
import com.example.ui.components.KpiSummarySection
import com.example.ui.components.QuickFilterChipsRow
import com.example.ui.components.ShiftPill
import com.example.ui.components.StaffCalendarCard
import com.example.ui.components.StaffMonogramAvatar
import com.example.ui.theme.AgroBlack
import com.example.ui.theme.AgroGold
import com.example.ui.theme.AgroGoldBorder
import com.example.ui.theme.AgroGoldSoft
import com.example.ui.theme.AgroGreen
import com.example.ui.theme.AgroGreenBorder
import com.example.ui.theme.AgroGreenSoft
import com.example.ui.theme.AgroRed
import com.example.ui.theme.DarkSlateSurface
import com.example.ui.theme.OtTeal
import com.example.ui.theme.OtTealBorder
import com.example.ui.theme.OtTealSoft
import com.example.ui.theme.OtTealText
import kotlinx.coroutines.flow.StateFlow

private val ALL_NONE_HIGHLIGHTS: List<DayVisualHighlight> = List(31) { DayVisualHighlight.NONE }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RosterScreen(
    snapshot: RosterSnapshot,
    filteredStaff: List<StaffRow>,
    filters: RosterFilterState,
    clockTextFlow: StateFlow<String>,
    todayDecIndex: Int,
    userPrefs: UserPreferences = UserPreferences(),
    onSearchChange: (String) -> Unit,
    onSelectStaffFilter: (Int?) -> Unit,
    onSelectGroupFilter: (String) -> Unit,
    onSelectShiftFilter: (String) -> Unit,
    onQuickChipClick: (String) -> Unit,
    onSelectDateFilter: (Int?) -> Unit,
    onToggleCompactDaily: () -> Unit,
    onStepDailyDate: (Int) -> Unit,
    onResetFilters: () -> Unit,
    onOpenReport: () -> Unit,
    onOpenExport: () -> Unit,
    onInspectDay: (StaffRow, Int) -> Unit,
    onOpenQuickActions: (StaffRow) -> Unit,
    onCopyOtTracker: () -> Unit = {},
    onOpenProfileAlerts: () -> Unit = {},
    onTogglePinnedProfileFilter: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var filtersExpanded by remember { mutableStateOf(true) }
    var resetRotationCount by remember { mutableIntStateOf(0) }
    val resetSpin by animateFloatAsState(
        targetValue = resetRotationCount * 360f,
        animationSpec = spring(stiffness = 260f, dampingRatio = 0.65f),
        label = "resetSpin"
    )

    val staffOptions = remember(snapshot) {
        buildList {
            add(DropdownOption<Int?>(null, "Choose Staff: All (${snapshot.allStaff.size})"))
            snapshot.staffSections.forEach { (sectionLabel, items) ->
                add(DropdownOption<Int?>(null, sectionLabel, isHeader = true))
                items.forEach { item ->
                    val idSuffix = item.staffId.takeIf { it.isNotEmpty() }?.let { " ($it)" }.orEmpty()
                    add(DropdownOption<Int?>(item.row, "${item.reportName}$idSuffix"))
                }
            }
        }
    }

    val selectedStaffLabel = remember(filters.selectedStaffRow, snapshot) {
        if (filters.selectedStaffRow == null) {
            "Choose Staff: All (${snapshot.allStaff.size})"
        } else {
            snapshot.allStaff.find { it.row == filters.selectedStaffRow }?.let {
                val idSuffix = it.staffId.takeIf { id -> id.isNotEmpty() }?.let { id -> " ($id)" }.orEmpty()
                "${it.reportName}$idSuffix"
            } ?: "Choose Staff: All (${snapshot.allStaff.size})"
        }
    }

    val groupOptions = remember {
        listOf(
            DropdownOption("all", "All Locations / Units"),
            DropdownOption("BANGI", "Bangi"),
            DropdownOption("HQ", "HQ (Tingkat 16)"),
            DropdownOption("CCS", "CCS"),
            DropdownOption("TL", "Team Leader"),
            DropdownOption("BIZ", "Agronetbiz Hotline")
        )
    }

    val shiftOptions = remember {
        listOf(
            DropdownOption("all", "All Shifts & Status"),
            DropdownOption("WORKING", "All Shifts (Exclude Leave & OFF)"),
            DropdownOption("7AM", "7AM Shift"),
            DropdownOption("8AM", "8AM Shift"),
            DropdownOption("9AM", "9AM Shift"),
            DropdownOption("10AM", "10AM Shift"),
            DropdownOption("11AM", "11AM Shift"),
            DropdownOption("Biz", "Biz (Agronetbiz)"),
            DropdownOption("LEAVE", "On Leave (AL/EL/MG/RL/URL/BL/ML/CL/HL/MSR/MC)"),
            DropdownOption("OFF", "Off Day (OFF)"),
            DropdownOption("PH", "Public Holiday (PH)"),
            DropdownOption("OT", "Overtime (OT)")
        )
    }

    val hasActiveFilters = filters.searchQuery.isNotBlank() ||
        filters.selectedStaffRow != null ||
        filters.groupFilter != "all" ||
        filters.shiftFilter != "all" ||
        filters.dateIndex != null

    val activeDayIdx = (filters.dateIndex
        ?: todayDecIndex.takeIf { it in DefaultRosterData.DATES.indices }
        ?: 0).coerceIn(0, DefaultRosterData.DATES.lastIndex)

    val dayHeadcounts = remember(snapshot, activeDayIdx) {
        val codes = listOf("7AM", "8AM", "9AM", "10AM", "11AM", "Biz", "LEAVE", "PH", "OFF", "OT")
        codes.mapNotNull { code ->
            val cnt = snapshot.allStaff.count { staff ->
                if (code == "OT") {
                    snapshot.otEntryFor(staff.row, activeDayIdx) != null
                } else {
                    val v = staff.days.getOrElse(activeDayIdx) { "" }.trim()
                    if (code == "LEAVE") RosterLogic.isLeaveCode(v) else v == code
                }
            }
            if (cnt > 0) code to cnt else null
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 1020.dp -> 3
            maxWidth >= 660.dp -> 2
            else -> 1
        }
        val chunkedStaff = remember(filteredStaff, columns) {
            filteredStaff.chunked(columns)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Header Card
            item(key = "hero_header", contentType = "hero") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column {
                        CrmtdAccentBar(height = 4.dp)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .drawBehind {
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0xFF281518),
                                                DarkSlateSurface,
                                                Color(0xFF141418)
                                            )
                                        )
                                    )
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(
                                                AgroRed.copy(alpha = 0.16f),
                                                Color.Transparent
                                            ),
                                            center = Offset(size.width * 0.18f, size.height * 0.25f),
                                            radius = size.maxDimension * 0.55f
                                        ),
                                        radius = size.maxDimension * 0.55f,
                                        center = Offset(size.width * 0.18f, size.height * 0.25f)
                                    )
                                }
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AgroLogoMark()
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "${DefaultRosterData.ROSTER_MONTH_LABEL} Contact Centre Shift Roster",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "AGROBANK • Sentiasa di Sisi Anda • designed by Ainol Adli",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LiveClockHeroBadge(clockTextFlow = clockTextFlow)

                                val alertsActive = userPrefs.notifyEssReminder || userPrefs.notifyShiftOt
                                val pinnedName = userPrefs.pinnedStaffRow?.let { r ->
                                    snapshot.allStaff.find { it.row == r }?.cleanName?.substringBefore(" ")
                                }
                                Surface(
                                    modifier = Modifier
                                        .testTag("open_profile_alerts_button")
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenProfileAlerts()
                                        },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (alertsActive || pinnedName != null) AgroGoldSoft else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (alertsActive || pinnedName != null) AgroGoldBorder else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (alertsActive) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                                            contentDescription = "Profile and Notification Settings",
                                            tint = if (alertsActive || pinnedName != null) AgroGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = when {
                                                pinnedName != null && alertsActive -> "$pinnedName • Alerts On"
                                                pinnedName != null -> "$pinnedName • Pin & Alerts"
                                                alertsActive -> "Alerts On"
                                                else -> "Pin & Alerts"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (alertsActive || pinnedName != null) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Filter & Action Toolbar Card
            item(key = "filter_toolbar", contentType = "filters") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Top bar: Search + collapse toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = filters.searchQuery,
                                onValueChange = onSearchChange,
                                placeholder = { Text("Search name, full name, or Staff ID...", maxLines = 1) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Search,
                                        contentDescription = "Search",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                trailingIcon = {
                                    if (filters.searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { onSearchChange("") },
                                            modifier = Modifier.testTag("clear_search_button")
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("roster_search_input")
                            )

                            Surface(
                                modifier = Modifier
                                    .testTag("toggle_filters_button")
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { filtersExpanded = !filtersExpanded },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Tune,
                                        contentDescription = "Toggle Filters",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Icon(
                                        if (filtersExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = filtersExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AgroDropdownSelector(
                                    label = "Staff",
                                    selectedText = selectedStaffLabel,
                                    options = staffOptions,
                                    onSelect = onSelectStaffFilter,
                                    testTag = "roster_staff_dropdown"
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AgroDropdownSelector(
                                        label = "Location / Unit",
                                        selectedText = groupOptions.find { it.value == filters.groupFilter }?.label
                                            ?: "All Locations / Units",
                                        options = groupOptions,
                                        onSelect = onSelectGroupFilter,
                                        testTag = "roster_group_dropdown",
                                        modifier = Modifier.weight(1f)
                                    )
                                    AgroDropdownSelector(
                                        label = "Shift / Status",
                                        selectedText = shiftOptions.find { it.value == filters.shiftFilter }?.label
                                            ?: "All Shifts & Status",
                                        options = shiftOptions,
                                        onSelect = onSelectShiftFilter,
                                        testTag = "roster_shift_dropdown",
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                AgroCalendarDatePickerField(
                                    label = "Highlight Date",
                                    selectedDateIndex = filters.dateIndex,
                                    todayDecIndex = todayDecIndex,
                                    onSelectDate = onSelectDateFilter,
                                    testTag = "roster_date_dropdown",
                                    clearLabel = "Highlight Date: None",
                                    dialogTitle = "Highlight Roster Date"
                                )
                            }
                        }

                        // Action Buttons Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onOpenReport,
                                colors = ButtonDefaults.buttonColors(containerColor = AgroBlack),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_text_report_button")
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Report", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = onOpenExport,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_export_image_button")
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Export", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = {
                                    resetRotationCount++
                                    onResetFilters()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = AgroBlack),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("reset_filters_button")
                            ) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .rotate(resetSpin)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text("Reset", maxLines = 1)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        QuickFilterChipsRow(
                            activeShift = filters.shiftFilter,
                            onChipClick = onQuickChipClick
                        )

                        // Interactive Daily Headcount Strip
                        val activeDt = DefaultRosterData.DATES[activeDayIdx]
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "Headcount (${activeDt.dateLabel} ${activeDt.dayOfWeek}) — tap to filter:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                dayHeadcounts.forEach { (code, cnt) ->
                                    val isSelected = filters.shiftFilter == code
                                    val (chipBg, chipText, chipBorder) = if (code == "OT") {
                                        Triple(OtTealSoft, OtTealText, OtTealBorder)
                                    } else {
                                        val pal = RosterLogic.getShiftPalette(if (code == "LEAVE") "AL" else code)
                                        Triple(pal.bg, pal.text, pal.border)
                                    }
                                    val lbl = if (code == "LEAVE") "Leave" else code
                                    Surface(
                                        modifier = Modifier
                                            .testTag("headcount_chip_${code.lowercase()}")
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onQuickChipClick(code)
                                            },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) chipBg else MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else chipBorder
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = lbl,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isSelected) chipText else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = cnt.toString(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) chipText else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (!hasActiveFilters) {
                                    "All (${filteredStaff.size} staff)"
                                } else {
                                    "Matched: ${filteredStaff.size} staff"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                modifier = Modifier
                                    .testTag("toggle_view_mode_button")
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleCompactDaily()
                                    },
                                shape = RoundedCornerShape(999.dp),
                                color = if (filters.isCompactDaily) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (filters.isCompactDaily) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (filters.isCompactDaily) Icons.Default.CalendarViewMonth else Icons.Default.ViewAgenda,
                                        contentDescription = null,
                                        tint = if (filters.isCompactDaily) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (filters.isCompactDaily) "Calendar Grid" else "Daily List",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (filters.isCompactDaily) Color.White else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        if (filters.isCompactDaily) {
                            val scrollerDt = DefaultRosterData.DATES[activeDayIdx]
                            val ev = if (scrollerDt.event.isNotEmpty()) " • ${scrollerDt.event}" else ""
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStepDailyDate(-1)
                                        },
                                        modifier = Modifier.testTag("daily_prev_date_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Day")
                                    }
                                    Text(
                                        text = "${scrollerDt.dateLabel} (${scrollerDt.dayOfWeek})$ev",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onStepDailyDate(1)
                                        },
                                        modifier = Modifier.testTag("daily_next_date_button")
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Day")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Pinned My Profile Bar
            val pinnedStaff = userPrefs.pinnedStaffRow?.let { r ->
                snapshot.allStaff.find { it.row == r }
            }
            if (pinnedStaff != null) {
                item(key = "pinned_profile_bar", contentType = "pinned_bar") {
                    val refDayIdx = activeDayIdx
                    val refDt = DefaultRosterData.DATES[refDayIdx]
                    val refShift = pinnedStaff.days.getOrElse(refDayIdx) { "" }
                    val refOt = snapshot.otEntryFor(pinnedStaff.row, refDayIdx)
                    val isFilteredToMe = filters.selectedStaffRow == pinnedStaff.row
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, AgroGoldBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onInspectDay(pinnedStaff, refDayIdx) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StaffMonogramAvatar(staff = pinnedStaff, size = 34.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.PushPin,
                                            contentDescription = null,
                                            tint = AgroGold,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "My Profile: ${pinnedStaff.cleanName}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${refDt.dateLabel.substringBefore("-")} ${DefaultRosterData.ROSTER_MONTH_SHORT}:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        ShiftPill(
                                            code = refShift,
                                            hasOt = refOt != null,
                                            modifier = Modifier.width(50.dp)
                                        )
                                        if (refOt != null) {
                                            Text(
                                                text = "OT ${refOt.timeRange}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = OtTeal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .testTag("pinned_profile_filter_chip")
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onTogglePinnedProfileFilter()
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isFilteredToMe) MaterialTheme.colorScheme.primary else AgroGoldSoft,
                                border = BorderStroke(1.dp, if (isFilteredToMe) MaterialTheme.colorScheme.primary else AgroGoldBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isFilteredToMe) "Show All" else "My Card",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (isFilteredToMe) Color.White else MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Staff Cards or Empty State
            if (filteredStaff.isEmpty()) {
                item(key = "empty_state", contentType = "empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No matching staff found.",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Try clearing the search or switching shift/unit filters.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else if (filters.isCompactDaily) {
                items(
                    items = filteredStaff,
                    key = { "daily_${it.row}" },
                    contentType = { "compact_daily_row" }
                ) { staff ->
                    val shiftVal = staff.days.getOrElse(activeDayIdx) { "" }
                    val coord = DefaultRosterData.COL_LETTERS[activeDayIdx] + staff.row
                    val comment = snapshot.comments[coord]
                    val otEntry = snapshot.otEntries[coord]
                    CompactDailyStaffRow(
                        staff = staff,
                        shiftCode = shiftVal,
                        comment = comment,
                        otEntry = otEntry,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onInspectDay(staff, activeDayIdx)
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onOpenQuickActions(staff)
                        },
                        modifier = Modifier.animateItem()
                    )
                }
            } else {
                items(
                    items = chunkedStaff,
                    key = { rowList -> rowList.joinToString("-") { it.row.toString() } },
                    contentType = { "staff_card_row" }
                ) { rowGroup ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowGroup.forEach { staff ->
                            val dayHighlights = remember(staff, snapshot.otEntries, filters.shiftFilter, filters.dateIndex) {
                                if (filters.shiftFilter == "all" && filters.dateIndex == null) {
                                    ALL_NONE_HIGHLIGHTS
                                } else {
                                    List(31) { dIdx ->
                                        val dateMatches = filters.dateIndex == null || filters.dateIndex == dIdx
                                        val shift = staff.days.getOrElse(dIdx) { "" }
                                        when {
                                            filters.shiftFilter == "OT" -> {
                                                if (dateMatches && snapshot.otEntryFor(staff.row, dIdx) != null) {
                                                    DayVisualHighlight.MATCH
                                                } else {
                                                    DayVisualHighlight.DIM
                                                }
                                            }
                                            filters.shiftFilter != "all" -> {
                                                if (dateMatches && RosterLogic.matchesShiftFilter(shift, filters.shiftFilter)) {
                                                    DayVisualHighlight.MATCH
                                                } else {
                                                    DayVisualHighlight.DIM
                                                }
                                            }
                                            else -> {
                                                if (dateMatches) DayVisualHighlight.DATE else DayVisualHighlight.DIM
                                            }
                                        }
                                    }
                                }
                            }

                            val onCardDayClick = remember(staff, onInspectDay) {
                                { dIdx: Int -> onInspectDay(staff, dIdx) }
                            }
                            val onCardLongPress = remember(staff, onOpenQuickActions) {
                                { onOpenQuickActions(staff) }
                            }

                            StaffCalendarCard(
                                staff = staff,
                                comments = snapshot.comments,
                                otEntries = snapshot.otEntries,
                                floorManagerRows = snapshot.floorManagerRows,
                                dayHighlights = dayHighlights,
                                onDayClick = onCardDayClick,
                                onCardLongClick = onCardLongPress,
                                todayDecIndex = todayDecIndex,
                                isPinned = staff.row == userPrefs.pinnedStaffRow,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(columns - rowGroup.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Interactive KPI Summary Section
            item(key = "kpi_summary", contentType = "kpi") {
                KpiSummarySection(
                    snapshot = snapshot,
                    onFilterGroup = { groupKey ->
                        onSelectGroupFilter(groupKey)
                        scope.launch { listState.animateScrollToItem(0) }
                    },
                    onFilterAllOt = {
                        onSelectStaffFilter(null)
                        onSelectShiftFilter("OT")
                        scope.launch { listState.animateScrollToItem(0) }
                    },
                    onFilterStaffOt = { staffRow ->
                        onSelectStaffFilter(staffRow)
                        onSelectShiftFilter("OT")
                        scope.launch { listState.animateScrollToItem(0) }
                    },
                    onCopyOtTracker = onCopyOtTracker
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactDailyStaffRow(
    staff: StaffRow,
    shiftCode: String,
    comment: RosterComment?,
    otEntry: OtEntry?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("compact_daily_row_${staff.row}")
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StaffMonogramAvatar(staff = staff, size = 34.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = staff.cleanName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = if (staff.staffId.isNotEmpty()) "${staff.staffId} • ${staff.group}" else staff.group,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (otEntry != null) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "OT: ${otEntry.timeRange} (${RosterLogic.formatOtHours(otEntry.hours)})",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = OtTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (comment != null) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "Note: ${comment.text}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            com.example.ui.components.ShiftPill(
                code = shiftCode,
                hasComment = comment != null,
                hasOt = otEntry != null,
                modifier = Modifier.width(64.dp)
            )
        }
    }
}

@Composable
private fun LiveClockHeroBadge(clockTextFlow: StateFlow<String>) {
    val clockText by clockTextFlow.collectAsStateWithLifecycle()
    HeroBadgePill(
        text = clockText,
        dotColor = AgroGreen,
        bgColor = AgroGreenSoft,
        borderColor = AgroGreenBorder,
        textColor = MaterialTheme.colorScheme.onSecondaryContainer
    )
}

@Composable
private fun HeroBadgePill(
    text: String,
    dotColor: Color,
    bgColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    textColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                maxLines = 1
            )
        }
    }
}
