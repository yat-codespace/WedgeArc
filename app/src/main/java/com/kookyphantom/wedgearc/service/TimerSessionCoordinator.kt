package com.kookyphantom.wedgearc.service

import android.content.Context
import android.os.SystemClock
import androidx.glance.appwidget.updateAll
import com.kookyphantom.wedgearc.widget.WedgeArcWidget
import com.kookyphantom.wedgearc.audio.AmbientAudioManager
import com.kookyphantom.wedgearc.audio.GentleChimePlayer
import com.kookyphantom.wedgearc.data.local.FocusSessionEntity
import com.kookyphantom.wedgearc.data.local.RoutineStepEntity
import com.kookyphantom.wedgearc.data.local.RoutineWithSteps
import com.kookyphantom.wedgearc.data.local.WedgeArcDatabase
import com.kookyphantom.wedgearc.ui.timer.ActiveRoutineStepInfo
import com.kookyphantom.wedgearc.ui.timer.TimerEvent
import com.kookyphantom.wedgearc.ui.timer.TimerUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Application-scoped coordinator acting as the single source of truth for the
 * active countdown session, micro-step routine queue, Room session persistence,
 * and synchronized [AmbientAudioManager] playback across [TimerService] and UI ViewModels.
 */
class TimerSessionCoordinator(
    context: Context,
    private val elapsedRealtimeMs: () -> Long = { SystemClock.elapsedRealtime() },
) {
    private val appContext = context.applicationContext
    val ambientAudioManager = AmbientAudioManager(appContext)
    private val database by lazy { WedgeArcDatabase.getInstance(appContext) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _uiState = MutableStateFlow(TimerUiState())
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<TimerEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<TimerEvent> = _events.asSharedFlow()

    private var timerJob: Job? = null
    private var endElapsedMs: Long = 0L
    private var remainingMillis: Long = TimerUiState.DEFAULT_PRESET_MINUTES * 60_000L

    private var activeRoutineName: String = ""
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
    }

    fun selectPreset(minutes: Int) {
        if (minutes <= 0) return
        timerJob?.cancel()
        timerJob = null
        ambientAudioManager.pauseAll()
        clearRoutineQueueState()

        val newTotalSeconds = minutes * 60
        remainingMillis = newTotalSeconds * 1000L
        _uiState.update { state ->
            state.copy(
                totalSeconds = newTotalSeconds,
                remainingSeconds = newTotalSeconds,
                isRunning = false,
                selectedPresetMinutes = minutes,
                activeRoutineStep = null,
            )
        }
    }

    fun updateTaskName(taskName: String) {
        _uiState.update { state ->
            state.copy(currentTaskName = taskName)
        }
    }

    fun startRoutine(routine: RoutineWithSteps) {
        val steps = routine.orderedSteps
        if (steps.isEmpty()) return

        timerJob?.cancel()
        timerJob = null

        activeRoutineName = routine.routine.name
        routineQueue = steps
        currentRoutineStepIndex = 0

        loadRoutineStep(index = 0)
        start()
    }

    fun clearRoutine() {
        clearRoutineQueueState()
        _uiState.update { state ->
            state.copy(activeRoutineStep = null)
        }
    }

    fun start() {
        val currentState = _uiState.value
        if (currentState.isRunning) return

        if ((currentState.remainingSeconds <= 0) || (remainingMillis <= 0L)) {
            val resetSeconds = currentState.totalSeconds
            remainingMillis = resetSeconds * 1000L
            _uiState.update { it.copy(remainingSeconds = resetSeconds) }
        }

        endElapsedMs = elapsedRealtimeMs() + remainingMillis
        _uiState.update { it.copy(isRunning = true) }
        ambientAudioManager.playActiveMix()

        launchCountdownLoop()
    }

    fun pause() {
        if (!_uiState.value.isRunning) return
        timerJob?.cancel()
        timerJob = null

        val millisLeft = (endElapsedMs - elapsedRealtimeMs()).coerceAtLeast(0L)
        remainingMillis = millisLeft
        val secondsLeft = ((millisLeft + 999L) / 1000L).toInt()

        _uiState.update { state ->
            state.copy(
                remainingSeconds = secondsLeft,
                isRunning = false,
            )
        }
        ambientAudioManager.pauseAll()
    }

    fun reset() {
        timerJob?.cancel()
        timerJob = null
        ambientAudioManager.pauseAll()

        val state = _uiState.value
        val activeStep = state.activeRoutineStep
        val resetSeconds = activeStep?.let { it.stepDurationMinutes * 60 }
            ?: (state.selectedPresetMinutes * 60)

        remainingMillis = resetSeconds * 1000L
        _uiState.update { current ->
            current.copy(
                totalSeconds = resetSeconds,
                remainingSeconds = resetSeconds,
                isRunning = false,
            )
        }
    }

    private fun launchCountdownLoop() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive) {
                val millisLeft = (endElapsedMs - elapsedRealtimeMs()).coerceAtLeast(0L)
                remainingMillis = millisLeft
                val secondsLeft = ((millisLeft + 999L) / 1000L).toInt()

                _uiState.update { state ->
                    if (state.remainingSeconds != secondsLeft) {
                        state.copy(remainingSeconds = secondsLeft)
                    } else {
                        state
                    }
                }

                if (millisLeft <= 0L) {
                    handleWedgeCompleted()
                    break
                }

                val delayToNextSecond = millisLeft - (secondsLeft - 1L) * 1000L
                delay(delayToNextSecond.coerceIn(16L, 1000L).milliseconds)
            }
        }
    }

    private fun handleWedgeCompleted() {
        val completedState = _uiState.value
        recordCompletedSession(completedState)
        GentleChimePlayer.playGentleChime()

        val nextStepIndex = currentRoutineStepIndex + 1
        if (routineQueue.isNotEmpty() && (nextStepIndex < routineQueue.size)) {
            currentRoutineStepIndex = nextStepIndex
            loadRoutineStep(index = nextStepIndex)
            endElapsedMs = elapsedRealtimeMs() + remainingMillis
            _uiState.update { it.copy(isRunning = true) }
            _events.tryEmit(TimerEvent.RoutineStepAdvanced)
            launchCountdownLoop()
        } else {
            clearRoutineQueueState()
            _uiState.update { state ->
                state.copy(
                    remainingSeconds = 0,
                    isRunning = false,
                    activeRoutineStep = null,
                )
            }
            ambientAudioManager.pauseAll()
            _events.tryEmit(TimerEvent.CompletionHaptic)
        }
    }

    private fun loadRoutineStep(index: Int) {
        val step = routineQueue[index]
        val stepSeconds = (step.durationMinutes.coerceAtLeast(1)) * 60
        remainingMillis = stepSeconds * 1000L
        _uiState.update { state ->
            state.copy(
                totalSeconds = stepSeconds,
                remainingSeconds = stepSeconds,
                selectedPresetMinutes = step.durationMinutes,
                currentTaskName = step.title,
                activeRoutineStep = ActiveRoutineStepInfo(
                    routineName = activeRoutineName,
                    stepIndex = index,
                    totalSteps = routineQueue.size,
                    stepTitle = step.title,
                    stepDurationMinutes = step.durationMinutes,
                ),
            )
        }
    }

    private fun clearRoutineQueueState() {
        activeRoutineName = ""
        routineQueue = emptyList()
        currentRoutineStepIndex = 0
    }

    private fun recordCompletedSession(state: TimerUiState) {
        val durationMinutes = (state.totalSeconds / 60).coerceAtLeast(1)
        val taskTitle = state.currentTaskName.ifBlank {
            state.activeRoutineStep?.stepTitle ?: "Focus Session"
        }
        val completedAt = System.currentTimeMillis()
        ioScope.launch {
            database.focusSessionDao().insertSession(
                FocusSessionEntity(
                    taskName = taskTitle,
                    durationMinutes = durationMinutes,
                    completedAtMillis = completedAt,
                    isCompleted = true,
                ),
            )
        }
    }

    companion object {
        @Volatile
        private var instance: TimerSessionCoordinator? = null

        fun getInstance(context: Context): TimerSessionCoordinator {
            return instance ?: synchronized(this) {
                instance ?: TimerSessionCoordinator(context.applicationContext).also {
                    instance = it
                }
            }
        }
    }
}
