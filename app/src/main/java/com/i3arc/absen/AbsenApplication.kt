package com.i3arc.absen

import android.app.Application
import com.i3arc.absen.notification.NotificationHelper

class AbsenApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
    }
}
