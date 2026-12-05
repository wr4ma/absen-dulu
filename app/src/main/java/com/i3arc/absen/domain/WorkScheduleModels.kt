package com.i3arc.absen.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

enum class HomeTab(val label: String) {
    HOME("Home"),
    SUMMARY("Summary")
}

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark");

    fun toggled(): ThemeMode = if (this == LIGHT) DARK else LIGHT

    companion object {
        fun fromName(name: String?): ThemeMode = when (name) {
            DARK.name -> DARK
            LIGHT.name -> LIGHT
            "SYSTEM" -> LIGHT
            else -> LIGHT
        }
    }
}

data class DailyAttendanceRecord(
    val date: LocalDate,
    val clockInTime: LocalTime,
    val clockOutTime: LocalTime,
    val clockInCompleted: Boolean = false,
    val clockOutCompleted: Boolean = false,
    val resumeCompleted: Boolean = false
) {
    fun encode(): String =
        "${date}|${clockInTime.hour}:${clockInTime.minute}|${clockOutTime.hour}:${clockOutTime.minute}|$clockInCompleted|$clockOutCompleted|$resumeCompleted"

    companion object {
        fun decode(raw: String): DailyAttendanceRecord? {
            val parts = raw.split("|")
            if (parts.size < 4) return null
            val date = runCatching { LocalDate.parse(parts[0]) }.getOrNull() ?: return null
            val inParts = parts[1].split(":")
            val outParts = parts[2].split(":")
            if (inParts.size != 2 || outParts.size != 2) return null
            val clockIn = runCatching {
                LocalTime.of(inParts[0].toInt().coerceIn(0, 23), inParts[1].toInt().coerceIn(0, 59))
            }.getOrNull() ?: return null
            val clockOut = runCatching {
                LocalTime.of(outParts[0].toInt().coerceIn(0, 23), outParts[1].toInt().coerceIn(0, 59))
            }.getOrNull() ?: return null

            return if (parts.size >= 6) {
                val ciDone = parts[3].toBooleanStrictOrNull() ?: false
                val coDone = parts[4].toBooleanStrictOrNull() ?: false
                val resDone = parts[5].toBooleanStrictOrNull() ?: false
                DailyAttendanceRecord(
                    date = date,
                    clockInTime = clockIn,
                    clockOutTime = clockOut,
                    clockInCompleted = ciDone,
                    clockOutCompleted = coDone,
                    resumeCompleted = resDone
                )
            } else {
                val legacyResume = parts[3].toBooleanStrictOrNull() ?: false
                DailyAttendanceRecord(
                    date = date,
                    clockInTime = clockIn,
                    clockOutTime = clockOut,
                    clockInCompleted = legacyResume,
                    clockOutCompleted = legacyResume,
                    resumeCompleted = legacyResume
                )
            }
        }
    }
}

object PlacementCityOptions {
    // Daftar Kota & Kabupaten di Jawa Barat dan Bali diurutkan A-Z
    val CITIES_JABAR_BALI: List<String> = listOf(
        "Kabupaten Badung",
        "Kabupaten Bandung",
        "Kabupaten Bandung Barat",
        "Kabupaten Bangli",
        "Kabupaten Bekasi",
        "Kabupaten Bogor",
        "Kabupaten Buleleng",
        "Kabupaten Ciamis",
        "Kabupaten Cianjur",
        "Kabupaten Cirebon",
        "Kabupaten Garut",
        "Kabupaten Gianyar",
        "Kabupaten Indramayu",
        "Kabupaten Jembrana",
        "Kabupaten Karawang",
        "Kabupaten Karangasem",
        "Kabupaten Klungkung",
        "Kabupaten Kuningan",
        "Kabupaten Majalengka",
        "Kabupaten Pangandaran",
        "Kabupaten Purwakarta",
        "Kabupaten Subang",
        "Kabupaten Sukabumi",
        "Kabupaten Sumedang",
        "Kabupaten Tabanan",
        "Kabupaten Tasikmalaya",
        "Kota Bandung",
        "Kota Banjar",
        "Kota Bekasi",
        "Kota Bogor",
        "Kota Cimahi",
        "Kota Cirebon",
        "Kota Denpasar",
        "Kota Depok",
        "Kota Sukabumi",
        "Kota Tasikmalaya"
    ).sorted()
}

