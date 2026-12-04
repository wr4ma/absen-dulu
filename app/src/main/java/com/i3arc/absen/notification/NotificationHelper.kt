package com.i3arc.absen.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.i3arc.absen.MainActivity
import com.i3arc.absen.R
import java.time.LocalTime
import java.time.format.DateTimeFormatter

object NotificationHelper {

    const val CHANNEL_CLOCK_IN = "absen_clock_in_channel"
    const val CHANNEL_RESUME = "absen_resume_channel"

    const val NOTIFICATION_ID_CLOCK_IN = 1001
    const val NOTIFICATION_ID_RESUME_BASE = 2000

    private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val clockInChannel = NotificationChannel(
            CHANNEL_CLOCK_IN,
            "Pengingat Clock-in",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi 10 menit sebelum jam clock-in terjadwal"
            enableVibration(true)
        }

        val resumeChannel = NotificationChannel(
            CHANNEL_RESUME,
            "Pengingat Resume Harian",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Pengingat berkala setiap 2 jam selama jam kerja sampai resume ditandai selesai"
            enableVibration(true)
        }

        manager.createNotificationChannel(clockInChannel)
        manager.createNotificationChannel(resumeChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showClockInNotification(context: Context, clockInTime: LocalTime) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openAppIntent = createOpenHomePendingIntent(context, requestCode = 101)
        val formattedTime = clockInTime.format(timeFormatter)

        val notification = NotificationCompat.Builder(context, CHANNEL_CLOCK_IN)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Waktunya segera clock-in!")
            .setContentText("Jadwal clock-in pukul $formattedTime (10 menit lagi). Ketuk untuk membuka Absen dulu ah!")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(
                R.drawable.ic_launcher_foreground,
                "Buka Aplikasi",
                openAppIntent
            )
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_CLOCK_IN, notification)
    }

    fun showResumeNotification(context: Context, slotIndex: Int, clockOutTime: LocalTime) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openAppIntent = createOpenHomePendingIntent(context, requestCode = 200 + slotIndex)
        val formattedOut = clockOutTime.format(timeFormatter)

        val notification = NotificationCompat.Builder(context, CHANNEL_RESUME)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Pengingat Resume Harian (#$slotIndex)")
            .setContentText("Resume harian belum dicentang selesai. Batas jam kerja hingga pukul $formattedOut.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(
                R.drawable.ic_launcher_foreground,
                "Buka & Tandai",
                openAppIntent
            )
            .build()

        NotificationManagerCompat.from(context).notify(
            NOTIFICATION_ID_RESUME_BASE + slotIndex,
            notification
        )
    }

    fun cancelAllResumeNotifications(context: Context) {
        val manager = NotificationManagerCompat.from(context)
        for (slot in 1..12) {
            manager.cancel(NOTIFICATION_ID_RESUME_BASE + slot)
        }
    }

    private fun createOpenHomePendingIntent(context: Context, requestCode: Int): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("absen://home"), context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
