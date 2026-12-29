package com.example.data

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.Shift10AmBg
import com.example.ui.theme.Shift11AmBg
import com.example.ui.theme.Shift7AmBg
import com.example.ui.theme.Shift8AmBg
import com.example.ui.theme.Shift9AmBg
import com.example.ui.theme.ShiftBizBg
import com.example.ui.theme.ShiftBizBorder
import com.example.ui.theme.ShiftBizText
import com.example.ui.theme.ShiftLeaveBg
import com.example.ui.theme.ShiftMlBg
import com.example.ui.theme.ShiftOffBg
import com.example.ui.theme.ShiftOffBorder
import com.example.ui.theme.ShiftOffText
import com.example.ui.theme.ShiftPhBg
import com.example.ui.theme.ShiftWfhBg
import com.example.ui.theme.AgroTextOnDark

@Immutable
data class RosterDate(
    val dateLabel: String,
    val dayOfWeek: String,
    val event: String = ""
)

@Immutable
data class RosterComment(
    val author: String,
    val staff: String,
    val text: String
)

@Immutable
data class OtEntry(
    val timeRange: String,
    val hours: Double,
    val updatedBy: String = RosterLogic.DEFAULT_AUTHOR,
    val note: String = ""
)

@Immutable
data class StaffRow(
    val row: Int,
    val group: String,
    val name: String,
    val days: List<String>,
    val stats: List<Int>
) {
    val cleanName: String
        get() = name.replace(" - AGRONETBIZ Hotline", "")

    val isHotline: Boolean
        get() = group.contains("BIZ")

    val workDays: Int get() = stats.getOrElse(6) { 0 }
    val offDays: Int get() = stats.getOrElse(5) { 0 }
    val leaveDays: Int get() = stats.getOrElse(7) { 0 }

    val reportName: String
        get() = name.replace(" - AGRONETBIZ Hotline", " (Agronetbiz)").trim()

    val staffId: String
        get() = DefaultRosterData.STAFF_DIRECTORY[row]?.first.orEmpty()

    val fullName: String
        get() = DefaultRosterData.STAFF_DIRECTORY[row]?.second.orEmpty()

    fun matchesSearchQuery(queryLower: String): Boolean {
        if (queryLower.isEmpty()) return true
        return name.lowercase().contains(queryLower) ||
            staffId.lowercase().contains(queryLower) ||
            fullName.lowercase().contains(queryLower)
    }
}

@Immutable
data class FloorManagerRow(
    val label: String,
    val days: List<String>
)

@Immutable
data class AdminChangeLog(
    val timestamp: Long,
    val timeText: String,
    val type: String, // SHIFT, NOTE, FM, BACKUP
    val staff: String = "",
    val unit: String = "",
    val date: String = "",
    val from: String = "",
    val to: String = "",
    val detail: String = ""
)

@Immutable
data class RosterSnapshot(
    val updatedAt: Long = 0L,
    val comments: Map<String, RosterComment>,
    val otEntries: Map<String, OtEntry> = emptyMap(),
    val mainRows: List<StaffRow>,
    val ccsTlRows: List<StaffRow>,
    val floorManagerRows: List<FloorManagerRow>,
    val changeLogs: List<AdminChangeLog>
) {
    val allStaff: List<StaffRow>
        get() = mainRows + ccsTlRows

    val staffSections: List<Pair<String, List<StaffRow>>>
        get() = listOf(
            "BANGI" to mainRows.filter { it.group.startsWith("BANGI") },
            "HQ (Tingkat 16)" to mainRows.filter { it.group.startsWith("HQ") },
            "CCS" to ccsTlRows.filter { it.group.startsWith("CCS") },
            "Team Leader" to ccsTlRows.filter { it.group == "TL" }
        )

    fun otEntryFor(staffRow: Int, dayIndex: Int): OtEntry? {
        val col = DefaultRosterData.COL_LETTERS.getOrNull(dayIndex) ?: return null
        return otEntries["$col$staffRow"]
    }

    fun totalOtHoursForStaff(staffRow: Int): Double {
        var sum = 0.0
        for (dIdx in DefaultRosterData.DATES.indices) {
            sum += otEntryFor(staffRow, dIdx)?.hours ?: 0.0
        }
        return sum
    }

    fun totalOtDaysForStaff(staffRow: Int): Int {
        var count = 0
        for (dIdx in DefaultRosterData.DATES.indices) {
            if (otEntryFor(staffRow, dIdx) != null) count++
        }
        return count
    }

    fun totalOtHoursAll(): Double = otEntries.values.sumOf { it.hours }
}

