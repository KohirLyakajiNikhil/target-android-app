package com.poojamic.app.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build

class AudioDeviceRepository(context: Context) {
    private val audioManager = context.getSystemService(AudioManager::class.java)

    fun outputDevices(): List<OutputDevice> {
        return audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .map(::toOutputDevice)
            .sortedWith(compareBy<OutputDevice> { !it.isExternal }.thenBy { it.name.lowercase() })
    }

    fun defaultOutput(devices: List<OutputDevice> = outputDevices()): OutputDevice? {
        return devices.minByOrNull { device ->
            when (device.type) {
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> 0
                AudioDeviceInfo.TYPE_BLE_HEADSET -> 1
                AudioDeviceInfo.TYPE_BLE_SPEAKER -> 2
                AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> 3
                AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> 4
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> 5
                AudioDeviceInfo.TYPE_LINE_ANALOG, AudioDeviceInfo.TYPE_LINE_DIGITAL -> 6
                else -> 20
            }
        }
    }

    fun resolveOutput(config: StreamConfig): AudioDeviceInfo? {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val byAddress = config.outputAddress
            ?.takeIf { it.isNotBlank() }
            ?.let { address -> devices.firstOrNull { addressOf(it).equals(address, true) } }
        return byAddress ?: devices.firstOrNull { it.id == config.outputId }
    }

    fun resolveOutput(device: OutputDevice?): AudioDeviceInfo? {
        device ?: return null
        return audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.id == device.id }
    }

    fun communicationDeviceFor(output: AudioDeviceInfo): AudioDeviceInfo? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return null
        val devices = audioManager.availableCommunicationDevices.filter {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
        }
        val address = addressOf(output)
        return devices.firstOrNull { candidate ->
            output.type == candidate.type && output.id == candidate.id
        } ?: devices.firstOrNull { candidate ->
            !address.isNullOrBlank() && addressOf(candidate).equals(address, true)
        } ?: devices.firstOrNull().takeIf { address.isNullOrBlank() }
    }

    fun phoneMicrophone(): AudioDeviceInfo? {
        return audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
            .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_MIC }
    }

    fun displayName(device: AudioDeviceInfo): String {
        return device.productName?.toString()?.takeIf { it.isNotBlank() }
            ?: toOutputDevice(device).typeLabel.substringBefore(" •")
    }

    fun addressOf(device: AudioDeviceInfo): String? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            device.address.takeIf { it.isNotBlank() && it != "0" }
        } else {
            null
        }
    }

    private fun toOutputDevice(device: AudioDeviceInfo): OutputDevice {
        val kind = when (device.type) {
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_BLE_HEADSET,
            AudioDeviceInfo.TYPE_BLE_SPEAKER,
            AudioDeviceInfo.TYPE_BLE_BROADCAST -> OutputKind.BLUETOOTH

            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_LINE_ANALOG,
            AudioDeviceInfo.TYPE_LINE_DIGITAL,
            AudioDeviceInfo.TYPE_AUX_LINE -> OutputKind.WIRED

            AudioDeviceInfo.TYPE_USB_ACCESSORY,
            AudioDeviceInfo.TYPE_USB_DEVICE,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_DOCK,
            AudioDeviceInfo.TYPE_DOCK_ANALOG -> OutputKind.USB

            AudioDeviceInfo.TYPE_BUILTIN_EARPIECE,
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER,
            AudioDeviceInfo.TYPE_BUILTIN_SPEAKER_SAFE -> OutputKind.PHONE

            else -> OutputKind.OTHER
        }
        return OutputDevice(
            id = device.id,
            name = displayNameWithoutRecursion(device, kind),
            type = device.type,
            address = addressOf(device),
            kind = kind
        )
    }

    private fun displayNameWithoutRecursion(device: AudioDeviceInfo, kind: OutputKind): String {
        return device.productName?.toString()?.takeIf { it.isNotBlank() } ?: when (kind) {
            OutputKind.BLUETOOTH -> "Bluetooth speaker"
            OutputKind.WIRED -> "Wired speaker"
            OutputKind.USB -> "USB speaker"
            OutputKind.PHONE -> "Phone speaker"
            OutputKind.OTHER -> "Audio output"
        }
    }
}
