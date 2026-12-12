package com.kookyphantom.wedgearc.audio

import android.content.ContentResolver
import android.content.Context
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.net.Uri
import androidx.annotation.RawRes
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.kookyphantom.wedgearc.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

enum class AmbientSound(
    val displayName: String,
    @param:RawRes val rawResId: Int,
) {
    BROWN_NOISE("Brown Noise", R.raw.sound_brown_noise),
    RAIN("Soft Rain", R.raw.sound_rain),
    WARM_HUM("Warm Hum", R.raw.sound_warm_hum),
}

data class AmbientTrackState(
    val sound: AmbientSound,
    val isEnabled: Boolean = false,
    val volume: Float = DEFAULT_VOLUME,
) {
    companion object {
        const val DEFAULT_VOLUME = 0.6f
    }
}

/**
 * Manages simultaneous looping and smooth volume mixing of ambient soundscapes
 * backed by Jetpack Media3 [ExoPlayer].
 */
class AmbientAudioManager(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val players = mutableMapOf<AmbientSound, ExoPlayer>()
    private val fadeJobs = mutableMapOf<AmbientSound, Job>()

    private val _tracks = MutableStateFlow(
        AmbientSound.entries.associateWith { AmbientTrackState(sound = it) },
    )
    val tracks: StateFlow<Map<AmbientSound, AmbientTrackState>> = _tracks.asStateFlow()

    private val _isMixPlaying = MutableStateFlow(false)
    val isMixPlaying: StateFlow<Boolean> = _isMixPlaying.asStateFlow()

    private var hasAudioFocus = false
    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> pauseAll()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> duckVolumes(0.35f)
            AudioManager.AUDIOFOCUS_GAIN -> restoreVolumes()
        }
    }

    private val audioFocusRequest: AudioFocusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            android.media.AudioAttributes.Builder()
                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                .build(),
        )
        .setAcceptsDelayedFocusGain(true)
        .setOnAudioFocusChangeListener(focusChangeListener)
        .build()

    fun setSoundEnabled(sound: AmbientSound, enabled: Boolean) {
        _tracks.update { current ->
            val updated = (current[sound] ?: AmbientTrackState(sound)).copy(isEnabled = enabled)
            current + (sound to updated)
        }

        scope.launch {
            if (enabled) {
                val track = _tracks.value[sound] ?: return@launch
                if (requestFocusIfNeeded()) {
                    _isMixPlaying.value = true
                    startTrackWithFade(sound, track.volume)
                }
            } else {
                fadeOutAndPauseTrack(sound)
                val anyEnabled = _tracks.value.values.any { it.isEnabled }
                if (!anyEnabled) {
                    _isMixPlaying.value = false
                    abandonFocusIfHeld()
                }
            }
        }
    }

    fun setVolume(sound: AmbientSound, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _tracks.update { current ->
            val updated = (current[sound] ?: AmbientTrackState(sound)).copy(volume = clamped)
            current + (sound to updated)
        }

        scope.launch {
            fadeJobs[sound]?.cancel()
            fadeJobs.remove(sound)
            players[sound]?.volume = clamped
        }
    }

    fun playActiveMix() {
        val enabledTracks = _tracks.value.values.filter { it.isEnabled }
        if (enabledTracks.isEmpty()) {
            _isMixPlaying.value = false
            return
        }

        scope.launch {
            if (!requestFocusIfNeeded()) return@launch
            _isMixPlaying.value = true
            enabledTracks.forEach { track ->
                startTrackWithFade(track.sound, track.volume)
            }
        }
    }

    fun pauseAll() {
        scope.launch {
            _isMixPlaying.value = false
            AmbientSound.entries.forEach { sound ->
                fadeOutAndPauseTrack(sound)
            }
            abandonFocusIfHeld()
        }
    }

    fun toggleMixPlayback() {
        if (_isMixPlaying.value) {
            pauseAll()
        } else {
            playActiveMix()
        }
    }

    fun release() {
        fadeJobs.values.forEach { it.cancel() }
        fadeJobs.clear()
        players.values.forEach { it.release() }
        players.clear()
        abandonFocusIfHeld()
        scope.cancel()
    }

    private fun getOrCreatePlayer(sound: AmbientSound): ExoPlayer {
        return players.getOrPut(sound) {
            val uri = Uri.Builder()
                .scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
                .authority(appContext.packageName)
                .appendPath(sound.rawResId.toString())
                .build()

            val media3AudioAttributes = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()

            ExoPlayer.Builder(appContext).build().apply {
                setAudioAttributes(media3AudioAttributes, /* handleAudioFocus = */ false)
                repeatMode = Player.REPEAT_MODE_ONE
                setMediaItem(MediaItem.fromUri(uri))
                volume = 0f
                prepare()
            }
        }
    }

    private fun startTrackWithFade(sound: AmbientSound, targetVolume: Float) {
        val player = getOrCreatePlayer(sound)
        if (!player.isPlaying) {
            player.volume = 0f
            player.play()
        }
        fadeVolume(
            sound = sound,
            player = player,
            from = player.volume,
            to = targetVolume.coerceIn(0f, 1f),
        )
    }

    private fun fadeOutAndPauseTrack(sound: AmbientSound) {
        val player = players[sound] ?: return
        if (!player.isPlaying) {
            player.volume = 0f
            return
        }
        fadeVolume(
            sound = sound,
            player = player,
            from = player.volume,
            to = 0f,
            onComplete = {
                player.pause()
            },
        )
    }

    private fun fadeVolume(
        sound: AmbientSound,
        player: ExoPlayer,
        from: Float,
        to: Float,
        durationMs: Long = 260L,
        onComplete: (() -> Unit)? = null,
    ) {
        fadeJobs[sound]?.cancel()
        fadeJobs[sound] = scope.launch {
            val steps = 13
            val stepDelay = (durationMs / steps).coerceAtLeast(10L)
            for (step in 1..steps) {
                val fraction = step.toFloat() / steps.toFloat()
                player.volume = (from + (to - from) * fraction).coerceIn(0f, 1f)
                delay(stepDelay.milliseconds)
            }
            player.volume = to.coerceIn(0f, 1f)
            onComplete?.invoke()
            fadeJobs.remove(sound)
        }
    }

    private fun duckVolumes(factor: Float) {
        scope.launch {
            _tracks.value.forEach { (sound, track) ->
                if (track.isEnabled) {
                    fadeJobs[sound]?.cancel()
                    players[sound]?.volume = (track.volume * factor).coerceIn(0f, 1f)
                }
            }
        }
    }

    private fun restoreVolumes() {
        scope.launch {
            if (!_isMixPlaying.value) return@launch
            _tracks.value.forEach { (sound, track) ->
                if (track.isEnabled) {
                    players[sound]?.let { player ->
                        fadeVolume(sound, player, from = player.volume, to = track.volume)
                    }
                }
            }
        }
    }

    private fun requestFocusIfNeeded(): Boolean {
        if (hasAudioFocus) return true
        val result = audioManager.requestAudioFocus(audioFocusRequest)
        hasAudioFocus = (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        return hasAudioFocus
    }

    private fun abandonFocusIfHeld() {
        if (hasAudioFocus) {
            audioManager.abandonAudioFocusRequest(audioFocusRequest)
            hasAudioFocus = false
        }
    }
}
