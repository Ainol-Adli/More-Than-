package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdminChangeLog
import com.example.data.DefaultRosterData
import com.example.data.FloorManagerRow
import com.example.data.UnplannedStaffGroup
import com.example.ui.AdminUiState
import com.example.ui.components.AgroCalendarDatePickerField
import com.example.ui.components.AgroDropdownSelector
import com.example.ui.components.DropdownOption
import com.example.ui.components.ShiftPill
import com.example.ui.theme.AgroBlack
import com.example.ui.theme.AgroBlueBorder
import com.example.ui.theme.AgroBlueSoft
import com.example.ui.theme.AgroGoldBorder
import com.example.ui.theme.AgroGoldSoft
import com.example.ui.theme.AgroGreen
import com.example.ui.theme.AgroGreenBorder
import com.example.ui.theme.AgroGreenSoft
import com.example.ui.theme.AgroRed
import com.example.ui.theme.AgroRedBorder
import com.example.ui.theme.AgroRedDark
import com.example.ui.theme.AgroRedSoft
import com.example.ui.theme.OtTealBorder
import com.example.ui.theme.OtTealSoft
import com.example.ui.theme.OtTealText

@Composable
fun FloorManagerEditorBox(
    fmDateIdx: Int,
    floorManagerRows: List<FloorManagerRow>,
    todayDecIndex: Int,
    onDateChange: (Int) -> Unit,
    onApplyFm: (Int, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val fmPersons = remember {
        listOf(
            DropdownOption("", "— None —"),
            DropdownOption("Ainol", "Ainol"),
            DropdownOption("Hazim", "Hazim"),
            DropdownOption("Zai", "Zai")
        )
    }

    val curFull = floorManagerRows.getOrNull(0)?.days?.getOrElse(fmDateIdx) { "" }.orEmpty()
    val cur57 = floorManagerRows.getOrNull(3)?.days?.getOrElse(fmDateIdx) { "" }.orEmpty()
    val cur67 = floorManagerRows.getOrNull(4)?.days?.getOrElse(fmDateIdx) { "" }.orEmpty()

    val selectedFull = remember(fmDateIdx, curFull) { curFull }
    val selected57 = remember(fmDateIdx, cur57) { cur57 }
    val selected67 = remember(fmDateIdx, cur67) { cur67 }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Quick Edit Floor Manager",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.primary
            )
            AgroCalendarDatePickerField(
                label = "Date",
                selectedDateIndex = fmDateIdx,
                todayDecIndex = todayDecIndex,
                allowClear = false,
                onSelectDate = { idx -> if (idx != null) onDateChange(idx) },
                testTag = "admin_fm_date_dropdown",
                dialogTitle = "Floor Manager Date"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AgroDropdownSelector(
                    label = "Full Day",
                    selectedText = selectedFull.ifEmpty { "— None —" },
                    options = fmPersons,
                    onSelect = { onApplyFm(fmDateIdx, it, selected57, selected67) },
                    testTag = "admin_fm_full_dropdown",
                    modifier = Modifier.weight(1f)
                )
                AgroDropdownSelector(
                    label = "Temp 5-7pm",
                    selectedText = selected57.ifEmpty { "— None —" },
                    options = fmPersons,
                    onSelect = { onApplyFm(fmDateIdx, selectedFull, it, selected67) },
                    testTag = "admin_fm_57_dropdown",
                    modifier = Modifier.weight(1f)
                )
                AgroDropdownSelector(
                    label = "Temp 6-7pm",
                    selectedText = selected67.ifEmpty { "— None —" },
                    options = fmPersons,
                    onSelect = { onApplyFm(fmDateIdx, selectedFull, selected57, it) },
                    testTag = "admin_fm_67_dropdown",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun WhatsAppReminderPanel(
    adminState: AdminUiState,
    detectedGroups: List<UnplannedStaffGroup>,
    todayDecIndex: Int,
    onDateFilterChange: (Int?) -> Unit,
    onTypeFilterChange: (String) -> Unit,
    onTargetStaffChange: (Int?) -> Unit,
    onTlChange: (String) -> Unit,
    onMessageChange: (String) -> Unit,
    onRegenerate: () -> Unit,
    onCopyMessage: () -> Unit,
    onSendWhatsApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalRecords = remember(detectedGroups) { detectedGroups.sumOf { it.entries.size } }

    val typeOptions = remember {
        listOf(
            DropdownOption("ALL", "All Unplanned (MC, EL, CL, HL, MSR)"),
            DropdownOption("MC", "MC (Medical Certificate)"),
            DropdownOption("EL", "EL (Emergency Leave)"),
            DropdownOption("CL", "CL (Compassionate Leave)"),
            DropdownOption("HL", "HL (Hospitalisation Leave)"),
            DropdownOption("MSR", "MSR")
        )
    }

    val staffOptions = remember(detectedGroups) {
        buildList {
            add(DropdownOption<Int?>(null, "All Detected Staff (Broadcast - ${detectedGroups.size})"))
            detectedGroups.forEach { g ->
                val summary = g.entries.joinToString(", ") { "${it.dateText}:${it.code}" }
                add(DropdownOption<Int?>(g.row, "${g.cleanName} — $summary"))
            }
        }
    }

    val tlOptions = remember {
        listOf(
            DropdownOption("Team Leader (TL)", "Team Leader (TL)"),
            DropdownOption("TL Mohd Ainol", "TL Mohd Ainol"),
            DropdownOption("TL Hazim", "TL Hazim"),
            DropdownOption("TL Zaidatul", "TL Zaidatul")
        )
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, AgroGreenBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(AgroGreen)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WhatsApp Formal Reminder (ESS)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AgroGreen
                    ) {
                        Text(
                            text = "${detectedGroups.size} staff (${totalRecords}d)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AgroCalendarDatePickerField(
                        label = "Date Scope",
                        selectedDateIndex = adminState.waDateFilterIdx,
                        todayDecIndex = todayDecIndex,
                        allowClear = true,
                        clearLabel = "All Dates (1-31 Dec)",
                        onSelectDate = onDateFilterChange,
                        testTag = "wa_date_dropdown",
                        dialogTitle = "WhatsApp Reminder Date",
                        modifier = Modifier.weight(1f)
                    )
                    AgroDropdownSelector(
                        label = "Leave Type",
                        selectedText = typeOptions.find { it.value == adminState.waTypeFilter }?.label
                            ?: "All Unplanned",
                        options = typeOptions,
                        onSelect = onTypeFilterChange,
                        testTag = "wa_type_dropdown",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AgroDropdownSelector(
                        label = "Target Staff",
                        selectedText = if (adminState.waTargetStaffRow == null) {
                            "All Detected (${detectedGroups.size})"
                        } else {
                            detectedGroups.find { it.row == adminState.waTargetStaffRow }?.cleanName
                                ?: "All Detected"
                        },
                        options = staffOptions,
                        onSelect = onTargetStaffChange,
                        testTag = "wa_staff_dropdown",
                        modifier = Modifier.weight(1f)
                    )
                    AgroDropdownSelector(
                        label = "Notify TL",
                        selectedText = adminState.waTlLabel,
                        options = tlOptions,
                        onSelect = onTlChange,
                        testTag = "wa_tl_dropdown",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Detected staff chips
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    if (detectedGroups.isEmpty()) {
                        Text(
                            text = "No unplanned leave (MC, EL, CL, HL, MSR) found for this filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(10.dp)
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .horizontalScroll(rememberScrollState())
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val allSelected = adminState.waTargetStaffRow == null
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onTargetStaffChange(null) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (allSelected) AgroGreen else AgroRedSoft,
                                border = BorderStroke(1.dp, if (allSelected) AgroGreen else AgroRedBorder)
                            ) {
                                Text(
                                    text = "All (${detectedGroups.size})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (allSelected) Color.White else AgroRedDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            detectedGroups.forEach { g ->
                                val selected = adminState.waTargetStaffRow == g.row
                                val codes = g.entries.map { it.code }.distinct().joinToString("/")
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onTargetStaffChange(g.row) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (selected) AgroGreen else AgroRedSoft,
                                    border = BorderStroke(1.dp, if (selected) AgroGreen else AgroRedBorder)
                                ) {
                                    Text(
                                        text = "${g.cleanName} • $codes (${g.entries.size}d)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White else AgroRedDark,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = adminState.waMessage,
                    onValueChange = onMessageChange,
                    minLines = 5,
                    maxLines = 10,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wa_message_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onRegenerate,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("wa_regenerate_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", maxLines = 1)
                    }
                    Button(
                        onClick = onCopyMessage,
                        colors = ButtonDefaults.buttonColors(containerColor = AgroGreen),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wa_copy_button")
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy", maxLines = 1)
                    }
                    Button(
                        onClick = onSendWhatsApp,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B7A4B)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1.25f)
                            .testTag("wa_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("WhatsApp", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminChangeLogPanel(
    logs: List<AdminChangeLog>,
    logFilter: String,
    onFilterChange: (String) -> Unit,
    onCopyLog: () -> Unit,
    onSaveLog: () -> Unit,
    onClearLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filteredLogs = remember(logs, logFilter) {
        if (logFilter == "ALL") logs else logs.filter { it.type == logFilter }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Shift Change Log",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AgroBlack
                    ) {
                        Text(
                            text = "${filteredLogs.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                AgroDropdownSelector(
                    label = "",
                    selectedText = when (logFilter) {
                        "SHIFT" -> "Shifts Only"
                        "OT" -> "Overtime (OT)"
                        "IMPORT" -> "Imports"
                        else -> "All Changes"
                    },
                    options = listOf(
                        DropdownOption("ALL", "All Changes"),
                        DropdownOption("SHIFT", "Shifts Only"),
                        DropdownOption("OT", "Overtime (OT)"),
                        DropdownOption("IMPORT", "Imports")
                    ),
                    onSelect = onFilterChange,
                    testTag = "admin_log_filter_dropdown",
                    modifier = Modifier.width(142.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCopyLog,
                    colors = ButtonDefaults.buttonColors(containerColor = AgroGreen),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_copy_log_button")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Copy", maxLines = 1)
                }
                Button(
                    onClick = onSaveLog,
                    colors = ButtonDefaults.buttonColors(containerColor = AgroBlack),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_save_log_button")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save .txt", maxLines = 1)
                }
                Button(
                    onClick = onClearLog,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB43237)),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 9.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("admin_clear_log_button")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Clear", maxLines = 1)
                }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 260.dp),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                if (filteredLogs.isEmpty()) {
                    val emptyQualifier = when (logFilter) {
                        "SHIFT" -> "shift "
                        "OT" -> "OT "
                        "IMPORT" -> "import "
                        else -> ""
                    }
                    Text(
                        text = "No ${emptyQualifier}changes recorded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    Column {
                        filteredLogs.take(50).forEachIndexed { idx, entry ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val (typeBg, typeFg, typeBrd) = when (entry.type) {
                                        "SHIFT" -> Triple(AgroRedSoft, AgroRedDark, AgroRedBorder)
                                        "OT" -> Triple(OtTealSoft, OtTealText, OtTealBorder)
                                        "NOTE" -> Triple(AgroGoldSoft, MaterialTheme.colorScheme.onTertiaryContainer, AgroGoldBorder)
                                        "FM" -> Triple(AgroGreenSoft, MaterialTheme.colorScheme.onSecondaryContainer, AgroGreenBorder)
                                        else -> Triple(AgroBlueSoft, Color(0xFFD6EBFF), AgroBlueBorder)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = typeBg,
                                        border = BorderStroke(1.dp, typeBrd)
                                    ) {
                                        Text(
                                            text = if (entry.type == "FM") "FLOOR MGR" else entry.type,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = typeFg,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (entry.staff.isNotEmpty()) {
                                        Text(
                                            text = entry.staff,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (entry.date.isNotEmpty()) {
                                        Text(
                                            text = entry.date,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (entry.type == "SHIFT") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ShiftPill(code = entry.from, modifier = Modifier.width(56.dp))
                                        Text("→", style = MaterialTheme.typography.labelLarge)
                                        ShiftPill(code = entry.to, modifier = Modifier.width(56.dp))
                                    }
                                } else {
                                    Text(
                                        text = entry.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = entry.timeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
