package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.DefaultRosterData
import com.example.data.OtEntry
import com.example.data.RosterLogic
import com.example.data.RosterSnapshot
import com.example.data.StaffRow
import com.example.data.UserPreferences
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class ScheduledRosterAlert(
    val triggerAtMillis: Long,
    val title: String,
    val body: String,
    val staffRow: Int,
    val dayIndex: Int
)

data class EssReminderAlert(
    val title: String,
    val body: String,
    val dueTodayCount: Int,
    val totalDetectedCount: Int
)

object RosterNotificationManager {
    const val CHANNEL_ESS = "ess_reminders"
    const val CHANNEL_SHIFT_OT = "shift_ot_alerts"

    const val ACTION_ESS_ALARM = "com.example.action.ESS_ALARM"
    const val ACTION_SHIFT_OT_ALARM = "com.example.action.SHIFT_OT_ALARM"

    const val EXTRA_NOTIFICATION_ACTION = "extra_notification_action"
    const val EXTRA_STAFF_ROW = "extra_staff_row"
    const val EXTRA_ALERT_TITLE = "extra_alert_title"
    const val EXTRA_ALERT_BODY = "extra_alert_body"

    const val NAV_OPEN_ESS_WA = "OPEN_ESS_WA"
    const val NAV_OPEN_MY_PROFILE = "OPEN_MY_PROFILE"

    private const val REQ_ESS_ALARM = 2001
    private const val REQ_SHIFT_OT_ALARM = 2002

    private const val NOTIF_ID_ESS = 3001
    private const val NOTIF_ID_SHIFT_OT = 3002

    private val OT_START_REGEX = Regex(
        """(\d{1,2})(?:[:.](\d{2}))?\s*(am|pm)?\s*[-–to]+""",
        RegexOption.IGNORE_CASE
    )

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val essChannel = NotificationChannel(
                CHANNEL_ESS,
                "ESS Deadline Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily 10:30 AM reminder for staff returning from unplanned leave to submit ESS before 11:00 AM."
            }
            val shiftChannel = NotificationChannel(
                CHANNEL_SHIFT_OT,
                "Personal Shift & OT Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Pre-shift and pre-OT notifications for your pinned staff profile."
            }
            nm.createNotificationChannel(essChannel)
            nm.createNotificationChannel(shiftChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun syncSchedules(
        context: Context,
        snapshot: RosterSnapshot,
        prefs: UserPreferences,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        ensureChannels(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // 1. ESS 10:30 AM daily reminder
        val essPending = buildEssAlarmPendingIntent(context)
        if (prefs.notifyEssReminder) {
            val nextEssTrigger = nextDailyEssTriggerMillis(nowMillis)
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextEssTrigger, essPending)
        } else {
            am.cancel(essPending)
        }

        // 2. Personal Pre-Shift & Pre-OT Alert
        val existingShiftPending = buildShiftOtAlarmPendingIntent(
            context = context,
            title = "",
            body = "",
            staffRow = prefs.pinnedStaffRow ?: -1
        )
        val pinnedRow = prefs.pinnedStaffRow
        if (prefs.notifyShiftOt && pinnedRow != null) {
            val nextAlert = computeNextPersonalAlert(
                snapshot = snapshot,
                pinnedStaffRow = pinnedRow,
                leadMinutes = prefs.preAlertMinutes,
                nowMillis = nowMillis
            )
            if (nextAlert != null) {
                val pending = buildShiftOtAlarmPendingIntent(
                    context = context,
                    title = nextAlert.title,
                    body = nextAlert.body,
                    staffRow = nextAlert.staffRow
                )
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextAlert.triggerAtMillis, pending)
            } else {
                am.cancel(existingShiftPending)
            }
        } else {
            am.cancel(existingShiftPending)
        }
    }

