package com.kookyphantom.wedgearc.ui.timer

import android.content.res.Configuration
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kookyphantom.wedgearc.ui.theme.WedgeArcTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TimerScreen(
    modifier: Modifier = Modifier,
    viewModel: TimerViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                TimerEvent.CompletionHaptic -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                    } else {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                }
            }
        }
    }

    TimerScreenContent(
        uiState = uiState,
        onTaskNameChange = viewModel::updateTaskName,
        onSelectPreset = { minutes ->
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.selectPreset(minutes)
        },
        onTogglePlayPause = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.togglePlayPause()
        },
        onReset = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.reset()
        },
        modifier = modifier,
    )
}

@Composable
fun TimerScreenContent(
    uiState: TimerUiState,
    onTaskNameChange: (String) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onTogglePlayPause: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        OutlinedTextField(
            value = uiState.currentTaskName,
            onValueChange = onTaskNameChange,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            textStyle = MaterialTheme.typography.titleMedium,
            placeholder = {
                Text(
                    text = "What are you focusing on?",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingIcon = {
                if (uiState.currentTaskName.isNotEmpty()) {
                    IconButton(
                        onClick = { onTaskNameChange("") },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Clear,
                            contentDescription = "Clear task title",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            ),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(
                onDone = { focusManager.clearFocus() },
            ),
        )

        Spacer(modifier = Modifier.height(24.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RadialTimeWedge(
                progress = uiState.progress,
                isRunning = uiState.isRunning,
                isCompleted = uiState.isCompleted,
                modifier = Modifier.size(264.dp),
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = formatDuration(uiState.remainingSeconds),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = if (uiState.isCompleted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onBackground
                },
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = when {
                    uiState.isCompleted -> "Session complete"
                    uiState.isRunning -> "Focusing"
                    uiState.remainingSeconds < uiState.totalSeconds -> "Paused"
                    else -> "${uiState.selectedPresetMinutes} min focus"
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (uiState.isCompleted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(
                    space = 10.dp,
                    alignment = Alignment.CenterHorizontally,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TimerUiState.QUICK_SELECT_MINUTES.forEach { minutes ->
                    val isSelected = uiState.selectedPresetMinutes == minutes
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPreset(minutes) },
                        label = {
                            Text(
                                text = "${minutes}m",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                val canReset = (uiState.isRunning) || (uiState.remainingSeconds != uiState.totalSeconds)
                FilledTonalIconButton(
                    onClick = onReset,
                    enabled = canReset,
                    modifier = Modifier.size(56.dp),
                    shape = CircleShape,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset timer",
                    )
                }

                FilledIconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(76.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    AnimatedContent(
                        targetState = uiState.isRunning,
                        label = "playPauseIcon",
                    ) { running ->
                        Icon(
                            imageVector = if (running) {
                                Icons.Rounded.Pause
                            } else {
                                Icons.Rounded.PlayArrow
                            },
                            contentDescription = if (running) {
                                "Pause timer"
                            } else {
                                "Start timer"
                            },
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RadialTimeWedge(
    progress: Float,
    isRunning: Boolean,
    isCompleted: Boolean,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = if (isRunning) {
            tween(durationMillis = 900, easing = LinearEasing)
        } else {
            tween(durationMillis = 350, easing = FastOutSlowInEasing)
        },
        label = "radialTimeWedgeProgress",
    )

    val dialTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
    val dialOutlineColor = MaterialTheme.colorScheme.outlineVariant
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val wedgePrimary = if (isCompleted) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val wedgeInnerColor = wedgePrimary.copy(alpha = 0.82f)
    val pivotFillColor = MaterialTheme.colorScheme.surface

    val percentRemaining = (animatedProgress * 100).toInt()

    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Time remaining wedge, $percentRemaining percent remaining"
        },
    ) {
        val diameter = size.minDimension
        val outerRadius = diameter / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Outer dial background
        drawCircle(
            color = dialTrackColor,
            radius = outerRadius,
            center = center,
        )

        drawCircle(
            color = dialOutlineColor,
            radius = outerRadius - 1.dp.toPx(),
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
        )

        // Clockwise dial tick marks around the perimeter
        val tickCount = 60
        for (i in 0 until tickCount) {
            val isMajor = (i % 5) == 0
            val angleRad = (-90.0 + i * (360.0 / tickCount)) * (PI / 180.0)
            val tickOuter = outerRadius - 5.dp.toPx()
            val tickInner = outerRadius - if (isMajor) 14.dp.toPx() else 9.dp.toPx()
            val start = Offset(
                x = center.x + (tickInner * cos(angleRad)).toFloat(),
                y = center.y + (tickInner * sin(angleRad)).toFloat(),
            )
            val end = Offset(
                x = center.x + (tickOuter * cos(angleRad)).toFloat(),
                y = center.y + (tickOuter * sin(angleRad)).toFloat(),
            )
            drawLine(
                color = tickColor.copy(alpha = if (isMajor) 0.45f else 0.20f),
                start = start,
                end = end,
                strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Shrinking radial time-wedge sector
        val wedgeRadius = outerRadius - 20.dp.toPx()
        val sweepAngle = 360f * animatedProgress.coerceIn(0f, 1f)
        if (sweepAngle > 0.1f) {
            val startAngle = -90f + (360f - sweepAngle)
            val wedgeTopLeft = Offset(
                x = center.x - wedgeRadius,
                y = center.y - wedgeRadius,
            )
            val wedgeSize = Size(wedgeRadius * 2f, wedgeRadius * 2f)

            drawArc(
                brush = Brush.radialGradient(
                    colors = listOf(wedgeInnerColor, wedgePrimary),
                    center = center,
                    radius = wedgeRadius,
                ),
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = true,
                topLeft = wedgeTopLeft,
                size = wedgeSize,
            )

            // Crisp leading edge from center to rim when partially elapsed
            if (sweepAngle < 359.5f) {
                val edgeRad = startAngle * (PI / 180.0)
                val edgeEnd = Offset(
                    x = center.x + (wedgeRadius * cos(edgeRad)).toFloat(),
                    y = center.y + (wedgeRadius * sin(edgeRad)).toFloat(),
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.35f),
                    start = center,
                    end = edgeEnd,
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Center pivot cap
        drawCircle(
            color = pivotFillColor,
            radius = 6.dp.toPx(),
            center = center,
        )
        drawCircle(
            color = wedgePrimary,
            radius = 6.dp.toPx(),
            center = center,
            style = Stroke(width = 2.dp.toPx()),
        )
    }
}

private fun formatDuration(totalSeconds: Int): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0)
    val minutes = safeSeconds / 60
    val seconds = safeSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

@Preview(name = "Timer Screen Light", showBackground = true)
@Composable
private fun TimerScreenLightPreview() {
    WedgeArcTheme(darkTheme = false) {
        Scaffold { innerPadding ->
            TimerScreenContent(
                uiState = TimerUiState(
                    totalSeconds = 25 * 60,
                    remainingSeconds = 18 * 60 + 42,
                    isRunning = true,
                    currentTaskName = "Design system architecture",
                    selectedPresetMinutes = 25,
                ),
                onTaskNameChange = {},
                onSelectPreset = {},
                onTogglePlayPause = {},
                onReset = {},
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Preview(
    name = "Timer Screen Dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
private fun TimerScreenDarkPreview() {
    WedgeArcTheme(darkTheme = true) {
        Scaffold { innerPadding ->
            TimerScreenContent(
                uiState = TimerUiState(
                    totalSeconds = 15 * 60,
                    remainingSeconds = 9 * 60 + 15,
                    isRunning = false,
                    currentTaskName = "Review pull requests",
                    selectedPresetMinutes = 15,
                ),
                onTaskNameChange = {},
                onSelectPreset = {},
                onTogglePlayPause = {},
                onReset = {},
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}
