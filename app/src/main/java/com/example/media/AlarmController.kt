package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates a serene repeating harmonic bell chime purely in memory using AudioTrack
 * (no external audio assets required) and optional repeating tactile vibration.
 */
class AlarmController(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var chimeJob: Job? = null

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = appContext.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    private val chimePcm: ShortArray by lazy { synthesizeWarmChime() }

    fun start(chimeEnabled: Boolean, vibrationEnabled: Boolean) {
        stop()
        if (!chimeEnabled && !vibrationEnabled) return

        chimeJob = scope.launch {
            while (isActive) {
                if (vibrationEnabled) {
                    triggerVibrationPulse()
                }
                if (chimeEnabled) {
                    playChimeOnce()
                }
                delay(2400L)
            }
        }
    }

    fun playSinglePulse(chimeEnabled: Boolean, vibrationEnabled: Boolean) {
        if (!chimeEnabled && !vibrationEnabled) return
        scope.launch {
            if (vibrationEnabled) {
                triggerSinglePulseVibration()
            }
            if (chimeEnabled) {
                playChimeOnce()
            }
        }
    }

    fun stop() {
        chimeJob?.cancel()
        chimeJob = null
        try {
            vibrator?.cancel()
        } catch (_: Exception) {
            // Safe ignore on devices without vibrator service
        }
    }

    private fun triggerSinglePulseVibration() {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(160L, 145))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(160L)
            }
        } catch (_: Exception) {
            // Ignore vibration failures cleanly
        }
    }

    private fun triggerVibrationPulse() {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0L, 180L, 140L, 180L)
                val amplitudes = intArrayOf(0, 110, 0, 150)
                v.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(longArrayOf(0L, 180L, 140L, 180L), -1)
            }
        } catch (_: Exception) {
            // Ignore vibration failures cleanly
        }
    }

    private fun playChimeOnce() {
        val buffer = chimePcm
        val sampleRate = SAMPLE_RATE
        val byteSize = buffer.size * 2
        var track: AudioTrack? = null
        try {
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            track = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteSize)
                .build()

            track.write(buffer, 0, buffer.size)
            track.play()

            val playDurationMs = (buffer.size * 1000L) / sampleRate + 80L
            Thread.sleep(playDurationMs)
        } catch (_: Exception) {
            // Keep silent gracefully if audio device unavailable
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
                // Ignore cleanup failure
            }
        }
    }

    /**
     * Synthesizes a calm two-note wooden/singing-bowl chime (D5 + A5 harmonics)
     * with soft attack and smooth exponential decay.
     */
    private fun synthesizeWarmChime(): ShortArray {
        val totalSamples = (SAMPLE_RATE * 1.9).toInt()
        val pcm = ShortArray(totalSamples)
        val noteTwoOffset = (SAMPLE_RATE * 0.28).toInt()

        for (i in 0 until totalSamples) {
            val t1 = i.toDouble() / SAMPLE_RATE
            val env1 = attackEnvelope(t1, 0.015) * exp(-2.7 * t1)
            val tone1 = (
                0.70 * sin(2.0 * PI * 587.33 * t1) + // D5
                    0.22 * sin(2.0 * PI * 1174.66 * t1) + // D6
                    0.08 * sin(2.0 * PI * 1761.99 * t1)
                ) * env1

            var tone2 = 0.0
            if (i >= noteTwoOffset) {
                val t2 = (i - noteTwoOffset).toDouble() / SAMPLE_RATE
                val env2 = attackEnvelope(t2, 0.018) * exp(-2.3 * t2)
                tone2 = (
                    0.65 * sin(2.0 * PI * 880.00 * t2) + // A5
                        0.20 * sin(2.0 * PI * 1760.00 * t2)
                    ) * env2
            }

            val mixed = ((tone1 * 0.55) + (tone2 * 0.45)) * 0.55
            val sample = (mixed * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i] = sample.toShort()
        }
        return pcm
    }

    private fun attackEnvelope(t: Double, attackSeconds: Double): Double {
        return if (t < attackSeconds) t / attackSeconds else 1.0
    }

    companion object {
        private const val SAMPLE_RATE = 44100
    }
}