data class WorkScheduleSettings(
    val clockInTime: LocalTime = DEFAULT_CLOCK_IN,
    val manualClockOutEnabled: Boolean = false,
    val manualClockOutTime: LocalTime = DEFAULT_CLOCK_IN.plusHours(9).plusMinutes(30),
    val activeDays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val clockInCompletedDate: String? = null,
    val clockInCheckedAtMillis: Long? = null,
    val clockOutCompletedDate: String? = null,
    val resumeCompletedDate: String? = null,
    val myRobinLoggedInDate: String? = null,
    val userFullName: String = "",
    val userPartnerId: String = "",
    val userPlacementCity: String = "",
    val userAvatarUrl: String = "",
    val isProfileSetupCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val acknowledgedDisclaimerVersionCode: Int = 0,
    val dailyRecords: Map<LocalDate, DailyAttendanceRecord> = emptyMap()
) {
    val effectiveClockOutTime: LocalTime
        get() = if (manualClockOutEnabled) {
            manualClockOutTime
        } else {
            WorkScheduleCalculator.calculateDefaultClockOut(clockInTime)
        }

    fun isClockInCompletedFor(date: LocalDate): Boolean {
        return clockInCompletedDate == date.toString() || (dailyRecords[date]?.clockInCompleted == true)
    }

    fun isClockOutCompletedFor(date: LocalDate): Boolean {
        return clockOutCompletedDate == date.toString() || (dailyRecords[date]?.clockOutCompleted == true)
    }

    fun isMyRobinLoggedInFor(date: LocalDate): Boolean {
        return myRobinLoggedInDate == date.toString()
    }

    fun isResumeCompletedFor(date: LocalDate): Boolean {
        return resumeCompletedDate == date.toString() || (dailyRecords[date]?.resumeCompleted == true)
    }

    companion object {
        val DEFAULT_CLOCK_IN: LocalTime = LocalTime.of(8, 0)
        const val DEFAULT_WORK_HOURS: Long = 9L
        const val DEFAULT_WORK_MINUTES: Long = 30L
        const val CLOCK_IN_LEAD_MINUTES: Long = 10L
        const val CLOCK_OUT_AFTER_MINUTES: Long = 5L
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
    val url: String
) {
    MY_ROBIN(
        id = "myrobin",
        title = "Absen MyRobin",
        subtitle = "Portal absensi utama mitra.myrobin.id",
        url = "https://mitra.myrobin.id/"
    ),
    BPOID(
        id = "bpoid",
        title = "Absensi BPOID (jika ada roster, khusus CF)",
        subtitle = "Form roster BPOID via Google Apps Script",
        url = "https://script.google.com/macros/s/AKfycbzlBbOplElx4FrqJJXQwKJBmvMhZpYCssoZuNFwkpvDUhjvZTHyRzFrXbiyVLMG2J8G/exec"
    ),
    REPORT(
        id = "report",
        title = "Report",
        subtitle = "Laporan harian via Google Apps Script",
        url = "https://script.google.com/a/macros/myrobin.id/s/AKfycbxse4Sc9gY-7AHbQQBjj821bJMoPInAj_Sq435u5cTmRIB-_IGXZM7C4UhFo38MjVPY/exec"
    );

    companion object {
        val attendanceDestinations: List<ServiceDestination> =
            listOf(MY_ROBIN, BPOID, REPORT)

        fun fromId(id: String?): ServiceDestination? = entries.find { it.id == id }
    }
}
