package com.example.domain

import androidx.compose.runtime.Immutable
import com.example.data.DefaultRosterData
import com.example.data.RosterLogic
import com.example.data.RosterSnapshot
import com.example.data.StaffRow
import java.util.Locale

@Immutable
data class ParsedImportEntry(
    val id: String,
    val chatName: String,
    val senderLabel: String,
    val matchedStaffRow: Int?,
    val matchedRosterName: String?,
    val matchedUnit: String?,
    val dayIndex: Int, // 0..30 (Jan 1..Jan 31, 2027)
    val dateLabel: String,
    val leaveCode: String, // MC, EL, CL, HL, MSR, OT, or "" for Timeslip
    val isTimeslip: Boolean,
    val isOt: Boolean = false,
    val otTimeRange: String = "",
    val otHours: Double = 0.0,
    val wasOverwrittenInChat: Boolean = false,
    val reason: String,
    val noteToApply: String,
    val currentShift: String,
    val proposedShift: String, // same as currentShift if Timeslip or OT
    val existingNote: String,
    val isAlreadySynced: Boolean,
    val isSelected: Boolean
)

@Immutable
data class UnmatchedImportEntry(
    val id: String,
    val chatName: String,
    val senderLabel: String,
    val dayIndices: List<Int>,
    val dateSummary: String,
    val leaveType: String,
    val isOt: Boolean = false,
    val otTimeSummary: String = "",
    val otTotalHours: Double = 0.0,
    val reason: String
)

@Immutable
data class WhatsAppImportPreview(
    val fileName: String,
    val matchedEntries: List<ParsedImportEntry>,
    val unmatchedEntries: List<UnmatchedImportEntry>,
    val totalNoticesScanned: Int,
    val ignoredNonDec2026Count: Int,
    val hasLeaveEntries: Boolean = false,
    val hasOtEntries: Boolean = false
)

private data class RawMessageBlock(
    val headerYear: Int?, // e.g., 2026, 2025
    val headerMonth: Int?,
    val sender: String,
    val body: String,
    val orderIndex: Int
)

private data class ConsolidatedNotice(
    val chatName: String,
    val senderLabel: String,
    val matchedStaff: StaffRow?,
    val dayIndex: Int,
    val leaveCode: String,
    val isTimeslip: Boolean,
    val isOt: Boolean,
    val otTimeRange: String,
    val otHours: Double,
    val wasOverwrittenInChat: Boolean,
    val daysRaw: String,
    val reason: String,
    val orderIndex: Int
)

object WhatsAppTxtImporter {

    // WhatsApp header formats:
    // 1) [12/1/26, 6:54:56 AM] Sender Name: message
    // 2) 12/1/26, 6:54 AM - Sender Name: message
    private val BRACKET_HEADER_REGEX = Regex(
        """^\[(\d{1,2})/(\d{1,2})/(\d{2,4}),\s+[^\]]+\]\s*([^:]+):\s*(.*)$"""
    )
    private val DASH_HEADER_REGEX = Regex(
        """^(\d{1,2})/(\d{1,2})/(\d{2,4}),\s+\d{1,2}:\d{2}(?::\d{2})?(?:\s*[APap][Mm])?\s*-\s*([^:]+):\s*(.*)$"""
    )

    private val NAME_LINE_REGEX = Regex("""(?i)^name\s*:\s*(.+)$""")
    private val DATE_LINE_REGEX = Regex("""(?i)^date\s*:\s*(.+)$""")
    private val DAYS_LINE_REGEX = Regex("""(?i)^number\s+of\s+days?(?:\(s\))?\s*:\s*(.*)$""")
    private val LEAVE_TYPE_LINE_REGEX = Regex("""(?i)^leave\s+type\s*:\s*(.+)$""")
    private val REASON_LINE_REGEX = Regex("""(?i)^reason\s*:\s*(.*)$""")

    // OT Tracker regexes
    private val OT_DATE_HEADER_REGEX = Regex("""^\s*(\d{1,2})/(\d{1,2})(?:/(\d{2,4}))?\s*$""")
    private val OT_NUMBERED_PREFIX_REGEX = Regex("""^\s*\d+\s*[.)]\s*(.*)$""")
    private val OT_TIME_START_REGEX = Regex(
        """\b\d{1,2}(?:[:.]\d{2})?\s*(?:am|pm)?\s*[-–]\s*\d{1,2}""",
        RegexOption.IGNORE_CASE
    )

