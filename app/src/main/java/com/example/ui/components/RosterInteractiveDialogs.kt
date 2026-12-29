package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DefaultRosterData
import com.example.data.OtEntry
import com.example.data.RosterLogic
import com.example.data.RosterSnapshot
import com.example.data.StaffRow
import com.example.ui.DayDetailInfo
import com.example.ui.theme.AgroBlack
import com.example.ui.theme.AgroGold
import com.example.ui.theme.AgroGoldBorder
import com.example.ui.theme.AgroGoldSoft
import com.example.ui.theme.AgroGreen
import com.example.ui.theme.AgroGreenBorder
import com.example.ui.theme.AgroGreenSoft
import com.example.ui.theme.AgroRed
import com.example.ui.theme.OtTeal
import com.example.ui.theme.OtTealBorder
import com.example.ui.theme.OtTealSoft
import com.example.ui.theme.OtTealText

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DayDetailBottomSheet(
    info: DayDetailInfo,
    isDateHighlighted: Boolean,
    activeShiftFilter: String,
    onToggleDateHighlight: (Int) -> Unit,
    onFilterShift: (String) -> Unit,
    onSelectColleagueDay: (StaffRow, Int) -> Unit,
    onEditInAdmin: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dt = DefaultRosterData.DATES[info.dayIndex]
    val evText = if (dt.event.isNotEmpty()) " • ${dt.event}" else ""

    val sameShiftColleagues = remember(info) {
        info.sameDayColleagues.filter { it.second == info.shiftCode }
    }
    val onDutyColleagues = remember(info) {
        info.sameDayColleagues.filter { RosterLogic.isOnDutyShift(it.second) && it.second != info.shiftCode }
    }
    val offOrLeaveColleagues = remember(info) {
        info.sameDayColleagues.filter { !RosterLogic.isOnDutyShift(it.second) && it.second != info.shiftCode }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CrmtdAccentBar(
                height = 3.dp,
                modifier = Modifier.clip(RoundedCornerShape(999.dp))
            )

            // Header: Avatar + Date + Shift Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StaffMonogramAvatar(staff = info.staff, size = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = info.staff.cleanName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${info.staff.group} • ${dt.dateLabel} (${dt.dayOfWeek})$evText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                ShiftPill(
                    code = info.shiftCode,
                    hasComment = info.comment != null,
                    hasOt = info.otEntry != null,
                    modifier = Modifier.width(68.dp)
                )
            }

            // Overtime (OT) Card if present
            info.otEntry?.let { ot ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("day_detail_ot_card"),
                    shape = RoundedCornerShape(10.dp),
                    color = OtTealSoft,
                    border = BorderStroke(1.dp, OtTealBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.AccessTime,
                                    contentDescription = null,
                                    tint = OtTeal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "OVERTIME (OT)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = OtTealText
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = OtTealBorder
                            ) {
                                Text(
                                    text = RosterLogic.formatOtHours(ot.hours),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = ot.timeRange,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (ot.note.isNotBlank()) {
                            Text(
                                text = ot.note,
                                style = MaterialTheme.typography.labelSmall,
                                color = OtTealText
                            )
                        }
                        Text(
                            text = "Updated by: ${ot.updatedBy}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Note / Comment Card if present
            info.comment?.let { comment ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = AgroGoldSoft,
                    border = BorderStroke(1.dp, AgroGoldBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "DAY NOTE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = comment.text,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "By: ${comment.author}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Floor Manager on Duty for this Date
            if (info.floorManagers.isNotEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Default.SupervisorAccount,
                                contentDescription = null,
                                tint = AgroGreen,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Floor Manager on ${dt.dateLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            info.floorManagers.forEach { (slot, person) ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = AgroGreenSoft,
                                    border = BorderStroke(1.dp, AgroGreenBorder)
                                ) {
                                    Text(
                                        text = "$slot: $person",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Quick Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleDateHighlight(info.dayIndex)
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("day_detail_highlight_button")
                ) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isDateHighlighted) "Unhighlight" else "Highlight Day",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (info.shiftCode.isNotEmpty()) {
                    val shiftActive = activeShiftFilter == info.shiftCode
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onFilterShift(info.shiftCode)
                            onDismiss()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("day_detail_filter_shift_button")
                    ) {
                        Icon(Icons.Default.FilterAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (shiftActive) "Clear ${info.shiftCode}" else "All ${info.shiftCode}",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onEditInAdmin(info.staff.row, info.dayIndex)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("day_detail_edit_admin_button")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit", maxLines = 1)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            // Also Doing OT Colleagues
            if (info.sameDayOtColleagues.isNotEmpty()) {
                OtColleagueChipsGroup(
                    title = "Also Doing OT on ${dt.dateLabel} (${info.sameDayOtColleagues.size})",
                    colleagues = info.sameDayOtColleagues,
                    onClickColleague = { colleague ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectColleagueDay(colleague, info.dayIndex)
                    }
                )
            }

            // Same Shift Colleagues (tappable to switch DayDetail)
            if (sameShiftColleagues.isNotEmpty()) {
                ColleagueChipsGroup(
                    title = "Also on ${info.shiftCode} (${sameShiftColleagues.size})",
                    colleagues = sameShiftColleagues,
                    onClickColleague = { colleague ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectColleagueDay(colleague, info.dayIndex)
                    }
                )
            }

            if (onDutyColleagues.isNotEmpty()) {
                ColleagueChipsGroup(
                    title = "Other Staff On Duty (${onDutyColleagues.size})",
                    colleagues = onDutyColleagues,
                    onClickColleague = { colleague ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectColleagueDay(colleague, info.dayIndex)
                    }
                )
            }

            if (offOrLeaveColleagues.isNotEmpty()) {
                ColleagueChipsGroup(
                    title = "OFF / Leave / PH (${offOrLeaveColleagues.size})",
                    colleagues = offOrLeaveColleagues,
                    onClickColleague = { colleague ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectColleagueDay(colleague, info.dayIndex)
                    }
                )
            }
        }
    }
}

@Composable
private fun OtColleagueChipsGroup(
    title: String,
    colleagues: List<Pair<StaffRow, OtEntry>>,
    onClickColleague: (StaffRow) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = OtTeal
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            colleagues.forEach { (colleague, ot) ->
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onClickColleague(colleague) },
                    shape = RoundedCornerShape(8.dp),
                    color = OtTealSoft,
                    border = BorderStroke(1.dp, OtTealBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StaffMonogramAvatar(staff = colleague, size = 22.dp)
                        Text(
                            text = colleague.cleanName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = OtTealBorder
                        ) {
                            Text(
                                text = "${ot.timeRange} (${RosterLogic.formatOtHours(ot.hours)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColleagueChipsGroup(
    title: String,
    colleagues: List<Pair<StaffRow, String>>,
    onClickColleague: (StaffRow) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            colleagues.forEach { (colleague, sh) ->
                val pal = RosterLogic.getShiftPalette(sh)
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onClickColleague(colleague) },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        StaffMonogramAvatar(staff = colleague, size = 22.dp)
                        Text(
                            text = colleague.cleanName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = pal.bg,
                            border = BorderStroke(1.dp, pal.border)
                        ) {
                            Text(
                                text = sh.ifBlank { "—" },
                                style = MaterialTheme.typography.labelSmall,
                                color = pal.text,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StaffQuickActionsDialog(
    staff: StaffRow,
    isPinned: Boolean = false,
    onTogglePinProfile: () -> Unit = {},
    onFilterStaff: () -> Unit,
    onCopySchedule: () -> Unit,
    onExportCard: () -> Unit,
    onEditInAdmin: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .widthIn(max = 420.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column {
                CrmtdAccentBar(height = 4.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StaffMonogramAvatar(staff = staff, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (staff.staffId.isNotEmpty()) "${staff.cleanName} (${staff.staffId})" else staff.cleanName,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (staff.fullName.isNotEmpty()) {
                                Text(
                                    text = staff.fullName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${staff.group} • Work ${staff.workDays}d • Off ${staff.offDays}d • Leave ${staff.leaveDays}d",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Quick Actions")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionRow(
                        icon = Icons.Default.PushPin,
                        label = if (isPinned) "Unpin as My Profile" else "Pin ${staff.cleanName} as My Profile",
                        tint = AgroGold,
                        testTag = "quick_action_pin_profile",
                        onClick = onTogglePinProfile
                    )
                    QuickActionRow(
                        icon = Icons.Default.PersonSearch,
                        label = "Filter Roster to ${staff.cleanName}",
                        tint = MaterialTheme.colorScheme.primary,
                        testTag = "quick_action_filter_staff",
                        onClick = onFilterStaff
                    )
                    QuickActionRow(
                        icon = Icons.Default.ContentCopy,
                        label = "Copy 31-Day Schedule Text",
                        tint = AgroGreen,
                        testTag = "quick_action_copy_schedule",
                        onClick = onCopySchedule
                    )
                    QuickActionRow(
                        icon = Icons.Default.Image,
                        label = "Export Staff Card Image",
                        tint = MaterialTheme.colorScheme.tertiary,
                        testTag = "quick_action_export_staff",
                        onClick = onExportCard
                    )
                    QuickActionRow(
                        icon = Icons.Default.Edit,
                        label = "Edit Shifts in Admin",
                        tint = AgroRed,
                        testTag = "quick_action_edit_admin",
                        onClick = onEditInAdmin
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ShiftSwapDialog(
    snapshot: RosterSnapshot,
    initialStaffARow: Int,
    initialDayIdx: Int,
    todayDecIndex: Int,
    onConfirmSwap: (dayIdx: Int, staffARow: Int, staffBRow: Int, addNote: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val allStaff = snapshot.allStaff
    var dayIdx by remember { mutableIntStateOf(initialDayIdx.coerceIn(0, 30)) }
    var staffARow by remember { mutableIntStateOf(initialStaffARow) }
    var staffBRow by remember {
        mutableIntStateOf(
            allStaff.firstOrNull { it.row != initialStaffARow }?.row ?: initialStaffARow
        )
    }
    var addNote by remember { mutableStateOf(true) }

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

    val staffA = allStaff.find { it.row == staffARow } ?: allStaff.first()
    val staffB = allStaff.find { it.row == staffBRow } ?: allStaff.first()
    val shiftA = staffA.days.getOrElse(dayIdx) { "" }
    val shiftB = staffB.days.getOrElse(dayIdx) { "" }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 500.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column {
                CrmtdAccentBar(height = 4.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "One-Tap Shift Swap",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Shift Swap")
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Column(
                    modifier = Modifier
                        .padding(14.dp)
                        .heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AgroCalendarDatePickerField(
                        label = "Swap Date",
                        selectedDateIndex = dayIdx,
                        todayDecIndex = todayDecIndex,
                        allowClear = false,
                        onSelectDate = { idx -> if (idx != null) dayIdx = idx },
                        testTag = "swap_date_picker",
                        dialogTitle = "Select Swap Date"
                    )

                    AgroDropdownSelector(
                        label = "First Staff",
                        selectedText = "${staffA.cleanName} ($shiftA)",
                        options = staffOptions,
                        onSelect = { row -> if (row > 0) staffARow = row },
                        testTag = "swap_staff_a_dropdown"
                    )

                    AgroDropdownSelector(
                        label = "Second Staff",
                        selectedText = "${staffB.cleanName} ($shiftB)",
                        options = staffOptions,
                        onSelect = { row -> if (row > 0) staffBRow = row },
                        testTag = "swap_staff_b_dropdown"
                    )

                    // Live Swap Preview Strip
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                StaffMonogramAvatar(staff = staffA, size = 30.dp)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = staffA.cleanName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                ShiftPill(code = shiftA, modifier = Modifier.width(64.dp))
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.CompareArrows,
                                contentDescription = "Swap",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.weight(1f)
                            ) {
                                StaffMonogramAvatar(staff = staffB, size = 30.dp)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = staffB.cleanName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                ShiftPill(code = shiftB, modifier = Modifier.width(64.dp))
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { addNote = !addNote }
                    ) {
                        Checkbox(checked = addNote, onCheckedChange = { addNote = it })
                        Text(
                            text = "Auto-add SWAP notes to both cells",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            onConfirmSwap(dayIdx, staffARow, staffBRow, addNote)
                            onDismiss()
                        },
                        enabled = staffARow != staffBRow && shiftA != shiftB,
                        colors = ButtonDefaults.buttonColors(containerColor = AgroBlack),
                        modifier = Modifier.testTag("confirm_shift_swap_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Swap Shifts")
                    }
                }
            }
        }
    }
}
