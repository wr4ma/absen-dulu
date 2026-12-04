package com.i3arc.absen

import com.i3arc.absen.domain.WorkScheduleCalculator
import com.i3arc.absen.domain.WorkScheduleSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class WorkScheduleCalculatorTest {

    private val wib = ZoneId.of("Asia/Jakarta")

    @Test
    fun `default clock out is automatically calculated as clock in plus 9 hours 30 minutes`() {
        val settings = WorkScheduleSettings(
            clockInTime = LocalTime.of(8, 0),
            manualClockOutEnabled = false,
            manualClockOutTime = LocalTime.of(16, 0) // ignored when manual is false
        )
        assertEquals(LocalTime.of(17, 30), settings.effectiveClockOutTime)

        val afternoonShift = WorkScheduleSettings(
            clockInTime = LocalTime.of(15, 45),
            manualClockOutEnabled = false
        )
        assertEquals(LocalTime.of(1, 15), afternoonShift.effectiveClockOutTime)
    }

    @Test
    fun `manual clock out is preserved when clock in changes`() {
        val initial = WorkScheduleSettings(
            clockInTime = LocalTime.of(8, 0),
            manualClockOutEnabled = true,
            manualClockOutTime = LocalTime.of(18, 15)
        )
        val updatedClockIn = initial.copy(clockInTime = LocalTime.of(9, 0))
        assertEquals(LocalTime.of(18, 15), updatedClockIn.effectiveClockOutTime)
    }

    @Test
    fun `clock in reminder triggers exactly 10 minutes before clock in on active day`() {
        val settings = WorkScheduleSettings(
            clockInTime = LocalTime.of(8, 30),
            activeDays = setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY)
        )
        // Monday 2026-12-07 at 07:00 WIB -> reminder at 08:20 WIB
        val nowBefore = ZonedDateTime.of(2026, 12, 7, 7, 0, 0, 0, wib)
        val reminder = WorkScheduleCalculator.nextClockInReminder(nowBefore, settings)
        assertNotNull(reminder)
        assertEquals(ZonedDateTime.of(2026, 12, 7, 8, 20, 0, 0, wib), reminder)

        // Monday 2026-12-07 at 08:21 WIB (passed today's reminder) -> skips Tuesday, schedules Wednesday 08:20
        val nowAfter = ZonedDateTime.of(2026, 12, 7, 8, 21, 0, 0, wib)
        val nextReminder = WorkScheduleCalculator.nextClockInReminder(nowAfter, settings)
        assertEquals(ZonedDateTime.of(2026, 12, 9, 8, 20, 0, 0, wib), nextReminder)
    }

    @Test
    fun `resume reminders start at clock in plus 2h, repeat every 2h, and never exceed clock out`() {
        val date = LocalDate.of(2026, 12, 7) // Monday
        val settings = WorkScheduleSettings(
            clockInTime = LocalTime.of(8, 0),
            manualClockOutEnabled = false // 17:30
        )
        val nowBeforeShift = ZonedDateTime.of(2026, 12, 7, 7, 30, 0, 0, wib)
        val slots = WorkScheduleCalculator.upcomingResumeSlotsForDate(date, nowBeforeShift, settings)

        // Expected: 10:00, 12:00, 14:00, 16:00 (18:00 > 17:30 is excluded)
        assertEquals(
            listOf(
                LocalTime.of(10, 0),
                LocalTime.of(12, 0),
                LocalTime.of(14, 0),
                LocalTime.of(16, 0)
            ),
            slots.map { it.triggerTime.toLocalTime() }
        )
    }

    @Test
    fun `resume reminders stop when completed and resume only future slots when unchecked before clock out`() {
        val date = LocalDate.of(2026, 12, 7)
        val completedSettings = WorkScheduleSettings(
            clockInTime = LocalTime.of(8, 0),
            resumeCompletedDate = date.toString()
        )
        val midDayNow = ZonedDateTime.of(2026, 12, 7, 12, 30, 0, 0, wib)

        // While completed -> no reminders
        assertTrue(
            WorkScheduleCalculator.upcomingResumeSlotsForDate(date, midDayNow, completedSettings).isEmpty()
        )

        // Unchecked at 12:30 -> only 14:00 and 16:00 scheduled (10:00 and 12:00 are past, not re-sent)
        val uncheckedSettings = completedSettings.copy(resumeCompletedDate = null)
        val remaining = WorkScheduleCalculator.upcomingResumeSlotsForDate(date, midDayNow, uncheckedSettings)
        assertEquals(
            listOf(LocalTime.of(14, 0), LocalTime.of(16, 0)),
            remaining.map { it.triggerTime.toLocalTime() }
        )

        // After clock-out (17:30) -> empty
        val afterClockOut = ZonedDateTime.of(2026, 12, 7, 17, 30, 0, 0, wib)
        assertTrue(
            WorkScheduleCalculator.upcomingResumeSlotsForDate(date, afterClockOut, uncheckedSettings).isEmpty()
        )
    }

    @Test
    fun `resume completion resets automatically on a new local date`() {
        val day1 = LocalDate.of(2026, 12, 7)
        val day2 = LocalDate.of(2026, 12, 8)
        val settings = WorkScheduleSettings(
            clockInTime = LocalTime.of(8, 0),
            resumeCompletedDate = day1.toString()
        )

        assertTrue(settings.isResumeCompletedFor(day1))
        assertEquals(false, settings.isResumeCompletedFor(day2))

        val morningDay2 = ZonedDateTime.of(2026, 12, 8, 8, 5, 0, 0, wib)
        val day2Slots = WorkScheduleCalculator.upcomingResumeSlotsForDate(day2, morningDay2, settings)
        assertEquals(4, day2Slots.size)
        assertNull(WorkScheduleCalculator.nextClockInReminder(morningDay2, settings.copy(activeDays = emptySet())))
    }
}
