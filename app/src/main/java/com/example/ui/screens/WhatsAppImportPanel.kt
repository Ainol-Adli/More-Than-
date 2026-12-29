package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.DefaultRosterData
import com.example.data.RosterLogic
import com.example.data.RosterSnapshot
import com.example.domain.ParsedImportEntry
import com.example.domain.UnmatchedImportEntry
import com.example.domain.WhatsAppImportPreview
import com.example.ui.components.AgroDropdownSelector
import com.example.ui.components.CrmtdAccentBar
import com.example.ui.components.DropdownOption
import com.example.ui.components.ShiftPill
import com.example.ui.theme.AgroBlueBorder
import com.example.ui.theme.AgroBlueSoft
import com.example.ui.theme.AgroGold
import com.example.ui.theme.AgroGoldBorder
import com.example.ui.theme.AgroGoldSoft
import com.example.ui.theme.AgroGreen
import com.example.ui.theme.AgroGreenBorder
import com.example.ui.theme.AgroGreenSoft
import com.example.ui.theme.AgroRedBorder
import com.example.ui.theme.AgroRedDark
import com.example.ui.theme.AgroRedSoft
import com.example.ui.theme.OtTeal
import com.example.ui.theme.OtTealBorder
import com.example.ui.theme.OtTealSoft
import com.example.ui.theme.OtTealText
import com.example.ui.theme.Shift8AmBg

@Composable
fun UnplannedLeaveImportPanel(
    isParsing: Boolean,
    hasPendingPreview: Boolean,
    onUploadTxtClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, AgroBlueBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(Shift8AmBg)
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
                        text = "Import WhatsApp .txt (Leave / OT)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AgroBlueSoft,
                        border = BorderStroke(1.dp, AgroBlueBorder)
                    ) {
                        Text(
                            text = "${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL} Only",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD6EBFF),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                Text(
                    text = "Upload a WhatsApp chat .txt export to detect ${DefaultRosterData.ROSTER_MONTH_LABEL} unplanned leaves (MC, EL, CL, HL, MSR, Timeslip) OR OT Tracker lists. Preview matched names first, then confirm to update.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onUploadTxtClick,
                    enabled = !isParsing && !hasPendingPreview,
                    colors = ButtonDefaults.buttonColors(containerColor = Shift8AmBg),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_upload_txt_button")
                ) {
                    if (isParsing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Scanning ${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL} notices...")
                    } else {
                        Icon(
                            imageVector = Icons.Default.UploadFile,
                            contentDescription = "Upload WhatsApp txt file",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Upload .txt File & Preview Names")
                    }
                }
            }
        }
    }
}

