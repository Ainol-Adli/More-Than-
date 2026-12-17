package com.example.data

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.rosterDataStore: DataStore<Preferences> by preferencesDataStore(name = "agro_roster_prefs")

@Immutable
data class UserPreferences(
    val pinnedStaffRow: Int? = null,
    val rememberDefaultFilters: Boolean = true,
    val defaultGroupFilter: String = "all",
    val defaultShiftFilter: String = "all",
    val defaultCompactDaily: Boolean = false,
    val notifyEssReminder: Boolean = false,
    val notifyShiftOt: Boolean = false,
    val preAlertMinutes: Int = 45
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val PINNED_STAFF_ROW = intPreferencesKey("pinned_staff_row")
        val REMEMBER_DEFAULT_FILTERS = booleanPreferencesKey("remember_default_filters")
        val DEFAULT_GROUP_FILTER = stringPreferencesKey("default_group_filter")
        val DEFAULT_SHIFT_FILTER = stringPreferencesKey("default_shift_filter")
        val DEFAULT_COMPACT_DAILY = booleanPreferencesKey("default_compact_daily")
        val NOTIFY_ESS_REMINDER = booleanPreferencesKey("notify_ess_reminder")
        val NOTIFY_SHIFT_OT = booleanPreferencesKey("notify_shift_ot")
        val PRE_ALERT_MINUTES = intPreferencesKey("pre_alert_minutes")
    }

    val preferencesFlow: Flow<UserPreferences> = context.rosterDataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { prefs ->
            UserPreferences(
                pinnedStaffRow = prefs[Keys.PINNED_STAFF_ROW],
                rememberDefaultFilters = prefs[Keys.REMEMBER_DEFAULT_FILTERS] ?: true,
                defaultGroupFilter = prefs[Keys.DEFAULT_GROUP_FILTER] ?: "all",
                defaultShiftFilter = prefs[Keys.DEFAULT_SHIFT_FILTER] ?: "all",
                defaultCompactDaily = prefs[Keys.DEFAULT_COMPACT_DAILY] ?: false,
                notifyEssReminder = prefs[Keys.NOTIFY_ESS_REMINDER] ?: false,
                notifyShiftOt = prefs[Keys.NOTIFY_SHIFT_OT] ?: false,
                preAlertMinutes = prefs[Keys.PRE_ALERT_MINUTES] ?: 45
            )
        }

    suspend fun setPinnedStaffRow(row: Int?) {
        context.rosterDataStore.edit { prefs ->
            if (row == null) prefs.remove(Keys.PINNED_STAFF_ROW)
            else prefs[Keys.PINNED_STAFF_ROW] = row
        }
    }

    suspend fun setRememberDefaultFilters(enabled: Boolean) {
        context.rosterDataStore.edit { prefs ->
            prefs[Keys.REMEMBER_DEFAULT_FILTERS] = enabled
        }
    }

    suspend fun saveDefaultFilters(
        groupFilter: String,
        shiftFilter: String,
        compactDaily: Boolean
    ) {
        context.rosterDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_GROUP_FILTER] = groupFilter
            prefs[Keys.DEFAULT_SHIFT_FILTER] = shiftFilter
            prefs[Keys.DEFAULT_COMPACT_DAILY] = compactDaily
        }
    }

    suspend fun setNotifyEssReminder(enabled: Boolean) {
        context.rosterDataStore.edit { prefs ->
            prefs[Keys.NOTIFY_ESS_REMINDER] = enabled
        }
    }

    suspend fun setNotifyShiftOt(enabled: Boolean) {
        context.rosterDataStore.edit { prefs ->
            prefs[Keys.NOTIFY_SHIFT_OT] = enabled
        }
    }

    suspend fun setPreAlertMinutes(minutes: Int) {
        context.rosterDataStore.edit { prefs ->
            prefs[Keys.PRE_ALERT_MINUTES] = minutes.coerceIn(15, 120)
        }
    }
}
