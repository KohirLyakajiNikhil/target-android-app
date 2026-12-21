package com.poojamic.app.service

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.poojamic.app.MainActivity
import com.poojamic.app.R
import com.poojamic.app.audio.AudioDeviceRepository
import com.poojamic.app.audio.MicServiceState
import com.poojamic.app.audio.OutputDevice
import com.poojamic.app.audio.PoojaSound
import com.poojamic.app.audio.PoojaSoundPlayer
import com.poojamic.app.audio.StreamConfig
import com.poojamic.app.audio.StreamingStatus
import com.poojamic.app.audio.VoiceProcessor
import com.poojamic.app.data.AudioRouteMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicInteger

class MicService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val audioManager by lazy { getSystemService(AudioManager::class.java) }
    private val deviceRepository by lazy { AudioDeviceRepository(this) }
    private val wakeLock by lazy {
        getSystemService(PowerManager::class.java).newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "PoojaMic::LiveMicrophone"
        )
    }
    private val soundPlayer by lazy {
        PoojaSoundPlayer(this, handler) {
            syncSoundState()
            updateNotification()
            finishIfIdle()
        }
    }

    @Volatile private var running = false
    @Volatile private var generation = 0
    @Volatile private var activeConfig: StreamConfig? = null
    @Volatile private var audioRecord: AudioRecord? = null
    @Volatile private var audioTrack: AudioTrack? = null
    @Volatile private var activeAudioDevice: AudioDeviceInfo? = null

    private var audioThread: Thread? = null
    private var activeOutput: OutputDevice? = null
    private var waitingConfig: StreamConfig? = null
    private var communicationRouteActive = false
    private var sessionStartedAt = 0L
    private var foregroundWithMicrophone = false
    private val nextStartId = AtomicInteger(0)

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            handleDeviceChange()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            handleDeviceChange()
        }
    }

    private val timerRunnable = object : Runnable {
        override fun run() {
            if (!_state.value.isLive) return
            val elapsed = ((SystemClock.elapsedRealtime() - sessionStartedAt) / 1_000)
                .coerceAtLeast(0L)
            val minutes = activeConfig?.autoStopMinutes ?: 0
            val remaining = if (minutes > 0) minutes * 60L - elapsed else null
            if (remaining != null && remaining <= 0L) {
                stopMicrophone("Pooja timer complete")
                return
            }
            updateState {
                it.copy(elapsedSeconds = elapsed, remainingSeconds = remaining)
            }
            handler.postDelayed(this, 1_000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        audioManager.registerAudioDeviceCallback(deviceCallback, handler)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        nextStartId.set(startId)
        when (intent?.action) {
            ACTION_START -> readConfig(intent)?.let { config ->
                ensureForeground(microphone = true)
                startMicrophone(config)
            }

            ACTION_CONFIGURE -> readConfig(intent)?.let(::configure)

            ACTION_STOP_MICROPHONE -> stopMicrophone("Microphone off")

            ACTION_STOP_ALL -> {
                waitingConfig = null
                stopAudioSession()
                soundPlayer.stopAll()
                activeConfig = null
                activeAudioDevice = null
                updateState { MicServiceState(statusMessage = "Ready for your pooja") }
                ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
                stopSelf()
            }

            ACTION_PLAY_SOUND -> {
                val config = readConfig(intent) ?: activeConfig
                val sound = PoojaSound.fromId(intent.getStringExtra(EXTRA_SOUND_ID))
                if (config != null && sound != null) {
                    ensureForeground(microphone = isMicOngoing())
                    toggleSound(sound, config)
                }
            }

            ACTION_STOP_SOUND -> {
                val sound = PoojaSound.fromId(intent.getStringExtra(EXTRA_SOUND_ID))
                if (sound != null) soundPlayer.stop(sound) else soundPlayer.stopAll()
            }
        }
        return START_NOT_STICKY
    }

    private fun startMicrophone(requestedConfig: StreamConfig) {
        stopAudioSession()
        waitingConfig = null

        var config = requestedConfig
        var output = deviceRepository.resolveOutput(config)
        if (output == null && config.outputId < 0) {
            val default = deviceRepository.defaultOutput()
            output = deviceRepository.resolveOutput(default)
            if (default != null) {
                config = config.copy(outputId = default.id, outputAddress = default.address)
            }
        }
        if (output == null) {
            showStartError("The selected speaker is not available. Connect it and try again.")
            return
        }
        val descriptor = deviceRepository.outputDevices().firstOrNull { it.id == output.id }
        if (descriptor?.isExternal == false && !config.allowInternalSpeaker) {
            showStartError("Phone-speaker monitoring needs confirmation to prevent feedback.")
            return
        }

        activeConfig = config
        activeOutput = descriptor
        activeAudioDevice = output
        val id = ++generation
        updateState {
            it.copy(
                status = StreamingStatus.STARTING,
                statusMessage = if (config.mode == AudioRouteMode.LOW_LATENCY) {
                    "Opening low-delay voice route…"
                } else {
                    "Starting clear-quality audio…"
                },
                level = 0f,
                outputName = descriptor?.name ?: deviceRepository.displayName(output),
                inputName = "Phone microphone",
                mode = config.mode,
                elapsedSeconds = 0L,
                remainingSeconds = config.autoStopMinutes.takeIf { minutes -> minutes > 0 }
                    ?.let { minutes -> minutes * 60L }
            )
        }
        // Mark STARTING before route changes can stop existing sounds and trigger idle cleanup.
        soundPlayer.updateRoute(output, config.mode, config.soundVolume)
        updateNotification()
        acquireWakeLock()

        audioThread = Thread({
            runAudioLoop(id, config, output, descriptor)
        }, "PoojaMic-Audio").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    @SuppressLint("MissingPermission")
    private fun runAudioLoop(
        id: Int,
        config: StreamConfig,
        output: AudioDeviceInfo,
        descriptor: OutputDevice?
    ) {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        var record: AudioRecord? = null
        var track: AudioTrack? = null
        var noiseSuppressor: NoiseSuppressor? = null
        var echoCanceler: AcousticEchoCanceler? = null
        val processor = VoiceProcessor()

        try {
            prepareAudioRoute(config.mode, output, descriptor)
            val isBluetooth = descriptor?.isBluetooth == true
            val bluetoothVoice = config.mode == AudioRouteMode.LOW_LATENCY && isBluetooth
            val sampleRate = if (bluetoothVoice) 16_000 else preferredSampleRate()
            val recordMin = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val trackMin = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            check(recordMin > 0 && trackMin > 0) { "This audio route is not supported by your phone" }

            val readFrames = (recordMin / 2).coerceIn(240, 1_920)
            val recordBuffer = maxOf(recordMin * 2, readFrames * 4)
            val trackBuffer = maxOf(trackMin, readFrames * 4)
            val useCommunicationSource = config.mode == AudioRouteMode.LOW_LATENCY && !isBluetooth
            val source = if (useCommunicationSource) {
                MediaRecorder.AudioSource.VOICE_COMMUNICATION
            } else {
                MediaRecorder.AudioSource.VOICE_RECOGNITION
            }
            val newRecord = AudioRecord.Builder()
                .setAudioSource(source)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                        .build()
                )
                .setBufferSizeInBytes(recordBuffer)
                .build()
            check(newRecord.state == AudioRecord.STATE_INITIALIZED) { "Microphone could not be opened" }
            val phoneMicrophone = deviceRepository.phoneMicrophone()
            phoneMicrophone?.let(newRecord::setPreferredDevice)
            record = newRecord
            audioRecord = newRecord

            if (config.noiseSuppression && NoiseSuppressor.isAvailable()) {
                noiseSuppressor = NoiseSuppressor.create(newRecord.audioSessionId)?.apply {
                    runCatching { setEnabled(true) }
                }
            }
            if (config.echoCancellation && AcousticEchoCanceler.isAvailable()) {
                echoCanceler = AcousticEchoCanceler.create(newRecord.audioSessionId)?.apply {
                    runCatching { setEnabled(true) }
                }
            }

            val usage = if (config.mode == AudioRouteMode.LOW_LATENCY) {
                AudioAttributes.USAGE_VOICE_COMMUNICATION
            } else {
                AudioAttributes.USAGE_MEDIA
            }
            val newTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(trackBuffer)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                .build()
            check(newTrack.state == AudioTrack.STATE_INITIALIZED) { "Speaker could not be opened" }
            newTrack.setPreferredDevice(output)
            newTrack.setVolume(config.outputVolume.coerceIn(0f, 1f))
            track = newTrack
            audioTrack = newTrack

            running = true
            newTrack.play()
            newRecord.startRecording()
            check(newRecord.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                "Microphone permission or access was denied"
            }
            check(newTrack.playState == AudioTrack.PLAYSTATE_PLAYING) { "Speaker playback did not start" }
            if (generation != id) return

            sessionStartedAt = SystemClock.elapsedRealtime()
            val routedInput = newRecord.routedDevice
            if (phoneMicrophone != null &&
                (routedInput?.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    routedInput?.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
            ) {
                throw AudioRouteException(
                    "Android selected the Bluetooth microphone instead of the phone mic. " +
                        "Use Clear quality with this speaker."
                )
            }
            val actualInput = routedInput?.productName?.toString()
                ?.takeIf { it.isNotBlank() } ?: "Phone microphone"
            val actualOutput = newTrack.routedDevice?.productName?.toString()
                ?.takeIf { it.isNotBlank() } ?: descriptor?.name ?: deviceRepository.displayName(output)
            handler.post {
                if (generation == id) {
                    updateState {
                        it.copy(
                            status = StreamingStatus.STREAMING,
                            statusMessage = "Live • speak or chant into your phone",
                            inputName = actualInput,
                            outputName = actualOutput
                        )
                    }
                    scheduleTimer()
                    updateNotification()
                }
            }

            val samples = ShortArray(readFrames)
            var lastLevelUpdate = 0L
            while (running && generation == id) {
                val count = newRecord.read(samples, 0, samples.size, AudioRecord.READ_BLOCKING)
                if (count < 0) throw AudioRouteException("Microphone stream was interrupted ($count)")
                if (count == 0) continue
                val latest = activeConfig ?: config
                val level = processor.process(samples, count, latest.microphoneGain, latest.voiceClarity)
                val written = newTrack.write(samples, 0, count, AudioTrack.WRITE_BLOCKING)
                if (written < 0) throw AudioRouteException("Speaker stream was interrupted ($written)")

                val now = SystemClock.uptimeMillis()
                if (now - lastLevelUpdate >= 50L && generation == id) {
                    lastLevelUpdate = now
                    updateState { it.copy(level = level) }
                }
            }
        } catch (error: Throwable) {
            if (generation == id && running) {
                running = false
                val message = friendlyMessage(error)
                handler.post {
                    if (generation == id) {
                        stopTimer()
                        releaseWakeLock()
                        updateState {
                            it.copy(
                                status = StreamingStatus.ERROR,
                                statusMessage = message,
                                level = 0f,
                                elapsedSeconds = 0L,
                                remainingSeconds = null
                            )
                        }
                        updateNotification()
                    }
                }
            }
        } finally {
            noiseSuppressor?.let { runCatching { it.release() } }
            echoCanceler?.let { runCatching { it.release() } }
            record?.let {
                runCatching { if (it.recordingState == AudioRecord.RECORDSTATE_RECORDING) it.stop() }
                runCatching { it.release() }
            }
            track?.let {
                runCatching { it.pause() }
                runCatching { it.flush() }
                runCatching { it.stop() }
                runCatching { it.release() }
            }
            if (generation == id) {
                audioRecord = null
                audioTrack = null
                running = false
                resetAudioRoute()
                handler.post {
                    if (generation == id) {
                        stopTimer()
                        releaseWakeLock()
                        if (_state.value.status == StreamingStatus.STARTING ||
                            _state.value.status == StreamingStatus.STREAMING
                        ) {
                            updateState {
                                it.copy(
                                    status = StreamingStatus.STOPPED,
                                    statusMessage = "Microphone off",
                                    level = 0f
                                )
                            }
                        }
                        finishIfIdle()
                    }
                }
            }
        }
    }

    private fun configure(requestedConfig: StreamConfig) {
        val oldConfig = activeConfig
        val config = if (oldConfig?.allowInternalSpeaker == true &&
            oldConfig.outputId == requestedConfig.outputId
        ) {
            requestedConfig.copy(allowInternalSpeaker = true)
        } else {
            requestedConfig
        }

        if (_state.value.status == StreamingStatus.WAITING_FOR_DEVICE) {
            waitingConfig = config
            activeConfig = config
            if (deviceRepository.resolveOutput(config) != null && config.autoResume) {
                startMicrophone(config)
            }
            return
        }

        if (isMicOngoing()) {
            if (oldConfig?.routeSignature != config.routeSignature) {
                startMicrophone(config)
            } else {
                activeConfig = config
                audioTrack?.setVolume(config.outputVolume.coerceIn(0f, 1f))
                activeAudioDevice?.let { soundPlayer.updateRoute(it, config.mode, config.soundVolume) }
                scheduleTimer()
                updateState { it.copy(mode = config.mode) }
            }
        } else {
            activeConfig = config
            val output = deviceRepository.resolveOutput(config)
                ?: deviceRepository.resolveOutput(deviceRepository.defaultOutput())
            if (output != null) soundPlayer.updateRoute(output, config.mode, config.soundVolume)
        }
    }

    private fun toggleSound(sound: PoojaSound, requestedConfig: StreamConfig) {
        try {
            val config = if (isMicOngoing()) activeConfig ?: requestedConfig else requestedConfig
            val output = activeAudioDevice ?: deviceRepository.resolveOutput(config)
                ?: deviceRepository.resolveOutput(deviceRepository.defaultOutput())
            if (output == null) {
                updateState { it.copy(statusMessage = "Connect a speaker to play pooja sounds") }
                return
            }
            if (!isMicOngoing()) {
                activeConfig = config
                activeAudioDevice = output
                updateState {
                    it.copy(
                        outputName = deviceRepository.displayName(output),
                        mode = config.mode,
                        statusMessage = "Playing ${sound.title}"
                    )
                }
            }
            // Set state updater for PoojaSoundPlayer to report errors
            soundPlayer.setStateUpdater(::updateState)
            soundPlayer.toggle(sound, output, config.mode, config.soundVolume)
        } catch (error: Throwable) {
            updateState { it.copy(statusMessage = "Could not play ${sound.title}: ${error.message}") }
        }
    }

    private fun handleDeviceChange() {
        val config = activeConfig ?: return
        if (_state.value.status == StreamingStatus.WAITING_FOR_DEVICE) {
            if (config.autoResume && deviceRepository.resolveOutput(config) != null) {
                startMicrophone(waitingConfig ?: config)
            }
            return
        }
        if (!isMicOngoing() || activeOutput?.isExternal != true) return
        if (deviceRepository.resolveOutput(config) == null) {
            if (config.autoResume) {
                waitingConfig = config
                stopAudioSession()
                updateState {
                    it.copy(
                        status = StreamingStatus.WAITING_FOR_DEVICE,
                        statusMessage = "Speaker disconnected • waiting to resume safely",
                        level = 0f,
                        remainingSeconds = null
                    )
                }
                updateNotification()
            } else {
                stopMicrophone("Speaker disconnected • microphone stopped")
            }
        }
    }

    private fun stopMicrophone(message: String) {
        waitingConfig = null
        stopAudioSession()
        updateState {
            it.copy(
                status = StreamingStatus.STOPPED,
                statusMessage = message,
                level = 0f,
                elapsedSeconds = 0L,
                remainingSeconds = null
            )
        }
        updateNotification()
        finishIfIdle()
    }

    private fun stopAudioSession() {
        ++generation
        running = false
        stopTimer()
        runCatching { audioRecord?.stop() }
        audioTrack?.let { track ->
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
        }
        audioThread?.let { thread ->
            if (thread != Thread.currentThread()) {
                runCatching { thread.join(700) }
            }
        }
        audioThread = null
        audioRecord = null
        audioTrack = null
        running = false
        resetAudioRoute()
        releaseWakeLock()
    }

    private fun prepareAudioRoute(mode: AudioRouteMode, output: AudioDeviceInfo, descriptor: OutputDevice?) {
        resetAudioRoute()
        if (mode != AudioRouteMode.LOW_LATENCY) {
            audioManager.mode = AudioManager.MODE_NORMAL
            return
        }
        audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val communicationDevice = if (descriptor?.isBluetooth == true) {
                deviceRepository.communicationDeviceFor(output)
                    ?: throw AudioRouteException(
                        "Low-delay Bluetooth needs a speaker with hands-free (HFP) support. " +
                            "Use Clear quality or a wired speaker."
                    )
            } else {
                audioManager.availableCommunicationDevices.firstOrNull { it.id == output.id }
            }
            if (communicationDevice != null && !audioManager.setCommunicationDevice(communicationDevice)) {
                throw AudioRouteException("Android could not select the low-delay audio route")
            }
            communicationRouteActive = communicationDevice != null
            if (communicationRouteActive) SystemClock.sleep(350)
        } else if (descriptor?.isBluetooth == true) {
            @Suppress("DEPRECATION")
            audioManager.startBluetoothSco()
            @Suppress("DEPRECATION")
            audioManager.isBluetoothScoOn = true
            communicationRouteActive = true
            SystemClock.sleep(500)
        }
    }

    private fun resetAudioRoute() {
        if (communicationRouteActive) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { audioManager.clearCommunicationDevice() }
            } else {
                @Suppress("DEPRECATION")
                runCatching { audioManager.isBluetoothScoOn = false }
                @Suppress("DEPRECATION")
                runCatching { audioManager.stopBluetoothSco() }
            }
            communicationRouteActive = false
        }
        runCatching { audioManager.mode = AudioManager.MODE_NORMAL }
    }

    private fun preferredSampleRate(): Int {
        val nativeRate = audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
        return listOf(nativeRate, 48_000, 44_100).filterNotNull().distinct().firstOrNull { rate ->
            AudioRecord.getMinBufferSize(
                rate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ) > 0 && AudioTrack.getMinBufferSize(
                rate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ) > 0
        } ?: 48_000
    }

    private fun scheduleTimer() {
        handler.removeCallbacks(timerRunnable)
        if (_state.value.isLive) handler.post(timerRunnable)
    }

    private fun stopTimer() {
        handler.removeCallbacks(timerRunnable)
    }

    private fun acquireWakeLock() {
        if (!wakeLock.isHeld) wakeLock.acquire(4 * 60 * 60 * 1_000L)
    }

    private fun releaseWakeLock() {
        if (wakeLock.isHeld) wakeLock.release()
    }

    private fun isMicOngoing(): Boolean {
        return _state.value.status == StreamingStatus.STARTING || _state.value.isLive
    }

    private fun syncSoundState() {
        val ids = soundPlayer.activeIds
        updateState { state ->
            state.copy(
                activeSoundIds = ids,
                statusMessage = when {
                    state.isLive || state.isStarting -> state.statusMessage
                    ids.isNotEmpty() -> "Playing pooja sounds"
                    else -> state.statusMessage
                }
            )
        }
    }

    private fun finishIfIdle() {
        if (!isMicOngoing() &&
            _state.value.status != StreamingStatus.WAITING_FOR_DEVICE &&
            soundPlayer.activeIds.isEmpty()
        ) {
            foregroundWithMicrophone = false
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf(nextStartId.get())
        }
    }

    private fun ensureForeground(microphone: Boolean) {
        foregroundWithMicrophone = microphone
        val type = when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.Q -> 0
            microphone && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            }
            else -> ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, createNotification(), type)
    }

    private fun updateNotification() {
        if (!foregroundWithMicrophone && !isMicOngoing() && soundPlayer.activeIds.isEmpty() &&
            _state.value.status != StreamingStatus.WAITING_FOR_DEVICE
        ) return
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, createNotification())
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pooja Mic",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Live microphone and pooja sound controls"
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            createIntent(this, ACTION_STOP_ALL),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val text = when {
            _state.value.status == StreamingStatus.WAITING_FOR_DEVICE -> "Waiting for the speaker to reconnect"
            isMicOngoing() -> "Live to ${_state.value.outputName}"
            soundPlayer.activeIds.isNotEmpty() -> "Playing pooja sounds"
            else -> _state.value.statusMessage
        }
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_mic)
            .setContentTitle("Pooja Mic")
            .setContentText(text)
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, "Stop", stopIntent)
            .build()
    }

    private fun showStartError(message: String) {
        running = false
        releaseWakeLock()
        updateState {
            it.copy(
                status = StreamingStatus.ERROR,
                statusMessage = message,
                level = 0f,
                elapsedSeconds = 0L,
                remainingSeconds = null
            )
        }
        updateNotification()
        finishIfIdle()
    }

    private fun friendlyMessage(error: Throwable): String {
        return when (error) {
            is AudioRouteException -> error.message ?: "Audio routing failed"
            is SecurityException -> "Microphone or nearby-device permission is required"
            else -> error.message?.takeIf { it.isNotBlank() }
                ?: "Audio could not start on this device"
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        ++generation
        running = false
        stopTimer()
        runCatching { audioRecord?.stop() }
        runCatching { audioTrack?.stop() }
        runCatching { audioManager.unregisterAudioDeviceCallback(deviceCallback) }
        soundPlayer.release()
        resetAudioRoute()
        releaseWakeLock()
        super.onDestroy()
    }

    private class AudioRouteException(message: String) : Exception(message)

    companion object {
        private const val CHANNEL_ID = "pooja_mic_live"
        private const val NOTIFICATION_ID = 41

        const val ACTION_START = "com.poojamic.app.action.START"
        const val ACTION_CONFIGURE = "com.poojamic.app.action.CONFIGURE"
        const val ACTION_STOP_MICROPHONE = "com.poojamic.app.action.STOP_MICROPHONE"
        const val ACTION_STOP_ALL = "com.poojamic.app.action.STOP_ALL"
        const val ACTION_PLAY_SOUND = "com.poojamic.app.action.PLAY_SOUND"
        const val ACTION_STOP_SOUND = "com.poojamic.app.action.STOP_SOUND"
        const val EXTRA_SOUND_ID = "sound_id"

        private const val EXTRA_OUTPUT_ID = "output_id"
        private const val EXTRA_OUTPUT_ADDRESS = "output_address"
        private const val EXTRA_MODE = "route_mode"
        private const val EXTRA_MIC_GAIN = "mic_gain"
        private const val EXTRA_OUTPUT_VOLUME = "output_volume"
        private const val EXTRA_SOUND_VOLUME = "sound_volume"
        private const val EXTRA_NOISE = "noise"
        private const val EXTRA_ECHO = "echo"
        private const val EXTRA_CLARITY = "clarity"
        private const val EXTRA_AUTO_RESUME = "auto_resume"
        private const val EXTRA_AUTO_STOP = "auto_stop"
        private const val EXTRA_ALLOW_INTERNAL = "allow_internal"

        private val _state = MutableStateFlow(MicServiceState())
        val state: StateFlow<MicServiceState> = _state.asStateFlow()

        private fun updateState(transform: (MicServiceState) -> MicServiceState) {
            _state.value = transform(_state.value)
        }

        fun createIntent(context: Context, action: String, config: StreamConfig? = null): Intent {
            return Intent(context, MicService::class.java).apply {
                this.action = action
                config?.let {
                    putExtra(EXTRA_OUTPUT_ID, it.outputId)
                    putExtra(EXTRA_OUTPUT_ADDRESS, it.outputAddress)
                    putExtra(EXTRA_MODE, it.mode.name)
                    putExtra(EXTRA_MIC_GAIN, it.microphoneGain)
                    putExtra(EXTRA_OUTPUT_VOLUME, it.outputVolume)
                    putExtra(EXTRA_SOUND_VOLUME, it.soundVolume)
                    putExtra(EXTRA_NOISE, it.noiseSuppression)
                    putExtra(EXTRA_ECHO, it.echoCancellation)
                    putExtra(EXTRA_CLARITY, it.voiceClarity)
                    putExtra(EXTRA_AUTO_RESUME, it.autoResume)
                    putExtra(EXTRA_AUTO_STOP, it.autoStopMinutes)
                    putExtra(EXTRA_ALLOW_INTERNAL, it.allowInternalSpeaker)
                }
            }
        }

        fun start(context: Context, config: StreamConfig) {
            ContextCompat.startForegroundService(context, createIntent(context, ACTION_START, config))
        }

        fun playSound(context: Context, config: StreamConfig, sound: PoojaSound) {
            val intent = createIntent(context, ACTION_PLAY_SOUND, config)
                .putExtra(EXTRA_SOUND_ID, sound.id)
            ContextCompat.startForegroundService(context, intent)
        }

        private fun readConfig(intent: Intent): StreamConfig? {
            if (!intent.hasExtra(EXTRA_MODE)) return null
            val mode = runCatching {
                AudioRouteMode.valueOf(intent.getStringExtra(EXTRA_MODE) ?: "")
            }.getOrDefault(AudioRouteMode.CLEAR_QUALITY)
            return StreamConfig(
                outputId = intent.getIntExtra(EXTRA_OUTPUT_ID, -1),
                outputAddress = intent.getStringExtra(EXTRA_OUTPUT_ADDRESS),
                mode = mode,
                microphoneGain = intent.getFloatExtra(EXTRA_MIC_GAIN, 1f),
                outputVolume = intent.getFloatExtra(EXTRA_OUTPUT_VOLUME, 0.85f),
                soundVolume = intent.getFloatExtra(EXTRA_SOUND_VOLUME, 0.75f),
                noiseSuppression = intent.getBooleanExtra(EXTRA_NOISE, true),
                echoCancellation = intent.getBooleanExtra(EXTRA_ECHO, true),
                voiceClarity = intent.getBooleanExtra(EXTRA_CLARITY, true),
                autoResume = intent.getBooleanExtra(EXTRA_AUTO_RESUME, true),
                autoStopMinutes = intent.getIntExtra(EXTRA_AUTO_STOP, 0),
                allowInternalSpeaker = intent.getBooleanExtra(EXTRA_ALLOW_INTERNAL, false)
            )
        }
    }
}
