package com.i3arc.absen

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.i3arc.absen.domain.ThemeMode
import com.i3arc.absen.ui.AppTemporarilyClosedScreen
import com.i3arc.absen.ui.HomeScreen
import com.i3arc.absen.ui.MainViewModel
import com.i3arc.absen.ui.theme.AbsenDuluAhTheme
import com.i3arc.absen.ui.webview.ServiceWebViewScreen

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val useDarkTheme = uiState.settings.themeMode == ThemeMode.DARK

            AbsenDuluAhTheme(darkTheme = useDarkTheme) {
                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) {
                    viewModel.refreshPermissionsAndDate()
                }

                val locationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    viewModel.refreshPermissionsAndDate()
                }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !uiState.hasNotificationPermission
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                val activeDestination = uiState.activeWebDestination
                if (uiState.isAppTemporarilyClosed) {
                    AppTemporarilyClosedScreen(
                        title = uiState.appClosedTitle,
                        message = uiState.appClosedMessage,
                        isChecking = uiState.isCheckingAppStatus,
                        onRetryCheck = viewModel::checkAppRemoteStatus,
                        onExitApp = { finishAffinity() }
                    )
                } else if (activeDestination != null) {
                    ServiceWebViewScreen(
                        destination = activeDestination,
                        onMyRobinSessionDetected = viewModel::onMarkMyRobinLoggedIn,
                        onMyRobinSessionNotDetected = viewModel::markMyRobinNotLoggedInForToday,
                        onClose = viewModel::onCloseWebDestination
                    )
                } else {
                    HomeScreen(
                        uiState = uiState,
                        onSelectTab = viewModel::onSelectTab,
                        onChangeSummaryMonth = viewModel::onChangeSummaryMonth,
                        onSelectSummaryDate = viewModel::onSelectSummaryDate,
                        onAcknowledgeDisclaimer = viewModel::onAcknowledgeDisclaimer,
                        onToggleDebugMode = viewModel::onToggleDebugModeSwitch,
                        onDismissDebugPasswordDialog = viewModel::onDismissDebugPasswordDialog,
                        onVerifyDebugPassword = viewModel::onVerifyDebugPassword,
                        onDebugTriggerClockInAlarm = viewModel::onDebugTriggerClockInAlarmTest,
                        onDebugTriggerClockOutAlarm = viewModel::onDebugTriggerClockOutAlarmTest,
                        onDebugTrigger5SecondHomeClockInNotification = {
                            viewModel.onDebugSchedule5SecondClockInNotification()
                            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                                addCategory(Intent.CATEGORY_HOME)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK
                            }
                            startActivity(homeIntent)
                        },
                        onClockInChanged = viewModel::onClockInChanged,
                        onManualClockOutToggled = viewModel::onManualClockOutToggled,
                        onManualClockOutChanged = viewModel::onManualClockOutChanged,
                        onDayToggled = viewModel::onDayToggled,
                        onClockInCompletedChanged = viewModel::onClockInCompletedChanged,
                        onClockOutCompletedChanged = viewModel::onClockOutCompletedChanged,
                        onResumeCompletedChanged = viewModel::onResumeCompletedChanged,
                        onOpenWebDestination = viewModel::onOpenWebDestination,
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onRequestLocationPermission = {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        onOpenPermissionsDialog = viewModel::onOpenPermissionsDialog,
                        onDismissPermissionsDialog = viewModel::onDismissPermissionsDialog,
                        onCustomAvatarPicked = viewModel::onCustomAvatarPicked,
                        onSaveUserProfile = viewModel::onSaveUserProfile,
                        onOpenEditProfile = viewModel::onOpenEditProfileDialog,
                        onDismissEditProfile = viewModel::onDismissEditProfileDialog,
                        onOpenSettings = viewModel::onOpenSettings,
                        onDismissSettings = viewModel::onDismissSettings,
                        onToggleThemeMode = viewModel::onToggleThemeMode,
                        onThemeModeSelected = viewModel::onThemeModeSelected,
                        onRequestResetConfirmation = viewModel::onRequestResetConfirmation,
                        onDismissResetConfirmation = viewModel::onDismissResetConfirmation,
                        onConfirmResetSettings = viewModel::onConfirmResetSettings,
                        onCheckForUpdate = { viewModel.checkForAppUpdate(silent = false) },
                        onOpenUpdateDialog = viewModel::onOpenUpdateDialog,
                        onDismissUpdateDialog = viewModel::onDismissUpdateDialog,
                        onConfirmDownloadUpdate = viewModel::onStartDownloadAndInstallUpdate,
                        onClearUpdateMessage = viewModel::onClearUpdateMessage,
                        onDismissBpoidGate = viewModel::onDismissBpoidRequiresMyRobinDialog,
                        onOpenMyRobinFromBpoidGate = viewModel::onOpenMyRobinFromBpoidGate
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionsAndDate()
        viewModel.checkAppRemoteStatus()
    }
}
