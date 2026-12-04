package com.i3arc.absen.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.i3arc.absen.data.SchedulePreferencesRepository
import com.i3arc.absen.data.scheduleDataStore
import com.i3arc.absen.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = SchedulePreferencesRepository(context.scheduleDataStore)
                val scheduler = ReminderScheduler(context)
                val now = ZonedDateTime.now(ZoneId.systemDefault())
                val today = now.toLocalDate()
                val settings = repo.normalizeResumeDateIfNeeded(today)

                when (action) {
                    ACTION_CLOCK_IN_REMINDER -> {
                        if (today.dayOfWeek in settings.activeDays) {
                            NotificationHelper.showClockInNotification(context, settings.clockInTime)
                        }
                        // Schedule the next active day's clock-in reminder
                        scheduler.scheduleNextClockInReminder(now.plusSeconds(1), settings)
                    }

                    ACTION_RESUME_REMINDER -> {
                        val shiftDateStr = intent.getStringExtra(EXTRA_SHIFT_DATE)
                        val shiftDate = shiftDateStr?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: today
                        val slotIndex = intent.getIntExtra(EXTRA_SLOT_INDEX, 1)

                        if (shiftDate.dayOfWeek in settings.activeDays &&
                            !settings.isResumeCompletedFor(shiftDate)
                        ) {
                            NotificationHelper.showResumeNotification(
                                context = context,
                                slotIndex = slotIndex,
                                clockOutTime = settings.effectiveClockOutTime
                            )
                        }
                        // Ensure remaining slots or next day's slots stay synchronized
                        scheduler.syncResumeReminders(now.plusSeconds(1), settings)
                    }

                    ACTION_MIDNIGHT_ROLLOVER -> {
                        scheduler.syncAllReminders(settings)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_CLOCK_IN_REMINDER = "com.i3arc.absen.ACTION_CLOCK_IN_REMINDER"
        const val ACTION_RESUME_REMINDER = "com.i3arc.absen.ACTION_RESUME_REMINDER"
        const val ACTION_MIDNIGHT_ROLLOVER = "com.i3arc.absen.ACTION_MIDNIGHT_ROLLOVER"

        const val EXTRA_CLOCK_IN_HOUR = "extra_clock_in_hour"
        const val EXTRA_CLOCK_IN_MINUTE = "extra_clock_in_minute"
        const val EXTRA_SHIFT_DATE = "extra_shift_date"
        const val EXTRA_SLOT_INDEX = "extra_slot_index"
        const val EXTRA_CLOCK_OUT_HOUR = "extra_clock_out_hour"
        const val EXTRA_CLOCK_OUT_MINUTE = "extra_clock_out_minute"
    }
}
