package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.RosterLogic
import com.example.data.RosterSnapshot
import com.example.data.UserPreferences
import com.example.notifications.RosterNotificationManager
import com.example.ui.CloudSyncUiState
import com.example.ui.RosterFilterState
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
import com.example.ui.theme.OtTeal
import com.example.ui.theme.OtTealBorder
import com.example.ui.theme.OtTealSoft

@Composable
fun ProfileAndAlertsDialog(
    snapshot: RosterSnapshot,
    prefs: UserPreferences,
    currentFilters: RosterFilterState,
    onSelectPinnedStaff: (Int?) -> Unit,
    onToggleRememberFilters: (Boolean) -> Unit,
    onSaveCurrentFiltersAsDefault: () -> Unit,
    onResetDefaultFilters: () -> Unit,
    onToggleNotifyEss: (Boolean) -> Unit,
    onToggleNotifyShiftOt: (Boolean) -> Unit,
    onSelectPreAlertMinutes: (Int) -> Unit,
    onTestEssAlert: () -> Unit,
    onTestPersonalAlert: () -> Unit,
    cloudSyncState: CloudSyncUiState = CloudSyncUiState(),
    onSignOut: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            pendingNotificationAction?.invoke()
        } else {
            permissionDeniedNote = true
        }
        pendingNotificationAction = null
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !RosterNotificationManager.hasNotificationPermission(context)
        ) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            permissionDeniedNote = false
            action()
        }
    }

    val staffOptions = remember(snapshot) {
        buildList {
            add(DropdownOption<Int?>(null, "Not Pinned (Team Overview)"))
            snapshot.staffSections.forEach { (sectionLabel, items) ->
                add(DropdownOption<Int?>(null, sectionLabel, isHeader = true))
                items.forEach { item ->
                    val idPart = item.staffId.takeIf { it.isNotEmpty() }?.let { "$it • " }.orEmpty()
                    add(DropdownOption<Int?>(item.row, "$idPart${item.cleanName} (${item.group})"))
                }
            }
        }
    }

    val pinnedStaff = remember(snapshot, prefs.pinnedStaffRow) {
        prefs.pinnedStaffRow?.let { row -> snapshot.allStaff.find { it.row == row } }
    }

    val selectedStaffLabel = pinnedStaff?.let {
        val idPart = it.staffId.takeIf { id -> id.isNotEmpty() }?.let { id -> "$id • " }.orEmpty()
        "$idPart${it.cleanName} (${it.group})"
    } ?: "Not Pinned (Team Overview)"

    val personalPreview = remember(snapshot, prefs.pinnedStaffRow, prefs.preAlertMinutes) {
        RosterNotificationManager.formatPersonalAlertPreview(
            snapshot = snapshot,
            pinnedStaffRow = prefs.pinnedStaffRow,
            leadMinutes = prefs.preAlertMinutes
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 20.dp)
                .widthIn(max = 560.dp)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                CrmtdAccentBar(height = 4.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = AgroGold
                        )
                        Column {
                            Text(
                                text = "My Profile, View & Alerts",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Pin yourself, remember filters & opt in to local alerts",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_profile_alerts_dialog_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close Profile and Alerts Dialog")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Section 0: Google Account & Live Cloud Sync
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudSync,
                                        contentDescription = null,
                                        tint = if (cloudSyncState.isError) AgroRed else AgroGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = cloudSyncState.userEmail.ifBlank { "Google Account" },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = cloudSyncState.statusText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (cloudSyncState.isError) AgroRed else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (cloudSyncState.isAdmin) AgroGreenSoft else AgroGoldSoft,
                                    border = BorderStroke(1.dp, if (cloudSyncState.isAdmin) AgroGreenBorder else AgroGoldBorder)
                                ) {
                                    Text(
                                        text = if (cloudSyncState.isAdmin) "ADMIN" else "VIEWER",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            if (cloudSyncState.lastUpdatedBy.isNotBlank()) {
                                Text(
                                    text = "Last cloud edit by: ${cloudSyncState.lastUpdatedBy}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = onSignOut,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Sign Out")
                            }
                        }
                    }

                    // Section 1: Pin My Profile
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.PushPin,
                                    contentDescription = null,
                                    tint = AgroGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Pin My Staff Profile",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            AgroDropdownSelector(
                                label = "Staff Profile",
                                selectedText = selectedStaffLabel,
                                options = staffOptions,
                                onSelect = onSelectPinnedStaff,
                                testTag = "pin_profile_dropdown"
                            )
                            if (pinnedStaff != null) {
                                val otHrs = snapshot.totalOtHoursForStaff(pinnedStaff.row)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = AgroGoldSoft,
                                    border = BorderStroke(1.dp, AgroGoldBorder)
                                ) {
                                    val idLabel = pinnedStaff.staffId.takeIf { it.isNotEmpty() }?.let { " ($it)" }.orEmpty()
                                    Text(
                                        text = "Pinned: ${pinnedStaff.cleanName}$idLabel • Work ${pinnedStaff.workDays}d • Off ${pinnedStaff.offDays}d • Leave ${pinnedStaff.leaveDays}d • OT ${RosterLogic.formatOtHours(otHrs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Section 2: Default Launch Filter Memory
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Remember Default Launch View",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Saved: Unit=${prefs.defaultGroupFilter}, Shift=${prefs.defaultShiftFilter}, View=${if (prefs.defaultCompactDaily) "Daily" else "Grid"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = prefs.rememberDefaultFilters,
                                    onCheckedChange = onToggleRememberFilters,
                                    modifier = Modifier.testTag("remember_filters_switch")
                                )
                            }
                            Text(
                                text = "Active now: Unit=${currentFilters.groupFilter}, Shift=${currentFilters.shiftFilter}, View=${if (currentFilters.isCompactDaily) "Daily" else "Grid"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onSaveCurrentFiltersAsDefault,
                                    colors = ButtonDefaults.buttonColors(containerColor = AgroGreen),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("save_default_filters_button")
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Save Current", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                OutlinedButton(
                                    onClick = onResetDefaultFilters,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .weight(0.9f)
                                        .testTag("reset_default_filters_button")
                                ) {
                                    Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Clear Default", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }

                    // Section 3: Local Notifications
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = OtTeal,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "On-Device Roster Notifications",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (permissionDeniedNote) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = AgroRedSoft,
                                    border = BorderStroke(1.dp, AgroRed)
                                ) {
                                    Text(
                                        text = "Notification permission was denied. Allow notifications when prompted to receive ESS and Shift/OT alerts.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AgroRedDark,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }

                            // Notification #1: 10:30 AM ESS Reminder
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "10:30 AM ESS Deadline Reminder",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "Notifies TL/Admin 30m before 11 AM ESS cutoff when staff on MC/EL/CL/HL/MSR return today.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = prefs.notifyEssReminder,
                                            onCheckedChange = { wantEnable ->
                                                if (wantEnable) {
                                                    runWithNotificationPermission { onToggleNotifyEss(true) }
                                                } else {
                                                    onToggleNotifyEss(false)
                                                }
                                            },
                                            modifier = Modifier.testTag("notify_ess_switch")
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { runWithNotificationPermission(onTestEssAlert) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("test_ess_notification_button")
                                    ) {
                                        Text("Send Test ESS Alert Now", maxLines = 1)
                                    }
                                }
                            }

                            // Notification #2: Personal Pre-Shift & Pre-OT
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Personal Pre-Shift & Pre-OT Alerts",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = personalPreview,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (prefs.pinnedStaffRow == null) AgroRed else OtTeal
                                            )
                                        }
                                        Switch(
                                            checked = prefs.notifyShiftOt,
                                            onCheckedChange = { wantEnable ->
                                                if (wantEnable) {
                                                    runWithNotificationPermission { onToggleNotifyShiftOt(true) }
                                                } else {
                                                    onToggleNotifyShiftOt(false)
                                                }
                                            },
                                            modifier = Modifier.testTag("notify_shift_ot_switch")
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Lead time:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        listOf(30, 45, 60).forEach { mins ->
                                            val selected = prefs.preAlertMinutes == mins
                                            Surface(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onSelectPreAlertMinutes(mins) },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (selected) OtTealSoft else MaterialTheme.colorScheme.surfaceVariant,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (selected) OtTealBorder else MaterialTheme.colorScheme.outline
                                                )
                                            ) {
                                                Text(
                                                    text = "${mins}m before",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    ),
                                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { runWithNotificationPermission(onTestPersonalAlert) },
                                        enabled = prefs.pinnedStaffRow != null,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("test_personal_notification_button")
                                    ) {
                                        Text("Send Test Shift / OT Alert Now", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = AgroBlack),
                        modifier = Modifier.testTag("done_profile_alerts_dialog_button")
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}
