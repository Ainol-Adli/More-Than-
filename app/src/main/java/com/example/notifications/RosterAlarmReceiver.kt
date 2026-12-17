package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.RosterDatabase
import com.example.data.RosterRepository
import com.example.data.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class RosterAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val action = intent.action

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = RosterRepository(RosterDatabase.getInstance(appContext).rosterDao())
                val prefsRepo = UserPreferencesRepository(appContext)
                val snapshot = repo.snapshotFlow.first()
                val prefs = prefsRepo.preferencesFlow.first()

                when (action) {
                    RosterNotificationManager.ACTION_ESS_ALARM -> {
                        if (prefs.notifyEssReminder) {
                            RosterNotificationManager.postEssNotification(
                                context = appContext,
                                snapshot = snapshot,
                                isTest = false
                            )
                        }
                    }

                    RosterNotificationManager.ACTION_SHIFT_OT_ALARM -> {
                        if (prefs.notifyShiftOt) {
                            val title = intent.getStringExtra(RosterNotificationManager.EXTRA_ALERT_TITLE).orEmpty()
                            val body = intent.getStringExtra(RosterNotificationManager.EXTRA_ALERT_BODY).orEmpty()
                            val staffRow = intent.getIntExtra(RosterNotificationManager.EXTRA_STAFF_ROW, -1)
                            if (title.isNotBlank() && staffRow > 0) {
                                RosterNotificationManager.postPersonalNotification(
                                    context = appContext,
                                    title = title,
                                    body = body,
                                    staffRow = staffRow
                                )
                            }
                        }
                    }
                }

                RosterNotificationManager.syncSchedules(appContext, snapshot, prefs)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class RosterBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = RosterRepository(RosterDatabase.getInstance(appContext).rosterDao())
                val prefsRepo = UserPreferencesRepository(appContext)
                val snapshot = repo.snapshotFlow.first()
                val prefs = prefsRepo.preferencesFlow.first()
                RosterNotificationManager.syncSchedules(appContext, snapshot, prefs)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
