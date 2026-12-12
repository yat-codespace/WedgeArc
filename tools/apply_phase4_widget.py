from pathlib import Path

ROOT = Path(".")

# 1. Update gradle/libs.versions.toml
toml_path = ROOT / "gradle/libs.versions.toml"
toml = toml_path.read_text()
if 'glance =' not in toml:
    toml = toml.replace('ksp = "2.3.15"\n', 'ksp = "2.3.15"\nglance = "1.1.1"\n')
if 'androidx-glance-appwidget' not in toml:
    toml = toml.replace(
        'androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }\n',
        'androidx-room-compiler = { group = "androidx.room", name = "room-compiler", version.ref = "room" }\n'
        'androidx-glance-appwidget = { group = "androidx.glance", name = "glance-appwidget", version.ref = "glance" }\n'
        'androidx-glance-material3 = { group = "androidx.glance", name = "glance-material3", version.ref = "glance" }\n'
    )
toml_path.write_text(toml)

# 2. Update app/build.gradle.kts
gradle_path = ROOT / "app/build.gradle.kts"
gradle = gradle_path.read_text()
if 'androidx.glance.appwidget' not in gradle:
    gradle = gradle.replace(
        '    implementation(libs.androidx.media3.exoplayer)\n',
        '    implementation(libs.androidx.glance.appwidget)\n'
        '    implementation(libs.androidx.glance.material3)\n'
        '    implementation(libs.androidx.media3.exoplayer)\n'
    )
gradle_path.write_text(gradle)

# 3. Create widget package files
widget_dir = ROOT / "app/src/main/java/com/kookyphantom/wedgearc/widget"
widget_dir.mkdir(parents=True, exist_ok=True)

(widget_dir / "WedgeArcWidgetReceiver.kt").write_text("""package com.kookyphantom.wedgearc.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

class WedgeArcWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WedgeArcWidget()
}
""")

(widget_dir / "WedgeArcWidget.kt").write_text("""package com.kookyphantom.wedgearc.widget

import android.content.Context
import androidx.compose.runtime.Composable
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
        val state = TimerSessionCoordinator.getInstance(context).uiState.value
        provideContent {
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
            .padding(14.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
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
        ContextCompat.startForegroundService(
            context,
            TimerService.createActionIntent(context, TimerService.ACTION_START),
        )
    }
}

class PauseFocusAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        ContextCompat.startForegroundService(
            context,
            TimerService.createActionIntent(context, TimerService.ACTION_PAUSE),
        )
    }
}

class ResumeFocusAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        ContextCompat.startForegroundService(
            context,
            TimerService.createActionIntent(context, TimerService.ACTION_RESUME),
        )
    }
}

class ResetFocusAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        context.startService(
            TimerService.createActionIntent(context, TimerService.ACTION_STOP),
        )
    }
}
""")

# 4. Create res/xml/wedgearc_widget_info.xml and strings
xml_dir = ROOT / "app/src/main/res/xml"
(xml_dir / "wedgearc_widget_info.xml").write_text("""<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:description="@string/widget_description"
    android:initialLayout="@layout/glance_default_loading_layout"
    android:minWidth="140dp"
    android:minHeight="110dp"
    android:resizeMode="horizontal|vertical"
    android:targetCellWidth="3"
    android:targetCellHeight="2"
    android:updatePeriodMillis="0"
    android:widgetCategory="home_screen" />
""")

strings_path = ROOT / "app/src/main/res/values/strings.xml"
strings = strings_path.read_text()
if 'widget_description' not in strings:
    strings = strings.replace(
        '</resources>',
        '    <string name="widget_description">Track your shrinking focus wedge and launch quick 25-minute sessions.</string>\n</resources>'
    )
    strings_path.write_text(strings)

# 5. Register receiver in AndroidManifest.xml
manifest_path = ROOT / "app/src/main/AndroidManifest.xml"
manifest = manifest_path.read_text()
if 'WedgeArcWidgetReceiver' not in manifest:
    receiver_xml = """
        <receiver
            android:name=".widget.WedgeArcWidgetReceiver"
            android:exported="true">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/wedgearc_widget_info" />
        </receiver>
    </application>"""
    manifest = manifest.replace('    </application>', receiver_xml)
    manifest_path.write_text(manifest)

# 6. Hook live widget updates into TimerSessionCoordinator.kt
coord_path = ROOT / "app/src/main/java/com/kookyphantom/wedgearc/service/TimerSessionCoordinator.kt"
coord = coord_path.read_text()
if 'WedgeArcWidget' not in coord:
    coord = coord.replace(
        'import androidx.core.app.NotificationCompat',
        'import androidx.glance.appwidget.updateAll\nimport com.kookyphantom.wedgearc.widget.WedgeArcWidget'
    )
    if 'import androidx.glance.appwidget.updateAll' not in coord:
        coord = coord.replace(
            'import android.os.SystemClock\n',
            'import android.os.SystemClock\nimport androidx.glance.appwidget.updateAll\nimport com.kookyphantom.wedgearc.widget.WedgeArcWidget\n'
        )
    init_block = """    private var activeRoutineName: String = ""
    private var routineQueue: List<RoutineStepEntity> = emptyList()
    private var currentRoutineStepIndex: Int = 0

    init {
        ioScope.launch {
            var lastSignature: Triple<Boolean, Int, String>? = null
            uiState.collect { state ->
                val signature = Triple(state.isRunning, state.remainingSeconds, state.currentTaskName)
                if (signature != lastSignature) {
                    lastSignature = signature
                    runCatching { WedgeArcWidget().updateAll(appContext) }
                }
            }
        }
    }"""
    coord = coord.replace(
        """    private var activeRoutineName: String = ""
    private var routineQueue: List<RoutineStepEntity> = emptyList()
    private var currentRoutineStepIndex: Int = 0""",
        init_block
    )
    coord_path.write_text(coord)

print("Phase 4 Glance Widget files applied successfully.")
