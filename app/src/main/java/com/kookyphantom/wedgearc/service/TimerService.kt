package com.kookyphantom.wedgearc.service

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Foreground service scaffold for background timer execution and notifications.
 */
class TimerService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
}