    private val STOP_REASON_PREFIXES = listOf(
        "ytd", "mc:", "mc :", "el:", "el :", "hl:", "hl :", "cl:", "cl :", "msr:", "msr :",
        "total yearly", "sorry for", "i apologize", "leave(s) will be updated", "thank you", "terima kasih"
    )

    // Explicit alias keys for reliable roster matching (normalized lowercase tokens/substrings).
    // IMPORTANT: Keep "mohamad alif" / "alif khandi" distinct from "alif zikry".
    private val STAFF_ALIASES: Map<Int, List<String>> = mapOf(
        6 to listOf("nor shuhada", "shuhada"),
        7 to listOf("mohamad muzaffar", "muzaffar", "muz"),
        8 to listOf("shazana atiqah", "shasya", "shazana"),
        9 to listOf("nurul ashikhin", "ashikhin", "ashikin"),
        10 to listOf("iqmal shafiq", "iqmal"),
        11 to listOf("nur dalilah", "dalilah"),
        12 to listOf("zaid bin ab hadi", "zaid ab hadi", "zaid"),
        13 to listOf("ahmad mujahid", "mujahid"),
        15 to listOf("wahida", "wahida ahmad"),
        16 to listOf("yusrina natasya", "natasya", "yusrina"),
        17 to listOf("muhamad adib", "muhammad adib", "adib"),
        18 to listOf("mohammad al asraff", "al asraff", "asraff"),
        19 to listOf("sapira"),
        20 to listOf("amir nurdin", "anb"),
        21 to listOf("faiz ariffin", "faiz"),
        22 to listOf("aziella"),
        23 to listOf("adam muzni"),
        24 to listOf("sharifah nadia", "nadia"),
        25 to listOf("amir syahmi", "amir syah"),
        26 to listOf("auni"),
        27 to listOf("alif zikry"),
        28 to listOf("fatin nadwa", "nadwa"),
        29 to listOf("nik nur batrisyia", "batrisyia"),
        41 to listOf("aliff khandi", "alif khandi", "mohamad alif"),
        42 to listOf("syamil"),
        43 to listOf("amirul asyraf"),
        44 to listOf("azwan"),
        52 to listOf("hazim asri", "hazim"),
        53 to listOf("zaidatul afiqah", "zaidatul"),
        54 to listOf("mohd ainol adli", "ainol adli", "mohd ainol", "ainol")
    )