@Immutable
data class ShiftPalette(
    val bg: Color,
    val border: Color,
    val text: Color
)

@Immutable
data class UnplannedLeaveEntry(
    val dayIndex: Int,
    val dateText: String,
    val code: String
)

@Immutable
data class UnplannedStaffGroup(
    val row: Int,
    val cleanName: String,
    val entries: List<UnplannedLeaveEntry>,
    val nextWorkingDay: String
)

object RosterLogic {
    const val DEFAULT_AUTHOR = "MOHD AINOL ADLI BIN ABDUL RAHMAN"
    const val ADMIN_PASSWORD = "0123"

    val LEAVE_CODES = setOf(
        "AL", "0.5 AL", "AL/RL", "AL/URL", "RL", "URL", "BL", "ML",
        "CL", "HL", "MC", "EL", "MG", "MRG", "PL", "H", "MSR"
    )

    val UNPLANNED_LEAVE_CODES = setOf("MC", "EL", "CL", "HL", "MSR")

    val SHIFT_ORDER = listOf(
        "7AM", "8AM", "9AM", "10AM", "11AM", "Biz", "WFH", "T", "PH",
        "AL", "0.5 AL", "AL/RL", "AL/URL", "RL", "URL", "BL", "ML", "MC", "CL", "EL", "HL", "MSR", "MG", "OFF"
    )

    val ADMIN_QUICK_SHIFTS = listOf(
        "7AM", "8AM", "9AM", "10AM", "11AM", "Biz", "WFH", "T", "OFF", "PH",
        "AL", "0.5 AL", "AL/RL", "AL/URL", "RL", "URL", "BL", "ML", "MC", "CL", "EL", "HL", "MSR", "MG"
    )

    fun isLeaveCode(value: String?): Boolean =
        LEAVE_CODES.contains(value?.trim().orEmpty())

    fun isOnDutyShift(value: String?): Boolean {
        val s = value?.trim().orEmpty()
        return s.isNotEmpty() && !isLeaveCode(s) && s != "0" && s != "OFF" && s != "PH"
    }

    fun matchesShiftFilter(shiftVal: String?, filterVal: String): Boolean {
        val s = shiftVal?.trim().orEmpty()
        if (s.isEmpty()) return false
        return when (filterVal) {
            "all" -> true
            "LEAVE" -> isLeaveCode(s)
            "WORKING" -> isOnDutyShift(s)
            else -> s == filterVal
        }
    }

    fun getShiftPalette(value: String?): ShiftPalette {
        val v = value?.trim().orEmpty()
        return when {
            v == "7AM" -> ShiftPalette(Shift7AmBg, Shift7AmBg, AgroTextOnDark)
            v == "8AM" -> ShiftPalette(Shift8AmBg, Shift8AmBg, AgroTextOnDark)
            v == "9AM" -> ShiftPalette(Shift9AmBg, Shift9AmBg, AgroTextOnDark)
            v == "10AM" -> ShiftPalette(Shift10AmBg, Shift10AmBg, AgroTextOnDark)
            v == "11AM" -> ShiftPalette(Shift11AmBg, Shift11AmBg, AgroTextOnDark)
            v == "0" || v == "OFF" -> ShiftPalette(ShiftOffBg, ShiftOffBorder, ShiftOffText)
            v == "Biz" -> ShiftPalette(ShiftBizBg, ShiftBizBorder, ShiftBizText)
            v == "PH" -> ShiftPalette(ShiftPhBg, ShiftPhBg, AgroTextOnDark)
            v == "WFH" || v == "T" -> ShiftPalette(ShiftWfhBg, ShiftWfhBg, AgroTextOnDark)
            v == "ML" || v == "MC" -> ShiftPalette(ShiftMlBg, ShiftMlBg, AgroTextOnDark)
            isLeaveCode(v) -> ShiftPalette(ShiftLeaveBg, ShiftLeaveBg, AgroTextOnDark)
            else -> ShiftPalette(ShiftOffBg, ShiftOffBorder, ShiftOffText)
        }
    }

