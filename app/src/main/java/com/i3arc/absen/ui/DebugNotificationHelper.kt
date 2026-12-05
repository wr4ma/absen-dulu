package com.i3arc.absen.ui

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.app.NotificationCompat
import com.i3arc.absen.R
import com.i3arc.absen.domain.WorkScheduleSettings
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private const val ALARM_CHANNEL_ID = "absen_clock_alarm_channel"
private const val ALARM_CHANNEL_NAME = "Alarm Clock-in, Clock-out & Resume"
private const val DEBUG_NOTIF_ID_CLOCK_IN = 9901
private const val DEBUG_NOTIF_ID_CLOCK_OUT = 9902
private const val CLOCK_IN_ALARM_ID = 9910
private const val CLOCK_OUT_ALARM_ID = 9911
private const val RESUME_ALARM_ID = 9912

private const val REQ_DEBUG_5S = 9991
private const val REQ_CLOCK_IN_ALARM = 9992
private const val REQ_CLOCK_OUT_ALARM = 9993
private const val REQ_RESUME_ALARM = 9994

private const val TWO_HOURS_MILLIS = 2L * 60L * 60_000L
private const val THIRTY_MINUTES_MILLIS = 30L * 60_000L

class DebugFiveSecondClockInReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val type = intent.getStringExtra("alarm_type") ?: "clock_in"
        val isDebug = intent.getBooleanExtra("is_debug_trigger", false)
        val hour = intent.getIntExtra("extra_hour", 8).coerceIn(0, 23)
        val minute = intent.getIntExtra("extra_minute", 0).coerceIn(0, 59)
        val formattedTime = LocalTime.of(hour, minute).format(DateTimeFormatter.ofPattern("HH:mm"))

        when (type) {
            "clock_out" -> {
                DebugNotificationHelper.triggerFullScreenAlarm(
                    context = context,
                    notificationId = if (isDebug) DEBUG_NOTIF_ID_CLOCK_OUT else CLOCK_OUT_ALARM_ID,
                    alarmType = "clock_out",
                    targetTime = formattedTime,
                    title = "Alarm Clock-out ($formattedTime)",
                    body = "Sudah lewat waktu clock-out ($formattedTime). Centang 'Sudah clock-out' setelah absen pulang (akan berulang tiap 30 menit)."
                )
            }
            "resume" -> {
                val currentSettings = DebugNotificationHelper.currentSettings()
                val today = LocalDate.now(ZoneId.systemDefault())
                if (currentSettings != null &&
                    today.dayOfWeek in currentSettings.activeDays &&
                    currentSettings.isClockInCompletedFor(today) &&
                    !currentSettings.isResumeCompletedFor(today)
                ) {
                    val nowLabel = LocalTime.now(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
                    DebugNotificationHelper.triggerFullScreenAlarm(
                        context = context,
                        notificationId = RESUME_ALARM_ID,
                        alarmType = "resume",
                        targetTime = nowLabel,
                        title = "Alarm Resume Harian ($nowLabel)",
                        body = "Sudah 2 jam sejak ceklis clock-in. Jangan lupa isi resume harian Anda lalu centang 'Resume harian sudah diisi'."
                    )
                }
            }
            else -> {
                DebugNotificationHelper.triggerFullScreenAlarm(
                    context = context,
                    notificationId = if (isDebug) DEBUG_NOTIF_ID_CLOCK_IN else CLOCK_IN_ALARM_ID,
                    alarmType = "clock_in",
                    targetTime = formattedTime,
                    title = "Alarm Clock-in ($formattedTime)",
                    body = "Pengingat clock-in ($formattedTime). Centang 'Sudah clock-in' setelah absen masuk (akan berulang tiap 30 menit)."
                )
            }
        }

        if (!isDebug) {
            DebugNotificationHelper.rescheduleFollowUpIfUnchecked(context, type)
        }

        Handler(Looper.getMainLooper()).postDelayed({
            runCatching { pendingResult.finish() }
        }, 1500L)
    }
}

