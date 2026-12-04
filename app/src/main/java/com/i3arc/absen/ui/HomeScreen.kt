package com.i3arc.absen.ui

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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.RestartAlt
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
    onOpenSettings: () -> Unit = {},
    onDismissSettings: () -> Unit = {},
    onThemeModeSelected: (ThemeMode) -> Unit = {},
    onRequestResetConfirmation: () -> Unit,
    onDismissResetConfirmation: () -> Unit,
    onConfirmResetSettings: () -> Unit,
    onStartGoogleLogin: (ServiceDestination?) -> Unit = {},
    onConfirmAlreadyLoggedIn: () -> Unit = {},
    onDismissGoogleLoginPrompt: () -> Unit = {},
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
                    TextButton(
                        onClick = onCheckForUpdate,
                        enabled = !uiState.isCheckingUpdate && !uiState.isDownloadingUpdate,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SystemUpdate,
                            contentDescription = "Cek update aplikasi"
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (uiState.isCheckingUpdate) "Cek..." else "Update")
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

            // Status message from manual update check
            val statusMsg = uiState.updateStatusMessage
            if (statusMsg != null && !uiState.showUpdateDialog) {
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

            // Permission Status Banner
            PermissionStatusCard(
                hasNotificationPermission = uiState.hasNotificationPermission,
                canScheduleExactAlarms = uiState.canScheduleExactAlarms,
                hasLocationPermission = uiState.hasLocationPermission,
                onRequestNotificationPermission = onRequestNotificationPermission,
                onRequestLocationPermission = onRequestLocationPermission,
                onOpenExactAlarmSettings = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val intent = Intent(
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:${context.packageName}")
                        )
                        context.startActivity(intent)
                    }
                }
            )

            // 1. Layanan Absensi & Report (WebView)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Layanan Absensi & Report",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Dibuka langsung di dalam aplikasi. Link BPOID & Report memakai Google Apps Script dan memeriksa login akun Google terlebih dahulu.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    // Google account session status row
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = if (uiState.isGoogleLoggedIn) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Column {
                                    Text(
                                        text = if (uiState.isGoogleLoggedIn) {
                                            "Sesi Akun Google Aktif"
                                        } else {
                                            "Akun Google Belum Login"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (uiState.isGoogleLoggedIn) {
                                            "Siap membuka BPOID & Report"
                                        } else {
                                            "Diperlukan untuk BPOID & Report"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            TextButton(
                                onClick = { onStartGoogleLogin(null) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(if (uiState.isGoogleLoggedIn) "Ganti Akun" else "Login Google")
                            }
                        }
                    }

                    ServiceDestination.attendanceDestinations.forEach { destination ->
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

            // 2. Pengaturan Jam Kerja
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Pengaturan Jam Kerja",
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
                }
            }

            // 3. Resume Harian
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Resume Harian",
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
                }
            }
        }
    }

    // Settings Dialog (Tema Tampilan + Akun Google + Reset Pengaturan)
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
                        text = "Akun Google (Apps Script)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedButton(
                        onClick = { onStartGoogleLogin(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Default.AccountCircle, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (uiState.isGoogleLoggedIn) {
                                "Ganti / Perbarui Login Google"
                            } else {
                                "Login Akun Google"
                            }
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

    // Google Login Verification Dialog before opening Google Apps Script links
    val pendingGoogleDest = uiState.pendingGoogleLoginDestination
    if (pendingGoogleDest != null) {
        AlertDialog(
            onDismissRequest = onDismissGoogleLoginPrompt,
            title = { Text("Login Akun Google Diperlukan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Halaman \"${pendingGoogleDest.title}\" berjalan di Google Apps Script dan membutuhkan akun Google yang sudah login di WebView aplikasi.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Silakan login Google terlebih dahulu agar formulir absensi / report tidak meminta ulang atau menolak akses.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { onStartGoogleLogin(pendingGoogleDest) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Login Google Dulu")
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onDismissGoogleLoginPrompt) {
                        Text("Batal")
                    }
                    TextButton(onClick = onConfirmAlreadyLoggedIn) {
                        Text("Sudah Login, Lanjut")
                    }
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
private fun PermissionStatusCard(
    hasNotificationPermission: Boolean,
    canScheduleExactAlarms: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onRequestLocationPermission: () -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit
) {
    val allGranted = hasNotificationPermission && canScheduleExactAlarms
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (allGranted) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.errorContainer
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (allGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                    contentDescription = null,
                    tint = if (allGranted) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                )
                Text(
                    text = if (allGranted) {
                        "Izin Notifikasi, Alarm & Lokasi GPS Aktif"
                    } else {
                        "Perlu Perhatian Izin Aplikasi"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (allGranted) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                )
            }

            if (!hasNotificationPermission) {
                Text(
                    text = "• Izin notifikasi belum aktif: pengingat clock-in dan resume tidak dapat muncul.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Button(
                    onClick = onRequestNotificationPermission,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Izinkan Notifikasi")
                }
            }

            if (!canScheduleExactAlarms) {
                Text(
                    text = "• Izin Alarm Tepat Waktu belum aktif: Android akan memakai alarm hemat daya (inexact) yang bisa tertunda beberapa menit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                OutlinedButton(
                    onClick = onOpenExactAlarmSettings,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Buka Pengaturan Alarm")
                }
            }

            if (!hasLocationPermission) {
                Text(
                    text = "• Izin Lokasi GPS belum aktif: diperlukan oleh halaman Absen MyRobin, BPOID, dan Report.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                Button(
                    onClick = onRequestLocationPermission,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(Icons.Default.LocationOn, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Izinkan Lokasi GPS")
                }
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