    fun classifyStatBucket(value: String?, isBizStaff: Boolean): String? {
        val s = value?.trim().orEmpty()
        if (s.isEmpty()) return null
        if (s == "OFF" || s == "0") return "off"
        if (s in setOf("7AM", "8AM", "9AM", "10AM", "11AM", "WFH", "T")) return "work"
        if (s == "Biz") return if (isBizStaff) null else "work"
        if (s in setOf("AL", "AL/RL", "AL/URL", "RL", "BL", "ML", "CL", "EL", "HL", "MG", "MRG", "MC", "PL", "H", "MSR")) return "leave"
        return null
    }

    fun withUpdatedStatDelta(staff: StaffRow, oldVal: String, newVal: String, newDays: List<String>): StaffRow {
        val updatedStats = staff.stats.toMutableList()
        while (updatedStats.size <= 7) updatedStats.add(0)
        val isBiz = staff.group.contains("BIZ")
        val oldBucket = classifyStatBucket(oldVal, isBiz)
        val newBucket = classifyStatBucket(newVal, isBiz)
        if (oldBucket != newBucket) {
            when (oldBucket) {
                "off" -> updatedStats[5] = (updatedStats[5] - 1).coerceAtLeast(0)
                "work" -> updatedStats[6] = (updatedStats[6] - 1).coerceAtLeast(0)
                "leave" -> updatedStats[7] = (updatedStats[7] - 1).coerceAtLeast(0)
            }
            when (newBucket) {
                "off" -> updatedStats[5] = updatedStats[5] + 1
                "work" -> updatedStats[6] = updatedStats[6] + 1
                "leave" -> updatedStats[7] = updatedStats[7] + 1
            }
        }
        return staff.copy(days = newDays, stats = updatedStats)
    }

    fun getFloorManagerSummaryParts(item: StaffRow, floorManagerRows: List<FloorManagerRow>): List<String> {
        val lower = item.name.lowercase()
        val shortKey = when {
            lower.contains("ainol") -> "ainol"
            lower.contains("hazim") -> "hazim"
            lower.contains("zai") -> "zai"
            else -> return emptyList()
        }
        val parts = mutableListOf<String>()
        floorManagerRows.forEach { fm ->
            val count = fm.days.count { it.equals(shortKey, ignoreCase = true) }
            if (count > 0) {
                parts.add("${fm.label.replace("Floor Manager ", "")}: ${count}d")
            }
        }
        return parts
    }

    fun sortShiftKeys(keys: Collection<String>): List<String> {
        return keys.sortedWith { a, b ->
            val ia = SHIFT_ORDER.indexOf(a)
            val ib = SHIFT_ORDER.indexOf(b)
            when {
                ia == -1 && ib == -1 -> a.compareTo(b)
                ia == -1 -> 1
                ib == -1 -> -1
                else -> ia.compareTo(ib)
            }
        }
    }

    fun countOnDutyShifts(
        staffList: List<StaffRow>,
        dateIndices: List<Int>,
        shiftFilter: String
    ): Int {
        var dutyCount = 0
        staffList.forEach { item ->
            dateIndices.forEach { idx ->
                val s = item.days.getOrElse(idx) { "" }.trim()
                if (isOnDutyShift(s) && (shiftFilter == "all" || matchesShiftFilter(s, shiftFilter))) {
                    dutyCount++
                }
            }
        }
        return dutyCount
    }

