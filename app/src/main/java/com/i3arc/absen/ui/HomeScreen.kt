package com.i3arc.absen.ui

import android.annotation.SuppressLint
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.i3arc.absen.BuildConfig
import com.i3arc.absen.domain.ServiceDestination
import com.i3arc.absen.domain.ThemeMode
import com.i3arc.absen.domain.WorkScheduleCalculator
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val indonesianLocale: Locale = Locale.forLanguageTag("id-ID")
private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy", indonesianLocale)
private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

@SuppressLint("BatteryLife")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    uiState: MainUiState,
    onClockInChanged: (LocalTime) -> Unit,
    onManualClockOutToggled: (Boolean) -> Unit,
    onManualClockOutChanged: (LocalTime) -> Unit,
    onDayToggled: (DayOfWeek) -> Unit,
    onResumeCompletedChanged: (Boolean) -> Unit,
    onOpenWebDestination: (ServiceDestination) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit = {},
    onOpenPermissionsDialog: () -> Unit = {},
    onDismissPermissionsDialog: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onDismissSettings: () -> Unit = {},
    onThemeModeSelected: (ThemeMode) -> Unit = {},
    onRequestResetConfirmation: () -> Unit,
    onDismissResetConfirmation: () -> Unit,
    onConfirmResetSettings: () -> Unit,
    onCheckForUpdate: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    onDismissUpdateDialog: () -> Unit = {},
    onConfirmDownloadUpdate: () -> Unit = {},
    onClearUpdateMessage: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings = uiState.settings
    val availableUpdate = uiState.availableUpdate
    val isResumeDoneToday = settings.isResumeCompletedFor(uiState.today)
    val duration = WorkScheduleCalculator.shiftDuration(settings)
    val durationHours = duration.toHours()
    val durationMinutes = duration.toMinutes() % 60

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

    val missingPermissionsCount = listOf(
        !uiState.hasNotificationPermission,
        !uiState.hasLocationPermission,
        !uiState.canScheduleExactAlarms,
        !uiState.isIgnoringBatteryOptimizations
    ).count { it }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Absen dulu ah!",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${uiState.today.format(dateFormatter)} • v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (availableUpdate != null) {
                        TextButton(
                            onClick = onOpenUpdateDialog,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("topbar_update_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = "Update versi baru tersedia"
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Update")
                        }
                    }
                    TextButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Pengaturan aplikasi"
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Settings")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Available Update Banner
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

            // Status message from manual update check (when Settings dialog is closed)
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

            // 1. [Izin] — Tampil hanya jika masih ada izin yang belum diberikan; otomatis hilang jika semua izin aktif
            if (!uiState.allPermissionsGranted) {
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
                                    text = "Aktifkan lokasi, notifikasi, alarm tepat waktu, dan pengecualian baterai agar pengingat serta absensi berjalan lancar.",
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

            // 2. [Absen] — Fokus pada pengaturan Clock-in & Clock-out serta tombol Absen MyRobin & BPOID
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
                                text = "Clock-in",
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

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Clock-out (${if (settings.manualClockOutEnabled) "Manual" else "Otomatis +9 jam 30 menit"})",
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

                    // Active schedule summary box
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
                            val nextReminderText = uiState.nextClockInReminder?.let {
                                "Pengingat clock-in berikutnya: ${it.toLocalDate().format(dateFormatter)} pukul ${it.toLocalTime().format(timeFormatter)}"
                            } ?: "Tidak ada hari aktif yang dipilih."
                            Text(
                                text = nextReminderText,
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

                    // Tombol Absen MyRobin & BPOID di bagian bawah section Absen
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

            // 3. [Report Resume] — Fokus pada pengecekan resume harian + tombol Report untuk mengisi resume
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
                            .defaultMinSize(minHeight = 48.dp),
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

    // Popup Perizinan Aplikasi (Lokasi, Notifikasi, Alarm Tepat Waktu, Pengecualian Baterai)
    if (uiState.showPermissionsDialog && !uiState.allPermissionsGranted) {
        AlertDialog(
            onDismissRequest = onDismissPermissionsDialog,
            title = { Text("Perizinan Aplikasi") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Berikan semua izin berikut agar notifikasi tepat waktu dan akses lokasi absensi tidak terhambat sistem:",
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
                        description = "Menampilkan pengingat clock-in dan pengisian resume.",
                        granted = uiState.hasNotificationPermission,
                        actionLabel = "Izinkan Notifikasi",
                        onAction = onRequestNotificationPermission
                    )

                    HorizontalDivider()

                    PermissionActionItem(
                        icon = Icons.Default.AccessTime,
                        title = "Alarm Tepat Waktu",
                        description = "Menjaga alarm berbunyi tepat di menit yang dijadwalkan.",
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
                }
            },
            confirmButton = {
                TextButton(onClick = onDismissPermissionsDialog) {
                    Text("Tutup")
                }
            }
        )
    }

    // Settings Dialog (Tema Tampilan + Pembaruan Aplikasi + Reset Pengaturan)
    if (uiState.showSettingsDialog) {
        AlertDialog(
            onDismissRequest = onDismissSettings,
            title = { Text("Pengaturan Aplikasi") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Tema Tampilan",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { onThemeModeSelected(mode) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.themeMode == mode,
                                onClick = { onThemeModeSelected(mode) }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    Text(
                        text = "Pembaruan Aplikasi (v${BuildConfig.VERSION_NAME})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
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

                    HorizontalDivider()

                    Text(
                        text = "Data & Jadwal",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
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
            },
            confirmButton = {
                TextButton(onClick = onDismissSettings) {
                    Text("Tutup")
                }
            }
        )
    }

    // In-App Update Dialog
    if (uiState.showUpdateDialog && availableUpdate != null) {
        AlertDialog(
            onDismissRequest = onDismissUpdateDialog,
            title = {
                Text("Pembaruan Tersedia • v${availableUpdate.versionName}")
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
                    enabled = !uiState.isDownloadingUpdate
                ) {
                    Text(
                        if (uiState.pendingInstallApk != null) {
                            "Pasang Sekarang"
                        } else {
                            "Unduh & Update"
                        }
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissUpdateDialog,
                    enabled = !uiState.isDownloadingUpdate
                ) {
                    Text("Nanti")
                }
            }
        )
    }

    if (uiState.showResetConfirmation) {
        AlertDialog(
            onDismissRequest = onDismissResetConfirmation,
            title = { Text("Reset Pengaturan?") },
            text = {
                Text("Semua jam kerja, hari aktif, tema tampilan, dan status resume harian akan dikembalikan ke pengaturan awal.")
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
