package com.kookyphantom.wedgearc.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.kookyphantom.wedgearc.MainActivity
import com.kookyphantom.wedgearc.R
import com.kookyphantom.wedgearc.ui.timer.TimerUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground service (`mediaPlayback`) maintaining the active focus timer notification
 * with live countdown updates and Pause/Resume/Stop actions.
 */
class TimerService : Service() {

    inner class LocalBinder : Binder() {
        @Suppress("unused")
        fun getService(): TimerService = this@TimerService
    }

    private val binder = LocalBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var coordinator: TimerSessionCoordinator
    private lateinit var notificationManager: NotificationManager
    private var isForegroundActive = false

    override fun onCreate() {
        super.onCreate()
        coordinator = TimerSessionCoordinator.getInstance(applicationContext)
        notificationManager = getSystemService(NotificationManager::class.java)
        createNotificationChannel()

        serviceScope.launch {
            coordinator.uiState.collect { state ->
                if (!isForegroundActive) return@collect

                when {
                    state.isCompleted -> {
                        isForegroundActive = false
                        ServiceCompat.stopForeground(this@TimerService, ServiceCompat.STOP_FOREGROUND_DETACH)
                        notificationManager.notify(NOTIFICATION_ID, buildCompletionNotification(state))
                        stopSelf()
                    }
                    !state.isRunning && (state.remainingSeconds == state.totalSeconds) -> {
                        stopForegroundAndSelf()
                    }
                    else -> {
                        notificationManager.notify(NOTIFICATION_ID, buildLiveNotification(state))
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                coordinator.start()
                promoteToForeground(coordinator.uiState.value)
            }
            ACTION_RESUME -> {
                coordinator.start()
                promoteToForeground(coordinator.uiState.value)
            }
            ACTION_PAUSE -> {
                coordinator.pause()
                val state = coordinator.uiState.value
                if (isForegroundActive) {
                    notificationManager.notify(NOTIFICATION_ID, buildLiveNotification(state))
                } else {
                    promoteToForeground(state)
                }
            }
            ACTION_STOP -> {
                coordinator.reset()
                stopForegroundAndSelf()
            }
            else -> {
                val state = coordinator.uiState.value
                if (state.isRunning) {
                    promoteToForeground(state)
                } else {
                    stopSelf()
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun promoteToForeground(state: TimerUiState) {
        isForegroundActive = true
        val notification = buildLiveNotification(state)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundAndSelf() {
        isForegroundActive = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Focus Timer",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "Shows active focus timer countdown and ambient playback controls"
            setShowBadge(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildLiveNotification(state: TimerUiState): Notification {
        val taskTitle = state.currentTaskName.ifBlank { "Focus Session" }
        val formattedTime = formatRemaining(state.remainingSeconds)
        val statusText = if (state.isRunning) "Focusing" else "Paused"

        val toggleAction = if (state.isRunning) {
            NotificationCompat.Action.Builder(
                0,
                "Pause",
                serviceActionPendingIntent(ACTION_PAUSE, REQUEST_CODE_PAUSE),
            ).build()
        } else {
            NotificationCompat.Action.Builder(
                0,
                "Resume",
                serviceActionPendingIntent(ACTION_RESUME, REQUEST_CODE_RESUME),
            ).build()
        }

        val stopAction = NotificationCompat.Action.Builder(
            0,
            "Stop",
            serviceActionPendingIntent(ACTION_STOP, REQUEST_CODE_STOP),
        ).build()

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle("$formattedTime  •  $taskTitle")
            .setContentText(statusText)
            .setContentIntent(openAppPendingIntent())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(toggleAction)
            .addAction(stopAction)
            .build()
    }

    private fun buildCompletionNotification(state: TimerUiState): Notification {
        val taskTitle = state.currentTaskName.ifBlank { "Focus Session" }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_timer_notification)
            .setContentTitle("Session complete")
            .setContentText("$taskTitle (${state.selectedPresetMinutes}m) finished")
            .setContentIntent(openAppPendingIntent())
            .setOngoing(false)
            .setAutoCancel(true)
            .build()
    }

    private fun openAppPendingIntent(): PendingIntent {
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            REQUEST_CODE_OPEN_APP,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = createActionIntent(this, action)
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun formatRemaining(totalSeconds: Int): String {
        val safeSeconds = totalSeconds.coerceAtLeast(0)
        val minutes = safeSeconds / 60
        val seconds = safeSeconds % 60
        return "%02d:%02d".format(minutes, seconds)
    }

    companion object {
        const val ACTION_START = "com.kookyphantom.wedgearc.action.START"
        const val ACTION_PAUSE = "com.kookyphantom.wedgearc.action.PAUSE"
        const val ACTION_RESUME = "com.kookyphantom.wedgearc.action.RESUME"
        const val ACTION_STOP = "com.kookyphantom.wedgearc.action.STOP"

        private const val CHANNEL_ID = "wedgearc_timer_channel"
        private const val NOTIFICATION_ID = 1001
        private const val REQUEST_CODE_OPEN_APP = 100
        private const val REQUEST_CODE_PAUSE = 101
        private const val REQUEST_CODE_RESUME = 102
        private const val REQUEST_CODE_STOP = 103

        fun createActionIntent(context: Context, action: String): Intent {
            return Intent(context, TimerService::class.java).apply {
                this.action = action
            }
        }
    }
}
