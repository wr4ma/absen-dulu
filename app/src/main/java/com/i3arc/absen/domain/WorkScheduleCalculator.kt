package com.i3arc.absen.domain

import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

object WorkScheduleCalculator {

    /**
     * Default clock-out is always clock-in + 9 hours 30 minutes.
     */
    fun calculateDefaultClockOut(clockIn: LocalTime): LocalTime {
        return clockIn
            .plusHours(WorkScheduleSettings.DEFAULT_WORK_HOURS)
            .plusMinutes(WorkScheduleSettings.DEFAULT_WORK_MINUTES)
    }

    /**
     * Computes shift start and end ZonedDateTime on [shiftDate], handling overnight shifts
     * if effectiveClockOut is earlier than or equal to clockIn.
     */
    fun shiftWindowForDate(
        shiftDate: LocalDate,
        settings: WorkScheduleSettings,
        zoneId: java.time.ZoneId
    ): Pair<ZonedDateTime, ZonedDateTime> {
        val start = ZonedDateTime.of(shiftDate, settings.clockInTime, zoneId)
        val endTime = settings.effectiveClockOutTime
        val endDate = if (!endTime.isAfter(settings.clockInTime)) {
            shiftDate.plusDays(1)
        } else {
            shiftDate
        }
        val end = ZonedDateTime.of(endDate, endTime, zoneId)
        return start to end
    }

    fun shiftDuration(settings: WorkScheduleSettings): Duration {
        val dummyDate = LocalDate.of(2026, 1, 1)
        val zone = java.time.ZoneOffset.UTC
        val (start, end) = shiftWindowForDate(dummyDate, settings, zone)
        return Duration.between(start, end)
    }

    /**
     * Computes the next clock-in reminder strictly after [now].
     * Reminder triggers 10 minutes before clock-in on active days of the week.
     * Returns null if no days are active.
     */
    fun nextClockInReminder(
        now: ZonedDateTime,
        settings: WorkScheduleSettings
    ): ZonedDateTime? {
        if (settings.activeDays.isEmpty()) return null

        val zone = now.zone
        // Check from yesterday (in case clock-in is early morning like 00:05 and reminder is 23:55 prev day)
        // up to 8 days ahead so we always cover a full 7-day cycle.
        for (offset in -1L..8L) {
            val shiftDate = now.toLocalDate().plusDays(offset)
            if (shiftDate.dayOfWeek !in settings.activeDays) continue

            val shiftStart = ZonedDateTime.of(shiftDate, settings.clockInTime, zone)
            val reminderTime = shiftStart.minusMinutes(WorkScheduleSettings.CLOCK_IN_LEAD_MINUTES)
            if (reminderTime.isAfter(now)) {
                return reminderTime
            }
        }
        return null
    }

    /**
     * Computes upcoming daily resume reminder slots for the given [shiftDate].
     * - Starts at clock-in + 2 hours, repeating every 2 hours.
     * - Must NOT pass clock-out (!slotTime.isAfter(shiftEnd)).
     * - Only returns slots strictly in the future (> [now]) so past slots are never re-fired.
     * - Returns empty list if [shiftDate] is not an active day or resume is already marked completed.
     */
    fun upcomingResumeSlotsForDate(
        shiftDate: LocalDate,
        now: ZonedDateTime,
        settings: WorkScheduleSettings
    ): List<ScheduledResumeSlot> {
        if (shiftDate.dayOfWeek !in settings.activeDays) return emptyList()
        if (settings.isResumeCompletedFor(shiftDate)) return emptyList()

        val (shiftStart, shiftEnd) = shiftWindowForDate(shiftDate, settings, now.zone)
        if (!now.isBefore(shiftEnd)) {
            return emptyList()
        }

        val slots = mutableListOf<ScheduledResumeSlot>()
        var index = 1
        while (true) {
            val candidate = shiftStart.plusHours(WorkScheduleSettings.RESUME_INTERVAL_HOURS * index)
            if (candidate.isAfter(shiftEnd)) {
                break
            }
            if (candidate.isAfter(now)) {
                slots.add(ScheduledResumeSlot(slotIndex = index, triggerTime = candidate))
            }
            index++
            // Safety cap (max 12 two-hour slots in 24h)
            if (index > 12) break
        }
        return slots
    }

    /**
     * Finds the next active shift date on or after [now.toLocalDate()] whose resume reminders
     * have not yet ended, and returns its upcoming slots.
     * Used to schedule today's slots or pre-schedule tomorrow's first slot after today's shift ends.
     */
    fun nextActiveResumePlan(
        now: ZonedDateTime,
        settings: WorkScheduleSettings
    ): Pair<LocalDate, List<ScheduledResumeSlot>>? {
        if (settings.activeDays.isEmpty()) return null

        for (offset in 0L..8L) {
            val candidateDate = now.toLocalDate().plusDays(offset)
            val slots = upcomingResumeSlotsForDate(candidateDate, now, settings)
            if (slots.isNotEmpty()) {
                return candidateDate to slots
            }
        }
        return null
    }
}
