package com.i3arc.absen.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.i3arc.absen.domain.WorkScheduleCalculator
import com.i3arc.absen.domain.WorkScheduleSettings
import com.i3arc.absen.notification.NotificationHelper
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

enum class AlarmSchedulePrecision {
    EXACT,
    INEXACT_FALLBACK
}

class ReminderScheduler(
    private val context: Context,
    private val alarmManager: AlarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager,
    private val nowProvider: () -> ZonedDateTime = { ZonedDateTime.now(ZoneId.systemDefault()) }
) {

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun currentPrecision(): AlarmSchedulePrecision {
        return if (canScheduleExactAlarms()) {
            AlarmSchedulePrecision.EXACT
        } else {
            AlarmSchedulePrecision.INEXACT_FALLBACK
        }
    }

    /**
     * Reschedules both the next clock-in reminder and upcoming daily resume reminders.
     */
    fun syncAllReminders(settings: WorkScheduleSettings): AlarmSchedulePrecision {
        val now = nowProvider()
        scheduleNextClockInReminder(now, settings)
        syncResumeReminders(now, settings)
        scheduleMidnightRolloverCheck(now)
        return currentPrecision()
    }

    fun scheduleNextClockInReminder(
        now: ZonedDateTime = nowProvider(),
        settings: WorkScheduleSettings
    ) {
        cancelClockInReminder()
        val nextTrigger = WorkScheduleCalculator.nextClockInReminder(now, settings) ?: return
        val pendingIntent = buildClockInPendingIntent(settings)
        setAlarmCompat(nextTrigger.toInstant().toEpochMilli(), pendingIntent)
    }

    fun syncResumeReminders(
        now: ZonedDateTime = nowProvider(),
        settings: WorkScheduleSettings
    ) {
        cancelAllResumeReminders()

        val plan = WorkScheduleCalculator.nextActiveResumePlan(now, settings) ?: return
        val (shiftDate, slots) = plan
        for (slot in slots) {
            val pi = buildResumePendingIntent(
                shiftDate = shiftDate,
                slotIndex = slot.slotIndex,
                settings = settings
            )
            setAlarmCompat(slot.triggerTime.toInstant().toEpochMilli(), pi)
        }
    }

    fun cancelClockInReminder() {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_CLOCK_IN_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_CLOCK_IN,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun cancelAllResumeReminders() {
        for (slot in 1..MAX_RESUME_SLOTS) {
            val intent = Intent(context, ReminderReceiver::class.java).apply {
                action = ReminderReceiver.ACTION_RESUME_REMINDER
            }
            val pi = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_RESUME_BASE + slot,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
        NotificationHelper.cancelAllResumeNotifications(context)
    }

    /**
     * Schedules a lightweight local midnight check so reminders roll over cleanly on a new local date.
     */
    fun scheduleMidnightRolloverCheck(now: ZonedDateTime = nowProvider()) {
        val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone).plusSeconds(5)
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_MIDNIGHT_ROLLOVER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_MIDNIGHT,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            nextMidnight.toInstant().toEpochMilli(),
            pi
        )
    }

    private fun buildClockInPendingIntent(settings: WorkScheduleSettings): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_CLOCK_IN_REMINDER
            putExtra(ReminderReceiver.EXTRA_CLOCK_IN_HOUR, settings.clockInTime.hour)
            putExtra(ReminderReceiver.EXTRA_CLOCK_IN_MINUTE, settings.clockInTime.minute)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_CLOCK_IN,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildResumePendingIntent(
        shiftDate: LocalDate,
        slotIndex: Int,
        settings: WorkScheduleSettings
    ): PendingIntent {
        val clockOut = settings.effectiveClockOutTime
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_RESUME_REMINDER
            putExtra(ReminderReceiver.EXTRA_SHIFT_DATE, shiftDate.toString())
            putExtra(ReminderReceiver.EXTRA_SLOT_INDEX, slotIndex)
            putExtra(ReminderReceiver.EXTRA_CLOCK_OUT_HOUR, clockOut.hour)
            putExtra(ReminderReceiver.EXTRA_CLOCK_OUT_MINUTE, clockOut.minute)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_RESUME_BASE + slotIndex,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun setAlarmCompat(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            // Documented fallback when SCHEDULE_EXACT_ALARM is not granted on Android 12+
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    companion object {
        const val REQUEST_CODE_CLOCK_IN = 3001
        const val REQUEST_CODE_MIDNIGHT = 3002
        const val REQUEST_CODE_RESUME_BASE = 4000
        const val MAX_RESUME_SLOTS = 12
    }
}