private enum class PreviewTabFilter {
    MATCHED_ALL,
    NEW_ONLY,
    UNMATCHED
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ImportPreviewConfirmDialog(
    preview: WhatsAppImportPreview,
    snapshot: RosterSnapshot,
    onToggleEntry: (String) -> Unit,
    onSelectAllNew: (Boolean) -> Unit,
    onDeselectAll: () -> Unit,
    onReassignStaff: (String, Int) -> Unit,
    onUpdateNote: (String, String) -> Unit,
    onUpdateOtTime: (String, String) -> Unit = { _, _ -> },
    onAssignUnmatched: (String, Int) -> Unit,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var activeFilter by remember(preview.fileName) {
        val hasNew = preview.matchedEntries.any { !it.isAlreadySynced }
        mutableStateOf(
            when {
                hasNew -> PreviewTabFilter.NEW_ONLY
                preview.matchedEntries.isNotEmpty() -> PreviewTabFilter.MATCHED_ALL
                else -> PreviewTabFilter.UNMATCHED
            }
        )
    }
    var authorInput by remember(preview.fileName) { mutableStateOf(RosterLogic.DEFAULT_AUTHOR) }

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

    val newEntriesCount = remember(preview.matchedEntries) {
        preview.matchedEntries.count { !it.isAlreadySynced }
    }
    val selectedCount = remember(preview.matchedEntries) {
        preview.matchedEntries.count { it.isSelected && it.matchedStaffRow != null }
    }
    val visibleMatched = remember(preview.matchedEntries, activeFilter) {
        when (activeFilter) {
            PreviewTabFilter.NEW_ONLY -> preview.matchedEntries.filter { !it.isAlreadySynced }
            PreviewTabFilter.MATCHED_ALL -> preview.matchedEntries
            PreviewTabFilter.UNMATCHED -> emptyList()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 20.dp)
                .widthIn(max = 640.dp)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                CrmtdAccentBar(height = 4.dp)

                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val dialogHeading = when {
                            preview.hasLeaveEntries && preview.hasOtEntries -> "Preview ${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL} Leave & OT"
                            preview.hasOtEntries -> "Preview ${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL} OT Tracker"
                            else -> "Preview ${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL} Unplanned Leave"
                        }
                        Text(
                            text = dialogHeading,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = preview.fileName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close preview")
                    }
                }

                // Summary Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterTabChip(
                            label = "New Updates ($newEntriesCount)",
                            selected = activeFilter == PreviewTabFilter.NEW_ONLY,
                            activeBg = AgroGoldSoft,
                            activeBorder = AgroGoldBorder,
                            activeText = MaterialTheme.colorScheme.onTertiaryContainer,
                            onClick = { activeFilter = PreviewTabFilter.NEW_ONLY },
                            testTag = "import_tab_new"
                        )
                        FilterTabChip(
                            label = "All Matched (${preview.matchedEntries.size})",
                            selected = activeFilter == PreviewTabFilter.MATCHED_ALL,
                            activeBg = AgroGreenSoft,
                            activeBorder = AgroGreenBorder,
                            activeText = Color(0xFFB4F1BA),
                            onClick = { activeFilter = PreviewTabFilter.MATCHED_ALL },
                            testTag = "import_tab_matched"
                        )
                        FilterTabChip(
                            label = "Unmatched (${preview.unmatchedEntries.size})",
                            selected = activeFilter == PreviewTabFilter.UNMATCHED,
                            activeBg = AgroRedSoft,
                            activeBorder = AgroRedBorder,
                            activeText = AgroRedDark,
                            onClick = { activeFilter = PreviewTabFilter.UNMATCHED },
                            testTag = "import_tab_unmatched"
                        )
                    }

                    if (preview.ignoredNonDec2026Count > 0) {
                        Text(
                            text = "Filtered out ${preview.ignoredNonDec2026Count} notice(s) outside ${DefaultRosterData.ROSTER_MONTH_LABEL}.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (activeFilter != PreviewTabFilter.UNMATCHED && preview.matchedEntries.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = { onSelectAllNew(true) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Select New", style = MaterialTheme.typography.labelMedium)
                                }
                                TextButton(
                                    onClick = { onSelectAllNew(false) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Select All", style = MaterialTheme.typography.labelMedium)
                                }
                                TextButton(
                                    onClick = onDeselectAll,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text("Clear", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Text(
                                text = "$selectedCount checked",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = AgroGreen
                            )
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(top = 6.dp),
                    color = MaterialTheme.colorScheme.outline
                )

                // Scrollable Body
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (activeFilter != PreviewTabFilter.UNMATCHED) {
                        item(key = "author_field") {
                            OutlinedTextField(
                                value = authorInput,
                                onValueChange = { authorInput = it },
                                label = { Text("Note Author for Roster Comments") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("import_author_input")
                            )
                        }

                        if (visibleMatched.isEmpty()) {
                            item(key = "empty_matched") {
                                EmptyPreviewBox(
                                    message = if (activeFilter == PreviewTabFilter.NEW_ONLY && preview.matchedEntries.isNotEmpty()) {
                                        "All matched ${DefaultRosterData.ROSTER_MONTH_LABEL} entries are already synced in the roster. Tap \"All Matched\" to review them."
                                    } else {
                                        "No matched roster staff found in ${DefaultRosterData.ROSTER_MONTH_LABEL} notices."
                                    }
                                )
                            }
                        } else {
                            items(visibleMatched, key = { it.id }) { entry ->
                                MatchedImportEntryCard(
                                    entry = entry,
                                    staffOptions = staffOptions,
                                    onToggle = { onToggleEntry(entry.id) },
                                    onReassignStaff = { row -> onReassignStaff(entry.id, row) },
                                    onUpdateNote = { text -> onUpdateNote(entry.id, text) },
                                    onUpdateOtTime = { time -> onUpdateOtTime(entry.id, time) }
                                )
                            }
                        }
                    } else {
                        if (preview.unmatchedEntries.isEmpty()) {
                            item(key = "empty_unmatched") {
                                EmptyPreviewBox("Every ${DefaultRosterData.ROSTER_MONTH_LABEL} notice matched a roster staff member.")
                            }
                        } else {
                            item(key = "unmatched_hint") {
                                Text(
                                    text = "These staff are not in the CC/CCS/TL roster and will be skipped unless you manually assign one to a roster member:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            items(preview.unmatchedEntries, key = { it.id }) { entry ->
                                UnmatchedImportEntryCard(
                                    entry = entry,
                                    staffOptions = staffOptions,
                                    onAssignToStaff = { row -> onAssignUnmatched(entry.id, row) }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                // Footer Confirm / Cancel
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(0.85f)
                            .testTag("import_cancel_button")
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = { onConfirm(authorInput) },
                        enabled = selectedCount > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = AgroGreen),
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("import_confirm_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Confirm Update ($selectedCount)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterTabChip(
    label: String,
    selected: Boolean,
    activeBg: Color,
    activeBorder: Color,
    activeText: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) activeBg else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) activeBorder else MaterialTheme.colorScheme.outline
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) activeText else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun MatchedImportEntryCard(
    entry: ParsedImportEntry,
    staffOptions: List<DropdownOption<Int>>,
    onToggle: () -> Unit,
    onReassignStaff: (Int) -> Unit,
    onUpdateNote: (String) -> Unit,
    onUpdateOtTime: (String) -> Unit
) {
    val borderColor = when {
        entry.isSelected && entry.isOt -> OtTealBorder
        entry.isSelected && !entry.isAlreadySynced -> AgroGreenBorder
        entry.isSelected -> AgroBlueBorder
        else -> MaterialTheme.colorScheme.outline
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Checkbox(
                    checked = entry.isSelected,
                    onCheckedChange = { onToggle() },
                    colors = CheckboxDefaults.colors(checkedColor = if (entry.isOt) OtTeal else AgroGreen),
                    modifier = Modifier.testTag("import_entry_checkbox_${entry.id}")
                )

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AgroRedSoft,
                            border = BorderStroke(1.dp, AgroRedBorder)
                        ) {
                            Text(
                                text = entry.dateLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = AgroRedDark,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (entry.isOt) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = OtTealSoft,
                                border = BorderStroke(1.dp, OtTealBorder)
                            ) {
                                Text(
                                    text = "OT • ${RosterLogic.formatOtHours(entry.otHours)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                    color = OtTealText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (entry.isAlreadySynced) MaterialTheme.colorScheme.surfaceContainerLow else AgroGoldSoft,
                            border = BorderStroke(
                                1.dp,
                                if (entry.isAlreadySynced) MaterialTheme.colorScheme.outline else AgroGoldBorder
                            )
                        ) {
                            Text(
                                text = when {
                                    entry.wasOverwrittenInChat -> "Recovered Overwrite"
                                    entry.isAlreadySynced -> "Already in Roster"
                                    else -> "New Update"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = if (entry.isAlreadySynced) MaterialTheme.colorScheme.onSurfaceVariant else AgroGold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${if (entry.isOt) "Tracker Name" else "Notice Name"}: ${entry.chatName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Roster staff confirmation / reassignment dropdown
            AgroDropdownSelector(
                label = "Matched Roster Staff",
                selectedText = if (entry.matchedRosterName != null) {
                    "${entry.matchedRosterName} [${entry.matchedUnit.orEmpty()}]"
                } else {
                    "Select Staff..."
                },
                options = staffOptions,
                onSelect = { row -> if (row > 0) onReassignStaff(row) },
                testTag = "import_staff_dropdown_${entry.id}",
                modifier = Modifier.fillMaxWidth()
            )

            if (entry.isOt) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Day Shift:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ShiftPill(code = entry.currentShift.ifEmpty { "-" }, modifier = Modifier.width(56.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = OtTealSoft,
                        border = BorderStroke(1.dp, OtTealBorder)
                    ) {
                        Text(
                            text = "Kept + Add OT (${RosterLogic.formatOtHours(entry.otHours)})",
                            style = MaterialTheme.typography.labelSmall,
                            color = OtTealText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = entry.otTimeRange,
                    onValueChange = onUpdateOtTime,
                    label = { Text("OT Time Slot (${RosterLogic.formatOtHours(entry.otHours)})") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                // Shift change comparison
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Shift:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ShiftPill(code = entry.currentShift.ifEmpty { "-" }, modifier = Modifier.width(56.dp))
                    Text(
                        text = "→",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (entry.isTimeslip) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = AgroBlueSoft,
                            border = BorderStroke(1.dp, AgroBlueBorder)
                        ) {
                            Text(
                                text = "Keep ${entry.currentShift} (Timeslip Note)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFD6EBFF),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        ShiftPill(code = entry.proposedShift, modifier = Modifier.width(56.dp))
                    }
                }

                // Editable Note field
                OutlinedTextField(
                    value = entry.noteToApply,
                    onValueChange = onUpdateNote,
                    label = { Text("Note to Update") },
                    singleLine = false,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (entry.existingNote.isNotEmpty() && entry.existingNote != entry.noteToApply) {
                    Text(
                        text = "Current note in roster: \"${entry.existingNote}\"",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun UnmatchedImportEntryCard(
    entry: UnmatchedImportEntry,
    staffOptions: List<DropdownOption<Int>>,
    onAssignToStaff: (Int) -> Unit
) {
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = entry.chatName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = AgroRedSoft,
                    border = BorderStroke(1.dp, AgroRedBorder)
                ) {
                    Text(
                        text = "Not in Roster",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = AgroRedDark,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            if (entry.senderLabel.isNotBlank()) {
                Text(
                    text = "WhatsApp Sender: ${entry.senderLabel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = "${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL} Dates: ${entry.dateSummary}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.primary
            )
            if (entry.reason.isNotBlank()) {
                Text(
                    text = "Reason: ${entry.reason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AgroDropdownSelector(
                label = "Manual Match (Optional)",
                selectedText = "Skip (Not in Roster)",
                options = staffOptions,
                onSelect = { row -> if (row > 0) onAssignToStaff(row) },
                testTag = "import_unmatched_assign_${entry.id}",
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun EmptyPreviewBox(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
