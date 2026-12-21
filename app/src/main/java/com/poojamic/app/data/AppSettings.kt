package com.poojamic.app.data

enum class AudioRouteMode {
    CLEAR_QUALITY,
    LOW_LATENCY
}

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK
}

enum class PoojaPreset(
    val displayName: String,
    val description: String,
    val gain: Float,
    val noiseSuppression: Boolean,
    val echoCancellation: Boolean,
    val voiceClarity: Boolean
) {
    SPEECH("Pravachan", "Clear, present speech", 1.15f, true, true, true),
    AARTI("Aarti", "Balanced voice and bells", 1.0f, true, true, true),
    BHAJAN("Bhajan", "Natural singing with music", 0.95f, false, true, false),
    MANTRA("Mantra", "Warm, uncoloured chanting", 1.1f, false, true, false)
}

data class AppSettings(
    val routeMode: AudioRouteMode = AudioRouteMode.CLEAR_QUALITY,
    val preset: PoojaPreset = PoojaPreset.AARTI,
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val microphoneGain: Float = PoojaPreset.AARTI.gain,
    val outputVolume: Float = 0.85f,
    val soundVolume: Float = 0.75f,
    val noiseSuppression: Boolean = true,
    val echoCancellation: Boolean = true,
    val voiceClarity: Boolean = true,
    val pushToTalk: Boolean = false,
    val autoResume: Boolean = true,
    val keepScreenOn: Boolean = true,
    val autoStopMinutes: Int = 0,
    val selectedOutputId: Int = -1,
    val selectedOutputAddress: String? = null
)