    fun nextDailyEssTriggerMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis + 5_000L) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.timeInMillis
    }

    fun detectTodayDec2026Index(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return if (cal.get(Calendar.YEAR) == DefaultRosterData.ROSTER_YEAR &&
            cal.get(Calendar.MONTH) == DefaultRosterData.ROSTER_MONTH_CALENDAR
        ) {
            (cal.get(Calendar.DAY_OF_MONTH) - 1).coerceIn(0, DefaultRosterData.DATES.lastIndex)
        } else {
            -1
        }
    }

    fun computeEssReminderContent(
        snapshot: RosterSnapshot,
        todayDecIndex: Int,
        includeOverviewIfNotDueToday: Boolean
    ): EssReminderAlert? {
        val groups = RosterLogic.getDetectedUnplannedStaffGroups(
            staffList = snapshot.allStaff,
            dateFilterIndex = null,
            typeFilter = "ALL"
        )
        if (groups.isEmpty()) return null

        val todayLabel = if (todayDecIndex in DefaultRosterData.DATES.indices) {
            DefaultRosterData.DATES[todayDecIndex].dateLabel
        } else {
            ""
        }

        val dueToday = if (todayLabel.isNotEmpty()) {
            groups.filter { it.nextWorkingDay.startsWith(todayLabel, ignoreCase = true) }
        } else {
            emptyList()
        }

        if (dueToday.isNotEmpty()) {
            val names = dueToday.joinToString(", ") { group ->
                val latestCode = group.entries.lastOrNull()?.code.orEmpty()
                "${group.cleanName} ($latestCode)"
            }
            return EssReminderAlert(
                title = "ESS Deadline 11:00 AM • ${dueToday.size} Returning Today",
                body = "Remind to submit ESS before 11 AM: $names. Tap to open WhatsApp Reminder.",
                dueTodayCount = dueToday.size,
                totalDetectedCount = groups.size
            )
        }

        if (!includeOverviewIfNotDueToday) return null

        val previewList = groups.take(3).joinToString(" • ") { g ->
            val codes = g.entries.joinToString("/") { "${it.code} ${it.dateText.substringBefore(" (")}" }
            "${g.cleanName} ($codes)"
        }
        val extraSuffix = if (groups.size > 3) " +${groups.size - 3} more" else ""
        return EssReminderAlert(
            title = "ESS Check • ${groups.size} ${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL} Unplanned Leave Record(s)",
            body = "$previewList$extraSuffix. Tap to review WhatsApp ESS reminders.",
            dueTodayCount = 0,
            totalDetectedCount = groups.size
        )
    }

    fun computeNextPersonalAlert(
        snapshot: RosterSnapshot,
        pinnedStaffRow: Int,
        leadMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): ScheduledRosterAlert? {
        val staff = snapshot.allStaff.find { it.row == pinnedStaffRow } ?: return null
        val candidates = mutableListOf<ScheduledRosterAlert>()
        val leadMs = leadMinutes.coerceIn(15, 120) * 60_000L

        DefaultRosterData.DATES.forEachIndexed { dayIdx, dt ->
            val shiftCode = staff.days.getOrElse(dayIdx) { "" }.trim()
            val shiftStart = parseShiftStartHourMin(shiftCode)
            if (shiftStart != null) {
                val startCal = dec2026Calendar(dayIdx, shiftStart.first, shiftStart.second)
                val triggerMs = startCal.timeInMillis - leadMs
                if (triggerMs > nowMillis + 5_000L) {
                    candidates.add(
                        ScheduledRosterAlert(
                            triggerAtMillis = triggerMs,
                            title = "${staff.cleanName}: $shiftCode Shift in ${leadMinutes}m",
                            body = "${dt.dateLabel} (${dt.dayOfWeek}) shift starts at ${formatTime12h(startCal.timeInMillis)}.",
                            staffRow = staff.row,
                            dayIndex = dayIdx
                        )
                    )
                }
            }

            val otEntry = snapshot.otEntryFor(staff.row, dayIdx)
            if (otEntry != null) {
                val otStart = parseOtStartHourMin(otEntry)
                if (otStart != null) {
                    val startCal = dec2026Calendar(dayIdx, otStart.first, otStart.second)
                    val triggerMs = startCal.timeInMillis - leadMs
                    if (triggerMs > nowMillis + 5_000L) {
                        candidates.add(
                            ScheduledRosterAlert(
                                triggerAtMillis = triggerMs,
                                title = "${staff.cleanName}: OT (${otEntry.timeRange}) in ${leadMinutes}m",
                                body = "${dt.dateLabel} (${dt.dayOfWeek}) OT ${RosterLogic.formatOtHours(otEntry.hours)} starts at ${formatTime12h(startCal.timeInMillis)}.",
                                staffRow = staff.row,
                                dayIndex = dayIdx
                            )
                        )
                    }
                }
            }
        }

        return candidates.minByOrNull { it.triggerAtMillis }
    }

    fun formatPersonalAlertPreview(
        snapshot: RosterSnapshot,
        pinnedStaffRow: Int?,
        leadMinutes: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        if (pinnedStaffRow == null) return "Pin your staff profile above to enable personal alerts."
        val next = computeNextPersonalAlert(snapshot, pinnedStaffRow, leadMinutes, nowMillis)
            ?: return "No upcoming ${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL} shift or OT triggers remaining from now."
        val dtFmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
        return "Next alert (${dtFmt.format(Date(next.triggerAtMillis))}): ${next.title}"
    }

    fun postEssNotification(
        context: Context,
        snapshot: RosterSnapshot,
        isTest: Boolean = false
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val todayIdx = detectTodayDec2026Index()
        val alert = computeEssReminderContent(
            snapshot = snapshot,
            todayDecIndex = todayIdx,
            includeOverviewIfNotDueToday = isTest
        ) ?: if (isTest) {
            EssReminderAlert(
                title = "ESS Reminder Test",
                body = "No unplanned leave (MC/EL/CL/HL/MSR) pending right now. Alerts trigger at 10:30 AM when staff return to work.",
                dueTodayCount = 0,
                totalDetectedCount = 0
            )
        } else {
            return false
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NOTIFICATION_ACTION, NAV_OPEN_ESS_WA)
        }
        val tapPending = PendingIntent.getActivity(
            context,
            NOTIF_ID_ESS,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ESS)
            .setSmallIcon(R.drawable.ic_stat_roster)
            .setContentTitle(alert.title)
            .setContentText(alert.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapPending)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_ESS, notif)
        return true
    }

    fun postPersonalNotification(
        context: Context,
        title: String,
        body: String,
        staffRow: Int
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannels(context)
        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_NOTIFICATION_ACTION, NAV_OPEN_MY_PROFILE)
            putExtra(EXTRA_STAFF_ROW, staffRow)
        }
        val tapPending = PendingIntent.getActivity(
            context,
            NOTIF_ID_SHIFT_OT,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_SHIFT_OT)
            .setSmallIcon(R.drawable.ic_stat_roster)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapPending)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_SHIFT_OT, notif)
        return true
    }

    fun sendTestPersonalNotification(
        context: Context,
        snapshot: RosterSnapshot,
        prefs: UserPreferences
    ): Boolean {
        val row = prefs.pinnedStaffRow ?: return false
        val staff = snapshot.allStaff.find { it.row == row } ?: return false
        val next = computeNextPersonalAlert(snapshot, row, prefs.preAlertMinutes)
        val title = next?.title ?: "${staff.cleanName}: Shift & OT Alert Ready"
        val body = next?.body ?: "Alerts will fire ${prefs.preAlertMinutes}m before your ${DefaultRosterData.ROSTER_MONTH_SHORT_LABEL} shift or OT."
        return postPersonalNotification(context, title, body, staff.row)
    }

    private fun buildEssAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, RosterAlarmReceiver::class.java).apply {
            action = ACTION_ESS_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            REQ_ESS_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildShiftOtAlarmPendingIntent(
        context: Context,
        title: String,
        body: String,
        staffRow: Int
    ): PendingIntent {
        val intent = Intent(context, RosterAlarmReceiver::class.java).apply {
            action = ACTION_SHIFT_OT_ALARM
            putExtra(EXTRA_ALERT_TITLE, title)
            putExtra(EXTRA_ALERT_BODY, body)
            putExtra(EXTRA_STAFF_ROW, staffRow)
        }
        return PendingIntent.getBroadcast(
            context,
            REQ_SHIFT_OT_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun parseShiftStartHourMin(shiftCode: String): Pair<Int, Int>? {
        return when (shiftCode.trim()) {
            "7AM" -> 7 to 0
            "8AM" -> 8 to 0
            "9AM", "Biz", "WFH", "T" -> 9 to 0
            "10AM" -> 10 to 0
            "11AM" -> 11 to 0
            else -> null
        }
    }

    private fun parseOtStartHourMin(ot: OtEntry): Pair<Int, Int>? {
        val m = OT_START_REGEX.find(ot.timeRange.trim()) ?: return null
        val hRaw = m.groupValues[1].toIntOrNull() ?: return null
        val min = m.groupValues[2].toIntOrNull() ?: 0
        val suffix = m.groupValues[3].lowercase()
        val hour24 = when (suffix) {
            "am" -> if (hRaw == 12) 0 else hRaw
            "pm" -> if (hRaw < 12) hRaw + 12 else hRaw
            else -> if (hRaw in 1..6) hRaw + 12 else hRaw
        }
        return hour24.coerceIn(0, 23) to min.coerceIn(0, 59)
    }

    private fun dec2026Calendar(dayIdx: Int, hour24: Int, minute: Int): Calendar {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, DefaultRosterData.ROSTER_YEAR)
            set(Calendar.MONTH, DefaultRosterData.ROSTER_MONTH_CALENDAR)
            set(Calendar.DAY_OF_MONTH, dayIdx + 1)
            set(Calendar.HOUR_OF_DAY, hour24)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun formatTime12h(millis: Long): String {
        return SimpleDateFormat("hh:mm a", Locale.US).format(Date(millis))
    }
}