    fun parseWhatsAppChatTxt(
        rawText: String,
        fileName: String,
        snapshot: RosterSnapshot
    ): WhatsAppImportPreview {
        val cleaned = rawText
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .replace("\uFEFF", "")
            .replace("\u200E", "")
            .replace("\u200F", "")
            .replace("\u202A", "")
            .replace("\u202C", "")
            .replace("\u2060", "")
            .replace("\u200B", "")
            .replace("\u200C", "")
            .replace("\u200D", "")

        val blocks = splitIntoMessages(cleaned)
        val staffList = snapshot.allStaff

        var totalNoticesScanned = 0
        var ignoredNonDec2026Count = 0

        // Leave notices consolidated by (STAFF_<row>_<day>)
        val consolidatedMatchedLeave = linkedMapOf<String, ConsolidatedNotice>()
        val consolidatedUnmatchedLeave = linkedMapOf<String, MutableMap<Int, ConsolidatedNotice>>()

        // OT tracker entries consolidated by (OT_STAFF_<row>_<day>) across tracker blocks
        // so overwritten entries from earlier messages are preserved and flagged.
        val consolidatedMatchedOt = linkedMapOf<String, ConsolidatedNotice>()
        val consolidatedUnmatchedOt = linkedMapOf<String, MutableMap<Int, ConsolidatedNotice>>()
        val otKeysInLatestTracker = mutableSetOf<String>()
        var latestOtTrackerOrder = -1

        // Pre-scan to locate the latest Jan 2027 OT Tracker block orderIndex
        val decOtBlocks = mutableSetOf<Int>()
        for (block in blocks) {
            if (isDec2026OtTrackerBlock(block)) {
                decOtBlocks.add(block.orderIndex)
                if (block.orderIndex > latestOtTrackerOrder) {
                    latestOtTrackerOrder = block.orderIndex
                }
            }
        }

        for (block in blocks) {
            val bodyTrimmed = block.body.trim()
            if (bodyTrimmed.isEmpty()) continue

            // --- Case A: OT TRACKER block ---
            if (bodyTrimmed.contains("ot tracker", ignoreCase = true)) {
                if (!decOtBlocks.contains(block.orderIndex)) {
                    ignoredNonDec2026Count++
                    continue
                }

                val isLatestTracker = block.orderIndex == latestOtTrackerOrder
                var curDayIndex: Int? = null
                val lines = bodyTrimmed.lines()

                for (rawLine in lines) {
                    val line = rawLine.trim()
                    if (line.isEmpty()) continue

                    val dateMatch = OT_DATE_HEADER_REGEX.matchEntire(line)
                    if (dateMatch != null) {
                        val d = dateMatch.groupValues[1].toIntOrNull()
                        val m = dateMatch.groupValues[2].toIntOrNull()
                        val y = parseYearOrNull(dateMatch.groupValues[3], block.headerYear ?: 2027)
                        curDayIndex = if (d != null && m == 1 && y == 2027 && d in 1..31) d - 1 else null
                        continue
                    }

                    val dIdx = curDayIndex ?: continue
                    val itemMatch = OT_NUMBERED_PREFIX_REGEX.matchEntire(line) ?: continue
                    val payload = itemMatch.groupValues[1].trim()
                    if (payload.isEmpty()) continue

                    val timeMatch = OT_TIME_START_REGEX.find(payload) ?: continue
                    val rawName = payload.substring(0, timeMatch.range.first)
                        .trim()
                        .trimEnd(':', '-', '–')
                        .trim()
                    val rawTime = payload.substring(timeMatch.range.first).trim()
                    if (rawName.isEmpty() || rawTime.isEmpty()) continue

                    totalNoticesScanned++
                    val parsedHours = RosterLogic.parseOtHours(rawTime)
                    val matchedStaff = matchStaffRow(
                        rawName = rawName,
                        senderLabel = block.sender,
                        staffList = staffList,
                        allowSenderFallback = false
                    )

                    val entry = ConsolidatedNotice(
                        chatName = rawName,
                        senderLabel = block.sender,
                        matchedStaff = matchedStaff,
                        dayIndex = dIdx,
                        leaveCode = "OT",
                        isTimeslip = false,
                        isOt = true,
                        otTimeRange = rawTime,
                        otHours = parsedHours,
                        wasOverwrittenInChat = false,
                        daysRaw = RosterLogic.formatOtHours(parsedHours),
                        reason = "",
                        orderIndex = block.orderIndex
                    )

                    if (matchedStaff != null) {
                        val key = "OT_${matchedStaff.row}_$dIdx"
                        consolidatedMatchedOt[key] = entry
                        if (isLatestTracker) otKeysInLatestTracker.add(key)
                    } else {
                        val normKey = normalizePersonKey(rawName)
                        val mapForPerson = consolidatedUnmatchedOt.getOrPut(normKey) { linkedMapOf() }
                        mapForPerson[dIdx] = entry
                        if (isLatestTracker) otKeysInLatestTracker.add("UN_${normKey}_$dIdx")
                    }
                }
                continue
            }

            // --- Case B: Unplanned Leave Notice block ---
            val isNoticeHeader = bodyTrimmed.contains("unplanned leave notice", ignoreCase = true)
            val lines = bodyTrimmed.lines().map { it.trim() }

            var rawName = ""
            var rawDate = ""
            var rawDays = ""
            var rawType = ""
            val reasonBuilder = StringBuilder()
            var collectingReason = false

            for (line in lines) {
                val strippedLine = line
                    .removePrefix("<image omitted>")
                    .removePrefix("<Media omitted>")
                    .trim()
                if (strippedLine.isEmpty()) {
                    if (collectingReason && reasonBuilder.isNotEmpty()) collectingReason = false
                    continue
                }

                NAME_LINE_REGEX.matchEntire(strippedLine)?.let {
                    rawName = it.groupValues[1].trim()
                    collectingReason = false
                    return@let
                } ?: DATE_LINE_REGEX.matchEntire(strippedLine)?.let {
                    rawDate = it.groupValues[1].trim()
                    collectingReason = false
                    return@let
                } ?: DAYS_LINE_REGEX.matchEntire(strippedLine)?.let {
                    rawDays = it.groupValues[1].trim()
                    collectingReason = false
                    return@let
                } ?: LEAVE_TYPE_LINE_REGEX.matchEntire(strippedLine)?.let {
                    rawType = it.groupValues[1].trim()
                    collectingReason = false
                    return@let
                } ?: REASON_LINE_REGEX.matchEntire(strippedLine)?.let {
                    val r = it.groupValues[1].trim()
                    if (r.isNotEmpty()) reasonBuilder.append(r)
                    collectingReason = true
                    return@let
                } ?: run {
                    if (collectingReason) {
                        val lower = strippedLine.lowercase(Locale.US)
                        if (STOP_REASON_PREFIXES.any { lower.startsWith(it) }) {
                            collectingReason = false
                        } else {
                            if (reasonBuilder.isNotEmpty()) reasonBuilder.append(" ")
                            reasonBuilder.append(strippedLine)
                        }
                    }
                }
            }

            // Must look like an unplanned leave notice
            if (!isNoticeHeader && (rawName.isEmpty() || rawDate.isEmpty() || rawType.isEmpty())) {
                continue
            }
            if (rawName.isEmpty() || rawDate.isEmpty()) continue

            totalNoticesScanned++

            val decDays = extractDecember2026DayIndices(rawDate, block.headerYear)
            if (decDays.isEmpty()) {
                ignoredNonDec2026Count++
                continue
            }

            val (leaveCode, isTimeslip) = normalizeLeaveType(rawType)
            if (leaveCode.isEmpty() && !isTimeslip) {
                continue
            }

            val reasonClean = reasonBuilder.toString().trim()
            val matchedStaff = matchStaffRow(rawName, block.sender, staffList, allowSenderFallback = true)

            for (dIdx in decDays) {
                val entry = ConsolidatedNotice(
                    chatName = rawName,
                    senderLabel = block.sender,
                    matchedStaff = matchedStaff,
                    dayIndex = dIdx,
                    leaveCode = leaveCode,
                    isTimeslip = isTimeslip,
                    isOt = false,
                    otTimeRange = "",
                    otHours = 0.0,
                    wasOverwrittenInChat = false,
                    daysRaw = rawDays,
                    reason = reasonClean,
                    orderIndex = block.orderIndex
                )
                if (matchedStaff != null) {
                    val key = "STAFF_${matchedStaff.row}_$dIdx"
                    consolidatedMatchedLeave[key] = entry
                } else {
                    val normKey = normalizePersonKey(rawName)
                    val mapForPerson = consolidatedUnmatchedLeave.getOrPut(normKey) { linkedMapOf() }
                    mapForPerson[dIdx] = entry
                }
            }
        }

        val matchedLeavePreviews = consolidatedMatchedLeave.values
            .sortedWith(compareBy<ConsolidatedNotice> { it.dayIndex }.thenBy { it.matchedStaff?.row ?: 999 })
            .map { entry ->
                val staff = entry.matchedStaff!!
                val dIdx = entry.dayIndex
                val dt = DefaultRosterData.DATES[dIdx]
                val coord = DefaultRosterData.COL_LETTERS[dIdx] + staff.row
                val curShift = staff.days.getOrElse(dIdx) { "" }.trim()
                val existingNote = snapshot.comments[coord]?.text.orEmpty().trim()
                val noteToApply = buildNoteText(
                    reason = entry.reason,
                    leaveCode = entry.leaveCode,
                    isTimeslip = entry.isTimeslip,
                    daysRaw = entry.daysRaw
                )
                val proposedShift = if (entry.isTimeslip) curShift else entry.leaveCode

                val shiftAlreadyMatches = curShift.equals(proposedShift, ignoreCase = true)
                val noteAlreadyMatches = noteToApply.isEmpty() ||
                    existingNote.equals(noteToApply, ignoreCase = true) ||
                    existingNote.contains(noteToApply, ignoreCase = true)
                val alreadySynced = shiftAlreadyMatches && noteAlreadyMatches

                ParsedImportEntry(
                    id = "matched_${staff.row}_$dIdx",
                    chatName = entry.chatName,
                    senderLabel = entry.senderLabel,
                    matchedStaffRow = staff.row,
                    matchedRosterName = staff.cleanName,
                    matchedUnit = staff.group,
                    dayIndex = dIdx,
                    dateLabel = "${dt.dateLabel} (${dt.dayOfWeek})",
                    leaveCode = if (entry.isTimeslip) "Timeslip" else entry.leaveCode,
                    isTimeslip = entry.isTimeslip,
                    isOt = false,
                    reason = entry.reason,
                    noteToApply = noteToApply,
                    currentShift = curShift,
                    proposedShift = proposedShift,
                    existingNote = existingNote,
                    isAlreadySynced = alreadySynced,
                    isSelected = !alreadySynced
                )
            }

        val matchedOtPreviews = consolidatedMatchedOt.entries
            .sortedWith(compareBy<Map.Entry<String, ConsolidatedNotice>> { it.value.dayIndex }.thenBy { it.value.matchedStaff?.row ?: 999 })
            .map { (key, entry) ->
                val staff = entry.matchedStaff!!
                val dIdx = entry.dayIndex
                val dt = DefaultRosterData.DATES[dIdx]
                val coord = DefaultRosterData.COL_LETTERS[dIdx] + staff.row
                val curShift = staff.days.getOrElse(dIdx) { "" }.trim()
                val existingOt = snapshot.otEntries[coord]
                val existingNote = snapshot.comments[coord]?.text.orEmpty().trim()
                val wasOverwritten = latestOtTrackerOrder >= 0 && !otKeysInLatestTracker.contains(key)

                val alreadySynced = existingOt != null &&
                    existingOt.timeRange.equals(entry.otTimeRange, ignoreCase = true) &&
                    kotlin.math.abs(existingOt.hours - entry.otHours) < 0.01

                ParsedImportEntry(
                    id = "matched_ot_${staff.row}_$dIdx",
                    chatName = entry.chatName,
                    senderLabel = entry.senderLabel,
                    matchedStaffRow = staff.row,
                    matchedRosterName = staff.cleanName,
                    matchedUnit = staff.group,
                    dayIndex = dIdx,
                    dateLabel = "${dt.dateLabel} (${dt.dayOfWeek})",
                    leaveCode = "OT",
                    isTimeslip = false,
                    isOt = true,
                    otTimeRange = entry.otTimeRange,
                    otHours = entry.otHours,
                    wasOverwrittenInChat = wasOverwritten,
                    reason = if (wasOverwritten) "Recovered from earlier edit in chat" else "",
                    noteToApply = "",
                    currentShift = curShift,
                    proposedShift = curShift,
                    existingNote = existingNote,
                    isAlreadySynced = alreadySynced,
                    isSelected = !alreadySynced
                )
            }

        val unmatchedLeavePreviews = consolidatedUnmatchedLeave.entries
            .map { (normKey, dayMap) ->
                val ordered = dayMap.values.sortedBy { it.dayIndex }
                val latest = ordered.last()
                val dayIndices = ordered.map { it.dayIndex }
                val dateSummary = ordered.joinToString(", ") { e ->
                    val code = if (e.isTimeslip) "Timeslip" else e.leaveCode
                    "${DefaultRosterData.DATES[e.dayIndex].dateLabel} ($code)"
                }
                val typesSummary = ordered.map { if (it.isTimeslip) "Timeslip" else it.leaveCode }.distinct().joinToString("/")
                val reasonsSummary = ordered.mapNotNull { it.reason.takeIf { r -> r.isNotBlank() } }.distinct().joinToString(" | ")
                UnmatchedImportEntry(
                    id = "unmatched_$normKey",
                    chatName = latest.chatName,
                    senderLabel = latest.senderLabel,
                    dayIndices = dayIndices,
                    dateSummary = dateSummary,
                    leaveType = typesSummary,
                    isOt = false,
                    reason = reasonsSummary
                )
            }

        val unmatchedOtPreviews = consolidatedUnmatchedOt.entries
            .map { (normKey, dayMap) ->
                val ordered = dayMap.values.sortedBy { it.dayIndex }
                val latest = ordered.last()
                val dayIndices = ordered.map { it.dayIndex }
                val dateSummary = ordered.joinToString(", ") { e ->
                    "${DefaultRosterData.DATES[e.dayIndex].dateLabel} (${e.otTimeRange})"
                }
                val timeSummary = ordered.joinToString(" | ") { e ->
                    "${DefaultRosterData.DATES[e.dayIndex].dateLabel}: ${e.otTimeRange}"
                }
                val totalHrs = ordered.sumOf { it.otHours }
                UnmatchedImportEntry(
                    id = "unmatched_ot_$normKey",
                    chatName = latest.chatName,
                    senderLabel = latest.senderLabel,
                    dayIndices = dayIndices,
                    dateSummary = dateSummary,
                    leaveType = "OT",
                    isOt = true,
                    otTimeSummary = timeSummary,
                    otTotalHours = totalHrs,
                    reason = "OT Tracker (${RosterLogic.formatOtHours(totalHrs)})"
                )
            }

        val allMatched = (matchedLeavePreviews + matchedOtPreviews)
            .sortedWith(compareBy<ParsedImportEntry> { it.dayIndex }.thenBy { it.isOt }.thenBy { it.matchedStaffRow ?: 999 })
        val allUnmatched = (unmatchedLeavePreviews + unmatchedOtPreviews)
            .sortedBy { it.chatName.lowercase(Locale.US) }

        return WhatsAppImportPreview(
            fileName = fileName,
            matchedEntries = allMatched,
            unmatchedEntries = allUnmatched,
            totalNoticesScanned = totalNoticesScanned,
            ignoredNonDec2026Count = ignoredNonDec2026Count,
            hasLeaveEntries = matchedLeavePreviews.isNotEmpty() || unmatchedLeavePreviews.isNotEmpty(),
            hasOtEntries = matchedOtPreviews.isNotEmpty() || unmatchedOtPreviews.isNotEmpty()
        )
    }

