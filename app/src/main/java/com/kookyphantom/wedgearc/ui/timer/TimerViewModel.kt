package com.kookyphantom.wedgearc.ui.timer

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import com.kookyphantom.wedgearc.audio.AmbientSound
import com.kookyphantom.wedgearc.audio.AmbientTrackState
import com.kookyphantom.wedgearc.data.local.RoutineWithSteps
import com.kookyphantom.wedgearc.service.TimerService
import com.kookyphantom.wedgearc.service.TimerSessionCoordinator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * One-off UI side effects emitted by [TimerViewModel].
 */
sealed interface TimerEvent {
    data object CompletionHaptic : TimerEvent
    data object RoutineStepAdvanced : TimerEvent
}

/**
 * ViewModel connecting the Compose UI to [TimerSessionCoordinator], [TimerService],
 * and [com.kookyphantom.wedgearc.audio.AmbientAudioManager].
 */
class TimerViewModel(application: Application) : AndroidViewModel(application) {

    private val coordinator = TimerSessionCoordinator.getInstance(application)
    private val ambientAudioManager = coordinator.ambientAudioManager

    val uiState: StateFlow<TimerUiState> = coordinator.uiState
    val events: Flow<TimerEvent> = coordinator.events
    val ambientTracks: StateFlow<Map<AmbientSound, AmbientTrackState>> = ambientAudioManager.tracks
    val isAmbientMixPlaying: StateFlow<Boolean> = ambientAudioManager.isMixPlaying

    private var isServiceBound = false
    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            isServiceBound = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            isServiceBound = false
        }
    }

    init {
        val intent = Intent(application, TimerService::class.java)
        isServiceBound = application.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    fun selectPreset(minutes: Int) {
        coordinator.selectPreset(minutes)
    }

    fun updateTaskName(taskName: String) {
        coordinator.updateTaskName(taskName)
    }

    fun startRoutine(routine: RoutineWithSteps) {
        if (routine.orderedSteps.isEmpty()) return
        coordinator.startRoutine(routine)
        promoteForegroundService()
    }

    fun clearRoutine() {
        coordinator.clearRoutine()
    }

    fun togglePlayPause() {
        if (uiState.value.isRunning) {
            pause()
        } else {
            start()
        }
    }

    fun start() {
        coordinator.start()
        promoteForegroundService()
    }

    fun pause() {
        coordinator.pause()
    }

    fun reset() {
        coordinator.reset()
    }

    fun setAmbientSoundEnabled(sound: AmbientSound, enabled: Boolean) {
        ambientAudioManager.setSoundEnabled(sound, enabled)
    }

    fun setAmbientVolume(sound: AmbientSound, volume: Float) {
        ambientAudioManager.setVolume(sound, volume)
    }

    fun toggleAmbientMixPlayback() {
        ambientAudioManager.toggleMixPlayback()
    }

    private fun promoteForegroundService() {
        val app = getApplication<Application>()
        ContextCompat.startForegroundService(
            app,
            TimerService.createActionIntent(app, TimerService.ACTION_START),
        )
    }

    override fun onCleared() {
        if (isServiceBound) {
            try {
                getApplication<Application>().unbindService(serviceConnection)
            } catch (_: IllegalArgumentException) {
                // Service was already unbound.
            }
            isServiceBound = false
        }
    }
}
