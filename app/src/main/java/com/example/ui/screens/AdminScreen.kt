package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DefaultRosterData
import com.example.data.RosterLogic
import com.example.data.RosterSnapshot
import com.example.data.UnplannedStaffGroup
import com.example.domain.WaMessageMode
import com.example.ui.AdminUiState
import com.example.ui.components.AgroDropdownSelector
import com.example.ui.components.CrmtdAccentBar
import com.example.ui.components.DropdownOption
import com.example.ui.components.KpiSummarySection
import com.example.ui.components.ShiftPill
import com.example.ui.components.ShiftSwapDialog
import com.example.ui.components.StaffMonogramAvatar
import com.example.ui.theme.AgroBlack
import com.example.ui.theme.AgroGold
import com.example.ui.theme.AgroGreen
import com.example.ui.theme.AgroGreenBorder
import com.example.ui.theme.AgroGreenSoft
import com.example.ui.theme.AgroRed
import com.example.ui.theme.AgroRedDark
import com.example.ui.theme.AgroRedSoft
import com.example.ui.theme.OtTeal
import com.example.ui.theme.OtTealBorder
import com.example.ui.theme.OtTealSoft
import com.example.ui.theme.OtTealText
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ADMIN_DAY_NUMBER_LABELS: Array<String> = Array(DefaultRosterData.DATES.size) { idx ->
    (idx + 1).toString()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminScreen(
    snapshot: RosterSnapshot,
    adminState: AdminUiState,
    detectedUnplannedGroups: List<UnplannedStaffGroup>,
    todayDecIndex: Int,
    onUnlock: (String) -> Unit,
    onLock: () -> Unit,
    onToggleFmBox: () -> Unit,
    onFmDateChange: (Int) -> Unit,
    onApplyFm: (Int, String, String, String) -> Unit,
    onResetDefault: () -> Unit,
    onSelectStaff: (Int) -> Unit,
    onStepStaff: (Int) -> Unit,
    onSelectPaintShift: (String) -> Unit,
    onDayTapped: (Int) -> Unit,
    onApplyShift: (Int, String) -> Unit,
    onSwapShifts: (Int, Int, Int, Boolean) -> Unit,
    onSaveNote: (Int, String, String) -> Unit,
    onClearNote: (Int) -> Unit,
    onWaDateFilterChange: (Int?) -> Unit,
    onWaTypeFilterChange: (String) -> Unit,
    onWaTargetStaffChange: (Int?) -> Unit,
    onWaTlChange: (String) -> Unit,
    onWaModeChange: (WaMessageMode) -> Unit,
    onWaIncludeDetailsChange: (Boolean) -> Unit,
    onWaMessageChange: (String) -> Unit,
    onWaRegenerate: () -> Unit,
    onWaCopy: () -> Unit,
    onWaSend: () -> Unit,
    onLogFilterChange: (String) -> Unit,
    onCopyLog: () -> Unit,
    onSaveLog: () -> Unit,
    onClearLog: () -> Unit,
    isParsingTxt: Boolean = false,
    hasPendingImportPreview: Boolean = false,
    onUploadTxtClick: () -> Unit = {},
    onSaveOt: (Int, String, String, String) -> Unit = { _, _, _, _ -> },
    onClearOt: (Int) -> Unit = {},
    onCopyOtTracker: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    if (!adminState.isUnlocked) {
        AdminLockView(
            errorMessage = adminState.lockError,
            onUnlock = onUnlock,
            modifier = modifier
        )
        return
    }

    val haptic = LocalHapticFeedback.current
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClearLogConfirm by remember { mutableStateOf(false) }
    var showSwapDialog by remember { mutableStateOf(false) }

    val selectedStaff = remember(snapshot, adminState.selectedStaffRow) {
        snapshot.allStaff.find { it.row == adminState.selectedStaffRow } ?: snapshot.allStaff.first()
    }
    val selectedDayIdx = adminState.selectedDayIdx.coerceIn(0, 30)
    val currentShift = selectedStaff.days.getOrElse(selectedDayIdx) { "" }
    val coord = DefaultRosterData.COL_LETTERS[selectedDayIdx] + selectedStaff.row
    val existingComment = snapshot.comments[coord]
    val existingOt = snapshot.otEntries[coord]
    val staffTotalOtHours = remember(selectedStaff.row, snapshot.otEntries) {
        snapshot.totalOtHoursForStaff(selectedStaff.row)
    }

    var customShiftInput by remember(selectedStaff.row, selectedDayIdx, currentShift) {
        mutableStateOf(currentShift)
    }
    var noteInput by remember(selectedStaff.row, selectedDayIdx, existingComment?.text) {
        mutableStateOf(existingComment?.text.orEmpty())
    }
    var authorInput by remember(selectedStaff.row, selectedDayIdx, existingComment?.author) {
        mutableStateOf(existingComment?.author ?: RosterLogic.DEFAULT_AUTHOR)
    }
    var otTimeInput by remember(selectedStaff.row, selectedDayIdx, existingOt?.timeRange) {
        mutableStateOf(existingOt?.timeRange.orEmpty())
    }
    var otManualHoursInput by remember(selectedStaff.row, selectedDayIdx, existingOt?.hours) {
        mutableStateOf("")
    }

    val staffOptions = remember(snapshot) {
        buildList {
            snapshot.staffSections.forEach { (sectionLabel, items) ->
                add(DropdownOption(0, sectionLabel, isHeader = true))
                items.forEach { item ->
                    add(DropdownOption(item.row, "${item.reportName} [${item.group}]"))
                }
            }
        }
    }

    val saveStatusText = remember(snapshot.updatedAt) {
        if (snapshot.updatedAt > 0L) {
            val t = SimpleDateFormat("hh:mm:ss a", Locale.US).format(Date(snapshot.updatedAt))
            "Saved on Device ($t)"
        } else {
            "Using default roster"
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Roster to Default?") },
            text = {
                Text("This restores all shifts, notes, Floor Manager assignments, and logs back to original ${DefaultRosterData.ROSTER_MONTH_LABEL} data.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetDefault()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearLogConfirm) {
        AlertDialog(
            onDismissRequest = { showClearLogConfirm = false },
            title = { Text("Clear Change Log?") },
            text = { Text("All recorded shift, note, and backup log entries will be cleared.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearLogConfirm = false
                        onClearLog()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearLogConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showSwapDialog) {
        ShiftSwapDialog(
            snapshot = snapshot,
            initialStaffARow = selectedStaff.row,
            initialDayIdx = selectedDayIdx,
            todayDecIndex = todayDecIndex,
            onConfirmSwap = { dIdx, staffA, staffB, addNote ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSwapShifts(dIdx, staffA, staffB, addNote)
            },
            onDismiss = { showSwapDialog = false }
        )
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "admin_editor_card", contentType = "admin_editor") {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column {
                    CrmtdAccentBar(height = 4.dp)
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top Status & Lock Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = "Admin Shift Editor",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (snapshot.updatedAt > 0L) AgroGreenSoft else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, if (snapshot.updatedAt > 0L) AgroGreenBorder else MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = saveStatusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (snapshot.updatedAt > 0L) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onLock,
                                modifier = Modifier.testTag("admin_lock_button")
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Lock")
                            }
                        }

                        // Quick Admin Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onToggleFmBox,
                                colors = ButtonDefaults.buttonColors(containerColor = AgroBlack),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_toggle_fm_button")
                            ) {
                                Icon(Icons.Default.SupervisorAccount, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Floor Mgr", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { showSwapDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = AgroGreen),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_swap_shifts_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Swap", maxLines = 1)
                            }
                            Button(
                                onClick = { showResetConfirm = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB43237)),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_reset_default_button")
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset", maxLines = 1)
                            }
                        }

                        AnimatedVisibility(visible = adminState.fmExpanded) {
                            FloorManagerEditorBox(
                                fmDateIdx = adminState.fmDateIdx,
                                floorManagerRows = snapshot.floorManagerRows,
                                todayDecIndex = todayDecIndex,
                                onDateChange = onFmDateChange,
                                onApplyFm = onApplyFm
                            )
                        }

                        UnplannedLeaveImportPanel(
                            isParsing = isParsingTxt,
                            hasPendingPreview = hasPendingImportPreview,
                            onUploadTxtClick = onUploadTxtClick
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        // Staff Navigator Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { onStepStaff(-1) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("admin_prev_staff_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Staff")
                            }
                            AgroDropdownSelector(
                                label = "Editing Staff",
                                selectedText = "${selectedStaff.reportName} [${selectedStaff.group}]",
                                options = staffOptions,
                                onSelect = { row -> if (row > 0) onSelectStaff(row) },
                                testTag = "admin_staff_dropdown",
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = { onStepStaff(1) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                                modifier = Modifier.testTag("admin_next_staff_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Staff")
                            }
                        }

                        // Staff Summary Strip (swipe left/right to switch staff)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(selectedStaff.row) {
                                    var totalDrag = 0f
                                    detectHorizontalDragGestures(
                                        onDragStart = { totalDrag = 0f },
                                        onDragEnd = {
                                            if (totalDrag > 60f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onStepStaff(-1)
                                            } else if (totalDrag < -60f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onStepStaff(1)
                                            }
                                            totalDrag = 0f
                                        },
                                        onHorizontalDrag = { _, dragAmount ->
                                            totalDrag += dragAmount
                                        }
                                    )
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StaffMonogramAvatar(staff = selectedStaff, size = 34.dp)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${selectedStaff.reportName} (${selectedStaff.group})",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        val otSuffix = if (staffTotalOtHours > 0.0) {
                                            " • OT:${RosterLogic.formatOtHours(staffTotalOtHours)}"
                                        } else ""
                                        Text(
                                            text = "W:${selectedStaff.workDays}d • O:${selectedStaff.offDays}d • L:${selectedStaff.leaveDays}d$otSuffix",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (staffTotalOtHours > 0.0) OtTeal else MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(
                                        text = "Swipe strip left / right to switch staff",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Tap Mode Paint Bar
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "TAP MODE (PAINT OR EDIT DAY):",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val inspectActive = adminState.paintShift.isEmpty()
                                    Surface(
                                        modifier = Modifier
                                            .testTag("paint_mode_inspect")
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { onSelectPaintShift("") },
                                        shape = RoundedCornerShape(6.dp),
                                        color = AgroBlack,
                                        border = if (inspectActive) BorderStroke(2.dp, AgroRed) else null
                                    ) {
                                        Text(
                                            text = "Edit Day + Note",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelMedium,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }

                                    RosterLogic.ADMIN_QUICK_SHIFTS.forEach { code ->
                                        val isActive = adminState.paintShift == code
                                        val pal = RosterLogic.getShiftPalette(code)
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSelectPaintShift(code)
                                                },
                                            shape = RoundedCornerShape(6.dp),
                                            color = pal.bg,
                                            border = if (isActive) {
                                                BorderStroke(2.dp, AgroRed)
                                            } else {
                                                BorderStroke(1.dp, pal.border)
                                            }
                                        ) {
                                            Text(
                                                text = code,
                                                color = pal.text,
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Editable January 2027 Calendar Grid (Mon - Sun)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                DefaultRosterData.CALENDAR_WEEKDAYS.forEachIndexed { colIdx, dayName ->
                                    Text(
                                        text = dayName,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (colIdx >= 5) AgroRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            DefaultRosterData.CALENDAR_WEEKS.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    week.forEach { dIdx ->
                                        if (dIdx == null) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        } else {
                                            val dt = DefaultRosterData.DATES[dIdx]
                                            val isSelected = dIdx == selectedDayIdx
                                            val isToday = dIdx == todayDecIndex
                                            val isWeekend = dt.dayOfWeek == "Sat" || dt.dayOfWeek == "Sun"
                                            val hasEvent = dt.event.isNotEmpty()
                                            val shift = selectedStaff.days.getOrElse(dIdx) { "" }
                                            val cCoord = DefaultRosterData.COL_LETTERS[dIdx] + selectedStaff.row
                                            val hasComment = snapshot.comments.containsKey(cCoord)
                                            val hasOt = snapshot.otEntries.containsKey(cCoord)

                                            val cellBg = when {
                                                isSelected -> AgroRedSoft
                                                isToday -> AgroGreenSoft.copy(alpha = 0.42f)
                                                isWeekend -> Color(0xFF1F181C)
                                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                                            }
                                            val cellBorder = when {
                                                isSelected -> AgroRed
                                                isToday -> AgroGreen
                                                isWeekend -> Color(0xFF3E2D33)
                                                else -> MaterialTheme.colorScheme.outline
                                            }
                                            val numColor = when {
                                                isSelected -> AgroRedDark
                                                isToday -> Color(0xFF9DE6A1)
                                                isWeekend -> Color(0xFFE09BA0)
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            }

                                            Column(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("admin_day_cell_$dIdx")
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(cellBg)
                                                    .border(
                                                        width = if (isSelected) 2.dp else if (isToday) 1.5.dp else 1.dp,
                                                        color = cellBorder,
                                                        shape = RoundedCornerShape(7.dp)
                                                    )
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onDayTapped(dIdx)
                                                    }
                                                    .padding(horizontal = 2.dp, vertical = 5.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Text(
                                                        text = ADMIN_DAY_NUMBER_LABELS[dIdx],
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 10.sp,
                                                            fontWeight = if (isSelected || isToday) FontWeight.ExtraBold else FontWeight.Bold
                                                        ),
                                                        color = numColor,
                                                        maxLines = 1
                                                    )
                                                    if (hasEvent) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.dp)
                                                                .clip(CircleShape)
                                                                .background(AgroGold)
                                                        )
                                                    }
                                                }
                                                ShiftPill(
                                                    code = shift,
                                                    hasComment = hasComment,
                                                    hasOt = hasOt,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Selected Day + Note Editor
                        val dt = DefaultRosterData.DATES[selectedDayIdx]
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val ev = if (dt.event.isNotEmpty()) " [${dt.event}]" else ""
                                    Text(
                                        text = "${selectedStaff.cleanName} — ${dt.dateLabel} (${dt.dayOfWeek})$ev",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    ShiftPill(
                                        code = currentShift,
                                        hasComment = existingComment != null,
                                        hasOt = existingOt != null,
                                        modifier = Modifier.width(64.dp)
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    RosterLogic.ADMIN_QUICK_SHIFTS.forEach { code ->
                                        val pal = RosterLogic.getShiftPalette(code)
                                        val isCur = code == currentShift
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { onApplyShift(selectedDayIdx, code) },
                                            shape = RoundedCornerShape(6.dp),
                                            color = pal.bg,
                                            border = BorderStroke(if (isCur) 2.dp else 1.dp, if (isCur) AgroRed else pal.border)
                                        ) {
                                            Text(
                                                text = code,
                                                color = pal.text,
                                                style = MaterialTheme.typography.labelMedium,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = customShiftInput,
                                        onValueChange = { customShiftInput = it },
                                        label = { Text("Custom shift code") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_custom_shift_input")
                                    )
                                    Button(
                                        onClick = { onApplyShift(selectedDayIdx, customShiftInput) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.testTag("admin_apply_shift_button")
                                    ) {
                                        Text("Apply")
                                    }
                                }

                                OutlinedTextField(
                                    value = noteInput,
                                    onValueChange = { noteInput = it },
                                    label = { Text("Day Note / Comment (optional)") },
                                    singleLine = false,
                                    maxLines = 3,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_note_input")
                                )
                                OutlinedTextField(
                                    value = authorInput,
                                    onValueChange = { authorInput = it },
                                    label = { Text("Author") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_author_input")
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { onSaveNote(selectedDayIdx, noteInput, authorInput) },
                                        colors = ButtonDefaults.buttonColors(containerColor = AgroGreen),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_save_note_button")
                                    ) {
                                        Text("Save Note")
                                    }
                                    Button(
                                        onClick = {
                                            noteInput = ""
                                            onClearNote(selectedDayIdx)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB43237)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("admin_clear_note_button")
                                    ) {
                                        Text("Clear Note")
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                                // Overtime (OT) Editor for Selected Day
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = OtTealSoft.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, OtTealBorder)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val autoParsedHours = remember(otTimeInput) {
                                            RosterLogic.parseOtHours(otTimeInput)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "OVERTIME (OT) — ${dt.dateLabel}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = OtTealText
                                            )
                                            if (existingOt != null) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = OtTealBorder
                                                ) {
                                                    Text(
                                                        text = RosterLogic.formatOtHours(existingOt.hours),
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = otTimeInput,
                                                onValueChange = { otTimeInput = it },
                                                label = { Text("OT Time Slot (e.g. 5pm-7pm)") },
                                                singleLine = true,
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                                ),
                                                modifier = Modifier
                                                    .weight(1.45f)
                                                    .testTag("admin_ot_time_input")
                                            )
                                            OutlinedTextField(
                                                value = otManualHoursInput,
                                                onValueChange = { otManualHoursInput = it },
                                                label = {
                                                    Text(
                                                        if (autoParsedHours > 0.0) {
                                                            "Auto: ${RosterLogic.formatOtHours(autoParsedHours)}"
                                                        } else {
                                                            "Hours"
                                                        }
                                                    )
                                                },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                                ),
                                                modifier = Modifier
                                                    .weight(0.75f)
                                                    .testTag("admin_ot_hours_input")
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    onSaveOt(selectedDayIdx, otTimeInput, otManualHoursInput, authorInput)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = OtTealBorder),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("admin_save_ot_button")
                                            ) {
                                                Text("Save OT", color = Color.White)
                                            }
                                            Button(
                                                onClick = {
                                                    otTimeInput = ""
                                                    otManualHoursInput = ""
                                                    onClearOt(selectedDayIdx)
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB43237)),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("admin_clear_ot_button")
                                            ) {
                                                Text("Clear OT")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // WhatsApp Formal Reminder
                        WhatsAppReminderPanel(
                            adminState = adminState,
                            detectedGroups = detectedUnplannedGroups,
                            todayDecIndex = todayDecIndex,
                            onDateFilterChange = onWaDateFilterChange,
                            onTypeFilterChange = onWaTypeFilterChange,
                            onTargetStaffChange = onWaTargetStaffChange,
                            onTlChange = onWaTlChange,
                            onModeChange = onWaModeChange,
                            onIncludeDetailsChange = onWaIncludeDetailsChange,
                            onMessageChange = onWaMessageChange,
                            onRegenerate = onWaRegenerate,
                            onCopyMessage = onWaCopy,
                            onSendWhatsApp = onWaSend
                        )

                        // Shift Change Log
                        AdminChangeLogPanel(
                            logs = snapshot.changeLogs,
                            logFilter = adminState.logFilter,
                            onFilterChange = onLogFilterChange,
                            onCopyLog = onCopyLog,
                            onSaveLog = onSaveLog,
                            onClearLog = { showClearLogConfirm = true }
                        )
                    }
                }
            }
        }

        item {
            KpiSummarySection(
                snapshot = snapshot,
                onCopyOtTracker = onCopyOtTracker
            )
        }
    }
}

@Composable
private fun AdminLockView(
    errorMessage: String,
    onUnlock: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var password by remember { mutableStateOf("") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 4.dp
        ) {
            Column {
                CrmtdAccentBar(height = 4.dp)
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LockOpen,
                        contentDescription = "Admin Shift Editor Lock",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "Admin Shift Editor",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Enter admin password to edit shifts, send WhatsApp ESS reminders, and manage roster notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Admin Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { onUnlock(password) }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_password_input")
                    )

                    if (errorMessage.isNotEmpty()) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = { onUnlock(password) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_unlock_button")
                    ) {
                        Text("Unlock")
                    }
                }
            }
        }
    }
}
