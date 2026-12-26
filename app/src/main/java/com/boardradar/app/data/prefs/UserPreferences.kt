package com.boardradar.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "boardradar_prefs")

data class UserProfilePrefs(
    val country: String = "India",
    val education: String = "Undergraduate",
    val discipline: String = "Electronics and Communication Engineering",
    val institution: String = "SSN College of Engineering",
    val timezone: String = "Asia/Kolkata",
    val preferredCategories: Set<String> = setOf(
        "Embedded Systems",
        "IoT & AIoT",
        "PCB Design",
        "Robotics",
        "Semiconductor"
    ),
    val freeHardwarePriority: Boolean = true,
    val personalisationEnabled: Boolean = true,
    val feedBaseUrl: String = "",
    val lastSyncEpoch: Long = 0L,
    val lastSyncEtag: String = "",
    val lastSyncStatus: String = "Synced with bundled official feed",
    val seedLoadedVersion: Int = 0,
    // Notification settings
    val notificationsEnabled: Boolean = true,
    val notifyNewVerified: Boolean = true,
    val notifyDeadlines: Boolean = true,
    val notifyDeadlineChanges: Boolean = true,
    val notifyFreeHardware: Boolean = true,
    val notifyResultsAndShortlists: Boolean = true,
    val notifyTaskReminders: Boolean = true,
    val reminderLeadDays: Set<String> = setOf("1", "3", "7"),
    val quietHoursEnabled: Boolean = true,
    val quietHoursStart: Int = 22,
    val quietHoursEnd: Int = 7
)

class UserPreferences(private val context: Context) {
    private object Keys {
        val COUNTRY = stringPreferencesKey("country")
        val EDUCATION = stringPreferencesKey("education")
        val DISCIPLINE = stringPreferencesKey("discipline")
        val INSTITUTION = stringPreferencesKey("institution")
        val TIMEZONE = stringPreferencesKey("timezone")
        val PREFERRED_CATEGORIES = stringSetPreferencesKey("preferred_categories")
        val FREE_HARDWARE_PRIORITY = booleanPreferencesKey("free_hardware_priority")
        val PERSONALISATION_ENABLED = booleanPreferencesKey("personalisation_enabled")
        val FEED_BASE_URL = stringPreferencesKey("feed_base_url")
        val LAST_SYNC_EPOCH = longPreferencesKey("last_sync_epoch")
        val LAST_SYNC_ETAG = stringPreferencesKey("last_sync_etag")
        val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
        val SEED_LOADED_VERSION = intPreferencesKey("seed_loaded_version")

        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFY_NEW_VERIFIED = booleanPreferencesKey("notify_new_verified")
        val NOTIFY_DEADLINES = booleanPreferencesKey("notify_deadlines")
        val NOTIFY_DEADLINE_CHANGES = booleanPreferencesKey("notify_deadline_changes")
        val NOTIFY_FREE_HARDWARE = booleanPreferencesKey("notify_free_hardware")
        val NOTIFY_RESULTS = booleanPreferencesKey("notify_results")
        val NOTIFY_TASKS = booleanPreferencesKey("notify_tasks")
        val REMINDER_LEAD_DAYS = stringSetPreferencesKey("reminder_lead_days")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_HOURS_START = intPreferencesKey("quiet_hours_start")
        val QUIET_HOURS_END = intPreferencesKey("quiet_hours_end")
    }

