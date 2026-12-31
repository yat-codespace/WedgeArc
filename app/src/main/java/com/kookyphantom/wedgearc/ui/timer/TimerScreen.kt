package com.kookyphantom.wedgearc.ui.timer

import com.kookyphantom.wedgearc.R
import androidx.compose.ui.res.stringResource
import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kookyphantom.wedgearc.audio.AmbientSound
import com.kookyphantom.wedgearc.audio.AmbientTrackState
import com.kookyphantom.wedgearc.billing.ProEntitlementManager
import com.kookyphantom.wedgearc.ui.billing.WedgeArcPaywallSheet
import com.kookyphantom.wedgearc.ui.onboarding.TutorialTarget
import com.kookyphantom.wedgearc.ui.onboarding.registerTutorialTarget
import com.kookyphantom.wedgearc.ui.theme.WedgeArcTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(
    modifier: Modifier = Modifier,
    viewModel: TimerViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val ambientTracks by viewModel.ambientTracks.collectAsStateWithLifecycle()
    val isAmbientMixPlaying by viewModel.isAmbientMixPlaying.collectAsStateWithLifecycle()

    val hapticFeedback = LocalHapticFeedback.current
    val view = LocalView.current
    val context = LocalContext.current

    val entitlementManager = remember { ProEntitlementManager.getInstance(context) }
    val isPro by entitlementManager.isPro.collectAsStateWithLifecycle()
    var showSoundscapeSheet by rememberSaveable { mutableStateOf(false) }
    var showCustomDurationDialog by rememberSaveable { mutableStateOf(false) }
    var paywallHighlight by rememberSaveable { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        // Timer still starts even if notification permission is declined.
    }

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
                TimerEvent.RoutineStepAdvanced -> {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
        }
    }

    TimerScreenContent(
        uiState = uiState,
        isPro = isPro,
        activeAmbientCount = ambientTracks.values.count { it.isEnabled },
        onTaskNameChange = viewModel::updateTaskName,
        onSelectPreset = { minutes ->
            if (minutes >= 45 && !isPro) {
                paywallHighlight = context.getString(R.string.timer_paywall_preset)
            } else {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.selectPreset(minutes)
            }
        },
        onOpenCustomDuration = {
            if (!isPro) {
                paywallHighlight = context.getString(R.string.timer_paywall_custom)
            } else {
                showCustomDurationDialog = true
            }
        },
        onTogglePlayPause = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (!uiState.isRunning && (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)) {
                val hasPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) == PackageManager.PERMISSION_GRANTED
                if (!hasPermission) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            viewModel.togglePlayPause()
        },
        onReset = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.reset()
        },
        onClearRoutine = viewModel::clearRoutine,
        onOpenSoundscape = { showSoundscapeSheet = true },
        modifier = modifier,
    )

    if (showCustomDurationDialog) {
        CustomDurationDialog(
            initialMinutes = uiState.selectedPresetMinutes.coerceIn(1, 180),
            onConfirm = { minutes ->
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                viewModel.selectPreset(minutes)
                showCustomDurationDialog = false
            },
            onDismiss = { showCustomDurationDialog = false },
        )
    }

    paywallHighlight?.let { highlight ->
        WedgeArcPaywallSheet(
            featureHighlight = highlight,
            onDismiss = { paywallHighlight = null },
        )
    }

    if (showSoundscapeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSoundscapeSheet = false },
            sheetState = sheetState,
        ) {
            SoundscapeSheetContent(
                tracks = ambientTracks,
                isPro = isPro,
                isMixPlaying = isAmbientMixPlaying,
                onToggleSound = { sound, enabled ->
                    val currentlyEnabledCount = ambientTracks.values.count { it.isEnabled }
                    if (enabled && !isPro && currentlyEnabledCount >= 1) {
                        paywallHighlight = context.getString(R.string.timer_paywall_mix)
                    } else {
                        viewModel.setAmbientSoundEnabled(sound, enabled)
                    }
                },
                onVolumeChange = viewModel::setAmbientVolume,
                onToggleMixPlayback = viewModel::toggleAmbientMixPlayback,
            )
        }
    }
}

