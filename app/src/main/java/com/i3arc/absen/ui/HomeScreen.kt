package com.i3arc.absen.ui

import android.annotation.SuppressLint
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.i3arc.absen.BuildConfig
import com.i3arc.absen.domain.DailyAttendanceRecord
import com.i3arc.absen.domain.HomeTab
import com.i3arc.absen.domain.PlacementCityOptions
import com.i3arc.absen.domain.ServiceDestination
import com.i3arc.absen.domain.ThemeMode
import com.i3arc.absen.domain.WorkScheduleCalculator
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val indonesianLocale: Locale = Locale.forLanguageTag("id-ID")
private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", indonesianLocale)
private val monthYearFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", indonesianLocale)
private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

private const val DISCLAIMER_TEXT = """DISCLAIMER

Aplikasi ini merupakan aplikasi independen dan tidak memiliki afiliasi atau hubungan resmi dengan MyRobin. Aplikasi ini dibuat semata-mata sebagai alat bantu pengingat absensi untuk meminimalkan risiko lupa melakukan absensi yang dapat berdampak pada pencatatan kehadiran maupun perhitungan gaji.

Apabila terdapat pihak yang merasa dirugikan atau menganggap aplikasi ini melanggar hak cipta maupun hak kekayaan intelektual, silakan hubungi developer melalui kontak yang tersedia pada menu Settings.

Terima kasih."""

