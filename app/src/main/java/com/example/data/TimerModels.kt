package com.example.data

import java.util.Locale

const val MAX_SAVED_TIMERS = 10
const val MAX_HOURS = 99
const val MAX_LABEL_LENGTH = 24
const val MIN_BRIGHTNESS_LEVEL = 0.10f // maps to 0.90 black overlay alpha
const val MAX_BRIGHTNESS_LEVEL = 1.00f // maps to 0.00 black overlay alpha
const val MIN_VIBRATION_INTENSITY = 20
const val MAX_VIBRATION_INTENSITY = 100
const val DEFAULT_VIBRATION_INTENSITY = 85
const val MIN_VIBRATION_PULSES = 1
const val MAX_VIBRATION_PULSES = 5
const val DEFAULT_VIBRATION_PULSES = 2
const val DEFAULT_AUTO_SILENCE_SECONDS = 30
val AUTO_SILENCE_OPTIONS_SECONDS = listOf(15, 30, 60, 120)

enum class TimerStatus {
    IDLE,
    RUNNING,
    PAUSED,
    FINISHED,
}

data class SavedTimer(
    val id: String,
    val durationSeconds: Long,
    val label: String = "",
)

data class TimerPreferences(
    val isDarkTheme: Boolean = false,
    val chimeEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val vibrationIntensityPercent: Int = DEFAULT_VIBRATION_INTENSITY,
    val vibrationPulseCount: Int = DEFAULT_VIBRATION_PULSES,
    val autoSilenceEnabled: Boolean = false,
    val autoSilenceSeconds: Int = DEFAULT_AUTO_SILENCE_SECONDS,
    val repeatEnabled: Boolean = false,
    val brightnessLevel: Float = MAX_BRIGHTNESS_LEVEL,
    val savedTimers: List<SavedTimer> = emptyList(),
)

data class TimerUiState(
    val hours: Int = 0,
    val minutes: Int = 0,
    val seconds: Int = 0,
    val setDurationSeconds: Long = 0L,
    val totalDurationMs: Long = 0L,
    val remainingMs: Long = 0L,
    val status: TimerStatus = TimerStatus.IDLE,
    val isDarkTheme: Boolean = false,
    val chimeEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val vibrationIntensityPercent: Int = DEFAULT_VIBRATION_INTENSITY,
    val vibrationPulseCount: Int = DEFAULT_VIBRATION_PULSES,
    val autoSilenceEnabled: Boolean = false,
    val autoSilenceSeconds: Int = DEFAULT_AUTO_SILENCE_SECONDS,
    val repeatEnabled: Boolean = false,
    val repeatCount: Int = 0,
    val brightnessLevel: Float = MAX_BRIGHTNESS_LEVEL,
    val isBrightnessIndicatorVisible: Boolean = false,
    val savedTimers: List<SavedTimer> = emptyList(),
    val isDeleteMode: Boolean = false,
    val isSaveDialogVisible: Boolean = false,
    val isFullScreen: Boolean = false,
    val isControlsVisible: Boolean = true,
    val isSidebarOpen: Boolean = false,
    val toastMessage: String? = null,
) {
    val currentDisplaySeconds: Long
        get() = (hours * 3600L) + (minutes * 60L) + seconds

    val progressFraction: Float
        get() = if (totalDurationMs > 0L && status != TimerStatus.IDLE) {
            (1f - (remainingMs.toFloat() / totalDurationMs.toFloat())).coerceIn(0f, 1f)
        } else {
            0f
        }

    val dimmerOverlayAlpha: Float
        get() = (1f - brightnessLevel).coerceIn(0f, 0.90f)

    val brightnessPercent: Int
        get() = (brightnessLevel * 100f).toInt().coerceIn(10, 100)

    val canAdjustTime: Boolean
        get() = status == TimerStatus.RUNNING || status == TimerStatus.PAUSED

    val canEditDigits: Boolean
        get() = status == TimerStatus.IDLE || status == TimerStatus.PAUSED
}

fun formatTwoDigits(value: Int): String = String.format(Locale.US, "%02d", value.coerceAtLeast(0))

fun formatDurationCompact(durationSeconds: Long): String {
    val clamped = durationSeconds.coerceAtLeast(0L)
    val h = (clamped / 3600L).toInt()
    val m = ((clamped % 3600L) / 60L).toInt()
    val s = (clamped % 60L).toInt()
    return if (h > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    } else {
        String.format(Locale.US, "%02d:%02d", m, s)
    }
}