object DebugNotificationHelper {

    @Volatile
    private var latestSettings: WorkScheduleSettings? = null

    fun currentSettings(): WorkScheduleSettings? = latestSettings

    fun canDrawOverlays(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    fun openOverlaySettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(intent) }
        }
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                ALARM_CHANNEL_ID,
                ALARM_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alarm 1 layar penuh untuk clock-in, clock-out, dan resume harian"
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 600L, 300L, 600L)
                setSound(alarmSound, audioAttrs)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun triggerFullScreenAlarm(
        context: Context,
        notificationId: Int,
        alarmType: String,
        targetTime: String,
        title: String,
        body: String
    ) {
        ensureChannel(context)
        val fullScreenIntent = Intent(context, AlarmTriggerActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
            )
            putExtra("alarm_type", alarmType)
            putExtra("target_time", targetTime)
            putExtra("alarm_title", title)
            putExtra("alarm_body", body)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val notification = NotificationCompat.Builder(context, ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_absen)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setSound(alarmSound)
            .setVibrate(longArrayOf(0L, 600L, 300L, 600L))
            .setAutoCancel(true)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)

        runCatching { context.startActivity(fullScreenIntent) }
        runCatching { fullScreenPendingIntent.send() }
        Handler(Looper.getMainLooper()).postDelayed({
            runCatching { context.startActivity(fullScreenIntent) }
        }, 250L)
    }

    fun showResumeAlarmNow(context: Context, settings: WorkScheduleSettings) {
        val nowTime = LocalTime.now(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))
        triggerFullScreenAlarm(
            context = context,
            notificationId = RESUME_ALARM_ID,
            alarmType = "resume",
            targetTime = nowTime,
            title = "Alarm Resume Harian ($nowTime)",
            body = "Sudah 2 jam sejak ceklis clock-in. Jangan lupa isi resume harian Anda lalu centang 'Resume harian sudah diisi'."
        )
    }

    fun showInstantClockInTestAlarm(context: Context, clockInTime: LocalTime) {
        val formatted = clockInTime.format(DateTimeFormatter.ofPattern("HH:mm"))
        triggerFullScreenAlarm(
            context = context,
            notificationId = DEBUG_NOTIF_ID_CLOCK_IN,
            alarmType = "clock_in",
            targetTime = formatted,
            title = "Alarm Clock-in ($formatted)",
            body = "10 menit menuju jam clock-in ($formatted). Masuk ke aplikasi dan lakukan clock-in."
        )
    }

    fun showInstantClockOutTestAlarm(context: Context, clockOutTime: LocalTime) {
        val formatted = clockOutTime.format(DateTimeFormatter.ofPattern("HH:mm"))
        triggerFullScreenAlarm(
            context = context,
            notificationId = DEBUG_NOTIF_ID_CLOCK_OUT,
            alarmType = "clock_out",
            targetTime = formatted,
            title = "Alarm Clock-out ($formatted)",
            body = "Sudah lewat 5 menit dari jam clock-out ($formatted). Masuk ke aplikasi dan lakukan clock-out."
        )
    }

    fun scheduleFiveSecondClockInAlarm(context: Context, settings: WorkScheduleSettings) {
        val alarmIntent = Intent(context, DebugFiveSecondClockInReceiver::class.java).apply {
            putExtra("alarm_type", "clock_in")
            putExtra("is_debug_trigger", true)
            putExtra("extra_hour", settings.clockInTime.hour)
            putExtra("extra_minute", settings.clockInTime.minute)
        }
        val triggerMillis = System.currentTimeMillis() + 5_000L
        scheduleExactOrIdle(
            context = context,
            requestCode = REQ_DEBUG_5S,
            intent = alarmIntent,
            triggerAtMillis = triggerMillis
        )

        val formatted = settings.clockInTime.format(DateTimeFormatter.ofPattern("HH:mm"))
        Handler(Looper.getMainLooper()).postDelayed({
            triggerFullScreenAlarm(
                context = context,
                notificationId = DEBUG_NOTIF_ID_CLOCK_IN,
                alarmType = "clock_in",
                targetTime = formatted,
                title = "Alarm Clock-in ($formatted)",
                body = "10 menit menuju jam clock-in ($formatted). Masuk ke aplikasi dan lakukan clock-in."
            )
        }, 5_000L)
    }

    fun rescheduleFollowUpIfUnchecked(context: Context, alarmType: String) {
        val settings = latestSettings ?: return
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        val today = now.toLocalDate()
        if (today.dayOfWeek !in settings.activeDays) return

        when (alarmType) {
            "clock_in" -> {
                if (!settings.isClockInCompletedFor(today)) {
                    val intent = Intent(context, DebugFiveSecondClockInReceiver::class.java).apply {
                        putExtra("alarm_type", "clock_in")
                        putExtra("is_debug_trigger", false)
                        putExtra("extra_hour", settings.clockInTime.hour)
                        putExtra("extra_minute", settings.clockInTime.minute)
                    }
                    scheduleExactOrIdle(
                        context = context,
                        requestCode = REQ_CLOCK_IN_ALARM,
                        intent = intent,
                        triggerAtMillis = System.currentTimeMillis() + THIRTY_MINUTES_MILLIS
                    )
                }
            }
            "clock_out" -> {
                if (!settings.isClockOutCompletedFor(today)) {
                    val intent = Intent(context, DebugFiveSecondClockInReceiver::class.java).apply {
                        putExtra("alarm_type", "clock_out")
                        putExtra("is_debug_trigger", false)
                        putExtra("extra_hour", settings.effectiveClockOutTime.hour)
                        putExtra("extra_minute", settings.effectiveClockOutTime.minute)
                    }
                    scheduleExactOrIdle(
                        context = context,
                        requestCode = REQ_CLOCK_OUT_ALARM,
                        intent = intent,
                        triggerAtMillis = System.currentTimeMillis() + THIRTY_MINUTES_MILLIS
                    )
                }
            }
            "resume" -> {
                if (settings.isClockInCompletedFor(today) && !settings.isResumeCompletedFor(today)) {
                    val intent = Intent(context, DebugFiveSecondClockInReceiver::class.java).apply {
                        putExtra("alarm_type", "resume")
                        putExtra("is_debug_trigger", false)
                        putExtra("extra_hour", LocalTime.now(zone).hour)
                        putExtra("extra_minute", LocalTime.now(zone).minute)
                    }
                    scheduleExactOrIdle(
                        context = context,
                        requestCode = REQ_RESUME_ALARM,
                        intent = intent,
                        triggerAtMillis = System.currentTimeMillis() + TWO_HOURS_MILLIS
                    )
                }
            }
        }
    }

    fun syncClockInAndClockOutAlarms(context: Context, settings: WorkScheduleSettings) {
        latestSettings = settings
        val zone = ZoneId.systemDefault()
        val now = ZonedDateTime.now(zone)
        val today = now.toLocalDate()
        val nowMillis = System.currentTimeMillis()

        val clockInAlarmIntent = Intent(context, DebugFiveSecondClockInReceiver::class.java).apply {
            putExtra("alarm_type", "clock_in")
            putExtra("is_debug_trigger", false)
            putExtra("extra_hour", settings.clockInTime.hour)
            putExtra("extra_minute", settings.clockInTime.minute)
        }

        val clockOutAlarmIntent = Intent(context, DebugFiveSecondClockInReceiver::class.java).apply {
            putExtra("alarm_type", "clock_out")
            putExtra("is_debug_trigger", false)
            putExtra("extra_hour", settings.effectiveClockOutTime.hour)
            putExtra("extra_minute", settings.effectiveClockOutTime.minute)
        }

        val resumeAlarmIntent = Intent(context, DebugFiveSecondClockInReceiver::class.java).apply {
            putExtra("alarm_type", "resume")
            putExtra("is_debug_trigger", false)
            putExtra("extra_hour", settings.clockInTime.plusHours(2).hour)
            putExtra("extra_minute", settings.clockInTime.plusHours(2).minute)
        }

        val nextClockInAlarm = findNextTrigger(
            now = now,
            activeDays = settings.activeDays,
            targetTime = settings.clockInTime.minusMinutes(WorkScheduleSettings.CLOCK_IN_LEAD_MINUTES),
            skipTodayIf = settings.isClockInCompletedFor(today),
            repeatEvery30MinutesUntilChecked = !settings.isClockInCompletedFor(today)
        )

        if (nextClockInAlarm != null) {
            scheduleExactOrIdle(
                context = context,
                requestCode = REQ_CLOCK_IN_ALARM,
                intent = clockInAlarmIntent,
                triggerAtMillis = nextClockInAlarm.toInstant().toEpochMilli()
            )
        } else {
            cancelAlarm(context, REQ_CLOCK_IN_ALARM, clockInAlarmIntent)
        }

        val nextClockOutAlarm = findNextTrigger(
            now = now,
            activeDays = settings.activeDays,
            targetTime = settings.effectiveClockOutTime.plusMinutes(WorkScheduleSettings.CLOCK_OUT_AFTER_MINUTES),
            skipTodayIf = settings.isClockOutCompletedFor(today),
            repeatEvery30MinutesUntilChecked = !settings.isClockOutCompletedFor(today)
        )

        if (nextClockOutAlarm != null) {
            scheduleExactOrIdle(
                context = context,
                requestCode = REQ_CLOCK_OUT_ALARM,
                intent = clockOutAlarmIntent,
                triggerAtMillis = nextClockOutAlarm.toInstant().toEpochMilli()
            )
        } else {
            cancelAlarm(context, REQ_CLOCK_OUT_ALARM, clockOutAlarmIntent)
        }

        // Alarm resume hanya aktif ketika sudah ceklis clock-in pada hari aktif, dan dijadwalkan setiap 2 jam
        val clockInDoneToday = settings.isClockInCompletedFor(today)
        val resumeDoneToday = settings.isResumeCompletedFor(today)
        if (today.dayOfWeek in settings.activeDays && clockInDoneToday && !resumeDoneToday) {
            val checkedAt = settings.clockInCheckedAtMillis ?: nowMillis
            var nextResumeMillis = checkedAt + TWO_HOURS_MILLIS
            while (nextResumeMillis <= nowMillis) {
                nextResumeMillis += TWO_HOURS_MILLIS
            }
            scheduleExactOrIdle(
                context = context,
                requestCode = REQ_RESUME_ALARM,
                intent = resumeAlarmIntent,
                triggerAtMillis = nextResumeMillis
            )
        } else {
            cancelAlarm(context, REQ_RESUME_ALARM, resumeAlarmIntent)
        }
    }

    private fun findNextTrigger(
        now: ZonedDateTime,
        activeDays: Set<DayOfWeek>,
        targetTime: LocalTime,
        skipTodayIf: Boolean,
        repeatEvery30MinutesUntilChecked: Boolean
    ): ZonedDateTime? {
        if (activeDays.isEmpty()) return null
        val today = now.toLocalDate()
        if (today.dayOfWeek in activeDays && !skipTodayIf) {
            val baseToday = ZonedDateTime.of(today, targetTime, now.zone)
            if (baseToday.isAfter(now)) {
                return baseToday
            }
            if (repeatEvery30MinutesUntilChecked) {
                return now.plusMinutes(30L)
            }
        }
        for (offset in 1L..14L) {
            val candidateDate: LocalDate = today.plusDays(offset)
            if (candidateDate.dayOfWeek !in activeDays) continue
            return ZonedDateTime.of(candidateDate, targetTime, now.zone)
        }
        return null
    }

    private fun scheduleExactOrIdle(
        context: Context,
        requestCode: Int,
        intent: Intent,
        triggerAtMillis: Long
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun cancelAlarm(context: Context, requestCode: Int, intent: Intent) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}
