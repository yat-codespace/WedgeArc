package com.kookyphantom.wedgearc.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Plays a gentle, non-blocking synthesized pentatonic bell chime when a focus wedge
 * completes or advances to the next routine step.
 */
object GentleChimePlayer {

    private const val SAMPLE_RATE = 44100
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val chimePcm: ShortArray by lazy { synthesizeChimePcm() }

    fun playGentleChime() {
        scope.launch {
            val pcm = chimePcm
            val byteCount = pcm.size * 2
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val audioFormat = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            val track = AudioTrack.Builder()
                .setAudioAttributes(audioAttributes)
                .setAudioFormat(audioFormat)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteCount)
                .build()

            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep(900L)
            } catch (_: Exception) {
                // Ignore audio output errors on headless/muted devices.
            } finally {
                try {
                    track.stop()
                } catch (_: IllegalStateException) {
                    // Track was not started.
                }
                track.release()
            }
        }
    }

    private fun synthesizeChimePcm(): ShortArray {
        val durationSeconds = 0.85
        val numSamples = (SAMPLE_RATE * durationSeconds).toInt()
        val samples = ShortArray(numSamples)
        for (i in 0 until numSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = 1.0 - exp(-t / 0.010)
            // Soft C5 (523.25 Hz) + warm fifth G5 (783.99 Hz) bell shimmer
            val note1 = attack * exp(-t / 0.30) * sin(2.0 * PI * 523.25 * t)
            val note2 = if (t >= 0.09) {
                val t2 = t - 0.09
                (1.0 - exp(-t2 / 0.010)) * exp(-t2 / 0.34) * sin(2.0 * PI * 783.99 * t2)
            } else {
                0.0
            }
            val mixed = (0.42 * note1 + 0.34 * note2).coerceIn(-1.0, 1.0)
            samples[i] = (mixed * Short.MAX_VALUE * 0.55).roundToInt().toShort()
        }
        return samples
    }
}
