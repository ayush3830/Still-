package com.example.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AUTO_SILENCE_OPTIONS_SECONDS
import com.example.data.DEFAULT_AUTO_SILENCE_SECONDS
import com.example.data.MAX_BRIGHTNESS_LEVEL
import com.example.data.MAX_HOURS
import com.example.data.MAX_LABEL_LENGTH
import com.example.data.MAX_SAVED_TIMERS
import com.example.data.MAX_VIBRATION_INTENSITY
import com.example.data.MAX_VIBRATION_PULSES
import com.example.data.MIN_BRIGHTNESS_LEVEL
import com.example.data.MIN_VIBRATION_INTENSITY
import com.example.data.MIN_VIBRATION_PULSES
import com.example.data.SavedTimer
import com.example.data.TimerPreferencesRepository
import com.example.data.TimerStatus
import com.example.data.TimerUiState
import com.example.media.AlarmController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class TimerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TimerPreferencesRepository(application.applicationContext)
    private val alarmController = AlarmController(application.applicationContext)

    private val _uiState = MutableStateFlow(TimerUiState())
    val uiState: StateFlow<TimerUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null
    private var autoHideJob: Job? = null
    private var brightnessFadeJob: Job? = null
    private var toastJob: Job? = null
    private var brightnessPersistJob: Job? = null
    private var autoSilenceJob: Job? = null
    private var intensityPersistJob: Job? = null

    /**
     * Monotonic target timestamp for drift-free delta timing while running.
     */
    private var endElapsedRealtimeMs: Long = 0L

    init {
        viewModelScope.launch {
            repository.preferencesFlow.collect { prefs ->
                _uiState.update { current ->
                    current.copy(
                        isDarkTheme = prefs.isDarkTheme,
                        chimeEnabled = prefs.chimeEnabled,
                        vibrationEnabled = prefs.vibrationEnabled,
                        vibrationIntensityPercent = prefs.vibrationIntensityPercent,
                        vibrationPulseCount = prefs.vibrationPulseCount,
                        autoSilenceEnabled = prefs.autoSilenceEnabled,
                        autoSilenceSeconds = prefs.autoSilenceSeconds,
                        repeatEnabled = prefs.repeatEnabled,
                        brightnessLevel = if (current.isBrightnessIndicatorVisible) {
                            current.brightnessLevel
                        } else {
                            prefs.brightnessLevel
                        },
                        savedTimers = prefs.savedTimers,
                    )
                }
            }
        }
    }

    // ---- Sidebar & Preferences ----

    fun setSidebarOpen(open: Boolean) {
        _uiState.update { it.copy(isSidebarOpen = open, isDeleteMode = if (open) false else it.isDeleteMode) }
    }

    fun toggleTheme() {
        val next = !_uiState.value.isDarkTheme
        _uiState.update { it.copy(isDarkTheme = next) }
        viewModelScope.launch { repository.setDarkTheme(next) }
    }

    fun setChimeEnabled(enabled: Boolean) {
        _uiState.update { it.copy(chimeEnabled = enabled) }
        viewModelScope.launch { repository.setChimeEnabled(enabled) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        _uiState.update { it.copy(vibrationEnabled = enabled) }
        viewModelScope.launch { repository.setVibrationEnabled(enabled) }
    }

    fun setVibrationIntensityPercent(percent: Int) {
        val clamped = percent.coerceIn(MIN_VIBRATION_INTENSITY, MAX_VIBRATION_INTENSITY)
        _uiState.update { it.copy(vibrationIntensityPercent = clamped) }
        intensityPersistJob?.cancel()
        intensityPersistJob = viewModelScope.launch {
            delay(160L)
            repository.setVibrationIntensityPercent(clamped)
        }
    }

    fun stepVibrationPulses(delta: Int) {
        val current = _uiState.value
        val next = (current.vibrationPulseCount + delta).coerceIn(MIN_VIBRATION_PULSES, MAX_VIBRATION_PULSES)
        if (next == current.vibrationPulseCount) return
        _uiState.update { it.copy(vibrationPulseCount = next) }
        viewModelScope.launch { repository.setVibrationPulseCount(next) }
        if (current.vibrationEnabled) {
            alarmController.previewVibration(current.vibrationIntensityPercent, next)
        }
    }

    fun previewVibration(noVibratorMessage: String) {
        if (!alarmController.hasVibrator()) {
            showToast(noVibratorMessage)
            return
        }
        val current = _uiState.value
        alarmController.previewVibration(
            intensityPercent = current.vibrationIntensityPercent,
            pulseCount = current.vibrationPulseCount,
        )
    }

    fun setAutoSilenceEnabled(enabled: Boolean) {
        _uiState.update { it.copy(autoSilenceEnabled = enabled) }
        viewModelScope.launch { repository.setAutoSilenceEnabled(enabled) }
        if (!enabled) {
            autoSilenceJob?.cancel()
        } else if (_uiState.value.status == TimerStatus.FINISHED) {
            scheduleAutoSilence(_uiState.value.autoSilenceSeconds)
        }
    }

    fun setAutoSilenceSeconds(seconds: Int) {
        val valid = if (seconds in AUTO_SILENCE_OPTIONS_SECONDS) seconds else DEFAULT_AUTO_SILENCE_SECONDS
        _uiState.update { it.copy(autoSilenceSeconds = valid) }
        viewModelScope.launch { repository.setAutoSilenceSeconds(valid) }
        if (_uiState.value.autoSilenceEnabled && _uiState.value.status == TimerStatus.FINISHED) {
            scheduleAutoSilence(valid)
        }
    }

    private fun scheduleAutoSilence(seconds: Int) {
        autoSilenceJob?.cancel()
        autoSilenceJob = viewModelScope.launch {
            delay(seconds.coerceAtLeast(1) * 1000L)
            alarmController.stop()
        }
    }

    fun toggleRepeat() {
        val next = !_uiState.value.repeatEnabled
        _uiState.update { current ->
            current.copy(
                repeatEnabled = next,
                repeatCount = if (next && current.status != TimerStatus.IDLE && current.repeatCount == 0) {
                    1
                } else if (!next && current.status == TimerStatus.IDLE) {
                    0
                } else {
                    current.repeatCount
                },
            )
        }
        viewModelScope.launch { repository.setRepeatEnabled(next) }
    }

    // ---- Scroll-to-Set Columns ----

    fun stepHours(delta: Int) {
        val current = _uiState.value
        if (!current.canEditDigits || delta == 0) return
        val nextHours = wrapValue(current.hours + delta, MAX_HOURS + 1)
        applyEditedTime(nextHours, current.minutes, current.seconds)
    }

    fun stepMinutes(delta: Int) {
        val current = _uiState.value
        if (!current.canEditDigits || delta == 0) return
        val nextMinutes = wrapValue(current.minutes + delta, 60)
        applyEditedTime(current.hours, nextMinutes, current.seconds)
    }

    fun stepSeconds(delta: Int) {
        val current = _uiState.value
        if (!current.canEditDigits || delta == 0) return
        val nextSeconds = wrapValue(current.seconds + delta, 60)
        applyEditedTime(current.hours, current.minutes, nextSeconds)
    }

    private fun applyEditedTime(h: Int, m: Int, s: Int) {
        val seconds = (h * 3600L) + (m * 60L) + s
        val ms = seconds * 1000L
        _uiState.update {
            it.copy(
                hours = h,
                minutes = m,
                seconds = s,
                setDurationSeconds = seconds,
                totalDurationMs = ms,
                remainingMs = ms,
                status = TimerStatus.IDLE,
                repeatCount = 0,
                isDeleteMode = false,
            )
        }
    }

    private fun wrapValue(value: Int, modulus: Int): Int {
        val rem = value % modulus
        return if (rem < 0) rem + modulus else rem
    }

    // ---- Countdown Engine ----

    fun toggleStartPause() {
        val current = _uiState.value
        when (current.status) {
            TimerStatus.RUNNING -> pauseTimer()
            TimerStatus.FINISHED -> dismissAlarm()
            TimerStatus.IDLE, TimerStatus.PAUSED -> startOrResumeTimer()
        }
    }

    private fun startOrResumeTimer() {
        val current = _uiState.value
        val remaining = if (current.status == TimerStatus.PAUSED && current.remainingMs > 0L) {
            current.remainingMs
        } else {
            current.currentDisplaySeconds * 1000L
        }
        if (remaining <= 0L) return

        val totalMs = if (current.status == TimerStatus.PAUSED && current.totalDurationMs > 0L) {
            current.totalDurationMs
        } else {
            remaining
        }

        val nextRepeatCount = when {
            !current.repeatEnabled -> 0
            current.status == TimerStatus.PAUSED && current.repeatCount > 0 -> current.repeatCount
            else -> 1
        }

        endElapsedRealtimeMs = SystemClock.elapsedRealtime() + remaining
        _uiState.update {
            it.copy(
                status = TimerStatus.RUNNING,
                totalDurationMs = totalMs,
                remainingMs = remaining,
                repeatCount = nextRepeatCount,
                isDeleteMode = false,
            )
        }
        if (_uiState.value.isFullScreen) {
            scheduleAutoHideControls()
        }
        startTicker()
    }

    private fun pauseTimer() {
        countdownJob?.cancel()
        countdownJob = null
        val remaining = (endElapsedRealtimeMs - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
        val (h, m, s) = splitMsCeil(remaining)
        _uiState.update {
            it.copy(
                status = TimerStatus.PAUSED,
                remainingMs = remaining,
                hours = h,
                minutes = m,
                seconds = s,
                isControlsVisible = true,
            )
        }
        autoHideJob?.cancel()
    }

    fun resetTimer() {
        countdownJob?.cancel()
        countdownJob = null
        autoSilenceJob?.cancel()
        alarmController.stop()

        val current = _uiState.value
        val restoreSeconds = if (current.status == TimerStatus.IDLE) {
            0L
        } else {
            current.setDurationSeconds
        }
        val (h, m, s) = splitSeconds(restoreSeconds)
        val restoreMs = restoreSeconds * 1000L
        _uiState.update {
            it.copy(
                hours = h,
                minutes = m,
                seconds = s,
                setDurationSeconds = restoreSeconds,
                totalDurationMs = restoreMs,
                remainingMs = restoreMs,
                status = TimerStatus.IDLE,
                repeatCount = 0,
                isControlsVisible = true,
            )
        }
        autoHideJob?.cancel()
    }

    fun addQuickTime(secondsToAdd: Long) {
        val current = _uiState.value
        if (!current.canAdjustTime || secondsToAdd <= 0L) return

        val addMs = secondsToAdd * 1000L
        val maxMs = ((MAX_HOURS * 3600L) + (59 * 60L) + 59L) * 1000L

        if (current.status == TimerStatus.RUNNING) {
            val now = SystemClock.elapsedRealtime()
            val currentRemaining = (endElapsedRealtimeMs - now).coerceAtLeast(0L)
            val newRemaining = (currentRemaining + addMs).coerceAtMost(maxMs)
            val newTotal = (current.totalDurationMs + addMs).coerceAtLeast(newRemaining)
            endElapsedRealtimeMs = now + newRemaining
            val (h, m, s) = splitMsCeil(newRemaining)
            _uiState.update {
                it.copy(
                    hours = h,
                    minutes = m,
                    seconds = s,
                    remainingMs = newRemaining,
                    totalDurationMs = newTotal,
                )
            }
            if (current.isFullScreen) scheduleAutoHideControls()
        } else if (current.status == TimerStatus.PAUSED) {
            val newRemaining = (current.remainingMs + addMs).coerceAtMost(maxMs)
            val newTotal = (current.totalDurationMs + addMs).coerceAtLeast(newRemaining)
            val (h, m, s) = splitMsCeil(newRemaining)
            _uiState.update {
                it.copy(
                    hours = h,
                    minutes = m,
                    seconds = s,
                    remainingMs = newRemaining,
                    totalDurationMs = newTotal,
                )
            }
        }
    }

    fun dismissAlarm() {
        autoSilenceJob?.cancel()
        alarmController.stop()
        val restoreSeconds = _uiState.value.setDurationSeconds
        val (h, m, s) = splitSeconds(restoreSeconds)
        val ms = restoreSeconds * 1000L
        _uiState.update {
            it.copy(
                hours = h,
                minutes = m,
                seconds = s,
                remainingMs = ms,
                totalDurationMs = ms,
                status = TimerStatus.IDLE,
                isControlsVisible = true,
            )
        }
        autoHideJob?.cancel()
    }

    private fun startTicker() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            while (true) {
                val now = SystemClock.elapsedRealtime()
                val remaining = (endElapsedRealtimeMs - now).coerceAtLeast(0L)
                if (remaining <= 0L) {
                    onTimerFinished()
                    break
                }
                val (h, m, s) = splitMsCeil(remaining)
                _uiState.update {
                    it.copy(
                        remainingMs = remaining,
                        hours = h,
                        minutes = m,
                        seconds = s,
                    )
                }
                delay(50L)
            }
        }
    }

    private fun onTimerFinished() {
        val current = _uiState.value
        val cycleDurationMs = current.setDurationSeconds * 1000L

        if (current.repeatEnabled && cycleDurationMs > 0L) {
            alarmController.playSinglePulse(
                chimeEnabled = current.chimeEnabled,
                vibrationEnabled = current.vibrationEnabled,
                vibrationIntensityPercent = current.vibrationIntensityPercent,
            )
            val now = SystemClock.elapsedRealtime()
            val rolledEnd = endElapsedRealtimeMs + cycleDurationMs
            endElapsedRealtimeMs = if (rolledEnd > now) rolledEnd else now + cycleDurationMs
            val nextRemaining = (endElapsedRealtimeMs - now).coerceAtLeast(1L)
            val (h, m, s) = splitMsCeil(nextRemaining)
            val nextCount = if (current.repeatCount <= 0) 2 else current.repeatCount + 1

            _uiState.update {
                it.copy(
                    hours = h,
                    minutes = m,
                    seconds = s,
                    remainingMs = nextRemaining,
                    totalDurationMs = cycleDurationMs,
                    status = TimerStatus.RUNNING,
                    repeatCount = nextCount,
                )
            }
            startTicker()
            return
        }

        _uiState.update {
            it.copy(
                hours = 0,
                minutes = 0,
                seconds = 0,
                remainingMs = 0L,
                status = TimerStatus.FINISHED,
                repeatCount = 0,
                isControlsVisible = true,
            )
        }
        autoHideJob?.cancel()
        alarmController.start(
            chimeEnabled = current.chimeEnabled,
            vibrationEnabled = current.vibrationEnabled,
            vibrationIntensityPercent = current.vibrationIntensityPercent,
            vibrationPulseCount = current.vibrationPulseCount,
        )
        if (current.autoSilenceEnabled && (current.chimeEnabled || current.vibrationEnabled)) {
            scheduleAutoSilence(current.autoSilenceSeconds)
        }
    }

    // ---- Saved Timers ----

    fun requestSaveDialog(zeroDurationMessage: String, limitReachedMessage: String) {
        val current = _uiState.value
        if (current.currentDisplaySeconds <= 0L) {
            showToast(zeroDurationMessage)
            return
        }
        if (current.savedTimers.size >= MAX_SAVED_TIMERS) {
            showToast(limitReachedMessage)
            return
        }
        _uiState.update { it.copy(isSaveDialogVisible = true, isDeleteMode = false) }
    }

    fun dismissSaveDialog() {
        _uiState.update { it.copy(isSaveDialogVisible = false) }
    }

    fun confirmSaveTimer(rawLabel: String, savedMessage: String, limitReachedMessage: String) {
        val current = _uiState.value
        val duration = current.currentDisplaySeconds
        if (duration <= 0L) {
            _uiState.update { it.copy(isSaveDialogVisible = false) }
            return
        }
        if (current.savedTimers.size >= MAX_SAVED_TIMERS) {
            _uiState.update { it.copy(isSaveDialogVisible = false) }
            showToast(limitReachedMessage)
            return
        }

        val cleanLabel = rawLabel.trim().take(MAX_LABEL_LENGTH)
        val entry = SavedTimer(
            id = UUID.randomUUID().toString(),
            durationSeconds = duration,
            label = cleanLabel,
        )
        val updated = current.savedTimers + entry
        _uiState.update {
            it.copy(
                savedTimers = updated,
                isSaveDialogVisible = false,
                isDeleteMode = false,
            )
        }
        viewModelScope.launch { repository.saveTimers(updated) }
        showToast(savedMessage)
    }

    fun loadSavedTimer(timer: SavedTimer) {
        if (_uiState.value.isDeleteMode) return
        countdownJob?.cancel()
        countdownJob = null
        autoSilenceJob?.cancel()
        alarmController.stop()

        val (h, m, s) = splitSeconds(timer.durationSeconds)
        val ms = timer.durationSeconds * 1000L
        _uiState.update {
            it.copy(
                hours = h,
                minutes = m,
                seconds = s,
                setDurationSeconds = timer.durationSeconds,
                totalDurationMs = ms,
                remainingMs = ms,
                status = TimerStatus.IDLE,
                repeatCount = 0,
                isDeleteMode = false,
            )
        }
    }

    fun enterDeleteMode() {
        if (_uiState.value.savedTimers.isEmpty()) return
        _uiState.update { it.copy(isDeleteMode = true) }
    }

    fun exitDeleteMode() {
        if (!_uiState.value.isDeleteMode) return
        _uiState.update { it.copy(isDeleteMode = false) }
    }

    fun deleteSavedTimer(timerId: String) {
        val updated = _uiState.value.savedTimers.filterNot { it.id == timerId }
        _uiState.update {
            it.copy(
                savedTimers = updated,
                isDeleteMode = if (updated.isEmpty()) false else it.isDeleteMode,
            )
        }
        viewModelScope.launch { repository.saveTimers(updated) }
    }

    // ---- Full-Screen & Auto-Hide Controls ----

    fun enterFullScreen() {
        _uiState.update {
            it.copy(
                isFullScreen = true,
                isControlsVisible = true,
                isDeleteMode = false,
                isSidebarOpen = false,
            )
        }
        scheduleAutoHideControls()
    }

    fun exitFullScreen() {
        autoHideJob?.cancel()
        brightnessFadeJob?.cancel()
        _uiState.update {
            it.copy(
                isFullScreen = false,
                isControlsVisible = true,
                isBrightnessIndicatorVisible = false,
            )
        }
    }

    fun toggleFullScreenControls() {
        val current = _uiState.value
        if (current.status == TimerStatus.FINISHED) {
            _uiState.update { it.copy(isControlsVisible = true) }
            return
        }
        val nextVisible = !current.isControlsVisible
        _uiState.update { it.copy(isControlsVisible = nextVisible) }
        if (nextVisible) {
            scheduleAutoHideControls()
        } else {
            autoHideJob?.cancel()
        }
    }

    fun onFullScreenControlInteracted() {
        if (_uiState.value.isFullScreen) {
            _uiState.update { it.copy(isControlsVisible = true) }
            scheduleAutoHideControls()
        }
    }

    private fun scheduleAutoHideControls() {
        autoHideJob?.cancel()
        if (_uiState.value.status == TimerStatus.FINISHED) return
        autoHideJob = viewModelScope.launch {
            delay(3000L)
            if (_uiState.value.isFullScreen && _uiState.value.status != TimerStatus.FINISHED) {
                _uiState.update { it.copy(isControlsVisible = false) }
            }
        }
    }

    // ---- MX Player-Style Brightness Overlay ----

    fun adjustBrightnessByFraction(deltaUpFraction: Float) {
        brightnessFadeJob?.cancel()
        val current = _uiState.value.brightnessLevel
        val next = (current + deltaUpFraction).coerceIn(MIN_BRIGHTNESS_LEVEL, MAX_BRIGHTNESS_LEVEL)
        _uiState.update {
            it.copy(
                brightnessLevel = next,
                isBrightnessIndicatorVisible = true,
            )
        }
        brightnessPersistJob?.cancel()
        brightnessPersistJob = viewModelScope.launch {
            delay(180L)
            repository.setBrightnessLevel(next)
        }
    }

    fun onBrightnessDragEnd() {
        val levelToPersist = _uiState.value.brightnessLevel
        viewModelScope.launch { repository.setBrightnessLevel(levelToPersist) }
        brightnessFadeJob?.cancel()
        brightnessFadeJob = viewModelScope.launch {
            delay(1000L)
            _uiState.update { it.copy(isBrightnessIndicatorVisible = false) }
        }
    }

    // ---- Toast Notifications ----

    private fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2800L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = null) }
    }

    override fun onCleared() {
        countdownJob?.cancel()
        autoHideJob?.cancel()
        autoSilenceJob?.cancel()
        brightnessFadeJob?.cancel()
        toastJob?.cancel()
        brightnessPersistJob?.cancel()
        intensityPersistJob?.cancel()
        alarmController.stop()
        super.onCleared()
    }

    private fun splitSeconds(totalSeconds: Long): Triple<Int, Int, Int> {
        val clamped = totalSeconds.coerceAtLeast(0L)
        val h = (clamped / 3600L).toInt().coerceAtMost(MAX_HOURS)
        val m = ((clamped % 3600L) / 60L).toInt()
        val s = (clamped % 60L).toInt()
        return Triple(h, m, s)
    }

    private fun splitMsCeil(remainingMs: Long): Triple<Int, Int, Int> {
        val displaySeconds = ((remainingMs + 999L) / 1000L).coerceAtLeast(0L)
        return splitSeconds(displaySeconds)
    }
}
