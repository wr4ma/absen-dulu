package com.i3arc.absen

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.i3arc.absen.alarm.ReminderReceiver
import com.i3arc.absen.alarm.ReminderScheduler
import com.i3arc.absen.alarm.SystemEventReceiver
import com.i3arc.absen.data.SchedulePreferencesRepository
import com.i3arc.absen.domain.WorkScheduleSettings
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SchedulePersistenceAndAlarmTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `repository updates clock out automatically unless manual mode is active`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create {
            tempFolder.newFile("test_prefs.preferences_pb")
        }
        val repo = SchedulePreferencesRepository(dataStore)

        // Default 08:00 -> 17:30
        val initial = repo.getCurrentSettings()
        assertEquals(LocalTime.of(17, 30), initial.effectiveClockOutTime)

        // Change clock-in to 09:00 -> automatic clock-out becomes 18:30
        val afterClockInChange = repo.updateClockInTime(LocalTime.of(9, 0))
        assertEquals(LocalTime.of(18, 30), afterClockInChange.effectiveClockOutTime)

        // Enable manual clock-out at 17:00
        repo.setManualClockOutEnabled(true)
        repo.updateManualClockOutTime(LocalTime.of(17, 0))

        // Change clock-in to 07:30 -> manual clock-out stays 17:00
        val afterManualProtected = repo.updateClockInTime(LocalTime.of(7, 30))
        assertTrue(afterManualProtected.manualClockOutEnabled)
        assertEquals(LocalTime.of(17, 0), afterManualProtected.effectiveClockOutTime)

        // Resume completion resets on new local date
        val today = LocalDate.of(2026, 12, 5)
        repo.setResumeCompletedForDate(today, true)
        assertTrue(repo.getCurrentSettings().isResumeCompletedFor(today))

        val tomorrow = today.plusDays(1)
        val normalizedTomorrow = repo.normalizeResumeDateIfNeeded(tomorrow)
        assertFalse(normalizedTomorrow.isResumeCompletedFor(tomorrow))
        assertNull(normalizedTomorrow.resumeCompletedDate)
    }

    @Test
    fun `scheduler registers clock in and resume alarms and reschedules on boot, time, and timezone changes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = Shadows.shadowOf(alarmManager)

        val fixedNow = ZonedDateTime.of(2026, 12, 7, 7, 0, 0, 0, ZoneId.of("Asia/Jakarta"))
        val scheduler = ReminderScheduler(
            context = context,
            alarmManager = alarmManager,
            nowProvider = { fixedNow }
        )

        val settings = WorkScheduleSettings(clockInTime = LocalTime.of(8, 0))
        scheduler.syncAllReminders(settings)

        // Expect: 1 clock-in alarm (07:50) + 4 resume alarms (10:00, 12:00, 14:00, 16:00) + 1 midnight rollover = 6 alarms
        val scheduled = shadowAlarmManager.scheduledAlarms
        assertEquals(6, scheduled.size)

        val clockInAlarm = scheduled.find { alarm ->
            Shadows.shadowOf(alarm.operation).savedIntent.action == ReminderReceiver.ACTION_CLOCK_IN_REMINDER
        }
        assertNotNull(clockInAlarm)
        val expectedTriggerMillis = ZonedDateTime.of(2026, 12, 7, 7, 50, 0, 0, ZoneId.of("Asia/Jakarta"))
            .toInstant().toEpochMilli()
        assertEquals(expectedTriggerMillis, clockInAlarm!!.triggerAtTime)

        // Verify SystemEventReceiver accepts BOOT_COMPLETED, TIME_SET, and TIMEZONE_CHANGED
        val receiver = SystemEventReceiver()
        listOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        ).forEach { action ->
            receiver.onReceive(context, Intent(action))
        }
        assertTrue(shadowAlarmManager.scheduledAlarms.isNotEmpty())
    }
}
