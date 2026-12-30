package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.DEFAULT_VIBRATION_INTENSITY
import com.example.data.DEFAULT_VIBRATION_PULSES
import com.example.data.MAX_VIBRATION_INTENSITY
import com.example.data.MAX_VIBRATION_PULSES
import com.example.data.MIN_VIBRATION_INTENSITY
import com.example.data.MIN_VIBRATION_PULSES
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Generates a serene repeating harmonic bell chime purely in memory using AudioTrack
 * and triggers reliable USAGE_ALARM vibrations across Android 7–17+.
 */
class AlarmController(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var chimeJob: Job? = null

    private val alarmAudioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
    }

    private fun resolveVibrator(): Vibrator? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(VibratorManager::class.java)
                val primary = manager?.defaultVibrator
                if (primary != null && primary.hasVibrator()) {
                    primary
                } else {
                    @Suppress("DEPRECATION")
                    val legacy = appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    legacy?.takeIf { it.hasVibrator() } ?: primary
                }
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Exception) {
            null
        }
    }

    private val chimePcm: ShortArray by lazy { synthesizeWarmChime() }

    fun hasVibrator(): Boolean {
        return try {
            resolveVibrator()?.hasVibrator() == true
        } catch (_: Exception) {
            false
        }
    }

    fun start(
        chimeEnabled: Boolean,
        vibrationEnabled: Boolean,
        vibrationIntensityPercent: Int = DEFAULT_VIBRATION_INTENSITY,
        vibrationPulseCount: Int = DEFAULT_VIBRATION_PULSES,
    ) {
        stop()
        if (!chimeEnabled && !vibrationEnabled) return

        chimeJob = scope.launch {
            while (isActive) {
                // Launch vibration immediately with USAGE_ALARM so it plays in sync with the chime
                if (vibrationEnabled) {
                    triggerVibrationBurst(
                        intensityPercent = vibrationIntensityPercent,
                        pulseCount = vibrationPulseCount,
                    )
                }
                if (chimeEnabled) {
                    playChimeOnce()
                } else {
                    val burstMs = estimateBurstDurationMs(vibrationPulseCount)
                    delay(burstMs.coerceAtLeast(600L))
                }
                val gapMs = if (chimeEnabled) 1200L else 1100L
                delay(gapMs)
            }
        }
    }

    /**
     * Used in Auto-Repeat mode: fires a single crisp short pulse without blocking the next round.
     */
    fun playSinglePulse(
        chimeEnabled: Boolean,
        vibrationEnabled: Boolean,
        vibrationIntensityPercent: Int = DEFAULT_VIBRATION_INTENSITY,
    ) {
        if (!chimeEnabled && !vibrationEnabled) return
        scope.launch {
            if (vibrationEnabled) {
                triggerSinglePulseVibration(vibrationIntensityPercent)
            }
            if (chimeEnabled) {
                playChimeOnce()
            }
        }
    }

    /**
     * Lets the user immediately feel their chosen intensity and pulse count in settings.
     */
    fun previewVibration(intensityPercent: Int, pulseCount: Int) {
        triggerVibrationBurst(intensityPercent = intensityPercent, pulseCount = pulseCount)
    }

    fun stop() {
        chimeJob?.cancel()
        chimeJob = null
        try {
            resolveVibrator()?.cancel()
        } catch (_: Exception) {
            // Safe ignore on devices without vibrator service
        }
    }

    private fun mapAmplitude(vibrator: Vibrator, intensityPercent: Int): Int {
        val clamped = intensityPercent.coerceIn(MIN_VIBRATION_INTENSITY, MAX_VIBRATION_INTENSITY)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator.hasAmplitudeControl()) {
            // Map 20..100% -> 51..255 so low is perceptible and max hits full hardware strength
            ((clamped / 100f) * 255f).roundToInt().coerceIn(40, 255)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            VibrationEffect.DEFAULT_AMPLITUDE
        } else {
            255
        }
    }

    private fun triggerSinglePulseVibration(intensityPercent: Int) {
        val v = resolveVibrator() ?: return
        if (!v.hasVibrator()) return
        try {
            val amplitude = mapAmplitude(v, intensityPercent)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = VibrationEffect.createOneShot(180L, amplitude)
                vibrateWithAlarmUsage(v, effect)
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(180L, alarmAudioAttributes)
            }
        } catch (_: Exception) {
            // Ignore vibration failures cleanly
        }
    }

    private fun triggerVibrationBurst(intensityPercent: Int, pulseCount: Int) {
        val v = resolveVibrator() ?: return
        if (!v.hasVibrator()) return
        val pulses = pulseCount.coerceIn(MIN_VIBRATION_PULSES, MAX_VIBRATION_PULSES)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amplitude = mapAmplitude(v, intensityPercent)
                val effect = if (pulses == 1) {
                    VibrationEffect.createOneShot(PULSE_ON_MS, amplitude)
                } else {
                    val timings = LongArray(pulses * 2)
                    val amplitudes = IntArray(pulses * 2)
                    timings[0] = 0L
                    amplitudes[0] = 0
                    for (i in 0 until pulses) {
                        val onIndex = i * 2 + 1
                        timings[onIndex] = PULSE_ON_MS
                        amplitudes[onIndex] = amplitude
                        val offIndex = onIndex + 1
                        if (offIndex < timings.size) {
                            timings[offIndex] = PULSE_OFF_MS
                            amplitudes[offIndex] = 0
                        }
                    }
                    if (v.hasAmplitudeControl()) {
                        VibrationEffect.createWaveform(timings, amplitudes, -1)
                    } else {
                        VibrationEffect.createWaveform(timings, -1)
                    }
                }
                vibrateWithAlarmUsage(v, effect)
            } else {
                val timings = LongArray(pulses * 2)
                timings[0] = 0L
                for (i in 0 until pulses) {
                    val onIndex = i * 2 + 1
                    timings[onIndex] = PULSE_ON_MS
                    val offIndex = onIndex + 1
                    if (offIndex < timings.size) {
                        timings[offIndex] = PULSE_OFF_MS
                    }
                }
                @Suppress("DEPRECATION")
                v.vibrate(timings, -1, alarmAudioAttributes)
            }
        } catch (_: Exception) {
            // Ignore vibration failures cleanly
        }
    }

    /**
     * Tags vibrations with USAGE_ALARM so Android 13+ (and OEM skins like One UI / MIUI / ColorOS)
     * never silently drop timer vibrations as suppressed touch feedback.
     */
    private fun vibrateWithAlarmUsage(vibrator: Vibrator, effect: VibrationEffect) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_ALARM)
                .build()
            vibrator.vibrate(effect, attrs)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            @Suppress("DEPRECATION")
            vibrator.vibrate(effect, alarmAudioAttributes)
        }
    }

    private fun estimateBurstDurationMs(pulseCount: Int): Long {
        val pulses = pulseCount.coerceIn(MIN_VIBRATION_PULSES, MAX_VIBRATION_PULSES)
        return (pulses * PULSE_ON_MS) + ((pulses - 1) * PULSE_OFF_MS)
    }

    private fun playChimeOnce() {
        val buffer = chimePcm
        val sampleRate = SAMPLE_RATE
        val byteSize = buffer.size * 2
        var track: AudioTrack? = null
        try {
            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(sampleRate)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            track = AudioTrack.Builder()
                .setAudioAttributes(alarmAudioAttributes)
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
        private const val PULSE_ON_MS = 240L
        private const val PULSE_OFF_MS = 150L
    }
}
