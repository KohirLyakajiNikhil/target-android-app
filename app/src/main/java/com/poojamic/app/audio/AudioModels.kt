package com.poojamic.app.audio

import android.media.AudioDeviceInfo
import com.poojamic.app.data.AppSettings
import com.poojamic.app.data.AudioRouteMode

enum class OutputKind {
    BLUETOOTH,
    WIRED,
    USB,
    PHONE,
    OTHER
}

data class OutputDevice(
    val id: Int,
    val name: String,
    val type: Int,
    val address: String?,
    val kind: OutputKind
) {
    val isExternal: Boolean
        get() = kind != OutputKind.PHONE

    val isBluetooth: Boolean
        get() = kind == OutputKind.BLUETOOTH

    val typeLabel: String
        get() = when (kind) {
            OutputKind.BLUETOOTH -> if (type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) {
                "Bluetooth • hands-free"
            } else {
                "Bluetooth • media"
            }
            OutputKind.WIRED -> "Wired • lowest delay"
            OutputKind.USB -> "USB audio • lowest delay"
            OutputKind.PHONE -> "This phone"
            OutputKind.OTHER -> "External audio"
        }
}

data class StreamConfig(
    val outputId: Int,
    val outputAddress: String?,
    val mode: AudioRouteMode,
    val microphoneGain: Float,
    val outputVolume: Float,
    val soundVolume: Float,
    val noiseSuppression: Boolean,
    val echoCancellation: Boolean,
    val voiceClarity: Boolean,
    val autoResume: Boolean,
    val autoStopMinutes: Int,
    val allowInternalSpeaker: Boolean = false
) {
    val routeSignature: String
        get() = "$outputId|$outputAddress|$mode|$noiseSuppression|$echoCancellation"
}

fun AppSettings.toStreamConfig(allowInternalSpeaker: Boolean = false) = StreamConfig(
    outputId = selectedOutputId,
    outputAddress = selectedOutputAddress,
    mode = routeMode,
    microphoneGain = microphoneGain,
    outputVolume = outputVolume,
    soundVolume = soundVolume,
    noiseSuppression = noiseSuppression,
    echoCancellation = echoCancellation,
    voiceClarity = voiceClarity,
    autoResume = autoResume,
    autoStopMinutes = autoStopMinutes,
    allowInternalSpeaker = allowInternalSpeaker
)

enum class StreamingStatus {
    STOPPED,
    STARTING,
    STREAMING,
    WAITING_FOR_DEVICE,
    ERROR
}

data class MicServiceState(
    val status: StreamingStatus = StreamingStatus.STOPPED,
    val statusMessage: String = "Ready for your pooja",
    val level: Float = 0f,
    val outputName: String = "",
    val inputName: String = "Phone microphone",
    val mode: AudioRouteMode = AudioRouteMode.CLEAR_QUALITY,
    val elapsedSeconds: Long = 0L,
    val remainingSeconds: Long? = null,
    val activeSoundIds: Set<String> = emptySet()
) {
    val isLive: Boolean
        get() = status == StreamingStatus.STREAMING

    val isStarting: Boolean
        get() = status == StreamingStatus.STARTING
}
