package com.example.domain

import com.example.data.AdminChangeLog
import com.example.data.DefaultRosterData
import com.example.data.RosterLogic
import com.example.data.RosterSnapshot
import com.example.data.StaffRow
import com.example.data.UnplannedStaffGroup
import java.util.Calendar

enum class ReportFormat(val key: String, val label: String) {
    SUMMARY("txt-summary", "Summary Only (Name On Duty & Shift)"),
    ON_DUTY("txt-onduty", "By Shift (Name On Duty & Shift)"),
    DAILY("txt-daily", "Daily Lineup (Grouped by Shift)"),
    DETAILED("txt-detailed", "By Staff (Name On Duty & Shift)"),
    COMPACT("txt-compact", "Compact (By Staff & Shift)")
}

enum class WaMessageMode(val label: String) {
    ESS_REMINDER("Staff ESS Reminder"),
    LEADERS_REPORT("Leaders Report")
}

object RosterReportGenerator {

    private const val DIVIDER = "----------------------------------------"

    fun filterStaff(
        snapshot: RosterSnapshot,
        query: String,
        selectedStaffRow: Int?,
        groupFilter: String,
        shiftFilter: String,
        dateIndex: Int?
    ): List<StaffRow> {
        val qLower = query.trim().lowercase()
        return snapshot.allStaff.filter { item ->
            val rowGroup = item.group
            val groupOk = when (groupFilter) {
                "all" -> true
                "BIZ" -> rowGroup.contains("BIZ")
                else -> rowGroup.contains(groupFilter)
            }
            val nameOk = selectedStaffRow == null || item.row == selectedStaffRow
            val queryOk = item.matchesSearchQuery(qLower)
            val shiftOk = if (shiftFilter == "all") {
                true
            } else if (shiftFilter == "OT") {
                if (dateIndex != null) {
                    snapshot.otEntryFor(item.row, dateIndex) != null
                } else {
                    snapshot.totalOtDaysForStaff(item.row) > 0
                }
            } else if (dateIndex != null) {
                RosterLogic.matchesShiftFilter(item.days.getOrElse(dateIndex) { "" }, shiftFilter)
            } else {
                item.days.any { RosterLogic.matchesShiftFilter(it, shiftFilter) }
            }
            groupOk && nameOk && queryOk && shiftOk
        }
    }