    fun getDetectedUnplannedStaffGroups(
        staffList: List<StaffRow>,
        dateFilterIndex: Int?,
        typeFilter: String
    ): List<UnplannedStaffGroup> {
        val groups = mutableListOf<UnplannedStaffGroup>()
        staffList.forEach { item ->
            val entries = mutableListOf<UnplannedLeaveEntry>()
            item.days.forEachIndexed { idx, code ->
                if (dateFilterIndex != null && idx != dateFilterIndex) return@forEachIndexed
                val c = code.trim()
                if (!UNPLANNED_LEAVE_CODES.contains(c)) return@forEachIndexed
                if (typeFilter != "ALL" && c != typeFilter) return@forEachIndexed
                val dt = DefaultRosterData.DATES[idx]
                entries.add(UnplannedLeaveEntry(idx, "${dt.dateLabel} (${dt.dayOfWeek})", c))
            }
            if (entries.isNotEmpty()) {
                val lastIdx = entries.last().dayIndex
                var nextWork = "your next working day"
                for (j in (lastIdx + 1) until DefaultRosterData.DATES.size) {
                    if (isOnDutyShift(item.days.getOrElse(j) { "" })) {
                        val dt = DefaultRosterData.DATES[j]
                        nextWork = "${dt.dateLabel}-${DefaultRosterData.ROSTER_YEAR} (${dt.dayOfWeek})"
                        break
                    }
                }
                groups.add(
                    UnplannedStaffGroup(
                        row = item.row,
                        cleanName = item.cleanName,
                        entries = entries,
                        nextWorkingDay = nextWork
                    )
                )
            }
        }
        return groups
    }

    private val OT_SEGMENT_REGEX = Regex(
        """(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm)?\s*[-–to]+\s*(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm)?""",
        RegexOption.IGNORE_CASE
    )

    fun parseOtHours(timeRange: String): Double {
        val trimmed = timeRange.trim()
        if (trimmed.isEmpty()) return 0.0

        var totalMinutes = 0
        OT_SEGMENT_REGEX.findAll(trimmed).forEach { m ->
            val sH = m.groupValues[1].toIntOrNull() ?: return@forEach
            val sM = m.groupValues[2].toIntOrNull() ?: 0
            val sSuffix = m.groupValues[3].lowercase()
            val eH = m.groupValues[4].toIntOrNull() ?: return@forEach
            val eM = m.groupValues[5].toIntOrNull() ?: 0
            val eSuffix = m.groupValues[6].lowercase()

            val inferredStartSuffix = sSuffix.ifEmpty { eSuffix }
            val startMin = toMinutesOfDay(sH, sM, inferredStartSuffix)
            var endMin = toMinutesOfDay(eH, eM, eSuffix.ifEmpty { sSuffix })

            // Handle cases like "11am-1pm" or "9am-3:30pm" or omitted suffix crossing 12
            if (endMin <= startMin) {
                endMin += 12 * 60
            }
            if (endMin > startMin && (endMin - startMin) <= 16 * 60) {
                totalMinutes += (endMin - startMin)
            }
        }
        return kotlin.math.round((totalMinutes / 60.0) * 100.0) / 100.0
    }

    private fun toMinutesOfDay(hourRaw: Int, minRaw: Int, suffix: String): Int {
        val h = when (suffix) {
            "am" -> if (hourRaw == 12) 0 else hourRaw
            "pm" -> if (hourRaw < 12) hourRaw + 12 else hourRaw
            else -> hourRaw
        }
        return h * 60 + minRaw
    }

    fun formatOtHours(hours: Double): String {
        val rounded = kotlin.math.round(hours * 100.0) / 100.0
        val whole = rounded.toInt()
        return if (kotlin.math.abs(rounded - whole) < 0.01) {
            "${whole}h"
        } else {
            val oneDec = kotlin.math.round(rounded * 10.0) / 10.0
            if (kotlin.math.abs(rounded - oneDec) < 0.01) {
                "${oneDec}h"
            } else {
                String.format(java.util.Locale.US, "%.2fh", rounded)
            }
        }
    }
}
