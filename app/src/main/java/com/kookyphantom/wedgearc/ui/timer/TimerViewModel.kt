package com.kookyphantom.wedgearc.ui.timer

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * One-off UI side effects emitted by [TimerViewModel].
 */
sealed interface TimerEvent {
    data object CompletionHaptic : TimerEvent
}

/**
 * ViewModel managing an accurate monotonic-clock countdown timer and emitting
 * subtle haptic completion triggers via [events].
 */
class TimerViewModel(
    private val elapsedRealtimeMs: () -> Long,
) : ViewModel() {

    @Suppress("unused") // Used by ViewModelProvider default reflection factory
    constructor() : this({ SystemClock.elapsedRealtime() })

    private val _uiState = MutableStateFlow(TimerUiState())
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    private val _events = Channel<TimerEvent>(Channel.BUFFERED)
    val events: Flow<TimerEvent> = _events.receiveAsFlow()

    private var timerJob: Job? = null
    private var endElapsedMs: Long = 0L
    private var remainingMillis: Long = TimerUiState.DEFAULT_PRESET_MINUTES * 60_000L

    fun selectPreset(minutes: Int) {
        if (minutes <= 0) return
        timerJob?.cancel()
        timerJob = null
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

    fun togglePlayPause() {
        if (_uiState.value.isRunning) {
            pause()
        } else {
            start()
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

        timerJob?.cancel()
        timerJob = viewModelScope.launch {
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
                    _events.trySend(TimerEvent.CompletionHaptic)
                    break
                }

                // Align each suspension to the next exact whole-second boundary to avoid drift.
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
    }

    fun reset() {
        timerJob?.cancel()
        timerJob = null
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

    override fun onCleared() {
        timerJob?.cancel()
    }
}
