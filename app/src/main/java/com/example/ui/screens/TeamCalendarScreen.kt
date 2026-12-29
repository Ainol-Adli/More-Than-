package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DefaultRosterData
import com.example.data.OtEntry
import com.example.data.RosterComment
import com.example.data.RosterLogic
import com.example.data.RosterSnapshot
import com.example.data.StaffRow
import com.example.ui.components.CrmtdAccentBar
import com.example.ui.components.ShiftPill
import com.example.ui.components.StaffMonogramAvatar
import com.example.ui.theme.AgroBlack
import com.example.ui.theme.AgroGold
import com.example.ui.theme.AgroGoldBorder
import com.example.ui.theme.AgroGoldSoft
import com.example.ui.theme.AgroGreen
import com.example.ui.theme.AgroGreenBorder
import com.example.ui.theme.AgroGreenSoft
import com.example.ui.theme.AgroRed
import com.example.ui.theme.AgroRedDark
import com.example.ui.theme.AgroRedSoft
import com.example.ui.theme.DarkSlateSurface
import com.example.ui.theme.OtTeal
import com.example.ui.theme.OtTealBorder
import com.example.ui.theme.OtTealSoft
import com.example.ui.theme.OtTealText

private data class DayCalendarCellStats(
    val workingTotal: Int,
    val workingTlCount: Int,
    val otCount: Int
)

