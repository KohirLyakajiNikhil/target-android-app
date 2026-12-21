package com.poojamic.app.ui

import android.app.Application
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.poojamic.app.audio.AudioDeviceRepository
import com.poojamic.app.audio.MicServiceState
import com.poojamic.app.audio.OutputDevice
import com.poojamic.app.audio.PoojaSound
import com.poojamic.app.audio.StreamConfig
import com.poojamic.app.audio.StreamingStatus
import com.poojamic.app.audio.toStreamConfig
import com.poojamic.app.data.AppPreferences
import com.poojamic.app.data.AppSettings
import com.poojamic.app.data.AudioRouteMode
import com.poojamic.app.data.PoojaPreset
import com.poojamic.app.data.ThemePreference
import com.poojamic.app.service.MicService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val preferences = AppPreferences(application)
    private val deviceRepository = AudioDeviceRepository(application)
    private val audioManager = application.getSystemService(AudioManager::class.java)
    private val _devices = MutableStateFlow(deviceRepository.outputDevices())

    val settings: StateFlow<AppSettings> = preferences.settings
    val devices: StateFlow<List<OutputDevice>> = _devices
    val micState: StateFlow<MicServiceState> = MicService.state
    val selectedOutput: StateFlow<OutputDevice?> = combine(_devices, settings) { outputs, current ->
        selectFrom(outputs, current)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        selectFrom(_devices.value, settings.value)
    )

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) = refreshDevices()
        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) = refreshDevices()
    }

    init {
        audioManager.registerAudioDeviceCallback(
            deviceCallback,
            Handler(Looper.getMainLooper())
        )
    }

    fun refreshDevices() {
        _devices.value = deviceRepository.outputDevices()
    }

    fun selectOutput(device: OutputDevice) {
        preferences.selectOutput(device.id, device.address)
        applyConfiguration()
    }

    fun startMicrophone(allowInternalSpeaker: Boolean = false) {
        MicService.start(app, currentConfig(allowInternalSpeaker))
    }

    fun stopMicrophone() {
        if (micState.value.status != StreamingStatus.STOPPED) {
            app.startService(MicService.createIntent(app, MicService.ACTION_STOP_MICROPHONE))
        }
    }

    fun playSound(sound: PoojaSound) {
        MicService.playSound(app, currentConfig(), sound)
    }

    fun stopAllSounds() {
        if (micState.value.activeSoundIds.isNotEmpty()) {
            app.startService(MicService.createIntent(app, MicService.ACTION_STOP_SOUND))
        }
    }

    fun applyPreset(preset: PoojaPreset) {
        preferences.update {
            putString(AppPreferences.KEY_PRESET, preset.name)
            putFloat(AppPreferences.KEY_MIC_GAIN, preset.gain)
            putBoolean(AppPreferences.KEY_NOISE, preset.noiseSuppression)
            putBoolean(AppPreferences.KEY_ECHO, preset.echoCancellation)
            putBoolean(AppPreferences.KEY_CLARITY, preset.voiceClarity)
        }
        applyConfiguration()
    }

    fun setRouteMode(mode: AudioRouteMode) {
        preferences.update { putString(AppPreferences.KEY_ROUTE_MODE, mode.name) }
        applyConfiguration()
    }

    fun setMicrophoneGain(value: Float, finished: Boolean = false) {
        preferences.update { putFloat(AppPreferences.KEY_MIC_GAIN, value.coerceIn(0f, 2f)) }
        if (finished) applyConfiguration()
    }

    fun setOutputVolume(value: Float, finished: Boolean = false) {
        preferences.update { putFloat(AppPreferences.KEY_OUTPUT_VOLUME, value.coerceIn(0f, 1f)) }
        if (finished) applyConfiguration()
    }

    fun setSoundVolume(value: Float, finished: Boolean = false) {
        preferences.update { putFloat(AppPreferences.KEY_SOUND_VOLUME, value.coerceIn(0f, 1f)) }
        if (finished) applyConfiguration()
    }

    fun setNoiseSuppression(enabled: Boolean) {
        preferences.update { putBoolean(AppPreferences.KEY_NOISE, enabled) }
        applyConfiguration()
    }

    fun setEchoCancellation(enabled: Boolean) {
        preferences.update { putBoolean(AppPreferences.KEY_ECHO, enabled) }
        applyConfiguration()
    }

    fun setVoiceClarity(enabled: Boolean) {
        preferences.update { putBoolean(AppPreferences.KEY_CLARITY, enabled) }
        applyConfiguration()
    }

    fun setPushToTalk(enabled: Boolean) {
        preferences.update { putBoolean(AppPreferences.KEY_PUSH_TO_TALK, enabled) }
    }

    fun setAutoResume(enabled: Boolean) {
        preferences.update { putBoolean(AppPreferences.KEY_AUTO_RESUME, enabled) }
        applyConfiguration()
    }

    fun setKeepScreenOn(enabled: Boolean) {
        preferences.update { putBoolean(AppPreferences.KEY_KEEP_SCREEN_ON, enabled) }
    }

    fun setAutoStop(minutes: Int) {
        preferences.update { putInt(AppPreferences.KEY_AUTO_STOP, minutes) }
        applyConfiguration()
    }

    fun setTheme(theme: ThemePreference) {
        preferences.update { putString(AppPreferences.KEY_THEME, theme.name) }
    }

    private fun applyConfiguration() {
        val state = micState.value
        if (state.isLive || state.isStarting ||
            state.status == StreamingStatus.WAITING_FOR_DEVICE || state.activeSoundIds.isNotEmpty()
        ) {
            app.startService(
                MicService.createIntent(app, MicService.ACTION_CONFIGURE, currentConfig())
            )
        }
    }

    private fun currentConfig(allowInternalSpeaker: Boolean = false): StreamConfig {
        val selected = selectedOutput.value
        return settings.value.copy(
            selectedOutputId = selected?.id ?: -1,
            selectedOutputAddress = selected?.address
        ).toStreamConfig(allowInternalSpeaker)
    }

    private fun selectFrom(outputs: List<OutputDevice>, current: AppSettings): OutputDevice? {
        return current.selectedOutputAddress?.let { address ->
            outputs.firstOrNull { it.address.equals(address, ignoreCase = true) }
        } ?: outputs.firstOrNull { it.id == current.selectedOutputId }
            ?: deviceRepository.defaultOutput(outputs)
    }

    override fun onCleared() {
        audioManager.unregisterAudioDeviceCallback(deviceCallback)
        super.onCleared()
    }
}
