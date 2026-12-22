package com.kookyphantom.wedgearc.ui.routines

import com.kookyphantom.wedgearc.R
import androidx.compose.ui.res.stringResource
import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kookyphantom.wedgearc.billing.ProEntitlementManager
import com.kookyphantom.wedgearc.data.local.RoutineEntity
import com.kookyphantom.wedgearc.data.local.RoutineStepEntity
import com.kookyphantom.wedgearc.data.local.RoutineWithSteps
import com.kookyphantom.wedgearc.ui.billing.WedgeArcPaywallSheet
import com.kookyphantom.wedgearc.ui.theme.WedgeArcTheme

private const val FREE_MAX_STEP_MINUTES = 30
private const val PRO_MAX_STEP_MINUTES = 180
private const val FREE_MAX_STEPS = 3

@Composable
fun RoutinesScreen(
    onStartRoutine: (RoutineWithSteps) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RoutinesViewModel = viewModel(),
) {
    val context = LocalContext.current
    val entitlementManager = remember { ProEntitlementManager.getInstance(context) }
    val isPro by entitlementManager.isPro.collectAsStateWithLifecycle()
    val routines by viewModel.routines.collectAsStateWithLifecycle()

    RoutinesScreenContent(
        routines = routines,
        isPro = isPro,
        onStartRoutine = onStartRoutine,
        onCreateRoutine = viewModel::createRoutine,
        onDeleteRoutine = viewModel::deleteRoutine,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesScreenContent(
    routines: List<RoutineWithSteps>,
    isPro: Boolean = true,
    onStartRoutine: (RoutineWithSteps) -> Unit,
    onCreateRoutine: (String, List<Pair<String, Int>>) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showCreateSheet by rememberSaveable { mutableStateOf(false) }
    var paywallHighlight by rememberSaveable { mutableStateOf<String?>(null) }
    val customRoutineCount = routines.count { !it.routine.isTemplate }

    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.routines_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.routines_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = {
                        paywallHighlight = context.getString(R.string.routines_paywall_general)
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = if (isPro) stringResource(R.string.common_pro) else stringResource(R.string.common_go_pro))
                }

                FilledTonalButton(
                    onClick = {
                        if (!isPro && customRoutineCount >= 1) {
                            paywallHighlight = context.getString(R.string.routines_paywall_count)
                        } else {
                            showCreateSheet = true
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.routines_new))
                }
            }
        }

        if (routines.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.routines_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(
                    items = routines,
                    key = { it.routine.id },
                ) { routineWithSteps ->
                    RoutineCard(
                        routineWithSteps = routineWithSteps,
                        onStartRoutine = { onStartRoutine(routineWithSteps) },
                        onDeleteRoutine = { onDeleteRoutine(routineWithSteps.routine.id) },
                    )
                }
            }
        }
    }

    paywallHighlight?.let { highlight ->
        WedgeArcPaywallSheet(
            featureHighlight = highlight,
            onDismiss = { paywallHighlight = null },
        )
    }

    if (showCreateSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
            sheetState = sheetState,
        ) {
            CreateRoutineSheetContent(
                isPro = isPro,
                onRequirePro = { message -> paywallHighlight = message },
                onSave = { name, steps ->
                    onCreateRoutine(name, steps)
                    showCreateSheet = false
                },
                onCancel = { showCreateSheet = false },
            )
        }
    }
}

@Composable
private fun RoutineCard(
    routineWithSteps: RoutineWithSteps,
    onStartRoutine: () -> Unit,
    onDeleteRoutine: () -> Unit,
) {
    val routine = routineWithSteps.routine
    val orderedSteps = routineWithSteps.orderedSteps

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = routine.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (routine.isTemplate) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.routines_template),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.routines_meta, routineWithSteps.totalMinutes, orderedSteps.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (!routine.isTemplate) {
                    IconButton(onClick = onDeleteRoutine) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete ${routine.name}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                orderedSteps.forEachIndexed { index, step ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }

                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Text(
                            text = "${step.durationMinutes}m",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Button(
                onClick = onStartRoutine,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .fillMaxWidth()
                    .align(Alignment.CenterHorizontally)
                    .semantics { contentDescription = "Start ${routine.name}" },
                shape = RoundedCornerShape(14.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.routines_start))
            }
        }
    }
}

private class StepDraft(
    initialTitle: String = "",
    initialMinutes: Int = 5,
) {
    var title by mutableStateOf(initialTitle)
    var minutes by mutableIntStateOf(initialMinutes)
}