private data class TeamCalendarDayData(
    val dayIdx: Int,
    val workingAll: List<StaffRow>,
    val workingTls: List<StaffRow>,
    val workingAgents: List<StaffRow>,
    val offDayOtStaff: List<StaffRow>,
    val onLeaveStaff: List<StaffRow>,
    val offPhStaff: List<StaffRow>,
    val shiftGroups: List<Pair<String, List<StaffRow>>>,
    val floorManagers: List<Pair<String, String>>,
    val otCount: Int
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamCalendarScreen(
    snapshot: RosterSnapshot,
    selectedDayIdx: Int,
    todayDecIndex: Int,
    pinnedStaffRow: Int?,
    onSelectDay: (Int) -> Unit,
    onStepDay: (Int) -> Unit,
    onInspectDay: (StaffRow, Int) -> Unit,
    onOpenQuickActions: (StaffRow) -> Unit,
    onCopyDayDeployment: (Int) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var unitFilter by remember { mutableStateOf("ALL") } // ALL, TL, BANGI, HQ, CCS, BIZ, OT
    var shiftSubFilter by remember { mutableStateOf<String?>(null) }
    var showAwaySection by remember { mutableStateOf(false) }

    val dayIdx = selectedDayIdx.coerceIn(0, DefaultRosterData.DATES.lastIndex)
    val selectedDate = DefaultRosterData.DATES[dayIdx]

    val monthCellStats = remember(snapshot) {
        DefaultRosterData.DATES.indices.map { d ->
            var workTotal = 0
            var tlWork = 0
            var otCnt = 0
            snapshot.allStaff.forEach { st ->
                val sh = st.days.getOrElse(d) { "" }
                if (RosterLogic.isOnDutyShift(sh)) {
                    workTotal++
                    if (st.group == "TL") tlWork++
                }
                if (snapshot.otEntryFor(st.row, d) != null) otCnt++
            }
            DayCalendarCellStats(workingTotal = workTotal, workingTlCount = tlWork, otCount = otCnt)
        }
    }

    val dayData = remember(snapshot, dayIdx, unitFilter, shiftSubFilter) {
        buildTeamCalendarDayData(
            snapshot = snapshot,
            dayIdx = dayIdx,
            unitFilter = unitFilter,
            shiftSubFilter = shiftSubFilter
        )
    }

    val allWorkingCount = remember(snapshot, dayIdx) {
        snapshot.allStaff.count { RosterLogic.isOnDutyShift(it.days.getOrElse(dayIdx) { "" }) }
    }
    val allWorkingTlCount = remember(snapshot, dayIdx) {
        snapshot.allStaff.count { it.group == "TL" && RosterLogic.isOnDutyShift(it.days.getOrElse(dayIdx) { "" }) }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWideTwoPane = maxWidth >= 840.dp

        if (isWideTwoPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "header") {
                        TeamCalendarHeroHeader(
                            selectedDateLabel = "${selectedDate.dateLabel}-${DefaultRosterData.ROSTER_YEAR} (${selectedDate.dayOfWeek})",
                            todayDecIndex = todayDecIndex,
                            onJumpToday = {
                                if (todayDecIndex in DefaultRosterData.DATES.indices) {
                                    onSelectDay(todayDecIndex)
                                }
                            },
                            onCopyDay = { onCopyDayDeployment(dayIdx) }
                        )
                    }
                    item(key = "month_grid") {
                        MasterDecemberCalendarGrid(
                            selectedDayIdx = dayIdx,
                            todayDecIndex = todayDecIndex,
                            monthStats = monthCellStats,
                            onSelectDay = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectDay(it)
                            },
                            onStepDay = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onStepDay(it)
                            }
                        )
                    }
                    item(key = "day_summary") {
                        SelectedDayDeploymentSummaryCard(
                            dayIdx = dayIdx,
                            dayData = dayData,
                            allWorkingCount = allWorkingCount,
                            allWorkingTlCount = allWorkingTlCount,
                            activeShiftSubFilter = shiftSubFilter,
                            onToggleShiftSubFilter = { sh ->
                                shiftSubFilter = if (shiftSubFilter == sh) null else sh
                            }
                        )
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    teamDeploymentBoardItems(
                        snapshot = snapshot,
                        dayData = dayData,
                        unitFilter = unitFilter,
                        shiftSubFilter = shiftSubFilter,
                        pinnedStaffRow = pinnedStaffRow,
                        showAwaySection = showAwaySection,
                        onSelectUnitFilter = { unitFilter = it },
                        onClearShiftSubFilter = { shiftSubFilter = null },
                        onToggleShowAway = { showAwaySection = !showAwaySection },
                        onInspectStaffDay = { st -> onInspectDay(st, dayIdx) },
                        onLongPressStaff = onOpenQuickActions
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(key = "header") {
                    TeamCalendarHeroHeader(
                        selectedDateLabel = "${selectedDate.dateLabel}-${DefaultRosterData.ROSTER_YEAR} (${selectedDate.dayOfWeek})",
                        todayDecIndex = todayDecIndex,
                        onJumpToday = {
                            if (todayDecIndex in DefaultRosterData.DATES.indices) {
                                onSelectDay(todayDecIndex)
                            }
                        },
                        onCopyDay = { onCopyDayDeployment(dayIdx) }
                    )
                }
                item(key = "month_grid") {
                    MasterDecemberCalendarGrid(
                        selectedDayIdx = dayIdx,
                        todayDecIndex = todayDecIndex,
                        monthStats = monthCellStats,
                        onSelectDay = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectDay(it)
                        },
                        onStepDay = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStepDay(it)
                        }
                    )
                }
                item(key = "day_summary") {
                    SelectedDayDeploymentSummaryCard(
                        dayIdx = dayIdx,
                        dayData = dayData,
                        allWorkingCount = allWorkingCount,
                        allWorkingTlCount = allWorkingTlCount,
                        activeShiftSubFilter = shiftSubFilter,
                        onToggleShiftSubFilter = { sh ->
                            shiftSubFilter = if (shiftSubFilter == sh) null else sh
                        }
                    )
                }

                teamDeploymentBoardItems(
                    snapshot = snapshot,
                    dayData = dayData,
                    unitFilter = unitFilter,
                    shiftSubFilter = shiftSubFilter,
                    pinnedStaffRow = pinnedStaffRow,
                    showAwaySection = showAwaySection,
                    onSelectUnitFilter = { unitFilter = it },
                    onClearShiftSubFilter = { shiftSubFilter = null },
                    onToggleShowAway = { showAwaySection = !showAwaySection },
                    onInspectStaffDay = { st -> onInspectDay(st, dayIdx) },
                    onLongPressStaff = onOpenQuickActions
                )
            }
        }
    }
}