@Composable
private fun CustomDurationDialog(
    initialMinutes: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedMinutes by rememberSaveable { mutableIntStateOf(initialMinutes.coerceIn(1, 180)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.timer_custom_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            selectedMinutes = (selectedMinutes - if (selectedMinutes > 15) 5 else 1)
                                .coerceAtLeast(1)
                        },
                        enabled = selectedMinutes > 1,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.timer_custom_dec),
                        )
                    }

                    Text(
                        text = "${selectedMinutes}m",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )

                    FilledTonalIconButton(
                        onClick = {
                            selectedMinutes = (selectedMinutes + if (selectedMinutes >= 15) 5 else 1)
                                .coerceAtMost(180)
                        },
                        enabled = selectedMinutes < 180,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.timer_custom_inc),
                        )
                    }
                }

                Slider(
                    value = selectedMinutes.toFloat(),
                    onValueChange = { selectedMinutes = it.roundToInt().coerceIn(1, 180) },
                    valueRange = 1f..180f,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text(
                    text = stringResource(R.string.timer_custom_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedMinutes) },
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(text = stringResource(R.string.timer_custom_set))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.common_cancel))
            }
        },
    )
}

@Composable
fun TimerScreenContent(
    uiState: TimerUiState,
    isPro: Boolean = true,
    activeAmbientCount: Int,
    onTaskNameChange: (String) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onOpenCustomDuration: () -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onReset: () -> Unit,
    onClearRoutine: () -> Unit,
    onOpenSoundscape: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val isCustomSelected = !TimerUiState.QUICK_SELECT_MINUTES.contains(uiState.selectedPresetMinutes)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactHeight = maxHeight < 680.dp
        val wedgeSize = if (isCompactHeight) 176.dp else 220.dp
        val sectionGap = if (isCompactHeight) 8.dp else 16.dp
        val verticalPad = if (isCompactHeight) 8.dp else 12.dp
        val bottomPad = if (isCompactHeight) 12.dp else 20.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(start = 24.dp, end = 24.dp, top = verticalPad, bottom = bottomPad),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            uiState.activeRoutineStep?.let { stepInfo ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = stepInfo.badgeText,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        IconButton(
                            onClick = onClearRoutine,
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = stringResource(R.string.timer_exit_routine),
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = uiState.currentTaskName,
                onValueChange = onTaskNameChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .registerTutorialTarget(TutorialTarget.TASK_FIELD),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                textStyle = MaterialTheme.typography.titleMedium,
                placeholder = {
                    Text(
                        text = stringResource(R.string.timer_task_placeholder),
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
                                contentDescription = stringResource(R.string.timer_clear_task),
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
        }

        Spacer(modifier = Modifier.height(sectionGap))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            RadialTimeWedge(
                progress = uiState.progress,
                isRunning = uiState.isRunning,
                isCompleted = uiState.isCompleted,
                modifier = Modifier
                    .size(wedgeSize)
                    .registerTutorialTarget(TutorialTarget.RADIAL_WEDGE),
            )

            Spacer(modifier = Modifier.height(12.dp))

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

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = when {
                    uiState.isCompleted -> stringResource(R.string.timer_status_complete)
                    uiState.isRunning -> stringResource(R.string.timer_status_focusing)
                    uiState.remainingSeconds < uiState.totalSeconds -> stringResource(R.string.timer_status_paused)
                    else -> stringResource(R.string.timer_status_ready, uiState.selectedPresetMinutes)
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (uiState.isCompleted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FlowRow(
                modifier = Modifier.registerTutorialTarget(TutorialTarget.PRESET_CHIPS),
                horizontalArrangement = Arrangement.spacedBy(
                    space = 10.dp,
                    alignment = Alignment.CenterHorizontally,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TimerUiState.QUICK_SELECT_MINUTES.forEach { minutes ->
                    val isSelected = uiState.selectedPresetMinutes == minutes
                    val isLocked = minutes >= 45 && !isPro
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectPreset(minutes) },
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "${minutes}m",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                                if (isLocked) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = stringResource(R.string.timer_pro_preset),
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        },
                    )
                }

                FilterChip(
                    selected = isCustomSelected,
                    onClick = onOpenCustomDuration,
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (isCustomSelected) "${uiState.selectedPresetMinutes}m" else stringResource(R.string.timer_custom_chip),
                                style = MaterialTheme.typography.labelLarge,
                            )
                            if (!isPro) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = stringResource(R.string.timer_pro_custom),
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.registerTutorialTarget(TutorialTarget.PLAY_RESET),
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
                        contentDescription = stringResource(R.string.timer_reset),
                    )
                }

                FilledIconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(72.dp),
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
                                stringResource(R.string.timer_pause)
                            } else {
                                stringResource(R.string.timer_start)
                            },
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            FilledTonalButton(
                onClick = onOpenSoundscape,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .registerTutorialTarget(TutorialTarget.SOUNDSCAPE),
                shape = RoundedCornerShape(16.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (activeAmbientCount > 0) {
                        stringResource(R.string.timer_soundscape_count, activeAmbientCount)
                    } else {
                        stringResource(R.string.timer_soundscape)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    }
}

@Composable
private fun SoundscapeSheetContent(
    tracks: Map<AmbientSound, AmbientTrackState>,
    isPro: Boolean = true,
    isMixPlaying: Boolean,
    onToggleSound: (AmbientSound, Boolean) -> Unit,
    onVolumeChange: (AmbientSound, Float) -> Unit,
    onToggleMixPlayback: () -> Unit,
) {
    val anyEnabled = tracks.values.any { it.isEnabled }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = stringResource(R.string.timer_soundscape),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.timer_soundscape_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (anyEnabled) {
                TextButton(onClick = onToggleMixPlayback) {
                    Icon(
                        imageVector = if (isMixPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = if (isMixPlaying) stringResource(R.string.timer_pause_mix) else stringResource(R.string.timer_play_mix))
                }
            }
        }

        AmbientSound.entries.forEach { sound ->
            val track = tracks[sound] ?: AmbientTrackState(sound)
            val icon = when (sound) {
                AmbientSound.BROWN_NOISE -> Icons.Rounded.Waves
                AmbientSound.RAIN -> Icons.Rounded.WaterDrop
                AmbientSound.WARM_HUM -> Icons.AutoMirrored.Rounded.VolumeUp
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (track.isEnabled) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (track.isEnabled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Column {
                                Text(
                                    text = when (sound) {
                                        AmbientSound.BROWN_NOISE -> stringResource(R.string.sound_brown_noise)
                                        AmbientSound.RAIN -> stringResource(R.string.sound_rain)
                                        AmbientSound.WARM_HUM -> stringResource(R.string.sound_warm_hum)
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = stringResource(R.string.timer_volume_pct, (track.volume * 100).toInt()),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Switch(
                            checked = track.isEnabled,
                            onCheckedChange = { checked -> onToggleSound(sound, checked) },
                        )
                    }

                    Slider(
                        value = track.volume,
                        onValueChange = { value -> onVolumeChange(sound, value) },
                        valueRange = 0f..1f,
                        enabled = track.isEnabled,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    )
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
                    currentTaskName = "Deep Focus",
                    selectedPresetMinutes = 25,
                    activeRoutineStep = ActiveRoutineStepInfo(
                        routineName = "Deep Work Sprint",
                        stepIndex = 1,
                        totalSteps = 3,
                        stepTitle = "Deep Focus",
                        stepDurationMinutes = 25,
                    ),
                ),
                activeAmbientCount = 2,
                onTaskNameChange = {},
                onSelectPreset = {},
                onTogglePlayPause = {},
                onReset = {},
                onClearRoutine = {},
                onOpenSoundscape = {},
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
                activeAmbientCount = 0,
                onTaskNameChange = {},
                onSelectPreset = {},
                onTogglePlayPause = {},
                onReset = {},
                onClearRoutine = {},
                onOpenSoundscape = {},
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}
