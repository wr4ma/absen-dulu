package com.i3arc.absen.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

enum class ThemeMode(val label: String, val description: String) {
    SYSTEM("Ikuti Sistem (Default)", "Otomatis menyesuaikan tema perangkat"),
    LIGHT("Light Mode", "Tampilan terang setiap saat"),
    DARK("Dark Mode", "Tampilan gelap setiap saat");

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.find { it.name == name } ?: SYSTEM
    }
}

data class WorkScheduleSettings(
    val clockInTime: LocalTime = DEFAULT_CLOCK_IN,
    val manualClockOutEnabled: Boolean = false,
    val manualClockOutTime: LocalTime = DEFAULT_CLOCK_IN.plusHours(9).plusMinutes(30),
    val activeDays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val resumeCompletedDate: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val googleLoginConfirmed: Boolean = false
) {
    val effectiveClockOutTime: LocalTime
        get() = if (manualClockOutEnabled) {
            manualClockOutTime
        } else {
            WorkScheduleCalculator.calculateDefaultClockOut(clockInTime)
        }

    fun isResumeCompletedFor(date: LocalDate): Boolean {
        return resumeCompletedDate == date.toString()
    }

    companion object {
        val DEFAULT_CLOCK_IN: LocalTime = LocalTime.of(8, 0)
        const val DEFAULT_WORK_HOURS: Long = 9L
        const val DEFAULT_WORK_MINUTES: Long = 30L
        const val CLOCK_IN_LEAD_MINUTES: Long = 10L
        const val RESUME_INTERVAL_HOURS: Long = 2L
    }
}

data class ScheduledResumeSlot(
    val slotIndex: Int,
    val triggerTime: ZonedDateTime
)

enum class ServiceDestination(
    val id: String,
    val title: String,
    val subtitle: String,
    val url: String,
    val requiresGoogleLogin: Boolean = false
) {
    MY_ROBIN(
        id = "myrobin",
        title = "Absen MyRobin",
        subtitle = "Portal absensi utama mitra.myrobin.id",
        url = "https://mitra.myrobin.id/",
        requiresGoogleLogin = false
    ),
    BPOID(
        id = "bpoid",
        title = "Absensi BPOID (jika ada roster, khusus CF)",
        subtitle = "Form roster BPOID via Google Apps Script",
        url = "https://script.google.com/macros/s/AKfycbzlBbOplElx4FrqJJXQwKJBmvMhZpYCssoZuNFwkpvDUhjvZTHyRzFrXbiyVLMG2J8G/exec",
        requiresGoogleLogin = true
    ),
    REPORT(
        id = "report",
        title = "Report",
        subtitle = "Laporan harian via Google Apps Script",
        url = "https://script.google.com/a/macros/myrobin.id/s/AKfycbxse4Sc9gY-7AHbQQBjj821bJMoPInAj_Sq435u5cTmRIB-_IGXZM7C4UhFo38MjVPY/exec",
        requiresGoogleLogin = true
    ),
    GOOGLE_LOGIN(
        id = "google_login",
        title = "Login Akun Google",
        subtitle = "Masuk ke akun Google untuk akses Google Apps Script",
        url = "https://accounts.google.com/",
        requiresGoogleLogin = false
    );

    companion object {
        val attendanceDestinations: List<ServiceDestination> =
            listOf(MY_ROBIN, BPOID, REPORT)

        fun fromId(id: String?): ServiceDestination? = entries.find { it.id == id }
    }
}
