package com.i3arc.absen.ui

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.i3arc.absen.MainActivity
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private const val DEBUG_CHANNEL_ID = "absen_debug_channel"
private const val DEBUG_CHANNEL_NAME = "Pengingat Absen Debug"
private const val DEBUG_NOTIF_ID_INSTANT = 9901
private const val DEBUG_NOTIF_ID_5S = 9902

class DebugFiveSecondClockInReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val hour = intent.getIntExtra("extra_hour", 8).coerceIn(0, 23)
        val minute = intent.getIntExtra("extra_minute", 0).coerceIn(0, 59)
        val targetTime = LocalTime.of(hour, minute).format(DateTimeFormatter.ofPattern("HH:mm"))
        DebugNotificationHelper.postClockInReminderNotification(
            context = context,
            notificationId = DEBUG_NOTIF_ID_5S,
            title = "Waktunya Clock-in ($targetTime)",
            body = "Ketuk notifikasi untuk masuk kembali ke aplikasi Absen dulu ah! dan lakukan clock-in."
        )
    }
}

object DebugNotificationHelper {

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                DEBUG_CHANNEL_ID,
                DEBUG_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi uji coba pengingat absensi"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun postClockInReminderNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ) {
        ensureChannel(context)
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, DEBUG_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)
    }

    fun showInstantTestNotification(context: Context, clockInTime: LocalTime) {
        val formatted = clockInTime.format(DateTimeFormatter.ofPattern("HH:mm"))
        postClockInReminderNotification(
            context = context,
            notificationId = DEBUG_NOTIF_ID_INSTANT,
            title = "Test Notifikasi Clock-in ($formatted)",
            body = "Notifikasi uji coba berhasil muncul. Jadwal clock-in Anda pukul $formatted."
        )
    }

    fun scheduleFiveSecondClockInAlarm(context: Context, clockInTime: LocalTime) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, DebugFiveSecondClockInReceiver::class.java).apply {
            putExtra("extra_hour", clockInTime.hour)
            putExtra("extra_minute", clockInTime.minute)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            9991,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerAtMillis = System.currentTimeMillis() + 5_000L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }
}