    fun buildSearchReport(
        snapshot: RosterSnapshot,
        matchedStaff: List<StaffRow>,
        query: String,
        selectedStaffRow: Int?,
        groupFilter: String,
        shiftFilter: String,
        dateIndex: Int?,
        format: ReportFormat
    ): String {
        val dates = DefaultRosterData.DATES
        val dateIndices = if (dateIndex != null) listOf(dateIndex) else dates.indices.toList()
        val totalOnDutyShifts = RosterLogic.countOnDutyShifts(matchedStaff, dateIndices, shiftFilter)

        val filtersDesc = mutableListOf<String>()
        if (selectedStaffRow != null) {
            val found = snapshot.allStaff.find { it.row == selectedStaffRow }
            if (found != null) filtersDesc.add("Staff: ${found.reportName}")
        }
        if (query.trim().isNotEmpty()) filtersDesc.add("Name: \"${query.trim()}\"")
        if (groupFilter != "all") filtersDesc.add("Unit: $groupFilter")
        if (shiftFilter != "all") {
            val lbl = when (shiftFilter) {
                "WORKING" -> "All On-Duty Shifts"
                "OT" -> "Overtime (OT)"
                else -> shiftFilter
            }
            filtersDesc.add("Shift: $lbl")
        }
        if (dateIndex != null) filtersDesc.add("Date: ${dates[dateIndex].dateLabel} (${dates[dateIndex].dayOfWeek})")

        val lines = mutableListOf(
            "${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL.uppercase()} CONTACT CENTRE SHIFT ROSTER",
            "Filter: ${if (filtersDesc.isNotEmpty()) filtersDesc.joinToString(" | ") else "All Staff"}",
            if (dateIndex != null) {
                "On Duty (${dates[dateIndex].dateLabel}): $totalOnDutyShifts"
            } else {
                "On Duty Shifts (1-${dates.size} ${DefaultRosterData.ROSTER_MONTH_SHORT}): $totalOnDutyShifts"
            },
            DIVIDER
        )

        if (matchedStaff.isEmpty()) {
            lines.add("No staff on duty for the selected filter.")
            return lines.joinToString("\n")
        }

        when (format) {
            ReportFormat.SUMMARY -> {
                var hasAny = false
                dateIndices.forEach { idx ->
                    val dt = dates[idx]
                    val entriesByShift = linkedMapOf<String, MutableList<String>>()
                    matchedStaff.forEach { item ->
                        val shift = item.days.getOrElse(idx) { "" }.trim()
                        if (!RosterLogic.isOnDutyShift(shift)) return@forEach
                        if (shiftFilter != "all" && !RosterLogic.matchesShiftFilter(shift, shiftFilter)) return@forEach
                        entriesByShift.getOrPut(shift) { mutableListOf() }.add(item.reportName)
                    }

                    val shiftKeys = RosterLogic.sortShiftKeys(entriesByShift.keys)
                    if (shiftKeys.isEmpty()) return@forEach
                    hasAny = true

                    val totalOnDuty = entriesByShift.values.sumOf { it.size }
                    if (dateIndex == null) {
                        lines.add("")
                        lines.add("${dt.dateLabel} (${dt.dayOfWeek}) - On Duty: $totalOnDuty")
                    }
                    shiftKeys.forEach { sh ->
                        entriesByShift[sh].orEmpty().forEach { name ->
                            lines.add("- $name: $sh")
                        }
                    }
                }
                if (!hasAny) {
                    lines.add("No staff on duty for the selected filter.")
                }
            }

            ReportFormat.ON_DUTY, ReportFormat.DAILY -> {
                var hasAny = false
                dateIndices.forEach { idx ->
                    val dt = dates[idx]
                    val byShift = linkedMapOf<String, MutableList<String>>()
                    matchedStaff.forEach { item ->
                        val shift = item.days.getOrElse(idx) { "" }.trim()
                        if (!RosterLogic.isOnDutyShift(shift)) return@forEach
                        if (shiftFilter != "all" && !RosterLogic.matchesShiftFilter(shift, shiftFilter)) return@forEach
                        byShift.getOrPut(shift) { mutableListOf() }.add(item.reportName)
                    }

                    val shiftKeys = RosterLogic.sortShiftKeys(byShift.keys)
                    if (shiftKeys.isEmpty()) return@forEach
                    hasAny = true

                    val totalOnDuty = byShift.values.sumOf { it.size }
                    lines.add("")
                    lines.add("${dt.dateLabel} (${dt.dayOfWeek}) - On Duty: $totalOnDuty")
                    shiftKeys.forEach { sh ->
                        val names = byShift[sh].orEmpty()
                        lines.add("- $sh (${names.size}): ${names.joinToString(", ")}")
                    }
                }
                if (!hasAny) {
                    lines.add("No staff on duty for the selected filter.")
                }
            }

            ReportFormat.DETAILED, ReportFormat.COMPACT -> {
                var hasAny = false
                matchedStaff.forEach { item ->
                    data class DutyEntry(
                        val dayNum: String,
                        val shortDate: String,
                        val shift: String
                    )

                    val selectedDays = mutableListOf<DutyEntry>()
                    item.days.forEachIndexed { idx, rawShift ->
                        val shift = rawShift.trim()
                        if (dateIndex != null && idx != dateIndex) return@forEachIndexed
                        if (!RosterLogic.isOnDutyShift(shift)) return@forEachIndexed
                        if (shiftFilter != "all" && !RosterLogic.matchesShiftFilter(shift, shiftFilter)) return@forEachIndexed
                        val dt = dates[idx]
                        selectedDays.add(
                            DutyEntry(
                                dayNum = dt.dateLabel.substringBefore("-"),
                                shortDate = "${dt.dateLabel} (${dt.dayOfWeek})",
                                shift = shift
                            )
                        )
                    }

                    if (selectedDays.isEmpty()) return@forEach
                    hasAny = true
                    lines.add("")
                    val idSuffix = item.staffId.takeIf { it.isNotEmpty() }?.let { " ($it)" }.orEmpty()
                    lines.add("${item.reportName}$idSuffix")

                    if (format == ReportFormat.DETAILED) {
                        selectedDays.forEach { d ->
                            lines.add("- ${d.shortDate}: ${d.shift}")
                        }
                    } else {
                        val grouped = linkedMapOf<String, MutableList<String>>()
                        selectedDays.forEach { d ->
                            grouped.getOrPut(d.shift) { mutableListOf() }
                                .add(if (dateIndex != null) d.shortDate else d.dayNum)
                        }
                        RosterLogic.sortShiftKeys(grouped.keys).forEach { sh ->
                            val arr = grouped[sh].orEmpty()
                            lines.add("- $sh (${arr.size}): ${arr.joinToString(", ")}")
                        }
                    }
                }
                if (!hasAny) {
                    lines.add("No staff on duty for the selected filter.")
                }
            }
        }

        return lines.joinToString("\n")
    }