    private fun isDec2026OtTrackerBlock(block: RawMessageBlock): Boolean {
        val body = block.body
        if (!body.contains("ot tracker", ignoreCase = true)) return false

        val firstLine = body.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        val hasJanWord = Regex("""\b(jan|january)\b""", RegexOption.IGNORE_CASE).containsMatchIn(firstLine)
        val hasOtherMonth = Regex(
            """\b(feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec|dis|february|march|april|june|july|august|september|october|november|december|disember)\b""",
            RegexOption.IGNORE_CASE
        ).containsMatchIn(firstLine)
        if (hasOtherMonth && !hasJanWord) return false

        val explicitYearMatch = Regex("""\b(20\d{2})\b""").find(firstLine)?.groupValues?.get(1)?.toIntOrNull()
        if (explicitYearMatch != null) {
            return explicitYearMatch == 2027 && (hasJanWord || !hasOtherMonth)
        }
        if (block.headerYear != null && block.headerYear != 2027) return false
        return hasJanWord || body.contains("/01/2027") || body.contains("/1/2027") ||
            body.contains("/01/27") || body.contains("/1/27")
    }

    private fun splitIntoMessages(text: String): List<RawMessageBlock> {
        val result = mutableListOf<RawMessageBlock>()
        var curYear: Int? = null
        var curMonth: Int? = null
        var curSender = ""
        val curBody = StringBuilder()
        var orderCounter = 0

        fun flushCurrent() {
            if (curBody.isNotEmpty() || curSender.isNotEmpty()) {
                result.add(
                    RawMessageBlock(
                        headerYear = curYear,
                        headerMonth = curMonth,
                        sender = curSender,
                        body = curBody.toString(),
                        orderIndex = orderCounter++
                    )
                )
                curBody.clear()
            }
        }

        text.lineSequence().forEach { line ->
            val match = BRACKET_HEADER_REGEX.matchEntire(line) ?: DASH_HEADER_REGEX.matchEntire(line)
            if (match != null) {
                flushCurrent()
                val p1 = match.groupValues[1].toIntOrNull()
                val p2 = match.groupValues[2].toIntOrNull()
                val rawYr = match.groupValues[3].toIntOrNull()
                curYear = when {
                    rawYr == null -> null
                    rawYr < 100 -> 2000 + rawYr
                    else -> rawYr
                }
                curMonth = when {
                    p1 != null && p1 > 12 -> p2
                    else -> p1
                }
                curSender = match.groupValues[4].trim()
                curBody.append(match.groupValues[5])
            } else {
                if (curBody.isNotEmpty()) curBody.append('\n')
                curBody.append(line)
            }
        }
        flushCurrent()
        return result
    }

