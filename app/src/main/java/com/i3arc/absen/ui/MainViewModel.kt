package com.i3arc.absen.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.PowerManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.i3arc.absen.BuildConfig
import com.i3arc.absen.alarm.AlarmSchedulePrecision
import com.i3arc.absen.alarm.ReminderScheduler
import com.i3arc.absen.data.SchedulePreferencesRepository
import com.i3arc.absen.data.scheduleDataStore
import com.i3arc.absen.domain.HomeTab
import com.i3arc.absen.domain.ScheduledResumeSlot
import com.i3arc.absen.domain.ServiceDestination
import com.i3arc.absen.domain.ThemeMode
import com.i3arc.absen.domain.WorkScheduleCalculator
import com.i3arc.absen.domain.WorkScheduleSettings
import com.i3arc.absen.notification.NotificationHelper
import com.i3arc.absen.ui.webview.hasLocationPermission
import com.i3arc.absen.update.AppReleaseInfo
import com.i3arc.absen.update.AppRemoteAccessStatus
import com.i3arc.absen.update.AppUpdateManager
import com.i3arc.absen.update.UpdateCheckResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.security.MessageDigest
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

data class MainUiState(
    val selectedTab: HomeTab = HomeTab.HOME,
    val selectedSummaryMonth: YearMonth = YearMonth.now(),
    val selectedSummaryDate: LocalDate = LocalDate.now(),
    val settings: WorkScheduleSettings = WorkScheduleSettings(),
    val today: LocalDate = LocalDate.now(),
    val nextClockInReminder: ZonedDateTime? = null,
    val upcomingResumeSlots: List<ScheduledResumeSlot> = emptyList(),
    val hasNotificationPermission: Boolean = true,
    val hasLocationPermission: Boolean = true,
    val canScheduleExactAlarms: Boolean = true,
    val isIgnoringBatteryOptimizations: Boolean = true,
    val showPermissionsDialog: Boolean = false,
    val alarmPrecision: AlarmSchedulePrecision = AlarmSchedulePrecision.EXACT,
    val activeWebDestination: ServiceDestination? = null,
    val showSettingsDialog: Boolean = false,
    val showResetConfirmation: Boolean = false,
    val showDisclaimerDialog: Boolean = false,
    val showProfileSetupDialog: Boolean = false,
    val showEditProfileDialog: Boolean = false,
    val showBpoidRequiresMyRobinDialog: Boolean = false,
    val isDebugModeUnlocked: Boolean = false,
    val showDebugPasswordDialog: Boolean = false,
    val debugPasswordError: String? = null,
    val isCheckingAppStatus: Boolean = false,
    val isAppTemporarilyClosed: Boolean = false,
    val appClosedTitle: String = AppUpdateManager.DEFAULT_CLOSED_TITLE,
    val appClosedMessage: String = AppUpdateManager.DEFAULT_CLOSED_MESSAGE,
    val isCheckingUpdate: Boolean = false,
    val availableUpdate: AppReleaseInfo? = null,
    val showUpdateDialog: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgress: Float = 0f,
    val updateStatusMessage: String? = null,
    val pendingInstallApk: File? = null
) {
    val allPermissionsGranted: Boolean
        get() = hasNotificationPermission &&
            hasLocationPermission &&
            canScheduleExactAlarms &&
            isIgnoringBatteryOptimizations
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SchedulePreferencesRepository(application.scheduleDataStore)
    private val scheduler = ReminderScheduler(application)
    private val updateManager = AppUpdateManager(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        refreshPermissionsAndDate()
        checkAppRemoteStatus()
        checkForAppUpdate(silent = true)
        viewModelScope.launch {
            repository.settingsFlow.collect { rawSettings ->
                val now = ZonedDateTime.now(ZoneId.systemDefault())
                val today = now.toLocalDate()
                val needsNormalize =
                    (rawSettings.clockInCompletedDate != null && rawSettings.clockInCompletedDate != today.toString()) ||
                        (rawSettings.clockOutCompletedDate != null && rawSettings.clockOutCompletedDate != today.toString()) ||
                        (rawSettings.resumeCompletedDate != null && rawSettings.resumeCompletedDate != today.toString())

                val normalized = if (needsNormalize) {
                    repository.normalizeResumeDateIfNeeded(today)
                } else {
                    rawSettings
                }

                val appContext = getApplication<Application>()
                val precision = scheduler.syncAllReminders(normalized)
                DebugNotificationHelper.syncClockInAndClockOutAlarms(appContext, normalized)

                val nextClockIn = WorkScheduleCalculator.nextClockInReminder(now, normalized)
                val resumeSlots = WorkScheduleCalculator.upcomingResumeSlotsForDate(today, now, normalized)
                val hasNotif = NotificationHelper.hasNotificationPermission(appContext)
                val hasLoc = hasLocationPermission(appContext)
                val canExact = scheduler.canScheduleExactAlarms()
                val ignoringBattery = checkIgnoringBatteryOptimizations(appContext)
                val allGranted = hasNotif && hasLoc && canExact && ignoringBattery
                val shouldShowDisclaimer = normalized.acknowledgedDisclaimerVersionCode != BuildConfig.VERSION_CODE
                val shouldShowInitialProfileSetup = !shouldShowDisclaimer && !normalized.isProfileSetupCompleted

                _uiState.update { state ->
                    state.copy(
                        settings = normalized,
                        today = today,
                        nextClockInReminder = nextClockIn,
                        upcomingResumeSlots = resumeSlots,
                        alarmPrecision = precision,
                        canScheduleExactAlarms = canExact,
                        hasNotificationPermission = hasNotif,
                        hasLocationPermission = hasLoc,
                        isIgnoringBatteryOptimizations = ignoringBattery,
                        showPermissionsDialog = if (allGranted) false else state.showPermissionsDialog,
                        showDisclaimerDialog = shouldShowDisclaimer,
                        showProfileSetupDialog = shouldShowInitialProfileSetup
                    )
                }
            }
        }
    }

    private fun checkIgnoringBatteryOptimizations(context: Context): Boolean {
        return runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.isIgnoringBatteryOptimizations(context.packageName)
        }.getOrDefault(true)
    }

    fun refreshPermissionsAndDate() {
        val context = getApplication<Application>()
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        val today = now.toLocalDate()
        val hasNotif = NotificationHelper.hasNotificationPermission(context)
        val hasLoc = hasLocationPermission(context)
        val canExact = scheduler.canScheduleExactAlarms()
        val ignoringBattery = checkIgnoringBatteryOptimizations(context)
        val allGranted = hasNotif && hasLoc && canExact && ignoringBattery

        viewModelScope.launch {
            val normalized = repository.normalizeResumeDateIfNeeded(today)
            val precision = scheduler.syncAllReminders(normalized)
            DebugNotificationHelper.syncClockInAndClockOutAlarms(context, normalized)
            val nextClockIn = WorkScheduleCalculator.nextClockInReminder(now, normalized)
            val resumeSlots = WorkScheduleCalculator.upcomingResumeSlotsForDate(today, now, normalized)
            val shouldShowDisclaimer = normalized.acknowledgedDisclaimerVersionCode != BuildConfig.VERSION_CODE

            if (today.dayOfWeek in normalized.activeDays && !normalized.isResumeCompletedFor(today)) {
                DebugNotificationHelper.showResumeAlarmNow(context, normalized)
            }

            _uiState.update { state ->
                state.copy(
                    today = today,
                    settings = normalized,
                    nextClockInReminder = nextClockIn,
                    upcomingResumeSlots = resumeSlots,
                    hasNotificationPermission = hasNotif,
                    hasLocationPermission = hasLoc,
                    canScheduleExactAlarms = canExact,
                    isIgnoringBatteryOptimizations = ignoringBattery,
                    showPermissionsDialog = if (allGranted) false else state.showPermissionsDialog,
                    showDisclaimerDialog = shouldShowDisclaimer,
                    alarmPrecision = precision
                )
            }
        }
    }

    fun onSelectTab(tab: HomeTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onChangeSummaryMonth(newMonth: YearMonth) {
        _uiState.update { state ->
            val dayOfMonth = state.selectedSummaryDate.dayOfMonth.coerceAtMost(newMonth.lengthOfMonth())
            state.copy(
                selectedSummaryMonth = newMonth,
                selectedSummaryDate = newMonth.atDay(dayOfMonth)
            )
        }
    }

    fun onSelectSummaryDate(date: LocalDate) {
        _uiState.update {
            it.copy(
                selectedSummaryDate = date,
                selectedSummaryMonth = YearMonth.from(date)
            )
        }
    }

    fun onAcknowledgeDisclaimer() {
        viewModelScope.launch {
            repository.acknowledgeDisclaimer(BuildConfig.VERSION_CODE)
            _uiState.update { it.copy(showDisclaimerDialog = false) }
        }
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun onToggleDebugModeSwitch(enabled: Boolean) {
        if (enabled) {
            _uiState.update {
                it.copy(
                    showDebugPasswordDialog = true,
                    debugPasswordError = null
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    isDebugModeUnlocked = false,
                    showDebugPasswordDialog = false,
                    debugPasswordError = null
                )
            }
        }
    }

    fun onDismissDebugPasswordDialog() {
        _uiState.update {
            it.copy(
                showDebugPasswordDialog = false,
                debugPasswordError = null
            )
        }
    }

    fun onVerifyDebugPassword(inputPassword: String) {
        val expectedHash = "654ecce802c1347961a3a2f9485411c5e5d115dc7f2a810d5b16240a9a194a54"
        if (sha256Hex(inputPassword.trim()) == expectedHash) {
            _uiState.update {
                it.copy(
                    isDebugModeUnlocked = true,
                    showDebugPasswordDialog = false,
                    debugPasswordError = null
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    debugPasswordError = "Password salah. Debug mode tetap nonaktif."
                )
            }
        }
    }

    fun onDebugTriggerClockInAlarmTest() {
        val context = getApplication<Application>()
        DebugNotificationHelper.showInstantClockInTestAlarm(
            context = context,
            clockInTime = _uiState.value.settings.clockInTime
        )
    }

    fun onDebugTriggerClockOutAlarmTest() {
        val context = getApplication<Application>()
        DebugNotificationHelper.showInstantClockOutTestAlarm(
            context = context,
            clockOutTime = _uiState.value.settings.effectiveClockOutTime
        )
    }

    fun onDebugSchedule5SecondClockInNotification() {
        val context = getApplication<Application>()
        val currentSettings = _uiState.value.settings
        DebugNotificationHelper.syncClockInAndClockOutAlarms(context, currentSettings)
        DebugNotificationHelper.scheduleFiveSecondClockInAlarm(
            context = context,
            settings = currentSettings
        )
        _uiState.update {
            it.copy(
                showSettingsDialog = false,
                selectedTab = HomeTab.HOME
            )
        }
    }

    fun onOpenPermissionsDialog() {
        _uiState.update { it.copy(showPermissionsDialog = true) }
    }

    fun onDismissPermissionsDialog() {
        _uiState.update { it.copy(showPermissionsDialog = false) }
    }

    fun onOpenSettings() {
        _uiState.update { it.copy(showSettingsDialog = true) }
    }

    fun onDismissSettings() {
        _uiState.update { it.copy(showSettingsDialog = false) }
    }

    fun onToggleThemeMode() {
        val nextMode = _uiState.value.settings.themeMode.toggled()
        viewModelScope.launch {
            repository.updateThemeMode(nextMode)
        }
    }

    fun onThemeModeSelected(mode: ThemeMode) {
        viewModelScope.launch {
            repository.updateThemeMode(mode)
        }
    }

    fun checkAppRemoteStatus() {
        if (_uiState.value.isCheckingAppStatus) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingAppStatus = true) }
            val result = updateManager.checkAppRemoteAccessStatus()
            result.fold(
                onSuccess = { status: AppRemoteAccessStatus ->
                    _uiState.update { state ->
                        state.copy(
                            isCheckingAppStatus = false,
                            isAppTemporarilyClosed = status.isClosed,
                            appClosedTitle = status.title,
                            appClosedMessage = status.message,
                            activeWebDestination = if (status.isClosed) null else state.activeWebDestination
                        )
                    }
                },
                onFailure = {
                    _uiState.update { it.copy(isCheckingAppStatus = false) }
                }
            )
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
            _uiState.update {
                it.copy(
                    showSettingsDialog = false,
                    showUpdateDialog = true
                )
            }
        } else {
            checkForAppUpdate(silent = false)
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

    fun onClockInCompletedChanged(completed: Boolean) {
        val today = LocalDate.now(ZoneId.systemDefault())
        viewModelScope.launch {
            val updated = repository.setClockInCompletedForDate(today, completed)
            DebugNotificationHelper.syncClockInAndClockOutAlarms(getApplication<Application>(), updated)
        }
    }

    fun onClockOutCompletedChanged(completed: Boolean) {
        val today = LocalDate.now(ZoneId.systemDefault())
        viewModelScope.launch {
            val updated = repository.setClockOutCompletedForDate(today, completed)
            DebugNotificationHelper.syncClockInAndClockOutAlarms(getApplication<Application>(), updated)
        }
    }

    fun onResumeCompletedChanged(completed: Boolean) {
        val today = LocalDate.now(ZoneId.systemDefault())
        viewModelScope.launch {
            val updated = repository.setResumeCompletedForDate(today, completed)
            val appContext = getApplication<Application>()
            if (completed) {
                scheduler.cancelAllResumeReminders()
            } else {
                scheduler.syncResumeReminders(settings = updated)
            }
            DebugNotificationHelper.syncClockInAndClockOutAlarms(appContext, updated)
        }
    }

    private fun copyUriToInternalAvatar(appContext: Context, uri: Uri): String {
        return runCatching {
            val avatarDir = File(appContext.filesDir, "profile").apply { mkdirs() }
            avatarDir.listFiles()?.forEach { it.delete() }
            val outFile = File(avatarDir, "avatar_${System.currentTimeMillis()}.jpg")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            if (outFile.exists() && outFile.length() > 0L) {
                Uri.fromFile(outFile).toString()
            } else {
                ""
            }
        }.getOrDefault("")
    }

    fun onCustomAvatarPicked(uri: Uri?) {
        if (uri == null) return
        val appContext = getApplication<Application>()
        viewModelScope.launch {
            val savedFileUri = copyUriToInternalAvatar(appContext, uri)
            if (savedFileUri.isNotBlank()) {
                repository.saveCustomAvatarUri(savedFileUri)
            }
        }
    }

    fun onOpenEditProfileDialog() {
        _uiState.update {
            it.copy(
                showSettingsDialog = false,
                showEditProfileDialog = true
            )
        }
    }

    fun onDismissEditProfileDialog() {
        _uiState.update { it.copy(showEditProfileDialog = false) }
    }

    fun onSaveUserProfile(
        fullName: String,
        partnerId: String,
        placementCity: String,
        pickedAvatarUri: Uri?
    ) {
        val cleanName = fullName.trim()
        val cleanPartnerId = partnerId.trim()
        val cleanPlacement = placementCity.trim()
        if (cleanName.isBlank() || cleanPartnerId.isBlank() || cleanPlacement.isBlank()) return

        val appContext = getApplication<Application>()
        viewModelScope.launch {
            val savedAvatarUri = if (pickedAvatarUri != null) {
                copyUriToInternalAvatar(appContext, pickedAvatarUri).takeIf { it.isNotBlank() }
            } else {
                null
            }
            repository.saveUserProfile(
                fullName = cleanName,
                partnerId = cleanPartnerId,
                placementCity = cleanPlacement,
                avatarUri = savedAvatarUri
            )
            _uiState.update {
                it.copy(
                    showProfileSetupDialog = false,
                    showEditProfileDialog = false
                )
            }
        }
    }

    fun onMarkMyRobinLoggedIn() {
        val today = LocalDate.now(ZoneId.systemDefault())
        viewModelScope.launch {
            repository.setMyRobinLoggedInForDate(today, true)
        }
    }

    fun markMyRobinNotLoggedInForToday() {
        val today = LocalDate.now(ZoneId.systemDefault())
        viewModelScope.launch {
            repository.setMyRobinLoggedInForDate(today, false)
        }
    }

    fun onDismissBpoidRequiresMyRobinDialog() {
        _uiState.update { it.copy(showBpoidRequiresMyRobinDialog = false) }
    }

    fun onOpenMyRobinFromBpoidGate() {
        _uiState.update {
            it.copy(
                showBpoidRequiresMyRobinDialog = false,
                activeWebDestination = ServiceDestination.MY_ROBIN,
                showSettingsDialog = false
            )
        }
    }

    fun onOpenWebDestination(destination: ServiceDestination) {
        if (destination == ServiceDestination.BPOID) {
            val today = LocalDate.now(ZoneId.systemDefault())
            val loggedInMyRobin = _uiState.value.settings.isMyRobinLoggedInFor(today)
            if (!loggedInMyRobin) {
                _uiState.update { it.copy(showBpoidRequiresMyRobinDialog = true) }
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

    fun onCloseWebDestination() {
        _uiState.update { it.copy(activeWebDestination = null) }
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
            _uiState.update { it.copy(showResetConfirmation = false) }
        }
    }
}
