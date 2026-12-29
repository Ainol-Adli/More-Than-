package com.example

import com.example.data.DefaultRosterData
import com.example.data.OtEntry
import com.example.data.RosterLogic
import com.example.domain.ReportFormat
import com.example.domain.RosterReportGenerator
import com.example.domain.WhatsAppTxtImporter
import com.example.notifications.RosterNotificationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ExampleUnitTest {

    @Test
    fun defaultRosterHas30StaffAnd31DaysEachForJan2027() {
        val snap = DefaultRosterData.defaultSnapshot()
        assertEquals(30, snap.allStaff.size)
        assertTrue(snap.allStaff.all { it.days.size == 31 })
        assertEquals(0, snap.comments.size)
        assertEquals(0, snap.otEntries.size)
        assertEquals(5, snap.floorManagerRows.size)
        assertEquals("1-Jan", DefaultRosterData.DATES.first().dateLabel)
        assertEquals("Fri", DefaultRosterData.DATES.first().dayOfWeek)
        assertEquals("New Year", DefaultRosterData.DATES.first().event)
        assertEquals("Verbal Communication Training", DefaultRosterData.DATES[11].event)
        assertEquals("Salary", DefaultRosterData.DATES[18].event)
        assertEquals("Thaipusam", DefaultRosterData.DATES[21].event)
        // Compound Jan 2027 codes & unit rotations
        val muzaffar = snap.allStaff.first { it.row == 7 }
        assertEquals("AL/URL", muzaffar.days[17])
        val zaid = snap.allStaff.first { it.row == 12 }
        assertEquals("BANGI BIZ", zaid.group)
        assertEquals("AL/RL", zaid.days[19])
        val amirSyahmi = snap.allStaff.first { it.row == 25 }
        assertEquals("BANGI", amirSyahmi.group)
    }

    @Test
    fun filterStaffAndGenerateReportWorks() {
        val snap = DefaultRosterData.defaultSnapshot()
        val matched = RosterReportGenerator.filterStaff(
            snapshot = snap,
            query = "Shuhada",
            selectedStaffRow = null,
            groupFilter = "all",
            shiftFilter = "all",
            dateIndex = null
        )
        assertEquals(1, matched.size)
        assertEquals("Shuhada", matched.first().cleanName)

        val summaryReport = RosterReportGenerator.buildSearchReport(
            snapshot = snap,
            matchedStaff = matched,
            query = "Shuhada",
            selectedStaffRow = null,
            groupFilter = "all",
            shiftFilter = "all",
            dateIndex = 2, // 3-Jan (Sun): 9AM
            format = ReportFormat.SUMMARY
        )
        assertTrue(summaryReport.contains("JAN 2027 CONTACT CENTRE SHIFT ROSTER"))
        assertTrue(summaryReport.contains("- Shuhada: 9AM"))
        assertFalse(summaryReport.contains("BANGI"))

        val detailedReport = RosterReportGenerator.buildSearchReport(
            snapshot = snap,
            matchedStaff = matched,
            query = "Shuhada",
            selectedStaffRow = null,
            groupFilter = "all",
            shiftFilter = "all",
            dateIndex = null,
            format = ReportFormat.DETAILED
        )
        assertTrue(detailedReport.contains("Shuhada"))
        assertTrue(detailedReport.contains("3-Jan (Sun): 9AM"))
        assertFalse(detailedReport.contains("AL"))
        assertFalse(detailedReport.contains("BANGI"))
    }

    @Test
    fun statDeltaUpdatesOnShiftChangeIncludingCompoundLeaves() {
        val snap = DefaultRosterData.defaultSnapshot()
        val muzaffar = snap.allStaff.first { it.row == 7 }
        val oldShift = muzaffar.days[17] // AL/URL (leave)
        val newDays = muzaffar.days.toMutableList().apply { this[17] = "9AM" }
        val updated = RosterLogic.withUpdatedStatDelta(muzaffar, oldShift, "9AM", newDays)
        assertEquals(muzaffar.workDays + 1, updated.workDays)
        assertEquals(muzaffar.leaveDays - 1, updated.leaveDays)
    }

    @Test
    fun unplannedLeaveDetectionExcludesPlannedLeaves() {
        val snap = DefaultRosterData.defaultSnapshot()
        // Baseline Jan 2027 has no unplanned leaves yet
        val initialGroups = RosterLogic.getDetectedUnplannedStaffGroups(snap.allStaff, null, "ALL")
        assertTrue(initialGroups.isEmpty())

        // Inject an unplanned MC on Shuhada Jan 2 (idx 1) and verify detection + next working day (3-Jan-2027)
        val updatedMain = snap.mainRows.map { staff ->
            if (staff.row == 6) {
                staff.copy(days = staff.days.toMutableList().apply { this[1] = "MC" })
            } else {
                staff
            }
        }
        val groups = RosterLogic.getDetectedUnplannedStaffGroups(updatedMain, null, "ALL")
        assertTrue(groups.any { it.cleanName == "Shuhada" && it.entries.any { e -> e.code == "MC" } })
        val shu = groups.first { it.cleanName == "Shuhada" }
        assertTrue(shu.nextWorkingDay.contains("3-Jan-2027"))
        assertFalse(groups.any { it.entries.any { e -> e.code == "AL" || e.code == "URL" || e.code == "AL/URL" } })
    }

    @Test
    fun whatsAppImporterFiltersOnlyJanuary2027AndMatchesCorrectly() {
        val sampleChat = """
            [12/2/25, 7:10:00 AM] Agrobank Faiz: Unplanned leave notice - MC/EL/etc
            Name : Faiz Ariffin
            Date : 2/12/2025
            Number of days : 1
            Leave type : MC
            Reason : Old 2025 MC

            [12/7/26, 5:31:18 PM] +60 19-669 5207: Unplanned leave notice - MC/EL/etc
            Name : Norhasnah Majid
            Date : 11/12/2026
            Number of days : 1
            Leave type : EL
            Reason : Previous Dec 2026 notice

            [1/2/27, 6:54:56 AM] Agrobank Shuhada: Unplanned leave notice - MC/EL/etc
            Name : Nor Shuhada
            Date : 2/1/2027
            Number of days : 1
            Leave type : MC
            Reason : Lower back pain

            [1/2/27, 9:11:21 PM] Agrobank Shuhada: Unplanned leave notice - MC/EL/etc
            Name : Nor Shuhada
            Date : 2/1/2027 - 3/1/2027
            Number of days : 2
            Leave type : CL
            Reason : Ayah warded

            [1/4/27, 10:18:54 AM] +60 14-269 2198: <image omitted> Unplanned leave notice - MC/EL/etc
            Name : Zaid Bin Ab Hadi
            Date : 04/01/2027
            Number of day(s) : 4 jam
            Leave type : timeslip
            Reason : Bawa anak ke klinik

            [1/8/27, 8:18:49 AM] Agrobank Alif Khandi: Unplanned leave notice - MC/EL/etc
            Name : Mohamad Alif
            Date : 08/01/2027
            Number of days : 1
            Leave type : MSR (approved by HOD En. Izzat)
            Reason : Headache & muscle soreness

            [1/11/27, 7:18:03 AM] @faiizariffin: Unplanned leave notice - MC/EL/etc
            Name : Faiz Ariffin
            Date : 11/01/2027
            Number of days : 1
            Leave type : MSR
            Reason : Batuk & sakit tekak

            [1/11/27, 12:31:08 PM] @faiizariffin: Unplanned leave notice - MC/EL/etc
            Name : Faiz Ariffin
            Date : 11/01/2027
            Number of days : 1
            Leave type : MC
            Reason : Batuk & sakit tekak

            [1/8/27, 8:04:52 AM] @firdaus.din: Unplanned Leave Notice – MC/EL/etc
            Name: Muhammad Firdaus
            Date: 8/1/27
            Number of days: 1
            Leave type: MSR
            Reason: sakit kepala
        """.trimIndent()

        val snap = DefaultRosterData.defaultSnapshot()
        val preview = WhatsAppTxtImporter.parseWhatsAppChatTxt(
            rawText = sampleChat,
            fileName = "chat.txt",
            snapshot = snap
        )

        // 2025 notice & Dec 2026 notice are ignored
        assertEquals(2, preview.ignoredNonDec2026Count)

        // Shuhada Jan 2 (CL supersedes MC), Jan 3 (CL), Zaid Jan 4 (Timeslip), Aliff Khandi Jan 8 (MSR), Faiz Jan 11 (MC supersedes MSR)
        assertEquals(5, preview.matchedEntries.size)

        val shuJan2 = preview.matchedEntries.first { it.matchedStaffRow == 6 && it.dayIndex == 1 }
        assertEquals("CL", shuJan2.proposedShift)
        assertEquals("Ayah warded", shuJan2.noteToApply)

        val zaidTimeslip = preview.matchedEntries.first { it.matchedStaffRow == 12 && it.dayIndex == 3 }
        assertTrue(zaidTimeslip.isTimeslip)
        assertEquals("Biz", zaidTimeslip.proposedShift) // keeps existing shift
        assertTrue(zaidTimeslip.noteToApply.contains("Timeslip"))

        val khandiJan8 = preview.matchedEntries.first { it.matchedStaffRow == 41 && it.dayIndex == 7 }
        assertEquals("Aliff Khandi", khandiJan8.matchedRosterName)
        assertEquals("MSR", khandiJan8.proposedShift)
        assertFalse(khandiJan8.isAlreadySynced)

        val faizJan11 = preview.matchedEntries.first { it.matchedStaffRow == 21 && it.dayIndex == 10 }
        assertEquals("MC", faizJan11.proposedShift)
        assertFalse(faizJan11.isAlreadySynced)

        // Muhammad Firdaus is unmatched (not in roster)
        assertEquals(1, preview.unmatchedEntries.size)
        assertEquals("Muhammad Firdaus", preview.unmatchedEntries.first().chatName)
    }

    @Test
    fun parseOtHoursHandlesAllFormats() {
        assertEquals(2.0, RosterLogic.parseOtHours("8am-9am & 5pm-6pm"), 0.01)
        assertEquals(1.5, RosterLogic.parseOtHours("9.30am - 11am"), 0.01)
        assertEquals(1.0, RosterLogic.parseOtHours("3-4pm"), 0.01)
        assertEquals(6.5, RosterLogic.parseOtHours("9am-3:30pm"), 0.01)
        assertEquals(3.5, RosterLogic.parseOtHours("7:30-8:00AM & 4PM-7PM"), 0.01)
        assertEquals(2.0, RosterLogic.parseOtHours("7-8am, 4-5pm"), 0.01)
        assertEquals("60.5h", RosterLogic.formatOtHours(60.5))
        assertEquals("14h", RosterLogic.formatOtHours(14.0))
    }

    @Test
    fun whatsAppImporterParsesJan2027OtAndRecoversOverwrites() {
        val sampleOtChat = """
            [12/30/26, 9:00:00 PM] Amir Syahmi: OT TRACKER DECEMBER 2026
            30/12/2026
            1. Amir Syah 4pm-5pm

            [1/7/27, 5:10:00 PM] Amir Syahmi: OT TRACKER JANUARY 2027
            07/01/2027
            1. ⁠Amir Syah 4pm-5pm
            2. ⁠Adib 8.30am - 1.30pm
            3. ⁠Nadwa 5pm-7pm

            [1/11/27, 7:15:00 PM] Fatin Nadwa: OT TRACKER JANUARY 2027
            07/01/2027
            1. ⁠Adib 8.30am - 1.30pm
            2. ⁠Nadwa 5pm-7pm

            09/01/2027
            1. ⁠Muz 6pm-7pm
            2. ⁠Anb 8am-9am
            3. ⁠Nadia 10am-11am
            4. ⁠Unknown Agent 5pm-6pm
        """.trimIndent()

        val snap = DefaultRosterData.defaultSnapshot()
        val preview = WhatsAppTxtImporter.parseWhatsAppChatTxt(
            rawText = sampleOtChat,
            fileName = "ot_chat.txt",
            snapshot = snap
        )

        // December 2026 block is ignored
        assertEquals(1, preview.ignoredNonDec2026Count)

        // Jan 7 Amir Syahmi recovered overwrite + Adib + Nadwa; Jan 9 Muz + Anb + Nadia = 6 matched
        assertEquals(6, preview.matchedEntries.size)

        val amirRecovered = preview.matchedEntries.first { it.matchedStaffRow == 25 && it.dayIndex == 6 }
        assertTrue(amirRecovered.isOt)
        assertTrue(amirRecovered.wasOverwrittenInChat)
        assertEquals("4pm-5pm", amirRecovered.otTimeRange)
        assertEquals(1.0, amirRecovered.otHours, 0.01)
        assertFalse(amirRecovered.isAlreadySynced)

        val muzJan9 = preview.matchedEntries.first { it.matchedStaffRow == 7 && it.dayIndex == 8 }
        assertEquals("Muzaffar", muzJan9.matchedRosterName)
        assertEquals("6pm-7pm", muzJan9.otTimeRange)

        val anbJan9 = preview.matchedEntries.first { it.matchedStaffRow == 20 && it.dayIndex == 8 }
        assertEquals("Amir Nurdin", anbJan9.matchedRosterName)

        val nadiaJan9 = preview.matchedEntries.first { it.matchedStaffRow == 24 && it.dayIndex == 8 }
        assertEquals("Sharifah Nadia", nadiaJan9.matchedRosterName)

        // Unknown Agent stays in unmatched
        assertEquals(1, preview.unmatchedEntries.size)
        assertTrue(preview.unmatchedEntries.first().isOt)
        assertEquals("Unknown Agent", preview.unmatchedEntries.first().chatName)
    }

    @Test
    fun otFilterAndWhatsAppExportWorkForJan2027() {
        val base = DefaultRosterData.defaultSnapshot()
        val coord = "${DefaultRosterData.COL_LETTERS[0]}25" // Amir Syahmi Jan 1
        val snap = base.copy(otEntries = mapOf(coord to OtEntry("5pm-7pm", 2.0)))

        val otStaffJan1 = RosterReportGenerator.filterStaff(
            snapshot = snap,
            query = "",
            selectedStaffRow = null,
            groupFilter = "all",
            shiftFilter = "OT",
            dateIndex = 0
        )
        assertEquals(1, otStaffJan1.size)
        assertEquals("Amir Syahmi", otStaffJan1.first().cleanName)

        val waOtText = RosterReportGenerator.buildOtTrackerWhatsAppText(snap)
        assertTrue(waOtText.contains("OT TRACKER JANUARY 2027"))
        assertTrue(waOtText.contains("01/01/2027"))
        assertTrue(waOtText.contains("Amir Syahmi : 5pm-7pm"))
    }

    @Test
    fun notificationComputationsDetectEssDueAndNextPersonalShiftOtForJan2027() {
        val base = DefaultRosterData.defaultSnapshot()
        // Inject CL on Shuhada (row 6) for Jan 1 (idx 0) and Jan 2 (idx 1), returns Jan 3 (9AM, idx 2)
        val snap = base.copy(
            mainRows = base.mainRows.map { staff ->
                if (staff.row == 6) {
                    staff.copy(days = staff.days.toMutableList().apply {
                        this[0] = "CL"
                        this[1] = "CL"
                    })
                } else {
                    staff
                }
            }
        )
        val essDueOnJan3 = RosterNotificationManager.computeEssReminderContent(
            snapshot = snap,
            todayDecIndex = 2,
            includeOverviewIfNotDueToday = false
        )
        assertTrue(essDueOnJan3 != null)
        assertTrue(essDueOnJan3!!.dueTodayCount >= 1)
        assertTrue(essDueOnJan3.body.contains("Shuhada"))

        // Amir Syahmi (row 25) on Jan 10, 2027 at 12:00 PM -> next upcoming Jan 2027 alert should find his next shift
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2027)
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 10)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val nextAlert = RosterNotificationManager.computeNextPersonalAlert(
            snapshot = base,
            pinnedStaffRow = 25,
            leadMinutes = 45,
            nowMillis = cal.timeInMillis
        )
        assertTrue(nextAlert != null)
        assertTrue(nextAlert!!.triggerAtMillis > cal.timeInMillis)
        assertTrue(nextAlert.title.contains("Amir Syahmi"))
    }

    @Test
    fun buildDayDeploymentWhatsAppTextIncludesEventsAgentsAndTl() {
        val snap = DefaultRosterData.defaultSnapshot()
        // Day index 11 = 12-Jan-2027 (Tue) — Verbal Communication Training
        val txt = RosterReportGenerator.buildDayDeploymentWhatsAppText(snap, 11)
        assertTrue(txt.contains("12-Jan-2027 (Tue)"))
        assertTrue(txt.contains("Verbal Communication Training"))
        assertTrue(txt.contains("TEAM LEADER (TL):"))
        assertTrue(txt.contains("Floor Mgr:"))
    }

    @Test
    fun buildWhatsAppLeadersReportFormatsDailyAndMonthlyReports() {
        val base = DefaultRosterData.defaultSnapshot()
        // Inject MC for Shuhada (row 6) on Jan 4 (idx 3) and MSR for Aliff Khandi (row 41) on Jan 4 (idx 3)
        val coordShu = "${DefaultRosterData.COL_LETTERS[3]}6"
        val coordKhandi = "${DefaultRosterData.COL_LETTERS[3]}41"
        val snap = base.copy(
            mainRows = base.mainRows.map { staff ->
                if (staff.row == 6) staff.copy(days = staff.days.toMutableList().apply { this[3] = "MC" })
                else staff
            },
            ccsTlRows = base.ccsTlRows.map { staff ->
                if (staff.row == 41) staff.copy(days = staff.days.toMutableList().apply { this[3] = "MSR" })
                else staff
            },
            comments = mapOf(
                coordShu to com.example.data.RosterComment(author = "TL", text = "Fever", staff = "Shuhada"),
                coordKhandi to com.example.data.RosterComment(author = "TL", text = "Headache", staff = "Aliff Khandi")
            )
        )
        val dailyGroups = RosterLogic.getDetectedUnplannedStaffGroups(snap.allStaff, 3, "ALL")

        // Single day with headcount, Floor Mgr & notes
        val dailyFull = RosterReportGenerator.buildWhatsAppLeadersReport(
            snapshot = snap,
            groups = dailyGroups,
            targetRow = null,
            dateFilterIndex = 3,
            tlLabel = "TL Mohd Ainol",
            includeHeadcountAndNotes = true
        )
        assertTrue(dailyFull.contains("Leaders,"))
        assertTrue(dailyFull.contains("UNPLANNED LEAVE REPORT"))
        assertTrue(dailyFull.contains("Date: *4-Jan-2027 (Mon)*"))
        assertTrue(dailyFull.contains("On Duty:"))
        assertTrue(dailyFull.contains("Floor Mgr:"))
        assertTrue(dailyFull.contains("*Shuhada* (A6917 • BANGI) — *MC*"))
        assertTrue(dailyFull.contains("Reason: Fever"))
        assertTrue(dailyFull.contains("*Aliff Khandi* (A7052 • CCS) — *MSR*"))
        assertTrue(dailyFull.contains("Reason: Headache"))
        assertTrue(dailyFull.contains("ESS Due < 11:00 AM"))
        assertTrue(dailyFull.contains("*Summary:* MC: 1 | MSR: 1"))
        assertTrue(dailyFull.contains("*Reported by:* TL Mohd Ainol"))

        // Single day with headcount & notes turned off
        val dailyLean = RosterReportGenerator.buildWhatsAppLeadersReport(
            snapshot = snap,
            groups = dailyGroups,
            targetRow = null,
            dateFilterIndex = 3,
            tlLabel = "TL Hazim",
            includeHeadcountAndNotes = false
        )
        assertFalse(dailyLean.contains("On Duty:"))
        assertFalse(dailyLean.contains("Reason:"))
        assertTrue(dailyLean.contains("*Reported by:* TL Hazim"))

        // Empty state
        val emptyReport = RosterReportGenerator.buildWhatsAppLeadersReport(
            snapshot = base,
            groups = emptyList(),
            targetRow = null,
            dateFilterIndex = 3,
            tlLabel = "TL Zaidatul",
            includeHeadcountAndNotes = true
        )
        assertTrue(emptyReport.contains("No unplanned leave (MC / EL / CL / HL / MSR) reported."))

        // Full month scope
        val monthly = RosterReportGenerator.buildWhatsAppLeadersReport(
            snapshot = snap,
            groups = dailyGroups,
            targetRow = null,
            dateFilterIndex = null,
            tlLabel = "TL Mohd Ainol",
            includeHeadcountAndNotes = true
        )
        assertTrue(monthly.contains("Date Scope: *January 2027*"))
        assertTrue(monthly.contains("4-Jan: *MC*"))
    }

    @Test
    fun staffDirectoryCoversAll30StaffAndSupportsIdAndFullNameSearchAndImport() {
        val snap = DefaultRosterData.defaultSnapshot()
        assertEquals(30, snap.allStaff.size)
        assertTrue(snap.allStaff.all { it.staffId.matches(Regex("""A\d{4}""")) && it.fullName.isNotBlank() })
        assertEquals(30, snap.allStaff.map { it.staffId }.distinct().size)

        // Search by Staff ID
        val byId = RosterReportGenerator.filterStaff(snap, "A6917", null, "all", "all", null)
        assertEquals(1, byId.size)
        assertEquals("Shuhada", byId.first().cleanName)

        // Search by Official Full Name
        val byFull = RosterReportGenerator.filterStaff(snap, "MOHD AINOL ADLI", null, "all", "all", null)
        assertEquals(1, byFull.size)
        assertEquals("Mohd Ainol", byFull.first().cleanName)

        // WhatsApp importer matches by Staff ID even when name is abbreviated
        val matchedById = WhatsAppTxtImporter.matchStaffRow(
            rawName = "A8418 Staff",
            senderLabel = "",
            staffList = snap.allStaff,
            allowSenderFallback = false
        )
        assertEquals(27, matchedById?.row) // Alif Zikry

        // WhatsApp importer matches by full official name
        val matchedByFull = WhatsAppTxtImporter.matchStaffRow(
            rawName = "NURUL AZIELLA BINTI JOS @ JOSINI",
            senderLabel = "",
            staffList = snap.allStaff,
            allowSenderFallback = false
        )
        assertEquals(22, matchedByFull?.row) // Aziella
    }
}
