package com.i3arc.absen.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.i3arc.absen.domain.ThemeMode
import com.i3arc.absen.domain.WorkScheduleCalculator
import com.i3arc.absen.domain.WorkScheduleSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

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
        val RESUME_COMPLETED_DATE = stringPreferencesKey("resume_completed_date")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GOOGLE_LOGIN_CONFIRMED = booleanPreferencesKey("google_login_confirmed")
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

        val completedDate = prefs[Keys.RESUME_COMPLETED_DATE]
        val themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE])
        val googleLoginConfirmed = prefs[Keys.GOOGLE_LOGIN_CONFIRMED] ?: false

        return WorkScheduleSettings(
            clockInTime = clockIn,
            manualClockOutEnabled = manualEnabled,
            manualClockOutTime = manualOut,
            activeDays = activeDays,
            resumeCompletedDate = completedDate,
            themeMode = themeMode,
            googleLoginConfirmed = googleLoginConfirmed
        )
    }

    suspend fun updateClockInTime(newClockIn: LocalTime): WorkScheduleSettings {
        dataStore.edit { prefs ->
            prefs[Keys.CLOCK_IN_HOUR] = newClockIn.hour
            prefs[Keys.CLOCK_IN_MINUTE] = newClockIn.minute
            val manualEnabled = prefs[Keys.MANUAL_CLOCK_OUT_ENABLED] ?: false
            if (!manualEnabled) {
                val autoOut = WorkScheduleCalculator.calculateDefaultClockOut(newClockIn)
                prefs[Keys.MANUAL_CLOCK_OUT_HOUR] = autoOut.hour
                prefs[Keys.MANUAL_CLOCK_OUT_MINUTE] = autoOut.minute
            }
        }
        return getCurrentSettings()
    }

    suspend fun setManualClockOutEnabled(enabled: Boolean): WorkScheduleSettings {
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
        }
        return getCurrentSettings()
    }

    suspend fun updateManualClockOutTime(newClockOut: LocalTime): WorkScheduleSettings {
        dataStore.edit { prefs ->
            prefs[Keys.MANUAL_CLOCK_OUT_ENABLED] = true
            prefs[Keys.MANUAL_CLOCK_OUT_HOUR] = newClockOut.hour
            prefs[Keys.MANUAL_CLOCK_OUT_MINUTE] = newClockOut.minute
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

    suspend fun setResumeCompletedForDate(date: LocalDate, completed: Boolean): WorkScheduleSettings {
        dataStore.edit { prefs ->
            if (completed) {
                prefs[Keys.RESUME_COMPLETED_DATE] = date.toString()
            } else {
                if (prefs[Keys.RESUME_COMPLETED_DATE] == date.toString()) {
                    prefs.remove(Keys.RESUME_COMPLETED_DATE)
                }
            }
        }
        return getCurrentSettings()
    }

    suspend fun updateThemeMode(mode: ThemeMode): WorkScheduleSettings {
        dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
        return getCurrentSettings()
    }

    suspend fun setGoogleLoginConfirmed(confirmed: Boolean): WorkScheduleSettings {
        dataStore.edit { prefs ->
            prefs[Keys.GOOGLE_LOGIN_CONFIRMED] = confirmed
        }
        return getCurrentSettings()
    }

    /**
     * Clears stale resume completion flags from previous local dates.
     */
    suspend fun normalizeResumeDateIfNeeded(today: LocalDate): WorkScheduleSettings {
        dataStore.edit { prefs ->
            val saved = prefs[Keys.RESUME_COMPLETED_DATE]
            if (saved != null && saved != today.toString()) {
                prefs.remove(Keys.RESUME_COMPLETED_DATE)
            }
        }
        return getCurrentSettings()
    }

    suspend fun resetAllSettings(): WorkScheduleSettings {
        dataStore.edit { prefs ->
            prefs.clear()
        }
        return getCurrentSettings()
    }
}