private fun LazyListScope.teamDeploymentBoardItems(
    snapshot: RosterSnapshot,
    dayData: TeamCalendarDayData,
    unitFilter: String,
    shiftSubFilter: String?,
    pinnedStaffRow: Int?,
    showAwaySection: Boolean,
    onSelectUnitFilter: (String) -> Unit,
    onClearShiftSubFilter: () -> Unit,
    onToggleShowAway: () -> Unit,
    onInspectStaffDay: (StaffRow) -> Unit,
    onLongPressStaff: (StaffRow) -> Unit
) {
    item(key = "unit_filter_strip") {
        UnitRoleFilterBar(
            snapshot = snapshot,
            dayIdx = dayData.dayIdx,
            activeUnitFilter = unitFilter,
            activeShiftSubFilter = shiftSubFilter,
            onSelectUnit = onSelectUnitFilter,
            onClearShiftSubFilter = onClearShiftSubFilter
        )
    }

    // Team Leaders Working on Selected Day
    if (dayData.workingTls.isNotEmpty()) {
        item(key = "tl_header") {
            SectionGroupBanner(
                title = "Team Leaders (TL) Working",
                count = dayData.workingTls.size,
                badgeText = "TL",
                badgeBg = AgroGoldSoft,
                badgeBorder = AgroGoldBorder,
                badgeFg = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
        items(
            items = dayData.workingTls,
            key = { "tl_${it.row}_${dayData.dayIdx}" }
        ) { tl ->
            val coord = DefaultRosterData.COL_LETTERS[dayData.dayIdx] + tl.row
            TeamDeploymentStaffRow(
                staff = tl,
                shiftCode = tl.days.getOrElse(dayData.dayIdx) { "" },
                comment = snapshot.comments[coord],
                otEntry = snapshot.otEntries[coord],
                isPinned = tl.row == pinnedStaffRow,
                onClick = { onInspectStaffDay(tl) },
                onLongClick = { onLongPressStaff(tl) }
            )
        }
    }

    // Working Agents & CCS Grouped by Shift
    if (dayData.shiftGroups.isNotEmpty()) {
        dayData.shiftGroups.forEach { (shiftCode, members) ->
            item(key = "shift_hdr_$shiftCode") {
                ShiftGroupBanner(shiftCode = shiftCode, count = members.size)
            }
            items(
                items = members,
                key = { "agent_${shiftCode}_${it.row}_${dayData.dayIdx}" }
            ) { staff ->
                val coord = DefaultRosterData.COL_LETTERS[dayData.dayIdx] + staff.row
                TeamDeploymentStaffRow(
                    staff = staff,
                    shiftCode = staff.days.getOrElse(dayData.dayIdx) { "" },
                    comment = snapshot.comments[coord],
                    otEntry = snapshot.otEntries[coord],
                    isPinned = staff.row == pinnedStaffRow,
                    onClick = { onInspectStaffDay(staff) },
                    onLongClick = { onLongPressStaff(staff) }
                )
            }
        }
    } else if (dayData.workingTls.isEmpty()) {
        item(key = "empty_working") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = "No matching working staff for the selected filter on this day.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }

    // Off-Day OT (staff on OFF/Leave/PH who still have OT logged)
    if (dayData.offDayOtStaff.isNotEmpty()) {
        item(key = "off_day_ot_header") {
            SectionGroupBanner(
                title = "Off-Shift Overtime (OT)",
                count = dayData.offDayOtStaff.size,
                badgeText = "OT",
                badgeBg = OtTealSoft,
                badgeBorder = OtTealBorder,
                badgeFg = OtTealText
            )
        }
        items(
            items = dayData.offDayOtStaff,
            key = { "off_ot_${it.row}_${dayData.dayIdx}" }
        ) { staff ->
            val coord = DefaultRosterData.COL_LETTERS[dayData.dayIdx] + staff.row
            TeamDeploymentStaffRow(
                staff = staff,
                shiftCode = staff.days.getOrElse(dayData.dayIdx) { "" },
                comment = snapshot.comments[coord],
                otEntry = snapshot.otEntries[coord],
                isPinned = staff.row == pinnedStaffRow,
                onClick = { onInspectStaffDay(staff) },
                onLongClick = { onLongPressStaff(staff) }
            )
        }
    }

    // Not Working Today (Leave + OFF / PH)
    val awayCount = dayData.onLeaveStaff.size + dayData.offPhStaff.size
    if (awayCount > 0) {
        item(key = "away_toggle") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("team_calendar_toggle_away_button")
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onToggleShowAway),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Not Working Today • ${dayData.onLeaveStaff.size} Leave, ${dayData.offPhStaff.size} OFF/PH",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = if (showAwaySection) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (showAwaySection) "Hide off and leave staff" else "Show off and leave staff"
                    )
                }
            }
        }

        if (showAwaySection) {
            items(
                items = dayData.onLeaveStaff + dayData.offPhStaff,
                key = { "away_${it.row}_${dayData.dayIdx}" }
            ) { staff ->
                val coord = DefaultRosterData.COL_LETTERS[dayData.dayIdx] + staff.row
                TeamDeploymentStaffRow(
                    staff = staff,
                    shiftCode = staff.days.getOrElse(dayData.dayIdx) { "" },
                    comment = snapshot.comments[coord],
                    otEntry = snapshot.otEntries[coord],
                    isPinned = staff.row == pinnedStaffRow,
                    onClick = { onInspectStaffDay(staff) },
                    onLongClick = { onLongPressStaff(staff) }
                )
            }
        }
    }
}

