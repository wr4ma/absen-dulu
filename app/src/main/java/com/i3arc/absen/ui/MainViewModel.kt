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
import com.i3arc.absen.domain.ThemeMode
import com.i3arc.absen.domain.WorkScheduleCalculator
import com.i3arc.absen.domain.WorkScheduleSettings
import com.i3arc.absen.notification.NotificationHelper
import com.i3arc.absen.ui.webview.GoogleSessionHelper
import com.i3arc.absen.ui.webview.hasLocationPermission
import com.i3arc.absen.update.AppReleaseInfo
import com.i3arc.absen.update.AppUpdateManager
import com.i3arc.absen.update.UpdateCheckResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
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
    val hasLocationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val alarmPrecision: AlarmSchedulePrecision = AlarmSchedulePrecision.EXACT,
    val activeWebDestination: ServiceDestination? = null,
    val showSettingsDialog: Boolean = false,
    val showResetConfirmation: Boolean = false,
    // Google login verification state
    val isGoogleLoggedIn: Boolean = false,
    val pendingGoogleLoginDestination: ServiceDestination? = null,
    val destinationAfterGoogleLogin: ServiceDestination? = null,
    // Auto-update state
    val isCheckingUpdate: Boolean = false,
    val availableUpdate: AppReleaseInfo? = null,
    val showUpdateDialog: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgress: Float = 0f,
    val updateStatusMessage: String? = null,
    val pendingInstallApk: File? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SchedulePreferencesRepository(application.scheduleDataStore)
    private val scheduler = ReminderScheduler(application)
    private val updateManager = AppUpdateManager(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        refreshPermissionsAndDate()
        checkForAppUpdate(silent = true)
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
                val hasGoogleSession = normalized.googleLoginConfirmed || GoogleSessionHelper.hasActiveGoogleCookie()

                _uiState.update { state ->
                    state.copy(
                        settings = normalized,
                        today = today,
                        nextClockInReminder = nextClockIn,
                        upcomingResumeSlots = resumeSlots,
                        alarmPrecision = precision,
                        canScheduleExactAlarms = scheduler.canScheduleExactAlarms(),
                        hasNotificationPermission = NotificationHelper.hasNotificationPermission(getApplication()),
                        hasLocationPermission = hasLocationPermission(getApplication()),
                        isGoogleLoggedIn = hasGoogleSession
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
        val hasLoc = hasLocationPermission(context)
        val canExact = scheduler.canScheduleExactAlarms()

        viewModelScope.launch {
            val normalized = repository.normalizeResumeDateIfNeeded(today)
            val precision = scheduler.syncAllReminders(normalized)
            val nextClockIn = WorkScheduleCalculator.nextClockInReminder(now, normalized)
            val resumeSlots = WorkScheduleCalculator.upcomingResumeSlotsForDate(today, now, normalized)
            val hasGoogleSession = normalized.googleLoginConfirmed || GoogleSessionHelper.hasActiveGoogleCookie()

            _uiState.update { state ->
                state.copy(
                    today = today,
                    settings = normalized,
                    nextClockInReminder = nextClockIn,
                    upcomingResumeSlots = resumeSlots,
                    hasNotificationPermission = hasNotif,
                    hasLocationPermission = hasLoc,
                    canScheduleExactAlarms = canExact,
                    alarmPrecision = precision,
                    isGoogleLoggedIn = hasGoogleSession
                )
            }
        }
    }

    fun onOpenSettings() {
        _uiState.update { it.copy(showSettingsDialog = true) }
    }

    fun onDismissSettings() {
        _uiState.update { it.copy(showSettingsDialog = false) }
    }

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch {
            repository.updateThemeMode(mode)
        }
    }

    fun checkForAppUpdate(silent: Boolean = false) {
        if (_uiState.value.isCheckingUpdate || _uiState.value.isDownloadingUpdate) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingUpdate = true,
                    updateStatusMessage = if (silent) null else "Mengecek pembaruan..."
                )
            }
            when (val result = updateManager.checkForUpdate()) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            availableUpdate = result.release,
                            showUpdateDialog = true,
                            updateStatusMessage = null
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            availableUpdate = null,
                            updateStatusMessage = if (silent) null else "Aplikasi sudah versi terbaru."
                        )
                    }
                }
                is UpdateCheckResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isCheckingUpdate = false,
                            updateStatusMessage = if (silent) null else result.message
                        )
                    }
                }
            }
        }
    }

    fun onDismissUpdateDialog() {
        if (!_uiState.value.isDownloadingUpdate) {
            _uiState.update { it.copy(showUpdateDialog = false) }
        }
    }

    fun onOpenUpdateDialog() {
        if (_uiState.value.availableUpdate != null) {
            _uiState.update { it.copy(showUpdateDialog = true) }
        }
    }

    fun onStartDownloadAndInstallUpdate() {
        val release = _uiState.value.availableUpdate ?: return
        if (_uiState.value.isDownloadingUpdate) return

        val cachedApk = _uiState.value.pendingInstallApk
        if (cachedApk != null && cachedApk.exists()) {
            triggerInstallWithPermissionCheck(cachedApk)
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isDownloadingUpdate = true,
                    updateDownloadProgress = 0f,
                    updateStatusMessage = "Mengunduh pembaruan v${release.versionName}..."
                )
            }

            val downloadResult = updateManager.downloadApk(release.apkUrl) { progress ->
                _uiState.update { state -> state.copy(updateDownloadProgress = progress) }
            }

            downloadResult.fold(
                onSuccess = { apkFile ->
                    _uiState.update {
                        it.copy(
                            isDownloadingUpdate = false,
                            pendingInstallApk = apkFile,
                            updateStatusMessage = "Unduhan selesai. Memasang pembaruan..."
                        )
                    }
                    triggerInstallWithPermissionCheck(apkFile)
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isDownloadingUpdate = false,
                            updateStatusMessage = "Gagal mengunduh: ${error.localizedMessage ?: "Kesalahan jaringan"}"
                        )
                    }
                }
            )
        }
    }

    private fun triggerInstallWithPermissionCheck(apkFile: File) {
        if (!updateManager.canRequestPackageInstalls()) {
            _uiState.update {
                it.copy(
                    updateStatusMessage = "Aktifkan izin 'Instal aplikasi tidak dikenal' untuk Absen dulu ah!, lalu tekan Pasang Sekarang."
                )
            }
            updateManager.openUnknownAppSourcesSettings()
            return
        }
        updateManager.promptInstallApk(apkFile)
    }

    fun onClearUpdateMessage() {
        _uiState.update { it.copy(updateStatusMessage = null) }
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
        if (destination.requiresGoogleLogin) {
            val cookieActive = GoogleSessionHelper.hasActiveGoogleCookie()
            val loggedIn = cookieActive || _uiState.value.settings.googleLoginConfirmed
            if (!loggedIn) {
                _uiState.update {
                    it.copy(
                        pendingGoogleLoginDestination = destination,
                        isGoogleLoggedIn = false
                    )
                }
                return
            }
        }
        _uiState.update {
            it.copy(
                activeWebDestination = destination,
                showSettingsDialog = false
            )
        }
    }

    fun onStartGoogleLogin(followUpDestination: ServiceDestination? = null) {
        _uiState.update {
            it.copy(
                pendingGoogleLoginDestination = null,
                destinationAfterGoogleLogin = followUpDestination,
                showSettingsDialog = false,
                activeWebDestination = ServiceDestination.GOOGLE_LOGIN
            )
        }
    }

    fun onConfirmAlreadyLoggedInAndProceed() {
        val target = _uiState.value.pendingGoogleLoginDestination ?: return
        viewModelScope.launch {
            repository.setGoogleLoginConfirmed(true)
        }
        _uiState.update {
            it.copy(
                isGoogleLoggedIn = true,
                pendingGoogleLoginDestination = null,
                activeWebDestination = target
            )
        }
    }

    fun onDismissGoogleLoginPrompt() {
        _uiState.update { it.copy(pendingGoogleLoginDestination = null) }
    }

    fun onGoogleLoginDetected() {
        viewModelScope.launch {
            repository.setGoogleLoginConfirmed(true)
        }
        _uiState.update { it.copy(isGoogleLoggedIn = true) }
    }

    fun onCloseWebDestination() {
        val current = _uiState.value.activeWebDestination
        val followUp = _uiState.value.destinationAfterGoogleLogin
        val cookieNowActive = GoogleSessionHelper.hasActiveGoogleCookie()
        if (cookieNowActive) {
            viewModelScope.launch {
                repository.setGoogleLoginConfirmed(true)
            }
        }

        if (current == ServiceDestination.GOOGLE_LOGIN && followUp != null &&
            (cookieNowActive || _uiState.value.isGoogleLoggedIn)
        ) {
            _uiState.update {
                it.copy(
                    isGoogleLoggedIn = true,
                    destinationAfterGoogleLogin = null,
                    activeWebDestination = followUp
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    isGoogleLoggedIn = cookieNowActive || it.isGoogleLoggedIn,
                    destinationAfterGoogleLogin = null,
                    activeWebDestination = null
                )
            }
        }
    }

    fun onRequestResetConfirmation() {
        _uiState.update {
            it.copy(
                showSettingsDialog = false,
                showResetConfirmation = true
            )
        }
    }

    fun onDismissResetConfirmation() {
        _uiState.update { it.copy(showResetConfirmation = false) }
    }

    fun onConfirmResetSettings() {
        viewModelScope.launch {
            repository.resetAllSettings()
            _uiState.update {
                it.copy(
                    showResetConfirmation = false,
                    isGoogleLoggedIn = GoogleSessionHelper.hasActiveGoogleCookie()
                )
            }
        }
    }
}
