package com.i3arc.absen.data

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
import com.i3arc.absen.domain.DailyAttendanceRecord
import com.i3arc.absen.domain.ThemeMode
import com.i3arc.absen.domain.WorkScheduleCalculator
import com.i3arc.absen.domain.WorkScheduleSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

val Context.scheduleDataStore: DataStore<Preferences> by preferencesDataStore(name = "absen_schedule_prefs")

class SchedulePreferencesRepository(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val CLOCK_IN_HOUR = intPreferencesKey("clock_in_hour")
        val CLOCK_IN_MINUTE = intPreferencesKey("clock_in_minute")
        val MANUAL_CLOCK_OUT_ENABLED = booleanPreferencesKey("manual_clock_out_enabled")
        val MANUAL_CLOCK_OUT_HOUR = intPreferencesKey("manual_clock_out_hour")
        val MANUAL_CLOCK_OUT_MINUTE = intPreferencesKey("manual_clock_out_minute")
        val ACTIVE_DAYS = stringSetPreferencesKey("active_days")
        val CLOCK_IN_COMPLETED_DATE = stringPreferencesKey("clock_in_completed_date")
        val CLOCK_IN_CHECKED_AT_MILLIS = longPreferencesKey("clock_in_checked_at_millis")
        val CLOCK_OUT_COMPLETED_DATE = stringPreferencesKey("clock_out_completed_date")
        val RESUME_COMPLETED_DATE = stringPreferencesKey("resume_completed_date")
        val MYROBIN_LOGGED_IN_DATE = stringPreferencesKey("myrobin_logged_in_date")
        val USER_FULL_NAME = stringPreferencesKey("myrobin_full_name")
        val USER_PARTNER_ID = stringPreferencesKey("myrobin_employee_id")
        val USER_PLACEMENT_CITY = stringPreferencesKey("user_placement_city")
        val USER_AVATAR_URL = stringPreferencesKey("myrobin_avatar_url")
        val PROFILE_SETUP_COMPLETED = booleanPreferencesKey("profile_setup_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACKNOWLEDGED_DISCLAIMER_VERSION = intPreferencesKey("acknowledged_disclaimer_version")
        val DAILY_RECORDS = stringSetPreferencesKey("daily_records")
    }

    val settingsFlow: Flow<WorkScheduleSettings> = dataStore.data.map { prefs ->
        mapPreferences(prefs)
    }

    suspend fun getCurrentSettings(): WorkScheduleSettings {
        return mapPreferences(dataStore.data.first())
    }

    private fun mapPreferences(prefs: Preferences): WorkScheduleSettings {
        val clockInHour = prefs[Keys.CLOCK_IN_HOUR] ?: WorkScheduleSettings.DEFAULT_CLOCK_IN.hour
        val clockInMinute = prefs[Keys.CLOCK_IN_MINUTE] ?: WorkScheduleSettings.DEFAULT_CLOCK_IN.minute
        val clockIn = LocalTime.of(clockInHour.coerceIn(0, 23), clockInMinute.coerceIn(0, 59))

        val manualEnabled = prefs[Keys.MANUAL_CLOCK_OUT_ENABLED] ?: false
        val defaultOut = WorkScheduleCalculator.calculateDefaultClockOut(clockIn)
        val manualOutHour = prefs[Keys.MANUAL_CLOCK_OUT_HOUR] ?: defaultOut.hour
        val manualOutMinute = prefs[Keys.MANUAL_CLOCK_OUT_MINUTE] ?: defaultOut.minute
        val manualOut = LocalTime.of(manualOutHour.coerceIn(0, 23), manualOutMinute.coerceIn(0, 59))

        val rawDays = prefs[Keys.ACTIVE_DAYS]
        val activeDays = if (rawDays == null) {
            DayOfWeek.entries.toSet()
        } else {
            rawDays.mapNotNull { name ->
                runCatching { DayOfWeek.valueOf(name) }.getOrNull()
            }.toSet()
        }

        val ciDoneDate = prefs[Keys.CLOCK_IN_COMPLETED_DATE]
        val coDoneDate = prefs[Keys.CLOCK_OUT_COMPLETED_DATE]
        val completedDate = prefs[Keys.RESUME_COMPLETED_DATE]
        val themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE])
        val ackDisclaimerVersion = prefs[Keys.ACKNOWLEDGED_DISCLAIMER_VERSION] ?: 0
        val decodedRecords = prefs[Keys.DAILY_RECORDS]
            ?.mapNotNull { DailyAttendanceRecord.decode(it) }
            ?.associateBy { it.date }
            .orEmpty()

        return WorkScheduleSettings(
            clockInTime = clockIn,
            manualClockOutEnabled = manualEnabled,
            manualClockOutTime = manualOut,
            activeDays = activeDays,
            clockInCompletedDate = ciDoneDate,
            clockInCheckedAtMillis = prefs[Keys.CLOCK_IN_CHECKED_AT_MILLIS],
            clockOutCompletedDate = coDoneDate,
            resumeCompletedDate = completedDate,
            myRobinLoggedInDate = prefs[Keys.MYROBIN_LOGGED_IN_DATE],
            userFullName = prefs[Keys.USER_FULL_NAME].orEmpty(),
            userPartnerId = prefs[Keys.USER_PARTNER_ID].orEmpty(),
            userPlacementCity = prefs[Keys.USER_PLACEMENT_CITY].orEmpty(),
            userAvatarUrl = prefs[Keys.USER_AVATAR_URL].orEmpty(),
            isProfileSetupCompleted = prefs[Keys.PROFILE_SETUP_COMPLETED]
                ?: (prefs[Keys.USER_FULL_NAME].orEmpty().isNotBlank() && prefs[Keys.USER_PARTNER_ID].orEmpty().isNotBlank()),
            themeMode = themeMode,
            acknowledgedDisclaimerVersionCode = ackDisclaimerVersion,
            dailyRecords = decodedRecords
        )
    }

    private fun upsertRecordInMap(
        existing: Map<LocalDate, DailyAttendanceRecord>,
        date: LocalDate,
        clockIn: LocalTime,
        clockOut: LocalTime,
        clockInCompleted: Boolean,
        clockOutCompleted: Boolean,
        resumeCompleted: Boolean
    ): Set<String> {
        val updated = existing.toMutableMap()
        updated[date] = DailyAttendanceRecord(
            date = date,
            clockInTime = clockIn,
            clockOutTime = clockOut,
            clockInCompleted = clockInCompleted,
            clockOutCompleted = clockOutCompleted,
            resumeCompleted = resumeCompleted
        )
        return updated.values.map { it.encode() }.toSet()
    }

    suspend fun syncTodaySnapshot(today: LocalDate): WorkScheduleSettings {
        dataStore.edit { prefs ->
            val current = mapPreferences(prefs)
            prefs[Keys.DAILY_RECORDS] = upsertRecordInMap(
                existing = current.dailyRecords,
                date = today,
                clockIn = current.clockInTime,
                clockOut = current.effectiveClockOutTime,
                clockInCompleted = current.isClockInCompletedFor(today),
                clockOutCompleted = current.isClockOutCompletedFor(today),
                resumeCompleted = current.isResumeCompletedFor(today)
            )
        }
        return getCurrentSettings()
    }

    suspend fun updateClockInTime(newClockIn: LocalTime): WorkScheduleSettings {
        val today = LocalDate.now(ZoneId.systemDefault())
        dataStore.edit { prefs ->
            prefs[Keys.CLOCK_IN_HOUR] = newClockIn.hour
            prefs[Keys.CLOCK_IN_MINUTE] = newClockIn.minute
            val manualEnabled = prefs[Keys.MANUAL_CLOCK_OUT_ENABLED] ?: false
            if (!manualEnabled) {
                val autoOut = WorkScheduleCalculator.calculateDefaultClockOut(newClockIn)
                prefs[Keys.MANUAL_CLOCK_OUT_HOUR] = autoOut.hour
                prefs[Keys.MANUAL_CLOCK_OUT_MINUTE] = autoOut.minute
            }
            val updated = mapPreferences(prefs)
            prefs[Keys.DAILY_RECORDS] = upsertRecordInMap(
                existing = updated.dailyRecords,
                date = today,
                clockIn = updated.clockInTime,
                clockOut = updated.effectiveClockOutTime,
                clockInCompleted = updated.isClockInCompletedFor(today),
                clockOutCompleted = updated.isClockOutCompletedFor(today),
                resumeCompleted = updated.isResumeCompletedFor(today)
            )
        }
        return getCurrentSettings()
    }

    suspend fun setManualClockOutEnabled(enabled: Boolean): WorkScheduleSettings {
        val today = LocalDate.now(ZoneId.systemDefault())
        dataStore.edit { prefs ->
            prefs[Keys.MANUAL_CLOCK_OUT_ENABLED] = enabled
            if (!enabled) {
                val clockIn = LocalTime.of(
                    prefs[Keys.CLOCK_IN_HOUR] ?: WorkScheduleSettings.DEFAULT_CLOCK_IN.hour,
                    prefs[Keys.CLOCK_IN_MINUTE] ?: WorkScheduleSettings.DEFAULT_CLOCK_IN.minute
                )
                val autoOut = WorkScheduleCalculator.calculateDefaultClockOut(clockIn)
                prefs[Keys.MANUAL_CLOCK_OUT_HOUR] = autoOut.hour
                prefs[Keys.MANUAL_CLOCK_OUT_MINUTE] = autoOut.minute
            }
            val updated = mapPreferences(prefs)
            prefs[Keys.DAILY_RECORDS] = upsertRecordInMap(
                existing = updated.dailyRecords,
                date = today,
                clockIn = updated.clockInTime,
                clockOut = updated.effectiveClockOutTime,
                clockInCompleted = updated.isClockInCompletedFor(today),
                clockOutCompleted = updated.isClockOutCompletedFor(today),
                resumeCompleted = updated.isResumeCompletedFor(today)
            )
        }
        return getCurrentSettings()
    }

    suspend fun updateManualClockOutTime(newClockOut: LocalTime): WorkScheduleSettings {
        val today = LocalDate.now(ZoneId.systemDefault())
        dataStore.edit { prefs ->
            prefs[Keys.MANUAL_CLOCK_OUT_ENABLED] = true
            prefs[Keys.MANUAL_CLOCK_OUT_HOUR] = newClockOut.hour
            prefs[Keys.MANUAL_CLOCK_OUT_MINUTE] = newClockOut.minute
            val updated = mapPreferences(prefs)
            prefs[Keys.DAILY_RECORDS] = upsertRecordInMap(
                existing = updated.dailyRecords,
                date = today,
                clockIn = updated.clockInTime,
                clockOut = updated.effectiveClockOutTime,
                clockInCompleted = updated.isClockInCompletedFor(today),
                clockOutCompleted = updated.isClockOutCompletedFor(today),
                resumeCompleted = updated.isResumeCompletedFor(today)
            )
        }
        return getCurrentSettings()
    }

    suspend fun toggleActiveDay(day: DayOfWeek): WorkScheduleSettings {
        dataStore.edit { prefs ->
            val current = prefs[Keys.ACTIVE_DAYS]
                ?.mapNotNull { runCatching { DayOfWeek.valueOf(it) }.getOrNull() }
                ?.toMutableSet()
                ?: DayOfWeek.entries.toMutableSet()

            if (day in current) {
                current.remove(day)
            } else {
                current.add(day)
            }
            prefs[Keys.ACTIVE_DAYS] = current.map { it.name }.toSet()
        }
        return getCurrentSettings()
    }

    suspend fun setClockInCompletedForDate(date: LocalDate, completed: Boolean): WorkScheduleSettings {
        dataStore.edit { prefs ->
            if (completed) {
                prefs[Keys.CLOCK_IN_COMPLETED_DATE] = date.toString()
                prefs[Keys.CLOCK_IN_CHECKED_AT_MILLIS] = System.currentTimeMillis()
            } else {
                if (prefs[Keys.CLOCK_IN_COMPLETED_DATE] == date.toString()) {
                    prefs.remove(Keys.CLOCK_IN_COMPLETED_DATE)
                }
                prefs.remove(Keys.CLOCK_IN_CHECKED_AT_MILLIS)
            }
            val updated = mapPreferences(prefs)
            prefs[Keys.DAILY_RECORDS] = upsertRecordInMap(
                existing = updated.dailyRecords,
                date = date,
                clockIn = updated.clockInTime,
                clockOut = updated.effectiveClockOutTime,
                clockInCompleted = completed,
                clockOutCompleted = updated.isClockOutCompletedFor(date),
                resumeCompleted = updated.isResumeCompletedFor(date)
            )
        }
        return getCurrentSettings()
    }

    suspend fun setClockOutCompletedForDate(date: LocalDate, completed: Boolean): WorkScheduleSettings {
        dataStore.edit { prefs ->
            if (completed) {
                prefs[Keys.CLOCK_OUT_COMPLETED_DATE] = date.toString()
            } else if (prefs[Keys.CLOCK_OUT_COMPLETED_DATE] == date.toString()) {
                prefs.remove(Keys.CLOCK_OUT_COMPLETED_DATE)
            }
            val updated = mapPreferences(prefs)
            prefs[Keys.DAILY_RECORDS] = upsertRecordInMap(
                existing = updated.dailyRecords,
                date = date,
                clockIn = updated.clockInTime,
                clockOut = updated.effectiveClockOutTime,
                clockInCompleted = updated.isClockInCompletedFor(date),
                clockOutCompleted = completed,
                resumeCompleted = updated.isResumeCompletedFor(date)
            )
        }
        return getCurrentSettings()
    }

    suspend fun setResumeCompletedForDate(date: LocalDate, completed: Boolean): WorkScheduleSettings {
        dataStore.edit { prefs ->
            if (completed) {
                prefs[Keys.RESUME_COMPLETED_DATE] = date.toString()
            } else if (prefs[Keys.RESUME_COMPLETED_DATE] == date.toString()) {
                prefs.remove(Keys.RESUME_COMPLETED_DATE)
            }
            val updated = mapPreferences(prefs)
            prefs[Keys.DAILY_RECORDS] = upsertRecordInMap(
                existing = updated.dailyRecords,
                date = date,
                clockIn = updated.clockInTime,
                clockOut = updated.effectiveClockOutTime,
                clockInCompleted = updated.isClockInCompletedFor(date),
                clockOutCompleted = updated.isClockOutCompletedFor(date),
                resumeCompleted = completed
            )
        }
        return getCurrentSettings()
    }

    suspend fun updateThemeMode(mode: ThemeMode): WorkScheduleSettings {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
        return getCurrentSettings()
    }

    suspend fun acknowledgeDisclaimer(versionCode: Int): WorkScheduleSettings {
        dataStore.edit { prefs ->
            prefs[Keys.ACKNOWLEDGED_DISCLAIMER_VERSION] = versionCode
        }
        return getCurrentSettings()
    }

    suspend fun normalizeResumeDateIfNeeded(today: LocalDate): WorkScheduleSettings {
        dataStore.edit { prefs ->
            val savedCi = prefs[Keys.CLOCK_IN_COMPLETED_DATE]
            if (savedCi != null && savedCi != today.toString()) {
                prefs.remove(Keys.CLOCK_IN_COMPLETED_DATE)
                prefs.remove(Keys.CLOCK_IN_CHECKED_AT_MILLIS)
            }
            val savedCo = prefs[Keys.CLOCK_OUT_COMPLETED_DATE]
            if (savedCo != null && savedCo != today.toString()) {
                prefs.remove(Keys.CLOCK_OUT_COMPLETED_DATE)
            }
            val saved = prefs[Keys.RESUME_COMPLETED_DATE]
            if (saved != null && saved != today.toString()) {
                prefs.remove(Keys.RESUME_COMPLETED_DATE)
            }
        }
        return syncTodaySnapshot(today)
    }

    suspend fun setMyRobinLoggedInForDate(date: LocalDate, loggedIn: Boolean): WorkScheduleSettings {
        dataStore.edit { prefs ->
            if (loggedIn) {
                prefs[Keys.MYROBIN_LOGGED_IN_DATE] = date.toString()
            } else if (prefs[Keys.MYROBIN_LOGGED_IN_DATE] == date.toString()) {
                prefs.remove(Keys.MYROBIN_LOGGED_IN_DATE)
            }
        }
        return getCurrentSettings()
    }

    suspend fun saveUserProfile(
        fullName: String,
        partnerId: String,
        placementCity: String,
        avatarUri: String? = null
    ): WorkScheduleSettings {
        dataStore.edit { prefs ->
            prefs[Keys.USER_FULL_NAME] = fullName.trim()
            prefs[Keys.USER_PARTNER_ID] = partnerId.trim()
            prefs[Keys.USER_PLACEMENT_CITY] = placementCity.trim()
            if (avatarUri != null) {
                if (avatarUri.isBlank()) {
                    prefs.remove(Keys.USER_AVATAR_URL)
                } else {
                    prefs[Keys.USER_AVATAR_URL] = avatarUri.trim()
                }
            }
            prefs[Keys.PROFILE_SETUP_COMPLETED] = true
        }
        return getCurrentSettings()
    }

    suspend fun saveCustomAvatarUri(avatarUri: String): WorkScheduleSettings {
        dataStore.edit { prefs ->
            if (avatarUri.isBlank()) {
                prefs.remove(Keys.USER_AVATAR_URL)
            } else {
                prefs[Keys.USER_AVATAR_URL] = avatarUri.trim()
            }
        }
        return getCurrentSettings()
    }

    suspend fun resetAllSettings(): WorkScheduleSettings {
        val current = getCurrentSettings()
        dataStore.edit { prefs ->
            prefs.clear()
            prefs.remove(Keys.CLOCK_IN_CHECKED_AT_MILLIS)
            if (current.acknowledgedDisclaimerVersionCode > 0) {
                prefs[Keys.ACKNOWLEDGED_DISCLAIMER_VERSION] = current.acknowledgedDisclaimerVersionCode
            }
            if (current.isProfileSetupCompleted) {
                prefs[Keys.USER_FULL_NAME] = current.userFullName
                prefs[Keys.USER_PARTNER_ID] = current.userPartnerId
                prefs[Keys.USER_PLACEMENT_CITY] = current.userPlacementCity
                if (current.userAvatarUrl.isNotBlank()) {
                    prefs[Keys.USER_AVATAR_URL] = current.userAvatarUrl
                }
                prefs[Keys.PROFILE_SETUP_COMPLETED] = true
            }
        }
        return getCurrentSettings()
    }
}
