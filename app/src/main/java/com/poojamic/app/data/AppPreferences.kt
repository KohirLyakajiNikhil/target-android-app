package com.poojamic.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppPreferences(context: Context) {
    private val preferences = context.getSharedPreferences("pooja_mic_settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun update(editor: SharedPreferences.Editor.() -> Unit) {
        preferences.edit().apply {
            editor()
            apply()
        }
        _settings.value = readSettings()
    }

    fun selectOutput(id: Int, address: String?) = update {
        putInt(KEY_OUTPUT_ID, id)
        putString(KEY_OUTPUT_ADDRESS, address)
    }

    private fun readSettings(): AppSettings {
        val preset = enumValueOrDefault(
            preferences.getString(KEY_PRESET, null),
            PoojaPreset.AARTI
        )
        return AppSettings(
            routeMode = enumValueOrDefault(
                preferences.getString(KEY_ROUTE_MODE, null),
                AudioRouteMode.CLEAR_QUALITY
            ),
            preset = preset,
            theme = enumValueOrDefault(
                preferences.getString(KEY_THEME, null),
                ThemePreference.SYSTEM
            ),
            microphoneGain = preferences.getFloat(KEY_MIC_GAIN, preset.gain),
            outputVolume = preferences.getFloat(KEY_OUTPUT_VOLUME, 0.85f),
            soundVolume = preferences.getFloat(KEY_SOUND_VOLUME, 0.75f),
            noiseSuppression = preferences.getBoolean(KEY_NOISE, preset.noiseSuppression),
            echoCancellation = preferences.getBoolean(KEY_ECHO, preset.echoCancellation),
            voiceClarity = preferences.getBoolean(KEY_CLARITY, preset.voiceClarity),
            pushToTalk = preferences.getBoolean(KEY_PUSH_TO_TALK, false),
            autoResume = preferences.getBoolean(KEY_AUTO_RESUME, true),
            keepScreenOn = preferences.getBoolean(KEY_KEEP_SCREEN_ON, true),
            autoStopMinutes = preferences.getInt(KEY_AUTO_STOP, 0),
            selectedOutputId = preferences.getInt(KEY_OUTPUT_ID, -1),
            selectedOutputAddress = preferences.getString(KEY_OUTPUT_ADDRESS, null)
        )
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String?, default: T): T {
        return value?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: default
    }

    companion object {
        const val KEY_ROUTE_MODE = "route_mode"
        const val KEY_PRESET = "preset"
        const val KEY_THEME = "theme"
        const val KEY_MIC_GAIN = "microphone_gain"
        const val KEY_OUTPUT_VOLUME = "output_volume"
        const val KEY_SOUND_VOLUME = "sound_volume"
        const val KEY_NOISE = "noise_suppression"
        const val KEY_ECHO = "echo_cancellation"
        const val KEY_CLARITY = "voice_clarity"
        const val KEY_PUSH_TO_TALK = "push_to_talk"
        const val KEY_AUTO_RESUME = "auto_resume"
        const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        const val KEY_AUTO_STOP = "auto_stop_minutes"
        const val KEY_OUTPUT_ID = "selected_output_id"
        const val KEY_OUTPUT_ADDRESS = "selected_output_address"
    }
}
