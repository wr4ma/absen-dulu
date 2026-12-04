package com.i3arc.absen.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.i3arc.absen.alarm.AlarmSchedulePrecision
import com.i3arc.absen.alarm.ReminderScheduler
import com.i3arc.absen.data.SchedulePreferencesRepository
import com.i3arc.absen.data.scheduleDataStore
import com.i3arc.absen.domain.ScheduledResumeSlot
import com.i3arc.absen.domain.ServiceDestination
import com.i3arc.absen.domain.WorkScheduleCalculator
import com.i3arc.absen.domain.WorkScheduleSettings
import com.i3arc.absen.notification.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

data class MainUiState(
    val settings: WorkScheduleSettings = WorkScheduleSettings(),
    val today: LocalDate = LocalDate.now(),
    val nextClockInReminder: ZonedDateTime? = null,
    val upcomingResumeSlots: List<ScheduledResumeSlot> = emptyList(),
    val hasNotificationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val alarmPrecision: AlarmSchedulePrecision = AlarmSchedulePrecision.EXACT,
    val activeWebDestination: ServiceDestination? = null,
    val showResetConfirmation: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SchedulePreferencesRepository(application.scheduleDataStore)
    private val scheduler = ReminderScheduler(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        refreshPermissionsAndDate()
        viewModelScope.launch {
            repository.settingsFlow.collect { rawSettings ->
                val now = ZonedDateTime.now(ZoneId.systemDefault())
                val today = now.toLocalDate()
                val normalized = if (rawSettings.resumeCompletedDate != null &&
                    rawSettings.resumeCompletedDate != today.toString()
                ) {
                    repository.normalizeResumeDateIfNeeded(today)
                } else {
                    rawSettings
                }

                val precision = scheduler.syncAllReminders(normalized)
                val nextClockIn = WorkScheduleCalculator.nextClockInReminder(now, normalized)
                val resumeSlots = WorkScheduleCalculator.upcomingResumeSlotsForDate(today, now, normalized)

                _uiState.update { state ->
                    state.copy(
                        settings = normalized,
                        today = today,
                        nextClockInReminder = nextClockIn,
                        upcomingResumeSlots = resumeSlots,
                        alarmPrecision = precision,
                        canScheduleExactAlarms = scheduler.canScheduleExactAlarms(),
                        hasNotificationPermission = NotificationHelper.hasNotificationPermission(getApplication())
                    )
                }
            }
        }
    }

    fun refreshPermissionsAndDate() {
        val context = getApplication<Application>()
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        val today = now.toLocalDate()
        val hasNotif = NotificationHelper.hasNotificationPermission(context)
        val canExact = scheduler.canScheduleExactAlarms()

        viewModelScope.launch {
            val normalized = repository.normalizeResumeDateIfNeeded(today)
            val precision = scheduler.syncAllReminders(normalized)
            val nextClockIn = WorkScheduleCalculator.nextClockInReminder(now, normalized)
            val resumeSlots = WorkScheduleCalculator.upcomingResumeSlotsForDate(today, now, normalized)

            _uiState.update { state ->
                state.copy(
                    today = today,
                    settings = normalized,
                    nextClockInReminder = nextClockIn,
                    upcomingResumeSlots = resumeSlots,
                    hasNotificationPermission = hasNotif,
                    canScheduleExactAlarms = canExact,
                    alarmPrecision = precision
                )
            }
        }
    }

    fun onClockInChanged(newTime: LocalTime) {
        viewModelScope.launch {
            repository.updateClockInTime(newTime)
        }
    }

    fun onManualClockOutToggled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setManualClockOutEnabled(enabled)
        }
    }

    fun onManualClockOutChanged(newTime: LocalTime) {
        viewModelScope.launch {
            repository.updateManualClockOutTime(newTime)
        }
    }

    fun onDayToggled(day: DayOfWeek) {
        viewModelScope.launch {
            repository.toggleActiveDay(day)
        }
    }

    fun onResumeCompletedChanged(completed: Boolean) {
        val today = LocalDate.now(ZoneId.systemDefault())
        viewModelScope.launch {
            val updated = repository.setResumeCompletedForDate(today, completed)
            if (completed) {
                scheduler.cancelAllResumeReminders()
            } else {
                scheduler.syncResumeReminders(settings = updated)
            }
        }
    }

    fun onOpenWebDestination(destination: ServiceDestination) {
        _uiState.update { it.copy(activeWebDestination = destination) }
    }

    fun onCloseWebDestination() {
        _uiState.update { it.copy(activeWebDestination = null) }
    }

    fun onRequestResetConfirmation() {
        _uiState.update { it.copy(showResetConfirmation = true) }
    }

    fun onDismissResetConfirmation() {
        _uiState.update { it.copy(showResetConfirmation = false) }
    }

    fun onConfirmResetSettings() {
        viewModelScope.launch {
            repository.resetAllSettings()
            _uiState.update { it.copy(showResetConfirmation = false) }
        }
    }
}