    /**
     * Extracts 0-based day indices (0..30) strictly for January 2027.
     * Any date in 2025, 2026 (incl. December 2026), Feb 2027, or non-2027 returns empty.
     */
    internal fun extractDecember2026DayIndices(rawDate: String, messageHeaderYear: Int?): List<Int> {
        val text = rawDate.trim()
        if (text.isEmpty()) return emptyList()

        val hasExplicit2027 = Regex("""\b2027\b|/27\b|\bjan(?:uary)?\s*27\b""", RegexOption.IGNORE_CASE).containsMatchIn(text)
        if (messageHeaderYear != null && messageHeaderYear != 2027 && !hasExplicit2027) {
            return emptyList()
        }
        if (Regex("""\b202[0-68-9]\b|/2[0-68-9]\b""").containsMatchIn(text) && !hasExplicit2027) {
            return emptyList()
        }

        val days = linkedSetOf<Int>()

        // Case 1: Range with shared month/year like "02-04/01/2027" or "5 - 6/1/27"
        val sharedRangeRegex = Regex("""\b(\d{1,2})\s*[-–]\s*(\d{1,2})\s*/\s*0?1(?:\s*/\s*(2027|27))?\b""")
        val withoutSharedRanges = sharedRangeRegex.replace(text) { m ->
            val yrStr = m.groupValues[3]
            val yearOk = yrStr.isNotEmpty() || messageHeaderYear == 2027
            if (yearOk) {
                val start = m.groupValues[1].toIntOrNull()
                val end = m.groupValues[2].toIntOrNull()
                if (start != null && end != null && start in 1..31 && end in start..31) {
                    for (d in start..end) days.add(d - 1)
                }
            }
            " "
        }

        // Case 2: Named month range like "1-2 Jan 2027" or "02 - 04 January 2027"
        val namedRangeRegex = Regex(
            """\b(\d{1,2})\s*[-–]\s*(\d{1,2})\s+(?:jan|january)(?:\s*,?\s*(2027|27))?\b""",
            RegexOption.IGNORE_CASE
        )
        val withoutNamedRanges = namedRangeRegex.replace(withoutSharedRanges) { m ->
            val yrStr = m.groupValues[3]
            val yearOk = yrStr.isNotEmpty() || messageHeaderYear == 2027
            if (yearOk) {
                val start = m.groupValues[1].toIntOrNull()
                val end = m.groupValues[2].toIntOrNull()
                if (start != null && end != null && start in 1..31 && end in start..31) {
                    for (d in start..end) days.add(d - 1)
                }
            }
            " "
        }

        // Case 3: Full date range separated by '-' or 'to', e.g. "1/1/2027 - 2/1/2027"
        val fullSlashRangeRegex = Regex(
            """\b(\d{1,2})/(\d{1,2})(?:/(\d{2,4}))?\s*(?:-|–|\bto\b)\s*(\d{1,2})/(\d{1,2})(?:/(\d{2,4}))?\b""",
            RegexOption.IGNORE_CASE
        )
        val afterFullRange = fullSlashRangeRegex.replace(withoutNamedRanges) { m ->
            val d1 = m.groupValues[1].toIntOrNull()
            val m1 = m.groupValues[2].toIntOrNull()
            val y1 = parseYearOrNull(m.groupValues[3], messageHeaderYear)
            val d2 = m.groupValues[4].toIntOrNull()
            val m2 = m.groupValues[5].toIntOrNull()
            val y2 = parseYearOrNull(m.groupValues[6], y1 ?: messageHeaderYear)

            if (d1 != null && m1 == 1 && y1 == 2027 && d2 != null && m2 == 1 && y2 == 2027 &&
                d1 in 1..31 && d2 in d1..31
            ) {
                for (d in d1..d2) days.add(d - 1)
            } else {
                if (d1 != null && m1 == 1 && y1 == 2027 && d1 in 1..31) days.add(d1 - 1)
                if (d2 != null && m2 == 1 && y2 == 2027 && d2 in 1..31) days.add(d2 - 1)
            }
            " "
        }

        // Case 4: Individual slash dates like "1/1/2027", "08/01/2027", "8/1/27", "7/1"
        val singleSlashRegex = Regex("""\b(\d{1,2})/(\d{1,2})(?:/(\d{2,4}))?\b""")
        val afterSlash = singleSlashRegex.replace(afterFullRange) { m ->
            val d = m.groupValues[1].toIntOrNull()
            val mo = m.groupValues[2].toIntOrNull()
            val yr = parseYearOrNull(m.groupValues[3], messageHeaderYear)
            if (d != null && mo == 1 && yr == 2027 && d in 1..31) {
                days.add(d - 1)
            }
            " "
        }

        // Case 5: Single named month dates like "1 Jan 2027", "07 Jan 2027"
        val singleNamedRegex = Regex(
            """\b(\d{1,2})(?:st|nd|rd|th)?\s+(?:jan|january)(?:\s*,?\s*(\d{2,4}))?\b""",
            RegexOption.IGNORE_CASE
        )
        singleNamedRegex.findAll(afterSlash).forEach { m ->
            val d = m.groupValues[1].toIntOrNull()
            val yr = parseYearOrNull(m.groupValues[2], messageHeaderYear)
            if (d != null && yr == 2027 && d in 1..31) {
                days.add(d - 1)
            }
        }

        return days.sorted()
    }