@Composable
private fun TeamCalendarHeroHeader(
    selectedDateLabel: String,
    todayDecIndex: Int,
    onJumpToday: () -> Unit,
    onCopyDay: () -> Unit
) {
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
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF281518), DarkSlateSurface, Color(0xFF141418))
                        )
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "${DefaultRosterData.ROSTER_MONTH_LABEL} Team Calendar",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Whole Staff Working per Day • Agents, CCS & TL",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onCopyDay,
                        colors = ButtonDefaults.buttonColors(containerColor = AgroGreen),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("team_calendar_copy_day_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Copy $selectedDateLabel", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    if (todayDecIndex in DefaultRosterData.DATES.indices) {
                        Button(
                            onClick = onJumpToday,
                            colors = ButtonDefaults.buttonColors(containerColor = AgroBlack),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("team_calendar_today_button")
                        ) {
                            Icon(Icons.Default.Today, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Today", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MasterDecemberCalendarGrid(
    selectedDayIdx: Int,
    todayDecIndex: Int,
    monthStats: List<DayCalendarCellStats>,
    onSelectDay: (Int) -> Unit,
    onStepDay: (Int) -> Unit
) {
    val selectedDt = DefaultRosterData.DATES[selectedDayIdx]
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onStepDay(-1) },
                    modifier = Modifier.testTag("team_calendar_prev_day_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Day")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${selectedDt.dateLabel}-${DefaultRosterData.ROSTER_YEAR} (${selectedDt.dayOfWeek})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap any date to inspect Agent + TL deployment",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { onStepDay(1) },
                    modifier = Modifier.testTag("team_calendar_next_day_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Day")
                }
            }

            // Weekday Header (Mon..Sun)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                DefaultRosterData.CALENDAR_WEEKDAYS.forEachIndexed { colIdx, dayName ->
                    val isWeekend = colIdx >= 5
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isWeekend) AgroRed else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 5 Weeks of January 2027
            DefaultRosterData.CALENDAR_WEEKS.forEach { weekIndices ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    weekIndices.forEach { dIdx ->
                        if (dIdx == null) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            val dt = DefaultRosterData.DATES[dIdx]
                            val stats = monthStats.getOrElse(dIdx) { DayCalendarCellStats(0, 0, 0) }
                            val isSelected = dIdx == selectedDayIdx
                            val isToday = dIdx == todayDecIndex
                            val isWeekend = dt.dayOfWeek == "Sat" || dt.dayOfWeek == "Sun"
                            val hasEvent = dt.event.isNotEmpty()

                            val bgColor = when {
                                isSelected -> AgroRedSoft
                                isToday -> AgroGreenSoft.copy(alpha = 0.45f)
                                isWeekend -> Color(0xFF1F181C)
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            val borderColor = when {
                                isSelected -> AgroRed
                                isToday -> AgroGreen
                                isWeekend -> Color(0xFF3E2D33)
                                else -> MaterialTheme.colorScheme.outline
                            }
                            val borderStrokeDp = if (isSelected) 2f else if (isToday) 1.5f else 1f

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .testTag("team_calendar_day_${dIdx + 1}")
                                    .drawBehind {
                                        val r = 8.dp.toPx()
                                        val cr = CornerRadius(r, r)
                                        drawRoundRect(color = bgColor, cornerRadius = cr)
                                        drawRoundRect(
                                            color = borderColor,
                                            cornerRadius = cr,
                                            style = Stroke(width = borderStrokeDp.dp.toPx())
                                        )
                                    }
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onSelectDay(dIdx) }
                                    .padding(horizontal = 3.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "${dIdx + 1}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.Bold
                                        ),
                                        color = when {
                                            isSelected -> AgroRedDark
                                            isToday -> Color(0xFF9DE6A1)
                                            isWeekend -> Color(0xFFE09BA0)
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (hasEvent) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(AgroGold)
                                        )
                                    }
                                    if (stats.otCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.dp)
                                                .clip(CircleShape)
                                                .background(OtTeal)
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (isSelected) AgroRed else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "${stats.workingTotal}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }

                                Text(
                                    text = "TL:${stats.workingTlCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                    color = if (stats.workingTlCount > 0) AgroGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Mini Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDotItem(color = MaterialTheme.colorScheme.onSurface, text = "Number = Total Working (Agent+TL)")
                LegendDotItem(color = OtTeal, text = "OT")
                LegendDotItem(color = AgroGold, text = "Event/PH")
            }
        }
    }
}

