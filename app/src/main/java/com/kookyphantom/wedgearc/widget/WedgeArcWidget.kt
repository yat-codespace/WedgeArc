package com.kookyphantom.wedgearc.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.kookyphantom.wedgearc.MainActivity
import com.kookyphantom.wedgearc.service.TimerService
import com.kookyphantom.wedgearc.service.TimerSessionCoordinator

class WedgeArcWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val coordinator = TimerSessionCoordinator.getInstance(context)
        provideContent {
            val state by coordinator.uiState.collectAsState()
            GlanceTheme {
                WedgeArcWidgetContent(
                    taskName = state.currentTaskName,
                    remainingSeconds = state.remainingSeconds,
                    totalSeconds = state.totalSeconds,
                    isRunning = state.isRunning,
                    isCompleted = state.isCompleted,
                )
            }
        }
    }
}

@Composable
private fun WedgeArcWidgetContent(
    taskName: String,
    remainingSeconds: Int,
    totalSeconds: Int,
    isRunning: Boolean,
    isCompleted: Boolean,
) {
    val isIdle = !isRunning && (remainingSeconds == totalSeconds || isCompleted)
    val displayTitle = when {
        isIdle -> "Ready to Focus"
        taskName.isNotBlank() -> taskName
        else -> "Focus Session"
    }
    val progress = if (totalSeconds > 0) {
        (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(20.dp)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .clickable(actionStartActivity<MainActivity>()),
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "WEDGEARC",
                    style = TextStyle(
                        color = GlanceTheme.colors.primary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = when {
                        isRunning -> "Focusing"
                        isIdle -> "Idle"
                        else -> "Paused"
                    },
                    style = TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp,
                    ),
                )
            }

            Spacer(modifier = GlanceModifier.height(4.dp))

            Text(
                text = displayTitle,
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )

            Spacer(modifier = GlanceModifier.height(2.dp))

            Text(
                text = formatTime(remainingSeconds),
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }

        Spacer(modifier = GlanceModifier.height(8.dp))

        LinearProgressIndicator(
            progress = progress,
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(6.dp)
                .cornerRadius(3.dp),
            color = GlanceTheme.colors.primary,
            backgroundColor = GlanceTheme.colors.surfaceVariant,
        )

        Spacer(modifier = GlanceModifier.height(10.dp))

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isIdle) {
                Button(
                    text = "Start 25m",
                    onClick = actionRunCallback<StartQuickFocusAction>(),
                    modifier = GlanceModifier.fillMaxWidth(),
                )
            } else {
                Button(
                    text = if (isRunning) "Pause" else "Resume",
                    onClick = if (isRunning) {
                        actionRunCallback<PauseFocusAction>()
                    } else {
                        actionRunCallback<ResumeFocusAction>()
                    },
                    modifier = GlanceModifier.defaultWeight(),
                )
                Spacer(modifier = GlanceModifier.width(8.dp))
                Button(
                    text = "Reset",
                    onClick = actionRunCallback<ResetFocusAction>(),
                )
            }
        }
    }
}

private fun formatTime(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    return "%02d:%02d".format(safe / 60, safe % 60)
}

class StartQuickFocusAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val coordinator = TimerSessionCoordinator.getInstance(context)
        coordinator.selectPreset(25)
        coordinator.start()
        WedgeArcWidget().update(context, glanceId)
        runCatching {
            ContextCompat.startForegroundService(
                context,
                TimerService.createActionIntent(context, TimerService.ACTION_START),
            )
        }
    }
}

class PauseFocusAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        TimerSessionCoordinator.getInstance(context).pause()
        WedgeArcWidget().update(context, glanceId)
        runCatching {
            context.startService(
                TimerService.createActionIntent(context, TimerService.ACTION_PAUSE),
            )
        }
    }
}

class ResumeFocusAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        TimerSessionCoordinator.getInstance(context).start()
        WedgeArcWidget().update(context, glanceId)
        runCatching {
            ContextCompat.startForegroundService(
                context,
                TimerService.createActionIntent(context, TimerService.ACTION_RESUME),
            )
        }
    }
}

class ResetFocusAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        TimerSessionCoordinator.getInstance(context).reset()
        WedgeArcWidget().update(context, glanceId)
        runCatching {
            context.startService(
                TimerService.createActionIntent(context, TimerService.ACTION_STOP),
            )
        }
    }
}