    private fun parseYearOrNull(raw: String, fallbackYear: Int?): Int? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return fallbackYear
        val n = trimmed.toIntOrNull() ?: return fallbackYear
        return if (n < 100) 2000 + n else n
    }

    internal fun normalizeLeaveType(rawType: String): Pair<String, Boolean> {
        val lower = rawType.trim().lowercase(Locale.US)
        if (lower.contains("timeslip") || lower.contains("time slip") || lower.contains("time off")) {
            return "" to true
        }
        val code = when {
            Regex("""\bmc\b""").containsMatchIn(lower) -> "MC"
            Regex("""\bel\b""").containsMatchIn(lower) -> "EL"
            Regex("""\bcl\b""").containsMatchIn(lower) -> "CL"
            Regex("""\bhl\b""").containsMatchIn(lower) -> "HL"
            Regex("""\bmsr\b""").containsMatchIn(lower) -> "MSR"
            lower.contains("emergency") -> "EL"
            lower.contains("medical") -> "MC"
            lower.contains("compassionate") -> "CL"
            lower.contains("hospital") -> "HL"
            else -> ""
        }
        return code to false
    }

    private fun buildNoteText(
        reason: String,
        leaveCode: String,
        isTimeslip: Boolean,
        daysRaw: String
    ): String {
        val r = reason.trim()
        val isHalfDay = daysRaw.contains("1/2") || daysRaw.contains("0.5") ||
            daysRaw.contains("half", ignoreCase = true)
        return when {
            isTimeslip -> {
                val hrs = daysRaw.trim().takeIf { it.isNotEmpty() }?.let { " ($it)" }.orEmpty()
                if (r.isNotEmpty()) "Timeslip$hrs: $r" else "Timeslip$hrs"
            }
            isHalfDay -> {
                val base = r.ifEmpty { leaveCode }
                if (base.contains("half", ignoreCase = true) || base.contains("0.5")) base else "$base (0.5 day)"
            }
            r.isNotEmpty() -> r
            else -> leaveCode
        }
    }

    internal fun matchStaffRow(
        rawName: String,
        senderLabel: String,
        staffList: List<StaffRow>,
        allowSenderFallback: Boolean = true
    ): StaffRow? {
        val nameNorm = normalizePersonKey(rawName)
        val senderNorm = normalizePersonKey(senderLabel)
        if (nameNorm.isEmpty()) return null

        // Fast exact Staff ID match (e.g., "A6917" in name or sender)
        val idRegex = Regex("""\b(A\d{4})\b""", RegexOption.IGNORE_CASE)
        val nameIds = idRegex.findAll(rawName).map { it.groupValues[1].uppercase(Locale.US) }.toSet()
        if (nameIds.isNotEmpty()) {
            staffList.firstOrNull { it.staffId.isNotEmpty() && it.staffId.uppercase(Locale.US) in nameIds }?.let {
                return it
            }
        }
        if (allowSenderFallback && senderLabel.isNotBlank()) {
            val senderIds = idRegex.findAll(senderLabel).map { it.groupValues[1].uppercase(Locale.US) }.toSet()
            if (senderIds.isNotEmpty()) {
                staffList.firstOrNull { it.staffId.isNotEmpty() && it.staffId.uppercase(Locale.US) in senderIds }?.let {
                    return it
                }
            }
        }

        var bestStaff: StaffRow? = null
        var bestScore = 0

        for (staff in staffList) {
            val aliases = STAFF_ALIASES[staff.row].orEmpty() + listOf(
                normalizePersonKey(staff.cleanName),
                normalizePersonKey(staff.reportName),
                normalizePersonKey(staff.fullName)
            )
            val distinctAliases = aliases.map { normalizePersonKey(it) }.filter { it.isNotEmpty() }.distinct()

            for (alias in distinctAliases) {
                val score = when {
                    nameNorm == alias -> 100
                    isWholePhraseMatch(nameNorm, alias) -> 75 + alias.length
                    alias.contains(' ') && alias.split(' ').all { tok -> isWholeWordMatch(nameNorm, tok) } -> 60 + alias.length
                    allowSenderFallback && senderNorm.isNotEmpty() && isWholePhraseMatch(senderNorm, alias) -> 55 + alias.length
                    else -> 0
                }
                if (score > bestScore) {
                    bestScore = score
                    bestStaff = staff
                }
            }
        }

        return if (bestScore >= 55) bestStaff else null
    }

    private fun normalizePersonKey(raw: String): String {
        return raw.lowercase(Locale.US)
            .replace("agrobank", " ")
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun isWholeWordMatch(haystack: String, word: String): Boolean {
        if (word.isEmpty()) return false
        return Regex("""(?:^|\s)${Regex.escape(word)}(?:$|\s)""").containsMatchIn(haystack)
    }

    private fun isWholePhraseMatch(haystack: String, phrase: String): Boolean {
        if (phrase.isEmpty()) return false
        return Regex("""(?:^|\s)${Regex.escape(phrase)}(?:$|\s)""").containsMatchIn(haystack)
    }
}