@Composable
private fun LegendDotItem(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedDayDeploymentSummaryCard(
    dayIdx: Int,
    dayData: TeamCalendarDayData,
    allWorkingCount: Int,
    allWorkingTlCount: Int,
    activeShiftSubFilter: String?,
    onToggleShiftSubFilter: (String) -> Unit
) {
    val dt = DefaultRosterData.DATES[dayIdx]
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${dt.dateLabel}-${DefaultRosterData.ROSTER_YEAR} (${dt.dayOfWeek})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$allWorkingCount working total (${allWorkingCount - allWorkingTlCount} Agents/CCS • $allWorkingTlCount TL) • ${dayData.otCount} OT",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (dt.event.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AgroGoldSoft,
                        border = BorderStroke(1.dp, AgroGoldBorder)
                    ) {
                        Text(
                            text = dt.event,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (dayData.floorManagers.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dayData.floorManagers.forEach { (slot, person) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = AgroGreenSoft,
                            border = BorderStroke(1.dp, AgroGreenBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.SupervisorAccount,
                                    contentDescription = null,
                                    tint = AgroGreen,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "$slot: $person",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // Interactive Shift Breakdown Pills for this day (tap to focus a shift time)
            val allWorkingAgents = dayData.workingAll.filter { it.group != "TL" }
            val shiftCounts = remember(allWorkingAgents) {
                RosterLogic.sortShiftKeys(allWorkingAgents.map { it.days.getOrElse(dayIdx) { "" }.trim() }.toSet())
                    .map { sh -> sh to allWorkingAgents.count { it.days.getOrElse(dayIdx) { "" }.trim() == sh } }
            }
            if (shiftCounts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Shift Breakdown (tap to filter):",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        shiftCounts.forEach { (sh, cnt) ->
                            val selected = activeShiftSubFilter == sh
                            val pal = RosterLogic.getShiftPalette(sh)
                            Surface(
                                modifier = Modifier
                                    .testTag("team_calendar_shift_chip_${sh.lowercase()}")
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onToggleShiftSubFilter(sh) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) pal.bg else MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else pal.border
                                )
                            ) {
                                Text(
                                    text = "$sh: $cnt",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) pal.text else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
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
private fun UnitRoleFilterBar(
    snapshot: RosterSnapshot,
    dayIdx: Int,
    activeUnitFilter: String,
    activeShiftSubFilter: String?,
    onSelectUnit: (String) -> Unit,
    onClearShiftSubFilter: () -> Unit
) {
    val chips = remember(snapshot, dayIdx) {
        val working = snapshot.allStaff.filter { RosterLogic.isOnDutyShift(it.days.getOrElse(dayIdx) { "" }) }
        listOf(
            "ALL" to "All Working (${working.size})",
            "TL" to "TL (${working.count { it.group == "TL" }})",
            "BANGI" to "Bangi (${working.count { it.group.startsWith("BANGI") }})",
            "HQ" to "HQ (${working.count { it.group.startsWith("HQ") }})",
            "CCS" to "CCS (${working.count { it.group.startsWith("CCS") }})",
            "BIZ" to "Biz (${working.count { it.group.contains("BIZ") }})",
            "OT" to "OT (${snapshot.allStaff.count { snapshot.otEntryFor(it.row, dayIdx) != null }})"
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (activeShiftSubFilter != null) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onClearShiftSubFilter),
                shape = RoundedCornerShape(999.dp),
                color = AgroRedSoft,
                border = BorderStroke(1.dp, AgroRed)
            ) {
                Text(
                    text = "Shift: $activeShiftSubFilter ×",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = AgroRedDark,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }
        chips.forEach { (key, label) ->
            val selected = activeUnitFilter == key
            Surface(
                modifier = Modifier
                    .testTag("team_calendar_unit_${key.lowercase()}")
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSelectUnit(key) },
                shape = RoundedCornerShape(999.dp),
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun SectionGroupBanner(
    title: String,
    count: Int,
    badgeText: String,
    badgeBg: Color,
    badgeBorder: Color,
    badgeFg: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = badgeBg,
            border = BorderStroke(1.dp, badgeBorder)
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = badgeFg,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
            )
        }
        Text(
            text = "$title ($count)",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ShiftGroupBanner(
    shiftCode: String,
    count: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ShiftPill(
            code = shiftCode,
            modifier = Modifier.width(56.dp)
        )
        Text(
            text = "$shiftCode Shift • $count working",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TeamDeploymentStaffRow(
    staff: StaffRow,
    shiftCode: String,
    comment: RosterComment?,
    otEntry: OtEntry?,
    isPinned: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("team_calendar_staff_row_${staff.row}")
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            ),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isPinned) 1.5.dp else 1.dp,
            color = if (isPinned) AgroGoldBorder else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StaffMonogramAvatar(staff = staff, size = 34.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                        if (isPinned) {
                            Icon(
                                Icons.Default.PushPin,
                                contentDescription = "My Profile",
                                tint = AgroGold,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (staff.group == "TL") AgroGoldSoft else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (staff.group == "TL") AgroGoldBorder else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Text(
                                text = staff.group,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (staff.group == "TL") MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (otEntry != null) {
                        Text(
                            text = "OT: ${otEntry.timeRange} (${RosterLogic.formatOtHours(otEntry.hours)})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = OtTeal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (comment != null) {
                        Text(
                            text = "Note: ${comment.text}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            ShiftPill(
                code = shiftCode,
                hasComment = comment != null,
                hasOt = otEntry != null,
                modifier = Modifier.width(62.dp)
            )
        }
    }
}

private fun buildTeamCalendarDayData(
    snapshot: RosterSnapshot,
    dayIdx: Int,
    unitFilter: String,
    shiftSubFilter: String?
): TeamCalendarDayData {
    fun matchesUnit(st: StaffRow): Boolean {
        return when (unitFilter) {
            "ALL" -> true
            "TL" -> st.group == "TL"
            "BANGI" -> st.group.startsWith("BANGI")
            "HQ" -> st.group.startsWith("HQ")
            "CCS" -> st.group.startsWith("CCS")
            "BIZ" -> st.group.contains("BIZ")
            "OT" -> snapshot.otEntryFor(st.row, dayIdx) != null
            else -> true
        }
    }

    val workingAllRaw = snapshot.allStaff.filter { RosterLogic.isOnDutyShift(it.days.getOrElse(dayIdx) { "" }) }
    val workingFiltered = workingAllRaw.filter { st ->
        matchesUnit(st) && (shiftSubFilter == null || st.days.getOrElse(dayIdx) { "" }.trim() == shiftSubFilter)
    }

    val workingTls = workingFiltered.filter { it.group == "TL" }
    val workingAgents = workingFiltered.filter { it.group != "TL" }

    val shiftGroups = RosterLogic.sortShiftKeys(
        workingAgents.map { it.days.getOrElse(dayIdx) { "" }.trim() }.toSet()
    ).map { sh ->
        sh to workingAgents.filter { it.days.getOrElse(dayIdx) { "" }.trim() == sh }
    }

    val awayAll = snapshot.allStaff.filter { st ->
        !RosterLogic.isOnDutyShift(st.days.getOrElse(dayIdx) { "" }) && matchesUnit(st)
    }
    val offDayOtStaff = awayAll.filter { snapshot.otEntryFor(it.row, dayIdx) != null }
    val onLeaveStaff = awayAll.filter { RosterLogic.isLeaveCode(it.days.getOrElse(dayIdx) { "" }) }
    val offPhStaff = awayAll.filterNot { RosterLogic.isLeaveCode(it.days.getOrElse(dayIdx) { "" }) }

    val floorManagers = snapshot.floorManagerRows.mapNotNull { fm ->
        val person = fm.days.getOrElse(dayIdx) { "" }.trim()
        if (person.isNotEmpty()) {
            fm.label.replace("Floor Manager ", "") to person
        } else null
    }

    val otCount = snapshot.allStaff.count { snapshot.otEntryFor(it.row, dayIdx) != null }

    return TeamCalendarDayData(
        dayIdx = dayIdx,
        workingAll = workingAllRaw,
        workingTls = workingTls,
        workingAgents = workingAgents,
        offDayOtStaff = offDayOtStaff,
        onLeaveStaff = onLeaveStaff,
        offPhStaff = offPhStaff,
        shiftGroups = shiftGroups,
        floorManagers = floorManagers,
        otCount = otCount
    )
}