    val prefsFlow: Flow<UserProfilePrefs> = context.dataStore.data.map { p ->
        UserProfilePrefs(
            country = p[Keys.COUNTRY] ?: "India",
            education = p[Keys.EDUCATION] ?: "Undergraduate",
            discipline = p[Keys.DISCIPLINE] ?: "Electronics and Communication Engineering",
            institution = p[Keys.INSTITUTION] ?: "SSN College of Engineering",
            timezone = p[Keys.TIMEZONE] ?: "Asia/Kolkata",
            preferredCategories = p[Keys.PREFERRED_CATEGORIES] ?: setOf(
                "Embedded Systems", "IoT & AIoT", "PCB Design", "Robotics", "Semiconductor"
            ),
            freeHardwarePriority = p[Keys.FREE_HARDWARE_PRIORITY] ?: true,
            personalisationEnabled = p[Keys.PERSONALISATION_ENABLED] ?: true,
            feedBaseUrl = p[Keys.FEED_BASE_URL] ?: "",
            lastSyncEpoch = p[Keys.LAST_SYNC_EPOCH] ?: 0L,
            lastSyncEtag = p[Keys.LAST_SYNC_ETAG] ?: "",
            lastSyncStatus = p[Keys.LAST_SYNC_STATUS] ?: "Synced with bundled official feed",
            seedLoadedVersion = p[Keys.SEED_LOADED_VERSION] ?: 0,
            notificationsEnabled = p[Keys.NOTIFICATIONS_ENABLED] ?: true,
            notifyNewVerified = p[Keys.NOTIFY_NEW_VERIFIED] ?: true,
            notifyDeadlines = p[Keys.NOTIFY_DEADLINES] ?: true,
            notifyDeadlineChanges = p[Keys.NOTIFY_DEADLINE_CHANGES] ?: true,
            notifyFreeHardware = p[Keys.NOTIFY_FREE_HARDWARE] ?: true,
            notifyResultsAndShortlists = p[Keys.NOTIFY_RESULTS] ?: true,
            notifyTaskReminders = p[Keys.NOTIFY_TASKS] ?: true,
            reminderLeadDays = p[Keys.REMINDER_LEAD_DAYS] ?: setOf("1", "3", "7"),
            quietHoursEnabled = p[Keys.QUIET_HOURS_ENABLED] ?: true,
            quietHoursStart = p[Keys.QUIET_HOURS_START] ?: 22,
            quietHoursEnd = p[Keys.QUIET_HOURS_END] ?: 7
        )
    }

    suspend fun updateProfile(
        country: String,
        education: String,
        discipline: String,
        institution: String,
        timezone: String
    ) {
        context.dataStore.edit { p ->
            p[Keys.COUNTRY] = country.trim()
            p[Keys.EDUCATION] = education.trim()
            p[Keys.DISCIPLINE] = discipline.trim()
            p[Keys.INSTITUTION] = institution.trim()
            p[Keys.TIMEZONE] = timezone.trim()
        }
    }

    suspend fun togglePreferredCategory(category: String) {
        context.dataStore.edit { p ->
            val current = (p[Keys.PREFERRED_CATEGORIES] ?: emptySet()).toMutableSet()
            if (!current.add(category)) current.remove(category)
            p[Keys.PREFERRED_CATEGORIES] = current
        }
    }

    suspend fun setFreeHardwarePriority(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FREE_HARDWARE_PRIORITY] = enabled }
    }

    suspend fun setPersonalisationEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PERSONALISATION_ENABLED] = enabled }
    }

    suspend fun setFeedBaseUrl(url: String) {
        context.dataStore.edit { it[Keys.FEED_BASE_URL] = url.trim() }
    }

    suspend fun recordSync(epoch: Long, etag: String?, status: String) {
        context.dataStore.edit { p ->
            p[Keys.LAST_SYNC_EPOCH] = epoch
            if (etag != null) p[Keys.LAST_SYNC_ETAG] = etag
            p[Keys.LAST_SYNC_STATUS] = status
        }
    }

    suspend fun setSeedLoadedVersion(version: Int) {
        context.dataStore.edit { it[Keys.SEED_LOADED_VERSION] = version }
    }

    suspend fun updateNotifications(
        enabled: Boolean? = null,
        newVerified: Boolean? = null,
        deadlines: Boolean? = null,
        deadlineChanges: Boolean? = null,
        freeHardware: Boolean? = null,
        results: Boolean? = null,
        tasks: Boolean? = null,
        quietHoursEnabled: Boolean? = null,
        quietStart: Int? = null,
        quietEnd: Int? = null
    ) {
        context.dataStore.edit { p ->
            enabled?.let { p[Keys.NOTIFICATIONS_ENABLED] = it }
            newVerified?.let { p[Keys.NOTIFY_NEW_VERIFIED] = it }
            deadlines?.let { p[Keys.NOTIFY_DEADLINES] = it }
            deadlineChanges?.let { p[Keys.NOTIFY_DEADLINE_CHANGES] = it }
            freeHardware?.let { p[Keys.NOTIFY_FREE_HARDWARE] = it }
            results?.let { p[Keys.NOTIFY_RESULTS] = it }
            tasks?.let { p[Keys.NOTIFY_TASKS] = it }
            quietHoursEnabled?.let { p[Keys.QUIET_HOURS_ENABLED] = it }
            quietStart?.let { p[Keys.QUIET_HOURS_START] = it }
            quietEnd?.let { p[Keys.QUIET_HOURS_END] = it }
        }
    }
}