@SuppressLint("BatteryLife")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: MainUiState,
    onSelectTab: (HomeTab) -> Unit = {},
    onChangeSummaryMonth: (YearMonth) -> Unit = {},
    onSelectSummaryDate: (LocalDate) -> Unit = {},
    onAcknowledgeDisclaimer: () -> Unit = {},
    onToggleDebugMode: (Boolean) -> Unit = {},
    onDismissDebugPasswordDialog: () -> Unit = {},
    onVerifyDebugPassword: (String) -> Unit = {},
    onDebugTriggerClockInAlarm: () -> Unit = {},
    onDebugTriggerClockOutAlarm: () -> Unit = {},
    onDebugTrigger5SecondHomeClockInNotification: () -> Unit = {},
    onClockInChanged: (LocalTime) -> Unit,
    onManualClockOutToggled: (Boolean) -> Unit,
    onManualClockOutChanged: (LocalTime) -> Unit,
    onDayToggled: (DayOfWeek) -> Unit,
    onClockInCompletedChanged: (Boolean) -> Unit = {},
    onClockOutCompletedChanged: (Boolean) -> Unit = {},
    onResumeCompletedChanged: (Boolean) -> Unit,
    onOpenWebDestination: (ServiceDestination) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit = {},
    onOpenPermissionsDialog: () -> Unit = {},
    onDismissPermissionsDialog: () -> Unit = {},
    onCustomAvatarPicked: (Uri?) -> Unit = {},
    onSaveUserProfile: (String, String, String, Uri?) -> Unit = { _, _, _, _ -> },
    onOpenEditProfile: () -> Unit = {},
    onDismissEditProfile: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onDismissSettings: () -> Unit = {},
    onToggleThemeMode: () -> Unit = {},
    onThemeModeSelected: (ThemeMode) -> Unit = {},
    onRequestResetConfirmation: () -> Unit,
    onDismissResetConfirmation: () -> Unit,
    onConfirmResetSettings: () -> Unit,
    onCheckForUpdate: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    onDismissUpdateDialog: () -> Unit = {},
    onConfirmDownloadUpdate: () -> Unit = {},
    onClearUpdateMessage: () -> Unit = {},
    onDismissBpoidGate: () -> Unit = {},
    onOpenMyRobinFromBpoidGate: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = uiState.settings
    val availableUpdate = uiState.availableUpdate

    val openExactAlarmSettings = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}")
            )
            runCatching { context.startActivity(intent) }
        }
    }

    val openBatteryOptimizationSettings: () -> Unit = {
        val directIntent = Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:${context.packageName}")
        )
        val fallbackIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        runCatching { context.startActivity(directIntent) }
            .onFailure { runCatching { context.startActivity(fallbackIntent) } }
    }

    val canOverlay = DebugNotificationHelper.canDrawOverlays(context)
    val missingPermissionsCount = listOf(
        !uiState.hasNotificationPermission,
        !uiState.hasLocationPermission,
        !uiState.canScheduleExactAlarms,
        !uiState.isIgnoringBatteryOptimizations,
        !canOverlay
    ).count { it }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            UserGreetingTopHeader(
                fullName = settings.userFullName,
                partnerId = settings.userPartnerId,
                placementCity = settings.userPlacementCity,
                avatarUrl = settings.userAvatarUrl,
                hasAvailableUpdate = availableUpdate != null,
                onPickAvatarFromGallery = onCustomAvatarPicked,
                onOpenUpdateDialog = onOpenUpdateDialog,
                onOpenSettings = onOpenSettings
            )
        },
        bottomBar = {
            NavigationBar(
                modifier = Modifier.testTag("bottom_navigation_bar")
            ) {
                NavigationBarItem(
                    selected = uiState.selectedTab == HomeTab.HOME,
                    onClick = { onSelectTab(HomeTab.HOME) },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Home"
                        )
                    },
                    label = { Text("Home") },
                    modifier = Modifier.testTag("nav_item_home")
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == HomeTab.SUMMARY,
                    onClick = { onSelectTab(HomeTab.SUMMARY) },
                    icon = {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Summary"
                        )
                    },
                    label = { Text("Summary") },
                    modifier = Modifier.testTag("nav_item_summary")
                )
            }
        }
    ) { innerPadding ->
        when (uiState.selectedTab) {
            HomeTab.HOME -> HomeTabContent(
                uiState = uiState,
                missingPermissionsCount = missingPermissionsCount,
                onOpenPermissionsDialog = onOpenPermissionsDialog,
                onClockInChanged = onClockInChanged,
                onManualClockOutToggled = onManualClockOutToggled,
                onManualClockOutChanged = onManualClockOutChanged,
                onDayToggled = onDayToggled,
                onClockInCompletedChanged = onClockInCompletedChanged,
                onClockOutCompletedChanged = onClockOutCompletedChanged,
                onResumeCompletedChanged = onResumeCompletedChanged,
                onOpenWebDestination = onOpenWebDestination,
                onOpenUpdateDialog = onOpenUpdateDialog,
                onClearUpdateMessage = onClearUpdateMessage,
                modifier = Modifier.padding(innerPadding)
            )
            HomeTab.SUMMARY -> SummaryTabContent(
                uiState = uiState,
                onChangeMonth = onChangeSummaryMonth,
                onSelectDate = onSelectSummaryDate,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    if (uiState.showDisclaimerDialog) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            onDismissRequest = {},
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            ),
            title = {
                Text(
                    text = "Disclaimer Aplikasi",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = DISCLAIMER_TEXT,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onAcknowledgeDisclaimer,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("disclaimer_accept_button")
                ) {
                    Text("Saya Mengerti & Lanjutkan")
                }
            }
        )
    }

    if (uiState.showProfileSetupDialog) {
        UserProfileFormDialog(
            title = "Lengkapi Profil Mitra",
            subtitle = "Isi data diri Anda untuk ditampilkan pada halaman utama aplikasi.",
            initialFullName = settings.userFullName,
            initialPartnerId = settings.userPartnerId,
            initialPlacementCity = settings.userPlacementCity,
            initialAvatarUrl = settings.userAvatarUrl,
            dismissible = false,
            confirmLabel = "Simpan & Lanjutkan",
            onDismiss = {},
            onSave = { name, partnerId, placement, pickedAvatar ->
                onSaveUserProfile(name, partnerId, placement, pickedAvatar)
            }
        )
    }

    if (uiState.showEditProfileDialog) {
        UserProfileFormDialog(
            title = "Ubah Profil Mitra",
            subtitle = "Perbarui foto profil, nama, ID Mitra, dan kota penempatan Anda.",
            initialFullName = settings.userFullName,
            initialPartnerId = settings.userPartnerId,
            initialPlacementCity = settings.userPlacementCity,
            initialAvatarUrl = settings.userAvatarUrl,
            dismissible = true,
            confirmLabel = "Simpan Perubahan",
            onDismiss = onDismissEditProfile,
            onSave = { name, partnerId, placement, pickedAvatar ->
                onSaveUserProfile(name, partnerId, placement, pickedAvatar)
            }
        )
    }

    if (uiState.showPermissionsDialog && (!uiState.allPermissionsGranted || !DebugNotificationHelper.canDrawOverlays(context))) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            onDismissRequest = onDismissPermissionsDialog,
            title = { Text("Perizinan Aplikasi") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Berikan semua izin berikut agar alarm pengingat dan akses lokasi absensi berjalan lancar:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    PermissionActionItem(
                        icon = Icons.Default.LocationOn,
                        title = "Izin Lokasi GPS",
                        description = "Wajib untuk validasi koordinat saat absen MyRobin & BPOID.",
                        granted = uiState.hasLocationPermission,
                        actionLabel = "Izinkan Lokasi",
                        onAction = onRequestLocationPermission
                    )

                    HorizontalDivider()

                    PermissionActionItem(
                        icon = Icons.Default.NotificationsActive,
                        title = "Izin Notifikasi",
                        description = "Menampilkan alarm pengingat clock-in, clock-out, dan resume.",
                        granted = uiState.hasNotificationPermission,
                        actionLabel = "Izinkan Notifikasi",
                        onAction = onRequestNotificationPermission
                    )

                    HorizontalDivider()

                    PermissionActionItem(
                        icon = Icons.Default.AccessTime,
                        title = "Alarm Tepat Waktu",
                        description = "Menjaga alarm 1 layar berbunyi tepat di menit yang dijadwalkan.",
                        granted = uiState.canScheduleExactAlarms,
                        actionLabel = "Izinkan Alarm",
                        onAction = openExactAlarmSettings
                    )

                    HorizontalDivider()

                    PermissionActionItem(
                        icon = Icons.Default.BatteryChargingFull,
                        title = "Pengecualian Baterai",
                        description = "Mencegah sistem mematikan alarm pengingat saat layar mati.",
                        granted = uiState.isIgnoringBatteryOptimizations,
                        actionLabel = "Bebaskan Baterai",
                        onAction = openBatteryOptimizationSettings
                    )

                    HorizontalDivider()

                    PermissionActionItem(
                        icon = Icons.Default.Alarm,
                        title = "Tampil di Atas Layar Lain",
                        description = "Membantu alarm 1 layar muncul langsung di atas layar Home/aplikasi lain saat HP menyala.",
                        granted = DebugNotificationHelper.canDrawOverlays(context),
                        actionLabel = "Izinkan Tampil di Atas",
                        onAction = { DebugNotificationHelper.openOverlaySettings(context) }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissPermissionsDialog) {
                    Text("Tutup")
                }
            }
        )
    }

    if (uiState.showSettingsDialog) {
        val isDark = settings.themeMode == ThemeMode.DARK
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            onDismissRequest = onDismissSettings,
            title = {
                Text(
                    text = "Settings",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Grup 0: Profil Mitra (Nama, ID Mitra, Penempatan, Foto Profil)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Profil Mitra",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = buildString {
                                    append(settings.userFullName.ifBlank { "Belum diisi" })
                                    if (settings.userPartnerId.isNotBlank()) {
                                        append(" • ${settings.userPartnerId}")
                                    }
                                    if (settings.userPlacementCity.isNotBlank()) {
                                        append("\nPenempatan: ${settings.userPlacementCity}")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onOpenEditProfile,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("settings_edit_profile_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Ubah Profil Mitra")
                            }
                        }
                    }

                    // Grup 1: Tampilan Tema (Sederhana Light / Dark)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clickable { onToggleThemeMode() }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (isDark) Icons.Default.DarkMode else Icons.Default.LightMode,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = "Mode Tema: ${if (isDark) "Dark" else "Light"}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isDark) "Aktif: Dark Mode" else "Aktif: Light Mode",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = isDark,
                                onCheckedChange = { onThemeModeSelected(if (it) ThemeMode.DARK else ThemeMode.LIGHT) },
                                modifier = Modifier
                                    .testTag("theme_mode_switch")
                                    .semantics { contentDescription = "Ganti tema Light atau Dark" }
                            )
                        }
                    }

                    // Grup 2: Debug Mode Switch (Terkunci Password) & Panel Debug Saat Aktif
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable { onToggleDebugMode(!uiState.isDebugModeUnlocked) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.BugReport,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Column {
                                        Text(
                                            text = "Debug Mode",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (uiState.isDebugModeUnlocked) {
                                                "Aktif • Menu pengujian alarm ditampilkan"
                                            } else {
                                                "Nonaktif • Memerlukan password untuk mengaktifkan"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = uiState.isDebugModeUnlocked,
                                    onCheckedChange = { onToggleDebugMode(it) },
                                    modifier = Modifier.testTag("debug_mode_switch")
                                )
                            }

                            if (uiState.isDebugModeUnlocked) {
                                HorizontalDivider()
                                Text(
                                    text = "Menguji jalur alarm 1 layar yang sama dengan jadwal asli (-10m clock-in & +5m clock-out).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                OutlinedButton(
                                    onClick = onDebugTriggerClockInAlarm,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("debug_clock_in_alarm_button")
                                ) {
                                    Icon(Icons.Default.Alarm, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Test Alarm Clock-in")
                                }

                                OutlinedButton(
                                    onClick = onDebugTriggerClockOutAlarm,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("debug_clock_out_alarm_button")
                                ) {
                                    Icon(Icons.Default.NotificationsActive, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Test Alarm Clock-out")
                                }

                                OutlinedButton(
                                    onClick = onDebugTrigger5SecondHomeClockInNotification,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("debug_5s_home_notification_button")
                                ) {
                                    Icon(Icons.Default.BugReport, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Ke Home & Alarm Clock-in 5 Detik")
                                }
                            }
                        }
                    }

                    // Grup 3: Update & Reset Pengaturan
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Aplikasi & Data",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            if (availableUpdate != null) {
                                Button(
                                    onClick = onOpenUpdateDialog,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("settings_update_button")
                                ) {
                                    Icon(Icons.Default.SystemUpdate, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Update ke v${availableUpdate.versionName}")
                                }
                            } else {
                                OutlinedButton(
                                    onClick = onCheckForUpdate,
                                    enabled = !uiState.isCheckingUpdate && !uiState.isDownloadingUpdate,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("settings_update_button")
                                ) {
                                    Icon(Icons.Default.SystemUpdate, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(if (uiState.isCheckingUpdate) "Mengecek Update..." else "Cek Update Aplikasi")
                                }
                            }

                            uiState.updateStatusMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            OutlinedButton(
                                onClick = onRequestResetConfirmation,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("settings_reset_button")
                            ) {
                                Icon(Icons.Default.RestartAlt, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Reset Pengaturan")
                            }
                        }
                    }

                    // Grup 4: Detail Developer Kompleks & Tautan Sosial
                    DeveloperDetailCard(
                        versionName = BuildConfig.VERSION_NAME
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissSettings) {
                    Text("Tutup")
                }
            }
        )
    }

    if (uiState.showDebugPasswordDialog) {
        var passwordInput by remember { mutableStateOf("") }
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            onDismissRequest = onDismissDebugPasswordDialog,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Akses Debug Mode",
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Masukkan password developer untuk mengaktifkan Debug Mode.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = { passwordInput = it },
                        label = { Text("Password Debug") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("debug_password_input")
                    )
                    uiState.debugPasswordError?.let { errMsg ->
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onVerifyDebugPassword(passwordInput) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("debug_password_confirm_button")
                ) {
                    Text("Aktifkan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissDebugPasswordDialog,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Batal")
                }
            }
        )
    }

    if (uiState.showUpdateDialog && availableUpdate != null) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            onDismissRequest = {},
            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            ),
            title = {
                Text("Pembaruan Wajib • v${availableUpdate.versionName}")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Versi terpasang: v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})\n" +
                            "Versi baru: v${availableUpdate.versionName} (build ${availableUpdate.versionCode})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = availableUpdate.changelog,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (uiState.isDownloadingUpdate) {
                        LinearProgressIndicator(
                            progress = { uiState.updateDownloadProgress },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Mengunduh: ${(uiState.updateDownloadProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                    uiState.updateStatusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = onConfirmDownloadUpdate,
                    enabled = !uiState.isDownloadingUpdate,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("force_update_confirm_button")
                ) {
                    Text(
                        if (uiState.pendingInstallApk != null) {
                            "Pasang Sekarang"
                        } else if (uiState.isDownloadingUpdate) {
                            "Mengunduh..."
                        } else {
                            "Update"
                        }
                    )
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        (context as? android.app.Activity)?.finishAffinity()
                    },
                    enabled = !uiState.isDownloadingUpdate,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("force_update_exit_button")
                ) {
                    Text("Exit")
                }
            }
        )
    }


    if (uiState.showBpoidRequiresMyRobinDialog) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            onDismissRequest = onDismissBpoidGate,
            title = { Text("Login Absen MyRobin Terlebih Dahulu") },
            text = {
                Text("Absensi BPOID dapat diakses setelah Anda login di Absen MyRobin hari ini. Silakan login di Absen MyRobin terlebih dahulu.")
            },
            confirmButton = {
                Button(onClick = onOpenMyRobinFromBpoidGate) {
                    Text("Buka Absen MyRobin")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissBpoidGate) {
                    Text("Batal")
                }
            }
        )
    }

    if (uiState.showResetConfirmation) {
        AlertDialog(
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            onDismissRequest = onDismissResetConfirmation,
            title = { Text("Reset Pengaturan?") },
            text = {
                Text("Semua jam kerja, hari aktif, tema tampilan, dan status absen/resume harian akan dikembalikan ke pengaturan awal.")
            },
            confirmButton = {
                Button(onClick = onConfirmResetSettings) {
                    Text("Ya, Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissResetConfirmation) {
                    Text("Batal")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeTabContent(
    uiState: MainUiState,
    missingPermissionsCount: Int,
    onOpenPermissionsDialog: () -> Unit,
    onClockInChanged: (LocalTime) -> Unit,
    onManualClockOutToggled: (Boolean) -> Unit,
    onManualClockOutChanged: (LocalTime) -> Unit,
    onDayToggled: (DayOfWeek) -> Unit,
    onClockInCompletedChanged: (Boolean) -> Unit,
    onClockOutCompletedChanged: (Boolean) -> Unit,
    onResumeCompletedChanged: (Boolean) -> Unit,
    onOpenWebDestination: (ServiceDestination) -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onClearUpdateMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = uiState.settings
    val availableUpdate = uiState.availableUpdate
    val isClockInDoneToday = settings.isClockInCompletedFor(uiState.today)
    val isClockOutDoneToday = settings.isClockOutCompletedFor(uiState.today)
    val isResumeDoneToday = settings.isResumeCompletedFor(uiState.today)
    val duration = WorkScheduleCalculator.shiftDuration(settings)
    val durationHours = duration.toHours()
    val durationMinutes = duration.toMinutes() % 60
    val clockInAlarmTime = settings.clockInTime.minusMinutes(10)
    val clockOutAlarmTime = settings.effectiveClockOutTime.plusMinutes(5)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (availableUpdate != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Versi Baru Tersedia (v${availableUpdate.versionName})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Pembaruan langsung tanpa hapus data lama.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onOpenUpdateDialog,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Update")
                    }
                }
            }
        }

        val statusMsg = uiState.updateStatusMessage
        if (statusMsg != null && !uiState.showUpdateDialog && !uiState.showSettingsDialog) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusMsg,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onClearUpdateMessage) {
                        Text("Tutup")
                    }
                }
            }
        }

        // 1. [Izin]
        if ((!uiState.allPermissionsGranted || !DebugNotificationHelper.canDrawOverlays(context))) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("permission_section"),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Izin Aplikasi ($missingPermissionsCount Belum Aktif)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = "Aktifkan lokasi, notifikasi, alarm tepat waktu, dan pengecualian baterai agar alarm 1 layar serta absensi berjalan lancar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    Button(
                        onClick = onOpenPermissionsDialog,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("open_permissions_popup_button")
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Atur Semua Izin Aplikasi")
                    }
                }
            }
        }

        // 2. [Absen]
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("absen_section"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Absen",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Clock-in (Alarm: ${clockInAlarmTime.format(timeFormatter)}, 10m sebelum)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = settings.clockInTime.format(timeFormatter),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("clock_in_value")
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    onClockInChanged(LocalTime.of(hour, minute))
                                },
                                settings.clockInTime.hour,
                                settings.clockInTime.minute,
                                true
                            ).show()
                        },
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.AccessTime, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ubah Clock-in")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onClockInCompletedChanged(!isClockInDoneToday) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isClockInDoneToday,
                        onCheckedChange = onClockInCompletedChanged,
                        modifier = Modifier
                            .testTag("clock_in_completed_checkbox")
                            .semantics { contentDescription = "Sudah clock-in" }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sudah clock-in",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Clock-out (Alarm: ${clockOutAlarmTime.format(timeFormatter)}, 5m sesudah)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = settings.effectiveClockOutTime.format(timeFormatter),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("clock_out_value")
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val currentOut = settings.effectiveClockOutTime
                            TimePickerDialog(
                                context,
                                { _, hour, minute ->
                                    onManualClockOutChanged(LocalTime.of(hour, minute))
                                },
                                currentOut.hour,
                                currentOut.minute,
                                true
                            ).show()
                        },
                        enabled = settings.manualClockOutEnabled,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.AccessTime, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Ubah Clock-out")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onClockOutCompletedChanged(!isClockOutDoneToday) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isClockOutDoneToday,
                        onCheckedChange = onClockOutCompletedChanged,
                        modifier = Modifier
                            .testTag("clock_out_completed_checkbox")
                            .semantics { contentDescription = "Sudah clock-out" }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sudah clock-out",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Atur clock-out manual",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Jika nonaktif, clock-out otomatis mengikuti clock-in + 09:30.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.manualClockOutEnabled,
                        onCheckedChange = onManualClockOutToggled,
                        modifier = Modifier
                            .testTag("manual_clock_out_switch")
                            .semantics { contentDescription = "Atur clock-out manual" }
                    )
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Jadwal Berlaku: ${settings.clockInTime.format(timeFormatter)} – ${settings.effectiveClockOutTime.format(timeFormatter)} (${durationHours}j ${durationMinutes}m)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Alarm 1 layar: Clock-in ${clockInAlarmTime.format(timeFormatter)} (-10m) & Clock-out ${clockOutAlarmTime.format(timeFormatter)} (+5m)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Text(
                    text = "Hari Aktif Pengingat",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DayOfWeek.entries.forEach { day ->
                        val selected = day in settings.activeDays
                        FilterChip(
                            selected = selected,
                            onClick = { onDayToggled(day) },
                            label = { Text(day.shortIndonesianName()) },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        )
                    }
                }

                HorizontalDivider()

                listOf(ServiceDestination.MY_ROBIN, ServiceDestination.BPOID).forEach { destination ->
                    Button(
                        onClick = { onOpenWebDestination(destination) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("service_button_${destination.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInBrowser,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = destination.title,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // 3. [Report Resume]
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("report_resume_section"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Report Resume",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onResumeCompletedChanged(!isResumeDoneToday) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isResumeDoneToday,
                        onCheckedChange = onResumeCompletedChanged,
                        modifier = Modifier
                            .testTag("resume_completed_checkbox")
                            .semantics { contentDescription = "Resume harian sudah diisi" }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Resume harian sudah diisi",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (isResumeDoneToday) {
                                "Selesai untuk hari ini (${uiState.today}). Status otomatis reset besok."
                            } else {
                                "Pengingat aktif setiap 2 jam mulai pukul ${settings.clockInTime.plusHours(2).format(timeFormatter)} hingga ${settings.effectiveClockOutTime.format(timeFormatter)}."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!isResumeDoneToday) {
                    val slotSummary = if (uiState.upcomingResumeSlots.isEmpty()) {
                        "Tidak ada jadwal pengingat resume tersisa untuk hari ini."
                    } else {
                        "Slot tersisa hari ini: " + uiState.upcomingResumeSlots.joinToString(", ") {
                            it.triggerTime.toLocalTime().format(timeFormatter)
                        }
                    }
                    Text(
                        text = slotSummary,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Button(
                    onClick = { onOpenWebDestination(ServiceDestination.REPORT) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("service_button_${ServiceDestination.REPORT.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Isi Report Resume",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryTabContent(
    uiState: MainUiState,
    onChangeMonth: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentMonth = uiState.selectedSummaryMonth
    val selectedDate = uiState.selectedSummaryDate
    val settings = uiState.settings
    val today = uiState.today

    fun resolveRecordForDate(date: LocalDate): DailyAttendanceRecord? {
        return when {
            date == today -> DailyAttendanceRecord(
                date = today,
                clockInTime = settings.clockInTime,
                clockOutTime = settings.effectiveClockOutTime,
                clockInCompleted = settings.isClockInCompletedFor(today),
                clockOutCompleted = settings.isClockOutCompletedFor(today),
                resumeCompleted = settings.isResumeCompletedFor(today)
            )
            settings.dailyRecords.containsKey(date) -> settings.dailyRecords[date]
            date.dayOfWeek in settings.activeDays -> DailyAttendanceRecord(
                date = date,
                clockInTime = settings.clockInTime,
                clockOutTime = settings.effectiveClockOutTime,
                clockInCompleted = settings.isClockInCompletedFor(date),
                clockOutCompleted = settings.isClockOutCompletedFor(date),
                resumeCompleted = settings.isResumeCompletedFor(date)
            )
            else -> null
        }
    }

    var dragDeltaX by remember(currentMonth) { mutableFloatStateOf(0f) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("summary_disclaimer_banner")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "Keterangan rekapan absensi",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Rekapan absensi ini hanya berdasarkan data aplikasi, bukan acuan langsung data payroll.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("summary_calendar_card")
                .pointerInput(currentMonth) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (dragDeltaX < -80f) {
                                onChangeMonth(currentMonth.plusMonths(1))
                            } else if (dragDeltaX > 80f) {
                                onChangeMonth(currentMonth.minusMonths(1))
                            }
                            dragDeltaX = 0f
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragDeltaX += dragAmount
                        }
                    )
                },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onChangeMonth(currentMonth.minusMonths(1)) },
                        modifier = Modifier.testTag("summary_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Bulan sebelumnya"
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = currentMonth.atDay(1).format(monthYearFormatter).replaceFirstChar {
                                if (it.isLowerCase()) it.titlecase(indonesianLocale) else it.toString()
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Geser kiri/kanan atau ketuk panah untuk ganti bulan",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onChangeMonth(currentMonth.plusMonths(1)) },
                        modifier = Modifier.testTag("summary_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Bulan berikutnya"
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    DayOfWeek.entries.forEach { dow ->
                        Text(
                            text = dow.shortIndonesianName(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val firstDayOfMonth = currentMonth.atDay(1)
                val leadingEmptyCells = firstDayOfMonth.dayOfWeek.value - 1
                val totalDays = currentMonth.lengthOfMonth()
                val totalCells = ((leadingEmptyCells + totalDays + 6) / 7) * 7

                for (rowStart in 0 until totalCells step 7) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (offset in 0 until 7) {
                            val cellIndex = rowStart + offset
                            val dayNumber = cellIndex - leadingEmptyCells + 1
                            if (dayNumber !in 1..totalDays) {
                                Spacer(modifier = Modifier.weight(1f).aspectRatio(0.68f))
                            } else {
                                val cellDate = currentMonth.atDay(dayNumber)
                                val record = resolveRecordForDate(cellDate)
                                val isSelected = cellDate == selectedDate
                                val isToday = cellDate == today

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(0.68f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectDate(cellDate) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                        isToday -> MaterialTheme.colorScheme.secondaryContainer
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                    },
                                    border = if (isSelected || isToday) {
                                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    } else {
                                        null
                                    }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 2.dp, vertical = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = dayNumber.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                        if (record != null) {
                                            Text(
                                                text = "In ${if (record.clockInCompleted) "✓" else "✗"}",
                                                fontSize = 8.sp,
                                                lineHeight = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (record.clockInCompleted) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.error
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Clip
                                            )
                                            Text(
                                                text = "Out ${if (record.clockOutCompleted) "✓" else "✗"}",
                                                fontSize = 8.sp,
                                                lineHeight = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (record.clockOutCompleted) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.error
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Clip
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(6.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (record.resumeCompleted) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.error
                                                        }
                                                    )
                                            )
                                        } else {
                                            Text(
                                                text = "Libur",
                                                fontSize = 8.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "In/Out ✓/✗ = Checkbox Beranda",
                        style = MaterialTheme.typography.labelSmall
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text("Resume OK", style = MaterialTheme.typography.labelSmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error)
                        )
                        Text("Belum", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        val selectedRecord = resolveRecordForDate(selectedDate)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("summary_selected_date_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Detail Tanggal: ${selectedDate.format(dateFormatter)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (selectedRecord != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedRecord.clockInCompleted) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Clock-in (${selectedRecord.clockInTime.format(timeFormatter)})", style = MaterialTheme.typography.labelSmall)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (selectedRecord.clockInCompleted) "Sudah Clock-in" else "Belum Clock-in",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selectedRecord.clockOutCompleted) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Default.AccessTime, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Clock-out (${selectedRecord.clockOutTime.format(timeFormatter)})", style = MaterialTheme.typography.labelSmall)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (selectedRecord.clockOutCompleted) "Sudah Clock-out" else "Belum Clock-out",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selectedRecord.resumeCompleted) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (selectedRecord.resumeCompleted) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null
                            )
                            Text(
                                text = if (selectedRecord.resumeCompleted) {
                                    "Status Resume: Sudah diisi"
                                } else {
                                    "Status Resume: Belum diisi"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Hari libur / tidak termasuk dalam jadwal hari aktif pengingat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PermissionActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (granted) Icons.Default.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (granted) "$title (Aktif)" else title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (!granted) {
            Button(
                onClick = onAction,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text(actionLabel)
            }
        }
    }
}

private fun DayOfWeek.shortIndonesianName(): String = when (this) {
    DayOfWeek.MONDAY -> "Sen"
    DayOfWeek.TUESDAY -> "Sel"
    DayOfWeek.WEDNESDAY -> "Rab"
    DayOfWeek.THURSDAY -> "Kam"
    DayOfWeek.FRIDAY -> "Jum"
    DayOfWeek.SATURDAY -> "Sab"
    DayOfWeek.SUNDAY -> "Min"
}

private class ScallopedAvatarShape(private val lobes: Int = 6) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val minDim = minOf(size.width, size.height)
        val baseRadius = minDim * 0.43f
        val waveAmp = minDim * 0.065f
        val steps = 120
        for (i in 0..steps) {
            val theta = (2.0 * PI * i) / steps
            val r = baseRadius + waveAmp * cos(lobes * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

@Composable
private fun DefaultProfileAvatarGraphic(modifier: Modifier = Modifier) {
    val bgTint = MaterialTheme.colorScheme.primaryContainer
    val shirtColor = MaterialTheme.colorScheme.primary
    val skinColor = Color(0xFFE8B89A)
    val hairColor = Color(0xFF2B2D38)

    Canvas(modifier = modifier) {
        drawRect(color = bgTint)
        val w = size.width
        val h = size.height
        val cx = w / 2f

        // Shoulders / shirt silhouette
        drawCircle(
            color = shirtColor,
            radius = w * 0.36f,
            center = Offset(cx, h * 0.94f)
        )
        // Neck
        drawCircle(
            color = skinColor,
            radius = w * 0.085f,
            center = Offset(cx, h * 0.62f)
        )
        // Hair back
        drawCircle(
            color = hairColor,
            radius = w * 0.21f,
            center = Offset(cx, h * 0.40f)
        )
        // Face
        drawCircle(
            color = skinColor,
            radius = w * 0.185f,
            center = Offset(cx, h * 0.44f)
        )
        // Hair top fringe
        drawArc(
            color = hairColor,
            startAngle = 185f,
            sweepAngle = 170f,
            useCenter = true,
            topLeft = Offset(cx - w * 0.19f, h * 0.23f),
            size = Size(w * 0.38f, h * 0.24f)
        )
    }
}

@Composable
private fun UserGreetingTopHeader(
    fullName: String,
    partnerId: String,
    placementCity: String,
    avatarUrl: String,
    hasAvailableUpdate: Boolean,
    onPickAvatarFromGallery: (Uri?) -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val displayName = fullName.ifBlank { "Absen dulu ah!" }
    val formattedId = partnerId.trim().let { raw ->
        when {
            raw.isBlank() -> "ID-—"
            raw.startsWith("ID-", ignoreCase = true) -> "ID-" + raw.substring(3)
            else -> "ID-$raw"
        }
    }
    val displayPlacement = placementCity.ifBlank { "Pilih kota penempatan" }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { pickedUri: Uri? ->
        if (pickedUri != null) {
            onPickAvatarFromGallery(pickedUri)
        }
    }

    var avatarBitmap by remember(avatarUrl) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(avatarUrl) {
        if (avatarUrl.isBlank()) {
            avatarBitmap = null
            return@LaunchedEffect
        }
        avatarBitmap = withContext(Dispatchers.IO) {
            runCatching {
                when {
                    avatarUrl.startsWith("file://") || avatarUrl.startsWith("content://") -> {
                        val parsed = Uri.parse(avatarUrl)
                        context.contentResolver.openInputStream(parsed)?.use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    }
                    else -> {
                        val conn = URL(avatarUrl).openConnection().apply {
                            connectTimeout = 5000
                            readTimeout = 5000
                        }
                        conn.getInputStream().use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    }
                }
            }.getOrNull()
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(ScallopedAvatarShape())
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable(
                        onClickLabel = "Ganti foto profil dari galeri",
                        onClick = { galleryLauncher.launch("image/*") }
                    )
                    .testTag("profile_avatar_button"),
                contentAlignment = Alignment.Center
            ) {
                val bmp = avatarBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "Foto Profil (ketuk untuk ganti dari galeri)",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    DefaultProfileAvatarGraphic(modifier = Modifier.fillMaxSize())
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Halo Selamat datang kembali",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$displayName • $formattedId",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = displayPlacement,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (hasAvailableUpdate) {
                    Surface(
                        onClick = onOpenUpdateDialog,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 44.dp)
                            .testTag("topbar_update_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = "Update versi baru tersedia",
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Update",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Pengaturan aplikasi"
                    )
                }
            }
        }
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserProfileFormDialog(
    title: String,
    subtitle: String,
    initialFullName: String,
    initialPartnerId: String,
    initialPlacementCity: String,
    initialAvatarUrl: String,
    dismissible: Boolean,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Uri?) -> Unit
) {
    val context = LocalContext.current
    var fullName by remember(initialFullName) { mutableStateOf(initialFullName) }
    var partnerId by remember(initialPartnerId) {
        val stripped = if (initialPartnerId.startsWith("ID-", ignoreCase = true)) {
            initialPartnerId.substring(3)
        } else {
            initialPartnerId
        }
        mutableStateOf(stripped)
    }
    var placementCity by remember(initialPlacementCity) { mutableStateOf(initialPlacementCity) }
    var placementExpanded by remember { mutableStateOf(false) }
    var pickedAvatarUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            pickedAvatarUri = uri
        }
    }

    val effectivePreviewSource = pickedAvatarUri?.toString() ?: initialAvatarUrl
    var previewBitmap by remember(effectivePreviewSource) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(effectivePreviewSource) {
        if (effectivePreviewSource.isBlank()) {
            previewBitmap = null
            return@LaunchedEffect
        }
        previewBitmap = withContext(Dispatchers.IO) {
            runCatching {
                when {
                    effectivePreviewSource.startsWith("file://") || effectivePreviewSource.startsWith("content://") -> {
                        val parsed = Uri.parse(effectivePreviewSource)
                        context.contentResolver.openInputStream(parsed)?.use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    }
                    else -> {
                        val conn = URL(effectivePreviewSource).openConnection().apply {
                            connectTimeout = 5000
                            readTimeout = 5000
                        }
                        conn.getInputStream().use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    }
                }
            }.getOrNull()
        }
    }

    val isFormValid = fullName.trim().isNotBlank() &&
        partnerId.trim().isNotBlank() &&
        placementCity.trim().isNotBlank()

    AlertDialog(
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = dismissible
        ),
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(ScallopedAvatarShape())
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable { galleryLauncher.launch("image/*") }
                            .testTag("profile_dialog_avatar_preview"),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = "Pratinjau Foto Profil",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            DefaultProfileAvatarGraphic(modifier = Modifier.fillMaxSize())
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Foto Profil (Opsional)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .testTag("profile_dialog_pick_photo_button")
                        ) {
                            Text(if (previewBitmap != null) "Ganti Foto" else "Pilih dari Galeri")
                        }
                    }
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Nama") },
                    placeholder = { Text("Contoh: Wildhan Ramdhani A") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_dialog_name_input")
                )

                OutlinedTextField(
                    value = partnerId,
                    onValueChange = { partnerId = it },
                    label = { Text("ID Mitra") },
                    placeholder = { Text("Contoh: 355 atau ID-355") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_dialog_partner_id_input")
                )

                ExposedDropdownMenuBox(
                    expanded = placementExpanded,
                    onExpandedChange = { placementExpanded = !placementExpanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = placementCity,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Penempatan") },
                        placeholder = { Text("Pilih Kota/Kabupaten (Jawa Barat & Bali)") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = placementExpanded)
                        },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("profile_dialog_placement_dropdown")
                    )

                    ExposedDropdownMenu(
                        expanded = placementExpanded,
                        onDismissRequest = { placementExpanded = false }
                    ) {
                        PlacementCityOptions.CITIES_JABAR_BALI.forEach { city ->
                            DropdownMenuItem(
                                text = { Text(city) },
                                onClick = {
                                    placementCity = city
                                    placementExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val normalizedId = partnerId.trim().let { raw ->
                        if (raw.startsWith("ID-", ignoreCase = true)) {
                            "ID-" + raw.substring(3)
                        } else {
                            "ID-$raw"
                        }
                    }
                    onSave(fullName.trim(), normalizedId, placementCity.trim(), pickedAvatarUri)
                },
                enabled = isFormValid,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("profile_dialog_save_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = if (dismissible) {
            {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Batal")
                }
            }
        } else {
            null
        }
    )
}


@Composable
fun AppTemporarilyClosedScreen(
    title: String,
    message: String,
    isChecking: Boolean,
    onRetryCheck: () -> Unit,
    onExitApp: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.errorContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.LockClock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    if (isChecking) {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onRetryCheck,
                        enabled = !isChecking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("app_closed_retry_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isChecking) "Mengecek Status..." else "Cek Status Aplikasi")
                    }

                    OutlinedButton(
                        onClick = onExitApp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("app_closed_exit_button")
                    ) {
                        Text("Tutup Aplikasi")
                    }
                }
            }
        }
    }
}


@Composable
private fun DeveloperDetailCard(
    versionName: String
) {
    val context = LocalContext.current
    val githubAvatarUrl = "https://github.com/wr4ma.png"
    var devBitmap by remember(githubAvatarUrl) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(githubAvatarUrl) {
        devBitmap = withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(githubAvatarUrl).openConnection() as java.net.HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = 6000
                    readTimeout = 6000
                    setRequestProperty("User-Agent", "absen-dulu-app")
                }
                try {
                    if (conn.responseCode in 200..299) {
                        conn.inputStream.use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    } else {
                        null
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrNull()
        }
    }

    fun openExternalUrl(url: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("developer_detail_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Kolom kiri: Foto profil bulat
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = devBitmap
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Foto Profil Developer Wil (wr4ma)",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        DefaultProfileAvatarGraphic(modifier = Modifier.fillMaxSize())
                    }
                }

                // Kolom kanan: Nama, Website (dapat diklik), & Icon IG + GitHub
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Wil (wr4ma)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { openExternalUrl("https://wr4ma.my.id") }
                            .padding(vertical = 2.dp)
                            .testTag("developer_website_link")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "wr4ma.my.id",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .size(38.dp)
                                .clickable { openExternalUrl("https://www.instagram.com/wr4ma") }
                                .testTag("developer_instagram_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                InstagramGlyphIcon(
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .size(38.dp)
                                .clickable { openExternalUrl("https://github.com/wr4ma") }
                                .testTag("developer_github_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                GitHubGlyphIcon(
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "IG: wr4ma • GitHub: wr4ma",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "v$versionName",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InstagramGlyphIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.11f
        val corner = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.27f, size.minDimension * 0.27f)
        drawRoundRect(
            color = tint,
            topLeft = androidx.compose.ui.geometry.Offset(stroke / 2f, stroke / 2f),
            size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
            cornerRadius = corner,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
        )
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.22f,
            center = center,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
        )
        drawCircle(
            color = tint,
            radius = size.minDimension * 0.065f,
            center = androidx.compose.ui.geometry.Offset(size.width * 0.73f, size.height * 0.27f)
        )
    }
}

@Composable
private fun GitHubGlyphIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.50f, h * 0.06f)
            cubicTo(w * 0.25f, h * 0.06f, w * 0.05f, h * 0.26f, w * 0.05f, h * 0.51f)
            cubicTo(w * 0.05f, h * 0.71f, w * 0.18f, h * 0.88f, w * 0.36f, h * 0.94f)
            cubicTo(w * 0.39f, h * 0.94f, w * 0.40f, h * 0.92f, w * 0.40f, h * 0.90f)
            lineTo(w * 0.40f, h * 0.82f)
            cubicTo(w * 0.27f, h * 0.85f, w * 0.24f, h * 0.76f, w * 0.24f, h * 0.76f)
            cubicTo(w * 0.22f, h * 0.71f, w * 0.19f, h * 0.69f, w * 0.19f, h * 0.69f)
            cubicTo(w * 0.15f, h * 0.66f, w * 0.19f, h * 0.66f, w * 0.19f, h * 0.66f)
            cubicTo(w * 0.24f, h * 0.66f, w * 0.26f, h * 0.71f, w * 0.26f, h * 0.71f)
            cubicTo(w * 0.30f, h * 0.78f, w * 0.37f, h * 0.76f, w * 0.40f, h * 0.74f)
            cubicTo(w * 0.40f, h * 0.71f, w * 0.42f, h * 0.69f, w * 0.43f, h * 0.68f)
            cubicTo(w * 0.33f, h * 0.67f, w * 0.22f, h * 0.63f, w * 0.22f, h * 0.45f)
            cubicTo(w * 0.22f, h * 0.40f, w * 0.24f, h * 0.36f, w * 0.27f, h * 0.33f)
            cubicTo(w * 0.26f, h * 0.32f, w * 0.25f, h * 0.27f, w * 0.27f, h * 0.21f)
            cubicTo(w * 0.27f, h * 0.21f, w * 0.31f, h * 0.20f, w * 0.40f, h * 0.26f)
            cubicTo(w * 0.43f, h * 0.25f, w * 0.47f, h * 0.25f, w * 0.50f, h * 0.25f)
            cubicTo(w * 0.53f, h * 0.25f, w * 0.57f, h * 0.25f, w * 0.60f, h * 0.26f)
            cubicTo(w * 0.69f, h * 0.20f, w * 0.73f, h * 0.21f, w * 0.73f, h * 0.21f)
            cubicTo(w * 0.75f, h * 0.27f, w * 0.74f, h * 0.32f, w * 0.73f, h * 0.33f)
            cubicTo(w * 0.76f, h * 0.36f, w * 0.78f, h * 0.40f, w * 0.78f, h * 0.45f)
            cubicTo(w * 0.78f, h * 0.63f, w * 0.67f, h * 0.67f, w * 0.57f, h * 0.68f)
            cubicTo(w * 0.59f, h * 0.69f, w * 0.60f, h * 0.72f, w * 0.60f, h * 0.76f)
            lineTo(w * 0.60f, h * 0.90f)
            cubicTo(w * 0.60f, h * 0.92f, w * 0.61f, h * 0.94f, w * 0.64f, h * 0.94f)
            cubicTo(w * 0.82f, h * 0.88f, w * 0.95f, h * 0.71f, w * 0.95f, h * 0.51f)
            cubicTo(w * 0.95f, h * 0.26f, w * 0.75f, h * 0.06f, w * 0.50f, h * 0.06f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}