@Composable
private fun CreateRoutineSheetContent(
    isPro: Boolean,
    onRequirePro: (String) -> Unit,
    onSave: (String, List<Pair<String, Int>>) -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    var routineName by rememberSaveable { mutableStateOf("") }
    val stepDrafts = remember {
        mutableStateListOf(
            StepDraft(context.getString(R.string.routines_default_warmup), 2),
            StepDraft(context.getString(R.string.routines_default_focus), 15),
        )
    }

    val maxStepMinutes = if (isPro) PRO_MAX_STEP_MINUTES else FREE_MAX_STEP_MINUTES
    val canSave = routineName.isNotBlank() &&
        stepDrafts.isNotEmpty() &&
        stepDrafts.all { it.title.isNotBlank() && it.minutes in 1..maxStepMinutes }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.routines_create_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )

        OutlinedTextField(
            value = routineName,
            onValueChange = { routineName = it },
            label = { Text(stringResource(R.string.routines_name_label)) },
            placeholder = { Text(stringResource(R.string.routines_name_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.routines_micro_steps),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!isPro) {
                Text(
                    text = stringResource(R.string.routines_free_limit, FREE_MAX_STEPS, FREE_MAX_STEP_MINUTES),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        stepDrafts.forEachIndexed { index, draft ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.routines_step_num, index + 1),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (stepDrafts.size > 1) {
                            IconButton(
                                onClick = { stepDrafts.removeAt(index) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove step ${index + 1}",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = { draft.title = it },
                        label = { Text(stringResource(R.string.routines_step_title)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.routines_duration),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    if (draft.minutes > 1) {
                                        draft.minutes -= if (draft.minutes > 10) 5 else 1
                                    }
                                },
                                enabled = draft.minutes > 1,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Decrease minutes",
                                    modifier = Modifier.size(18.dp),
                                )
                            }

                            Text(
                                text = "${draft.minutes}m",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )

                            FilledTonalIconButton(
                                onClick = {
                                    val stepDelta = if (draft.minutes >= 10) 5 else 1
                                    val nextMinutes = draft.minutes + stepDelta
                                    if (!isPro && nextMinutes > FREE_MAX_STEP_MINUTES) {
                                        onRequirePro(
                                            context.getString(R.string.routines_paywall_duration, FREE_MAX_STEP_MINUTES),
                                        )
                                    } else if (draft.minutes < PRO_MAX_STEP_MINUTES) {
                                        draft.minutes = nextMinutes.coerceAtMost(PRO_MAX_STEP_MINUTES)
                                    }
                                },
                                enabled = draft.minutes < PRO_MAX_STEP_MINUTES,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = if (!isPro && draft.minutes >= FREE_MAX_STEP_MINUTES) {
                                        Icons.Rounded.Lock
                                    } else {
                                        Icons.Rounded.Add
                                    },
                                    contentDescription = "Increase minutes",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        TextButton(
            onClick = {
                if (!isPro && stepDrafts.size >= FREE_MAX_STEPS) {
                    onRequirePro(
                        context.getString(R.string.routines_paywall_steps, FREE_MAX_STEPS),
                    )
                } else {
                    stepDrafts.add(StepDraft("", 5))
                }
            },
            modifier = Modifier.align(Alignment.Start),
        ) {
            Icon(
                imageVector = if (!isPro && stepDrafts.size >= FREE_MAX_STEPS) {
                    Icons.Rounded.Lock
                } else {
                    Icons.Rounded.Add
                },
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = stringResource(R.string.routines_add_step))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = stringResource(R.string.common_cancel))
            }

            Button(
                onClick = {
                    val steps = stepDrafts.map { it.title.trim() to it.minutes }
                    onSave(routineName.trim(), steps)
                },
                enabled = canSave,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(text = stringResource(R.string.routines_save))
            }
        }
    }
}

@Preview(name = "Routines Light", showBackground = true)
@Composable
private fun RoutinesScreenPreview() {
    val sampleRoutines = listOf(
        RoutineWithSteps(
            routine = RoutineEntity(id = 1L, name = "Morning Launch", isTemplate = true),
            steps = listOf(
                RoutineStepEntity(id = 1L, routineId = 1L, stepOrder = 0, title = "Hydrate & Clear Desk", durationMinutes = 2),
                RoutineStepEntity(id = 2L, routineId = 1L, stepOrder = 1, title = "Quick Win", durationMinutes = 15),
                RoutineStepEntity(id = 3L, routineId = 1L, stepOrder = 2, title = "Stretch", durationMinutes = 5),
            ),
        ),
        RoutineWithSteps(
            routine = RoutineEntity(id = 2L, name = "Deep Work Sprint", isTemplate = true),
            steps = listOf(
                RoutineStepEntity(id = 4L, routineId = 2L, stepOrder = 0, title = "Brain Dump", durationMinutes = 5),
                RoutineStepEntity(id = 5L, routineId = 2L, stepOrder = 1, title = "Deep Focus", durationMinutes = 25),
                RoutineStepEntity(id = 6L, routineId = 2L, stepOrder = 2, title = "Break", durationMinutes = 5),
            ),
        ),
    )

    WedgeArcTheme {
        Scaffold { innerPadding ->
            RoutinesScreenContent(
                routines = sampleRoutines,
                onStartRoutine = {},
                onCreateRoutine = { _, _ -> },
                onDeleteRoutine = {},
                modifier = Modifier.padding(innerPadding),
            )
        }
    }
}

@Preview(
    name = "Routines Dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
)
@Composable
private fun RoutinesScreenDarkPreview() {
    RoutinesScreenPreview()
}
