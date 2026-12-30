package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.stillDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "still_timer_prefs",
)

class TimerPreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val CHIME_ENABLED = booleanPreferencesKey("chime_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val VIBRATION_INTENSITY = intPreferencesKey("vibration_intensity_percent")
        val VIBRATION_PULSES = intPreferencesKey("vibration_pulse_count")
        val AUTO_SILENCE_ENABLED = booleanPreferencesKey("auto_silence_enabled")
        val AUTO_SILENCE_SECONDS = intPreferencesKey("auto_silence_seconds")
        val REPEAT_ENABLED = booleanPreferencesKey("repeat_enabled")
        val BRIGHTNESS_LEVEL = floatPreferencesKey("brightness_level")
        val SAVED_TIMERS_JSON = stringPreferencesKey("saved_timers_json")
    }

    val preferencesFlow: Flow<TimerPreferences> = context.stillDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            TimerPreferences(
                isDarkTheme = prefs[Keys.DARK_THEME] ?: false,
                chimeEnabled = prefs[Keys.CHIME_ENABLED] ?: true,
                vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
                vibrationIntensityPercent = (prefs[Keys.VIBRATION_INTENSITY] ?: DEFAULT_VIBRATION_INTENSITY)
                    .coerceIn(MIN_VIBRATION_INTENSITY, MAX_VIBRATION_INTENSITY),
                vibrationPulseCount = (prefs[Keys.VIBRATION_PULSES] ?: DEFAULT_VIBRATION_PULSES)
                    .coerceIn(MIN_VIBRATION_PULSES, MAX_VIBRATION_PULSES),
                autoSilenceEnabled = prefs[Keys.AUTO_SILENCE_ENABLED] ?: false,
                autoSilenceSeconds = (prefs[Keys.AUTO_SILENCE_SECONDS] ?: DEFAULT_AUTO_SILENCE_SECONDS)
                    .let { if (it in AUTO_SILENCE_OPTIONS_SECONDS) it else DEFAULT_AUTO_SILENCE_SECONDS },
                repeatEnabled = prefs[Keys.REPEAT_ENABLED] ?: false,
                brightnessLevel = (prefs[Keys.BRIGHTNESS_LEVEL] ?: MAX_BRIGHTNESS_LEVEL)
                    .coerceIn(MIN_BRIGHTNESS_LEVEL, MAX_BRIGHTNESS_LEVEL),
                savedTimers = decodeSavedTimers(prefs[Keys.SAVED_TIMERS_JSON]),
            )
        }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.stillDataStore.edit { prefs ->
            prefs[Keys.DARK_THEME] = enabled
        }
    }

    suspend fun setChimeEnabled(enabled: Boolean) {
        context.stillDataStore.edit { prefs ->
            prefs[Keys.CHIME_ENABLED] = enabled
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) {
        context.stillDataStore.edit { prefs ->
            prefs[Keys.VIBRATION_ENABLED] = enabled
        }
    }

    suspend fun setVibrationIntensityPercent(percent: Int) {
        val clamped = percent.coerceIn(MIN_VIBRATION_INTENSITY, MAX_VIBRATION_INTENSITY)
        context.stillDataStore.edit { prefs ->
            prefs[Keys.VIBRATION_INTENSITY] = clamped
        }
    }

    suspend fun setVibrationPulseCount(count: Int) {
        val clamped = count.coerceIn(MIN_VIBRATION_PULSES, MAX_VIBRATION_PULSES)
        context.stillDataStore.edit { prefs ->
            prefs[Keys.VIBRATION_PULSES] = clamped
        }
    }

    suspend fun setAutoSilenceEnabled(enabled: Boolean) {
        context.stillDataStore.edit { prefs ->
            prefs[Keys.AUTO_SILENCE_ENABLED] = enabled
        }
    }

    suspend fun setAutoSilenceSeconds(seconds: Int) {
        val valid = if (seconds in AUTO_SILENCE_OPTIONS_SECONDS) seconds else DEFAULT_AUTO_SILENCE_SECONDS
        context.stillDataStore.edit { prefs ->
            prefs[Keys.AUTO_SILENCE_SECONDS] = valid
        }
    }

    suspend fun setRepeatEnabled(enabled: Boolean) {
        context.stillDataStore.edit { prefs ->
            prefs[Keys.REPEAT_ENABLED] = enabled
        }
    }

    suspend fun setBrightnessLevel(level: Float) {
        val clamped = level.coerceIn(MIN_BRIGHTNESS_LEVEL, MAX_BRIGHTNESS_LEVEL)
        context.stillDataStore.edit { prefs ->
            prefs[Keys.BRIGHTNESS_LEVEL] = clamped
        }
    }

    suspend fun saveTimers(timers: List<SavedTimer>) {
        val bounded = timers.take(MAX_SAVED_TIMERS)
        context.stillDataStore.edit { prefs ->
            prefs[Keys.SAVED_TIMERS_JSON] = encodeSavedTimers(bounded)
        }
    }

    private fun encodeSavedTimers(timers: List<SavedTimer>): String {
        val array = JSONArray()
        for (timer in timers) {
            val obj = JSONObject()
            obj.put("id", timer.id)
            obj.put("durationSeconds", timer.durationSeconds)
            obj.put("label", timer.label)
            array.put(obj)
        }
        return array.toString()
    }

    private fun decodeSavedTimers(json: String?): List<SavedTimer> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            val result = ArrayList<SavedTimer>(array.length().coerceAtMost(MAX_SAVED_TIMERS))
            for (i in 0 until array.length().coerceAtMost(MAX_SAVED_TIMERS)) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                val duration = obj.optLong("durationSeconds", 0L)
                if (duration <= 0L) continue
                val label = obj.optString("label", "").trim().take(MAX_LABEL_LENGTH)
                result.add(SavedTimer(id = id, durationSeconds = duration, label = label))
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }
}
