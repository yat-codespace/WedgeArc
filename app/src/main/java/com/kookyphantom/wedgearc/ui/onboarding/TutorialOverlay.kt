package com.kookyphantom.wedgearc.ui.onboarding

import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kookyphantom.wedgearc.R

enum class TutorialTarget {
    TASK_FIELD,
    RADIAL_WEDGE,
    PRESET_CHIPS,
    PLAY_RESET,
    SOUNDSCAPE,
    BOTTOM_NAV,
}

class TutorialTargetRegistry {
    val targets = mutableStateMapOf<TutorialTarget, Rect>()
    val bringIntoViewRequesters = TutorialTarget.entries.associateWith { BringIntoViewRequester() }

    fun update(target: TutorialTarget, rect: Rect) {
        targets[target] = rect
    }

    suspend fun scrollTo(target: TutorialTarget) {
        bringIntoViewRequesters[target]?.bringIntoView()
    }
}

val LocalTutorialTargets = staticCompositionLocalOf<TutorialTargetRegistry?> { null }

@Composable
fun Modifier.registerTutorialTarget(target: TutorialTarget): Modifier {
    val registry = LocalTutorialTargets.current ?: return this
    val requester = registry.bringIntoViewRequesters[target]
    return this
        .then(if (requester != null) Modifier.bringIntoViewRequester(requester) else Modifier)
        .onGloballyPositioned { coordinates ->
            if (coordinates.isAttached) {
                registry.update(target, coordinates.boundsInRoot())
            }
        }
}

private data class TutorialStep(
    val target: TutorialTarget,
    val titleRes: Int,
    val bodyRes: Int,
    val cardAtBottom: Boolean,
    val paddingDp: Float = 10f,
    val cornerRadiusDp: Float = 20f,
)

private val TUTORIAL_STEPS = listOf(
    TutorialStep(TutorialTarget.TASK_FIELD, R.string.tour_step_1_title, R.string.tour_step_1_body, cardAtBottom = true, paddingDp = 8f, cornerRadiusDp = 18f),
    TutorialStep(TutorialTarget.RADIAL_WEDGE, R.string.tour_step_2_title, R.string.tour_step_2_body, cardAtBottom = true, paddingDp = 12f, cornerRadiusDp = 132f),
    TutorialStep(TutorialTarget.PRESET_CHIPS, R.string.tour_step_3_title, R.string.tour_step_3_body, cardAtBottom = false, paddingDp = 8f, cornerRadiusDp = 18f),
    TutorialStep(TutorialTarget.PLAY_RESET, R.string.tour_step_4_title, R.string.tour_step_4_body, cardAtBottom = false, paddingDp = 12f, cornerRadiusDp = 28f),
    TutorialStep(TutorialTarget.SOUNDSCAPE, R.string.tour_step_5_title, R.string.tour_step_5_body, cardAtBottom = false, paddingDp = 8f, cornerRadiusDp = 20f),
    TutorialStep(TutorialTarget.BOTTOM_NAV, R.string.tour_step_6_title, R.string.tour_step_6_body, cardAtBottom = false, paddingDp = 4f, cornerRadiusDp = 16f),
)

@Composable
fun TutorialOverlay(
    targetBounds: Map<TutorialTarget, Rect>,
    initialDontShowAgain: Boolean,
    onStepTargetChanged: (TutorialTarget) -> Unit = {},
    onFinish: (dontShowAgain: Boolean) -> Unit,
) {
    var stepIndex by remember { mutableIntStateOf(0) }
    var dontShowAgain by remember { mutableStateOf(initialDontShowAgain) }
    val step = TUTORIAL_STEPS[stepIndex]

    LaunchedEffect(stepIndex) {
        onStepTargetChanged(step.target)
    }
    val primaryColor = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current

    val rawRect = targetBounds[step.target] ?: Rect.Zero
    val padPx = with(density) { step.paddingDp.dp.toPx() }
    val targetRect = if (rawRect != Rect.Zero) rawRect.inflate(padPx) else Rect.Zero
    val animatedRect by animateRectAsState(
        targetValue = targetRect,
        animationSpec = tween(durationMillis = 250),
        label = "spotlightRect",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
            ) { /* absorb background taps */ },
    ) {
        // Dimmed backdrop with bright cutout spotlight matching exact widget bounds
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen),
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.68f))
            if (animatedRect.width > 0f && animatedRect.height > 0f) {
                val radiusPx = step.cornerRadiusDp.dp.toPx()
                val radius = CornerRadius(radiusPx, radiusPx)
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(animatedRect.left, animatedRect.top),
                    size = Size(animatedRect.width, animatedRect.height),
                    cornerRadius = radius,
                    blendMode = BlendMode.Clear,
                )
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(animatedRect.left, animatedRect.top),
                    size = Size(animatedRect.width, animatedRect.height),
                    cornerRadius = radius,
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }

        // Tooltip card anchored opposite the highlighted region
        Surface(
            modifier = Modifier
                .align(if (step.cardAtBottom) Alignment.BottomCenter else Alignment.TopCenter)
                .padding(horizontal = 20.dp, vertical = if (step.cardAtBottom) 44.dp else 56.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Step dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(TUTORIAL_STEPS.size) { index ->
                        Box(
                            modifier = Modifier
                                .size(if (index == stepIndex) 10.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index == stepIndex) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                ),
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "${stepIndex + 1} / ${TUTORIAL_STEPS.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(
                    text = stringResource(step.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                Text(
                    text = stringResource(step.bodyRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { dontShowAgain = !dontShowAgain },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = dontShowAgain,
                        onCheckedChange = { dontShowAgain = it },
                    )
                    Text(
                        text = stringResource(R.string.tour_dont_show),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = { onFinish(dontShowAgain) }) {
                        Text(stringResource(R.string.tour_skip))
                    }
                    Button(
                        onClick = {
                            if (stepIndex < TUTORIAL_STEPS.lastIndex) {
                                stepIndex++
                            } else {
                                onFinish(dontShowAgain)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = if (stepIndex < TUTORIAL_STEPS.lastIndex) {
                                stringResource(R.string.tour_next)
                            } else {
                                stringResource(R.string.tour_done)
                            },
                        )
                    }
                }
            }
        }
    }
}
