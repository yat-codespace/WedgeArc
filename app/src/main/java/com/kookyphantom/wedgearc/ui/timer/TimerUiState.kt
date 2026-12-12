package com.kookyphantom.wedgearc.ui.timer

/**
 * Active step metadata when a multi-step routine is running or queued.
 */
data class ActiveRoutineStepInfo(
    val routineName: String,
    val stepIndex: Int,
    val totalSteps: Int,
    val stepTitle: String,
    val stepDurationMinutes: Int,
) {
    val badgeText: String
        get() = "Step ${stepIndex + 1} of $totalSteps: $stepTitle"
}

/**
 * Immutable UI state representing the WedgeArc focus timer.
 */
data class TimerUiState(
    val totalSeconds: Int = DEFAULT_PRESET_MINUTES * 60,
    val remainingSeconds: Int = DEFAULT_PRESET_MINUTES * 60,
    val isRunning: Boolean = false,
    val currentTaskName: String = "",
    val selectedPresetMinutes: Int = DEFAULT_PRESET_MINUTES,
    val activeRoutineStep: ActiveRoutineStepInfo? = null,
) {
    val progress: Float
        get() = if (totalSeconds > 0) {
            (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

    val isCompleted: Boolean
        get() = (totalSeconds > 0) && (remainingSeconds == 0) && !isRunning

    companion object {
        const val DEFAULT_PRESET_MINUTES = 25
        val QUICK_SELECT_MINUTES = listOf(5, 15, 25, 45)
    }
}
