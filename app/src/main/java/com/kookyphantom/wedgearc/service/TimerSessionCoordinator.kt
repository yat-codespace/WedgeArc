package com.kookyphantom.wedgearc.service

import android.content.Context
import android.os.SystemClock
import com.kookyphantom.wedgearc.audio.AmbientAudioManager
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
 * active countdown session and synchronized [AmbientAudioManager] playback across
 * [TimerService] and UI ViewModels.
 */
class TimerSessionCoordinator(
    context: Context,
    private val elapsedRealtimeMs: () -> Long = { SystemClock.elapsedRealtime() },
) {
    val ambientAudioManager = AmbientAudioManager(context.applicationContext)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(TimerUiState())
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<TimerEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<TimerEvent> = _events.asSharedFlow()

    private var timerJob: Job? = null
    private var endElapsedMs: Long = 0L
    private var remainingMillis: Long = TimerUiState.DEFAULT_PRESET_MINUTES * 60_000L

    fun selectPreset(minutes: Int) {
        if (minutes <= 0) return
        timerJob?.cancel()
        timerJob = null
        ambientAudioManager.pauseAll()

        val newTotalSeconds = minutes * 60
        remainingMillis = newTotalSeconds * 1000L
        _uiState.update { state ->
            state.copy(
                totalSeconds = newTotalSeconds,
                remainingSeconds = newTotalSeconds,
                isRunning = false,
                selectedPresetMinutes = minutes,
            )
        }
    }

    fun updateTaskName(taskName: String) {
        _uiState.update { state ->
            state.copy(currentTaskName = taskName)
        }
    }

    fun start() {
        val (_, remainingSeconds, isRunning, _, _) = _uiState.value
        if (isRunning) return

        if ((remainingSeconds <= 0) || (remainingMillis <= 0L)) {
            val resetSeconds = _uiState.value.totalSeconds
            remainingMillis = resetSeconds * 1000L
            _uiState.update { it.copy(remainingSeconds = resetSeconds) }
        }

        endElapsedMs = elapsedRealtimeMs() + remainingMillis
        _uiState.update { it.copy(isRunning = true) }
        ambientAudioManager.playActiveMix()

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
                    _uiState.update { state ->
                        state.copy(
                            remainingSeconds = 0,
                            isRunning = false,
                        )
                    }
                    ambientAudioManager.pauseAll()
                    _events.tryEmit(TimerEvent.CompletionHaptic)
                    break
                }

                val delayToNextSecond = millisLeft - (secondsLeft - 1L) * 1000L
                delay(delayToNextSecond.coerceIn(16L, 1000L).milliseconds)
            }
        }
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

        val resetSeconds = _uiState.value.selectedPresetMinutes * 60
        remainingMillis = resetSeconds * 1000L
        _uiState.update { state ->
            state.copy(
                totalSeconds = resetSeconds,
                remainingSeconds = resetSeconds,
                isRunning = false,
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