    fun buildAdminLogText(logs: List<AdminChangeLog>, filterVal: String): String {
        val rows = if (filterVal == "ALL") logs else logs.filter { it.type == filterVal }
        if (rows.isEmpty()) return "No change log entries recorded."

        val lines = mutableListOf(
            "AGROBANK ${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL.uppercase()} ROSTER - ADMIN CHANGE LOG",
            "Total Entries: ${rows.size}",
            DIVIDER
        )
        rows.forEach { entry ->
            if (entry.type == "SHIFT") {
                lines.add("[${entry.timeText}] SHIFT | ${entry.staff} (${entry.unit}) | ${entry.date}: ${entry.from} -> ${entry.to}")
            } else {
                val staffPart = if (entry.staff.isNotEmpty()) "${entry.staff} | " else ""
                val datePart = if (entry.date.isNotEmpty()) "${entry.date}: " else ""
                lines.add("[${entry.timeText}] ${entry.type} | $staffPart$datePart${entry.detail}")
            }
        }
        return lines.joinToString("\n")
    }

    fun getCurrentGreeting(): String {
        val hr = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when {
            hr < 12 -> "Good Morning"
            hr < 18 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    fun buildWhatsAppFormalReminder(
        groups: List<UnplannedStaffGroup>,
        targetRow: Int?,
        dateFilterIndex: Int?,
        tlLabel: String
    ): String {
        val greeting = getCurrentGreeting()
        val scopeLabel = if (dateFilterIndex == null) {
            DefaultRosterData.ROSTER_MONTH_LABEL
        } else {
            val dt = DefaultRosterData.DATES[dateFilterIndex]
            "${dt.dateLabel}-${DefaultRosterData.ROSTER_YEAR} (${dt.dayOfWeek})"
        }

        if (groups.isEmpty()) {
            return "Assalamualaikum & $greeting,\n\nNo unplanned leave (MC / EL / CL / HL / MSR) detected for $scopeLabel."
        }

        if (targetRow != null) {
            val g = groups.find { it.row == targetRow } ?: groups.first()
            val leaveListStr = g.entries.joinToString(", ") { "${it.dateText} - *${it.code}*" }
            val docLine = if (g.entries.any { it.code == "MC" || it.code == "HL" }) {
                " (please attach your MC/supporting document)"
            } else {
                " (attach supporting document if applicable)"
            }
            return listOf(
                "Assalamualaikum & $greeting *${g.cleanName}*,\n",
                "*AGROBANK CONTACT CENTRE — UNPLANNED LEAVE ESS REMINDER*\n",
                "Referring to your unplanned leave ($leaveListStr), kindly be reminded to:\n",
                "1. Submit your leave application in *ESS* on your next working day (*${g.nextWorkingDay}*) *before 11:00 AM*$docLine.",
                "2. Kindly *inform / update $tlLabel* immediately once your ESS submission is completed.\n",
                "Thank you for your cooperation.\n",
                "Regards,",
                "*$tlLabel*",
                "Agrobank Contact Centre"
            ).joinToString("\n")
        }

        val lines = mutableListOf(
            "Assalamualaikum & $greeting Team,",
            "",
            "*AGROBANK CONTACT CENTRE — UNPLANNED LEAVE ESS REMINDER*",
            "Date Scope: *$scopeLabel*",
            "",
            "For staff who have taken unplanned leave (MC / EL / CL / HL / MSR), kindly submit your leave application via *ESS on your next working day before 11:00 AM* (with supporting document if applicable) and *inform $tlLabel* once done:",
            ""
        )
        groups.forEachIndexed { idx, g ->
            val desc = g.entries.joinToString(", ") { "${it.dateText}: ${it.code}" }
            lines.add("${idx + 1}. *${g.cleanName}* ($desc) — Next Working Day: *${g.nextWorkingDay}*")
        }
        lines.add("")
        lines.add("Please ensure submission is completed *before 11:00 AM* and notify *$tlLabel* once done.")
        lines.add("")
        lines.add("Thank you for your cooperation.")
        lines.add("*$tlLabel* | Agrobank Contact Centre")
        return lines.joinToString("\n")
    }

    fun buildWhatsAppLeadersReport(
        snapshot: RosterSnapshot,
        groups: List<UnplannedStaffGroup>,
        targetRow: Int?,
        dateFilterIndex: Int?,
        tlLabel: String,
        includeHeadcountAndNotes: Boolean = true
    ): String {
        val greeting = getCurrentGreeting()
        val scopeGroups = if (targetRow != null) {
            groups.filter { it.row == targetRow }
        } else {
            groups
        }
        val staffByRow = snapshot.allStaff.associateBy { it.row }
        val lines = mutableListOf(
            "Assalamualaikum & $greeting Leaders,",
            "",
            "*AGROBANK CONTACT CENTRE — UNPLANNED LEAVE REPORT*"
        )

        if (dateFilterIndex != null && dateFilterIndex in DefaultRosterData.DATES.indices) {
            val dt = DefaultRosterData.DATES[dateFilterIndex]
            lines.add("Date: *${dt.dateLabel}-${DefaultRosterData.ROSTER_YEAR} (${dt.dayOfWeek})*")
            if (includeHeadcountAndNotes) {
                val workingAll = snapshot.allStaff.filter {
                    RosterLogic.isOnDutyShift(it.days.getOrElse(dateFilterIndex) { "" })
                }
                val workingTls = workingAll.count { it.group == "TL" }
                val workingAgents = workingAll.size - workingTls
                val fms = snapshot.floorManagerRows.mapNotNull { fm ->
                    val person = fm.days.getOrElse(dateFilterIndex) { "" }.trim()
                    if (person.isEmpty()) null
                    else {
                        val shortLabel = fm.label.replace("Floor Manager ", "")
                        if (shortLabel.equals("Full Day", ignoreCase = true)) person
                        else "$person ($shortLabel)"
                    }
                }
                val fmPart = if (fms.isNotEmpty()) " | Floor Mgr: *${fms.joinToString(", ")}*" else ""
                lines.add("On Duty: *${workingAll.size}* ($workingAgents Agents/CCS + $workingTls TL)$fmPart")
            }
        } else {
            lines.add("Date Scope: *${DefaultRosterData.ROSTER_MONTH_LABEL}*")
        }

        lines.add("")
        if (scopeGroups.isEmpty()) {
            lines.add("No unplanned leave (MC / EL / CL / HL / MSR) reported.")
            lines.add("")
            lines.add("*Reported by:* $tlLabel")
            return lines.joinToString("\n")
        }

        val staffWord = if (scopeGroups.size == 1) "1 staff" else "${scopeGroups.size} staff"
        lines.add("*Unplanned Leave / MC ($staffWord):*")

        val codeCounts = linkedMapOf<String, Int>()
        scopeGroups.forEachIndexed { idx, g ->
            val staff = staffByRow[g.row]
            val unitLabel = buildList {
                staff?.staffId?.takeIf { it.isNotBlank() }?.let { add(it) }
                staff?.group?.takeIf { it.isNotBlank() }?.let { add(it) }
            }.takeIf { it.isNotEmpty() }?.joinToString(" • ")?.let { " ($it)" }.orEmpty()
            val leaveSummary = if (dateFilterIndex != null) {
                g.entries.joinToString(" / ") { "*${it.code}*" }
            } else {
                g.entries.joinToString(", ") { "${it.dateText.substringBefore(" (")}: *${it.code}*" }
            }
            lines.add("${idx + 1}. *${g.cleanName}*$unitLabel — $leaveSummary")

            if (includeHeadcountAndNotes) {
                val noteParts = g.entries.mapNotNull { entry ->
                    val coord = DefaultRosterData.COL_LETTERS.getOrNull(entry.dayIndex)?.let { "$it${g.row}" }
                        ?: return@mapNotNull null
                    val rawNote = snapshot.comments[coord]?.text?.replace("\n", " ")?.trim().orEmpty()
                    if (rawNote.isEmpty()) null
                    else if (g.entries.size > 1) "${entry.dateText.substringBefore(" (")}: $rawNote"
                    else rawNote
                }.distinct()
                if (noteParts.isNotEmpty()) {
                    lines.add("   • Reason: ${noteParts.joinToString("; ")}")
                }
            }

            lines.add("   • Return: ${g.nextWorkingDay} • ESS Due < 11:00 AM")
            g.entries.forEach { entry ->
                codeCounts[entry.code] = (codeCounts[entry.code] ?: 0) + 1
            }
        }

        val orderedCodes = listOf("MC", "EL", "CL", "HL", "MSR")
        val summaryParts = buildList {
            orderedCodes.forEach { code ->
                val count = codeCounts[code] ?: 0
                if (count > 0) add("$code: $count")
            }
            codeCounts.forEach { (code, count) ->
                if (code !in orderedCodes && count > 0) add("$code: $count")
            }
        }

        lines.add("")
        if (summaryParts.isNotEmpty()) {
            lines.add("*Summary:* ${summaryParts.joinToString(" | ")}")
        }
        lines.add("*Reported by:* $tlLabel")
        return lines.joinToString("\n")
    }

    fun buildOtTrackerWhatsAppText(snapshot: RosterSnapshot): String {
        val sb = StringBuilder()
        sb.append("OT TRACKER ${DefaultRosterData.ROSTER_MONTH_LABEL.uppercase()}\n")
        val allStaffByRow = snapshot.allStaff.associateBy { it.row }

        DefaultRosterData.DATES.forEachIndexed { dIdx, _ ->
            val dayNum = (dIdx + 1).toString().padStart(2, '0')
            sb.append("\n$dayNum/01/${DefaultRosterData.ROSTER_YEAR}\n")
            val dayEntries = snapshot.allStaff.mapNotNull { staff ->
                val ot = snapshot.otEntryFor(staff.row, dIdx) ?: return@mapNotNull null
                val displayName = allStaffByRow[staff.row]?.cleanName ?: staff.cleanName
                displayName to ot.timeRange
            }
            if (dayEntries.isEmpty()) {
                sb.append("1.\n")
            } else {
                dayEntries.forEachIndexed { idx, (name, timeRange) ->
                    sb.append("${idx + 1}. $name : $timeRange\n")
                }
            }
        }
        return sb.toString().trimEnd()
    }

    fun buildDayDeploymentWhatsAppText(snapshot: RosterSnapshot, dayIndex: Int): String {
        val dIdx = dayIndex.coerceIn(0, DefaultRosterData.DATES.lastIndex)
        val dt = DefaultRosterData.DATES[dIdx]
        val sb = StringBuilder()
        sb.append("*AGROBANK CONTACT CENTRE — DAILY DEPLOYMENT*\n")
        sb.append("Date: *${dt.dateLabel}-${DefaultRosterData.ROSTER_YEAR} (${dt.dayOfWeek})*")
        if (dt.event.isNotEmpty()) sb.append(" • _${dt.event}_")
        sb.append("\n")

        val fms = snapshot.floorManagerRows.mapNotNull { fm ->
            val person = fm.days.getOrElse(dIdx) { "" }.trim()
            if (person.isNotEmpty()) "${fm.label.replace("Floor Manager ", "")}: *$person*" else null
        }
        if (fms.isNotEmpty()) {
            sb.append("Floor Mgr: ${fms.joinToString(" | ")}\n")
        }

        val workingAll = snapshot.allStaff.filter {
            RosterLogic.isOnDutyShift(it.days.getOrElse(dIdx) { "" })
        }
        val workingTls = workingAll.filter { it.group == "TL" }
        val workingAgents = workingAll.filter { it.group != "TL" }

        sb.append("Working Today: *${workingAll.size}* (${workingAgents.size} Agents/CCS + ${workingTls.size} TL)\n")

        if (workingTls.isNotEmpty()) {
            sb.append("\n*TEAM LEADER (TL):*\n")
            workingTls.forEach { tl ->
                val sh = tl.days.getOrElse(dIdx) { "" }.trim()
                val ot = snapshot.otEntryFor(tl.row, dIdx)
                val otPart = if (ot != null) " [OT: ${ot.timeRange}]" else ""
                sb.append("• ${tl.cleanName} — $sh$otPart\n")
            }
        }

        val shiftGroups = RosterLogic.sortShiftKeys(
            workingAgents.map { it.days.getOrElse(dIdx) { "" }.trim() }.toSet()
        )
        shiftGroups.forEach { sh ->
            val members = workingAgents.filter { it.days.getOrElse(dIdx) { "" }.trim() == sh }
            sb.append("\n*$sh (${members.size}):*\n")
            members.forEach { st ->
                val ot = snapshot.otEntryFor(st.row, dIdx)
                val otPart = if (ot != null) " [OT: ${ot.timeRange}]" else ""
                sb.append("• ${st.cleanName} (${st.group})$otPart\n")
            }
        }

        val awayAll = snapshot.allStaff.filter {
            !RosterLogic.isOnDutyShift(it.days.getOrElse(dIdx) { "" })
        }
        val onLeave = awayAll.filter { RosterLogic.isLeaveCode(it.days.getOrElse(dIdx) { "" }) }
        val offPh = awayAll.filterNot { RosterLogic.isLeaveCode(it.days.getOrElse(dIdx) { "" }) }

        if (onLeave.isNotEmpty()) {
            val list = onLeave.joinToString(", ") { "${it.cleanName} (${it.days.getOrElse(dIdx) { "" }.trim()})" }
            sb.append("\n*On Leave (${onLeave.size}):* $list\n")
        }
        if (offPh.isNotEmpty()) {
            val list = offPh.joinToString(", ") { "${it.cleanName} (${it.days.getOrElse(dIdx) { "" }.trim()})" }
            sb.append("*OFF / PH (${offPh.size}):* $list\n")
        }

        return sb.toString().trimEnd()
    }
}
