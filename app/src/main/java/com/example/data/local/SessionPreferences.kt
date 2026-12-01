package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ikarusDataStore: DataStore<Preferences> by preferencesDataStore(name = "ikarus_session")

class SessionPreferences(private val context: Context) {
    private object Keys {
        val LOGGED_IN_MEMBER_ID = stringPreferencesKey("logged_in_member_id")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_INTERVAL_MIN = intPreferencesKey("reminder_interval_minutes")
        val CURRENT_WEEK = intPreferencesKey("current_week_number")
        val SEEN_NOTIFICATION_IDS = stringSetPreferencesKey("seen_notification_ids")
    }

    val loggedInMemberId: Flow<String?> = context.ikarusDataStore.data.map { prefs ->
        prefs[Keys.LOGGED_IN_MEMBER_ID]?.takeIf { it.isNotBlank() }
    }

    val reminderEnabled: Flow<Boolean> = context.ikarusDataStore.data.map { prefs ->
        prefs[Keys.REMINDER_ENABLED] ?: true
    }

    val reminderIntervalMinutes: Flow<Int> = context.ikarusDataStore.data.map { prefs ->
        prefs[Keys.REMINDER_INTERVAL_MIN] ?: 15
    }

    val currentWeekNumber: Flow<Int> = context.ikarusDataStore.data.map { prefs ->
        prefs[Keys.CURRENT_WEEK] ?: 13
    }

    val seenNotificationIds: Flow<Set<String>> = context.ikarusDataStore.data.map { prefs ->
        prefs[Keys.SEEN_NOTIFICATION_IDS] ?: emptySet()
    }

    suspend fun setLoggedInMemberId(memberId: String?) {
        context.ikarusDataStore.edit { prefs ->
            if (memberId.isNullOrBlank()) prefs.remove(Keys.LOGGED_IN_MEMBER_ID)
            else prefs[Keys.LOGGED_IN_MEMBER_ID] = memberId
        }
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        context.ikarusDataStore.edit { prefs ->
            prefs[Keys.REMINDER_ENABLED] = enabled
        }
    }

    suspend fun setReminderIntervalMinutes(minutes: Int) {
        context.ikarusDataStore.edit { prefs ->
            prefs[Keys.REMINDER_INTERVAL_MIN] = minutes
        }
    }

    suspend fun setCurrentWeekNumber(week: Int) {
        context.ikarusDataStore.edit { prefs ->
            prefs[Keys.CURRENT_WEEK] = week
        }
    }

    suspend fun markNotificationsSeen(ids: Set<String>) {
        if (ids.isEmpty()) return
        context.ikarusDataStore.edit { prefs ->
            val current = prefs[Keys.SEEN_NOTIFICATION_IDS] ?: emptySet()
            val merged = (current + ids).toList().takeLast(200).toSet()
            prefs[Keys.SEEN_NOTIFICATION_IDS] = merged
        }
    }
}
