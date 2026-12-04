package com.i3arc.absen.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.i3arc.absen.data.SchedulePreferencesRepository
import com.i3arc.absen.data.scheduleDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

class SystemEventReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = SchedulePreferencesRepository(context.scheduleDataStore)
                val today = LocalDate.now(ZoneId.systemDefault())
                val settings = repo.normalizeResumeDateIfNeeded(today)
                ReminderScheduler(context).syncAllReminders(settings)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED
        )
    }
}
