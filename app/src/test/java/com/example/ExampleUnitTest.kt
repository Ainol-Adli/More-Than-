package com.example

import com.example.data.DefaultRosterData
import com.example.data.RosterLogic
import com.example.domain.ReportFormat
import com.example.domain.RosterReportGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun defaultRosterHas30StaffAnd31DaysEach() {
        val snap = DefaultRosterData.defaultSnapshot()
        assertEquals(30, snap.allStaff.size)
        assertTrue(snap.allStaff.all { it.days.size == 31 })
        assertEquals(43, snap.comments.size)
        assertEquals(5, snap.floorManagerRows.size)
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
            dateIndex = 2, // 03-Dec (8AM)
            format = ReportFormat.SUMMARY
        )
        assertTrue(summaryReport.contains("- Shuhada: 8AM"))
        assertFalse(summaryReport.contains("AYAH WARDED"))
        assertFalse(summaryReport.contains("BANGI"))
        assertFalse(summaryReport.contains("On Leave"))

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
        assertTrue(detailedReport.contains("3-Dec (Thu): 8AM"))
        assertFalse(detailedReport.contains("CL"))
        assertFalse(detailedReport.contains("AYAH WARDED"))
        assertFalse(detailedReport.contains("BANGI"))
    }

    @Test
    fun statDeltaUpdatesOnShiftChange() {
        val snap = DefaultRosterData.defaultSnapshot()
        val staff = snap.allStaff.first()
        val oldShift = staff.days[0] // CL (leave)
        val newDays = staff.days.toMutableList().apply { this[0] = "9AM" }
        val updated = RosterLogic.withUpdatedStatDelta(staff, oldShift, "9AM", newDays)
        assertEquals(staff.workDays + 1, updated.workDays)
        assertEquals(staff.leaveDays - 1, updated.leaveDays)
    }

    @Test
    fun unplannedLeaveDetectionExcludesPlannedLeaves() {
        val snap = DefaultRosterData.defaultSnapshot()
        val groups = RosterReportGenerator.run {
            RosterLogic.getDetectedUnplannedStaffGroups(snap.allStaff, null, "ALL")
        }
        assertTrue(groups.isNotEmpty())
        assertTrue(groups.any { it.cleanName == "Shuhada" && it.entries.any { e -> e.code == "CL" } })
        assertFalse(groups.any { it.entries.any { e -> e.code == "AL" || e.code == "URL" } })
    }

    @Test
    fun whatsAppImporterFiltersOnlyDecember2026AndMatchesCorrectly() {
        val sampleChat = """
            [12/2/25, 7:10:00 AM] Agrobank Faiz: Unplanned leave notice - MC/EL/etc
            Name : Faiz Ariffin
            Date : 2/12/2025
            Number of days : 1
            Leave type : MC
            Reason : Old 2025 MC

            [12/7/26, 5:31:18 PM] +60 19-669 5207: Unplanned leave notice - MC/EL/etc
            Name : Norhasnah Majid
            Date : 24/11/2026
            Number of days : 1/2 days
            Leave type : EL
            Reason : Retroactive Nov appointment

            [12/1/26, 6:54:56 AM] Agrobank Shuhada: Unplanned leave notice - MC/EL/etc
            Name : Nor Shuhada
            Date : 1/12/2026
            Number of days : 1
            Leave type : MC
            Reason : Lower back pain

            [12/1/26, 9:11:21 PM] Agrobank Shuhada: Unplanned leave notice - MC/EL/etc
            Name : Nor Shuhada
            Date : 1/12/2026 - 2/12/2026
            Number of days : 2
            Leave type : CL
            Reason : Ayah warded

            [12/2/26, 10:18:54 AM] +60 14-269 2198: <image omitted> Unplanned leave notice - MC/EL/etc
            Name : Zaid Bin Ab Hadi
            Date : 02/12/2026
            Number of day(s) : 4 jam
            Leave type : timeslip
            Reason : Bawa anak ke klinik

            [12/8/26, 8:18:49 AM] Agrobank Alif Khandi: Unplanned leave notice - MC/EL/etc
            Name : Mohamad Alif
            Date : 08/12/2026
            Number of days : 1
            Leave type : MSR (approved by HOD En. Izzat)
            Reason : Headache & muscle soreness

            [12/11/26, 7:18:03 AM] @faiizariffin: Unplanned leave notice - MC/EL/etc
            Name : Faiz Ariffin
            Date : 11/12/2026
            Number of days : 1
            Leave type : MSR
            Reason : Batuk & sakit tekak

            [12/11/26, 12:31:08 PM] @faiizariffin: Unplanned leave notice - MC/EL/etc
            Name : Faiz Ariffin
            Date : 11/12/2026
            Number of days : 1
            Leave type : MC
            Reason : Batuk & sakit tekak

            [12/8/26, 8:04:52 AM] @firdaus.din: Unplanned Leave Notice – MC/EL/etc
            Name: Muhammad Firdaus
            Date: 8/12/26
            Number of days: 1
            Leave type: MSR
            Reason: sakit kepala
        """.trimIndent()

        val snap = DefaultRosterData.defaultSnapshot()
        val preview = com.example.domain.WhatsAppTxtImporter.parseWhatsAppChatTxt(
            rawText = sampleChat,
            fileName = "chat.txt",
            snapshot = snap
        )

        // 2025 notice & Nov 2026 notice are ignored
        assertEquals(2, preview.ignoredNonDec2026Count)

        // Shuhada Dec 1 (CL supersedes MC), Dec 2 (CL), Zaid Dec 2 (Timeslip), Aliff Khandi Dec 8 (MSR), Faiz Dec 11 (MC supersedes MSR)
        assertEquals(5, preview.matchedEntries.size)

        val shuDec1 = preview.matchedEntries.first { it.matchedStaffRow == 6 && it.dayIndex == 0 }
        assertEquals("CL", shuDec1.proposedShift)
        assertEquals("Ayah warded", shuDec1.noteToApply)

        val zaidTimeslip = preview.matchedEntries.first { it.matchedStaffRow == 12 && it.dayIndex == 1 }
        assertTrue(zaidTimeslip.isTimeslip)
        assertEquals("11AM", zaidTimeslip.proposedShift) // keeps existing shift
        assertTrue(zaidTimeslip.noteToApply.contains("Timeslip"))

        val khandiDec8 = preview.matchedEntries.first { it.matchedStaffRow == 41 && it.dayIndex == 7 }
        assertEquals("Aliff Khandi", khandiDec8.matchedRosterName)
        assertEquals("MSR", khandiDec8.proposedShift)
        assertFalse(khandiDec8.isAlreadySynced)

        val faizDec11 = preview.matchedEntries.first { it.matchedStaffRow == 21 && it.dayIndex == 10 }
        assertEquals("MC", faizDec11.proposedShift)
        assertFalse(faizDec11.isAlreadySynced)

        // Muhammad Firdaus is unmatched (Telesales, not in roster)
        assertEquals(1, preview.unmatchedEntries.size)
        assertEquals("Muhammad Firdaus", preview.unmatchedEntries.first().chatName)
    }

    @Test
    fun defaultOtEntriesMatchDec2026Totals() {
        val snap = DefaultRosterData.defaultSnapshot()
        assertEquals(35, snap.otEntries.size)
        assertEquals(60.5, snap.totalOtHoursAll(), 0.01)

        // Top contributors: Amir Syahmi (row 25) = 14h, Fatin Nadwa (row 28) = 12h, Adib (row 17) = 9h
        assertEquals(14.0, snap.totalOtHoursForStaff(25), 0.01)
        assertEquals(7, snap.totalOtDaysForStaff(25))
        assertEquals(12.0, snap.totalOtHoursForStaff(28), 0.01)
        assertEquals(9.0, snap.totalOtHoursForStaff(17), 0.01)

        val staffWithOtCount = snap.allStaff.count { snap.totalOtHoursForStaff(it.row) > 0.0 }
        assertEquals(12, staffWithOtCount)
    }

    @Test
    fun parseOtHoursHandlesAllDec2026Formats() {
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
    fun whatsAppImporterParsesDec2026OtAndRecoversOverwrites() {
        val sampleOtChat = """
            [11/30/26, 9:00:00 PM] Amir Syahmi: OT TRACKER NOVEMBER 2026
            30/11/2026
            1. Amir Syah 4pm-5pm

            [12/7/26, 5:10:00 PM] Amir Syahmi: OT TRACKER DECEMBER 2026
            07/12/2026
            1. ⁠Amir Syah 4pm-5pm
            2. ⁠Adib 8.30am - 1.30pm
            3. ⁠Nadwa 5pm-7pm

            [12/11/26, 7:15:00 PM] Fatin Nadwa: OT TRACKER DECEMBER 2026
            07/12/2026
            1. ⁠Adib 8.30am - 1.30pm
            2. ⁠Nadwa 5pm-7pm

            09/12/2026
            1. ⁠Muz 6pm-7pm
            2. ⁠Anb 8am-9am
            3. ⁠Nadia 10am-11am
            4. ⁠Unknown Agent 5pm-6pm
        """.trimIndent()

        val snap = DefaultRosterData.defaultSnapshot()
        val preview = com.example.domain.WhatsAppTxtImporter.parseWhatsAppChatTxt(
            rawText = sampleOtChat,
            fileName = "ot_chat.txt",
            snapshot = snap
        )

        // November 2026 block is ignored
        assertEquals(1, preview.ignoredNonDec2026Count)

        // Dec 7 Amir Syahmi recovered overwrite + Adib + Nadwa; Dec 9 Muz + Anb + Nadia = 6 matched
        assertEquals(6, preview.matchedEntries.size)

        val amirRecovered = preview.matchedEntries.first { it.matchedStaffRow == 25 && it.dayIndex == 6 }
        assertTrue(amirRecovered.isOt)
        assertTrue(amirRecovered.wasOverwrittenInChat)
        assertEquals("4pm-5pm", amirRecovered.otTimeRange)
        assertEquals(1.0, amirRecovered.otHours, 0.01)
        assertFalse(amirRecovered.isAlreadySynced)

        val muzDec9 = preview.matchedEntries.first { it.matchedStaffRow == 7 && it.dayIndex == 8 }
        assertEquals("Muzaffar", muzDec9.matchedRosterName)
        assertEquals("6pm-7pm", muzDec9.otTimeRange)

        val anbDec9 = preview.matchedEntries.first { it.matchedStaffRow == 20 && it.dayIndex == 8 }
        assertEquals("Amir Nurdin", anbDec9.matchedRosterName)

        val nadiaDec9 = preview.matchedEntries.first { it.matchedStaffRow == 24 && it.dayIndex == 8 }
        assertEquals("Sharifah Nadia", nadiaDec9.matchedRosterName)

        // Unknown Agent stays in unmatched
        assertEquals(1, preview.unmatchedEntries.size)
        assertTrue(preview.unmatchedEntries.first().isOt)
        assertEquals("Unknown Agent", preview.unmatchedEntries.first().chatName)
    }

    @Test
    fun otFilterAndWhatsAppExportWork() {
        val snap = DefaultRosterData.defaultSnapshot()
        val otStaffDec1 = RosterReportGenerator.filterStaff(
            snapshot = snap,
            query = "",
            selectedStaffRow = null,
            groupFilter = "all",
            shiftFilter = "OT",
            dateIndex = 0
        )
        // Dec 1 has 4 staff with OT: Muzaffar (7), Sapira (19), Amir Syahmi (25), Fatin Nadwa (28)
        assertEquals(4, otStaffDec1.size)

        val waOtText = RosterReportGenerator.buildOtTrackerWhatsAppText(snap)
        assertTrue(waOtText.contains("OT TRACKER DECEMBER 2026"))
        assertTrue(waOtText.contains("01/12/2026"))
        assertTrue(waOtText.contains("Amir Syahmi : 8am-9am & 5pm-6pm"))
    }

    @Test
    fun notificationComputationsDetectEssDueAndNextPersonalShiftOt() {
        val snap = DefaultRosterData.defaultSnapshot()
        // Shuhada (row 6) has CL on Dec 1 (idx 0) and Dec 2 (idx 1), returns Dec 3 (8AM, idx 2)
        val essDueOnDec3 = com.example.notifications.RosterNotificationManager.computeEssReminderContent(
            snapshot = snap,
            todayDecIndex = 2,
            includeOverviewIfNotDueToday = false
        )
        assertTrue(essDueOnDec3 != null)
        assertTrue(essDueOnDec3!!.dueTodayCount >= 1)
        assertTrue(essDueOnDec3.body.contains("Shuhada"))

        // Amir Syahmi (row 25) on Dec 10, 2026 at 12:00 PM -> next upcoming Dec 2026 alert should find his next shift or OT
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.YEAR, 2026)
            set(java.util.Calendar.MONTH, java.util.Calendar.DECEMBER)
            set(java.util.Calendar.DAY_OF_MONTH, 10)
            set(java.util.Calendar.HOUR_OF_DAY, 12)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val nextAlert = com.example.notifications.RosterNotificationManager.computeNextPersonalAlert(
            snapshot = snap,
            pinnedStaffRow = 25,
            leadMinutes = 45,
            nowMillis = cal.timeInMillis
        )
        assertTrue(nextAlert != null)
        assertTrue(nextAlert!!.triggerAtMillis > cal.timeInMillis)
        assertTrue(nextAlert.title.contains("Amir Syahmi"))
    }

    @Test
    fun buildDayDeploymentWhatsAppTextIncludesAgentAndTl() {
        val snap = DefaultRosterData.defaultSnapshot()
        // Day index 15 = 16-Dec-2026 (Wed)
        val txt = RosterReportGenerator.buildDayDeploymentWhatsAppText(snap, 15)
        assertTrue(txt.contains("16-Dec-2026 (Wed)"))
        assertTrue(txt.contains("TEAM LEADER (TL):"))
        assertTrue(txt.contains("Hazim"))
        assertTrue(txt.contains("Mohd Ainol"))
        assertTrue(txt.contains("Agents/CCS + 2 TL"))
        assertTrue(txt.contains("Floor Mgr:"))
    }
}
