package com.poojamic.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Handler
import android.util.Log
import com.poojamic.app.data.AudioRouteMode
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.locks.ReentrantLock

class PoojaSoundPlayer(
    private val context: Context,
    private val handler: Handler,
    private val onChanged: () -> Unit
) {
    private data class ActiveSound(
        val track: AudioTrack,
        val completion: Runnable,
        val isLooping: Boolean
    )

    private val activeSounds = mutableMapOf<PoojaSound, ActiveSound>()
    private val lastToggleTime = ConcurrentHashMap<PoojaSound, Long>()
    private val toggleDebounceMs = 300L
    private var routeMode: AudioRouteMode? = null
    private var volume: Float = 0.75f
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val targetSampleRate: Int
    private val targetChannelMask: Int
    private val executor = Executors.newSingleThreadExecutor()
    private val toggleLock = ReentrantLock()

    init {
        val nativeRate = audioManager.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
        // Use 44100Hz for clean 2x upsampling from 22050Hz
        targetSampleRate = listOf(nativeRate, 44100, 48000, 22050, 16000)
            .filterNotNull()
            .distinct()
            .firstOrNull { rate ->
                AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT) > 0
            } ?: 44100
        targetChannelMask = AudioFormat.CHANNEL_OUT_MONO
        Log.d("PoojaSoundPlayer", "Initialized with targetSampleRate=$targetSampleRate")
    }

    val activeIds: Set<String>
        get() = activeSounds.keys.mapTo(mutableSetOf()) { it.id }

    fun toggle(sound: PoojaSound, output: AudioDeviceInfo, mode: AudioRouteMode, level: Float) {
        // Use lock to prevent race conditions from double-clicks on same thread
        toggleLock.lock()
        try {
            val now = System.currentTimeMillis()
            val lastTime = lastToggleTime[sound] ?: 0
            if (now - lastTime < toggleDebounceMs) {
                Log.d("PoojaSoundPlayer", "Ignoring rapid toggle for ${sound.id} (${now - lastTime}ms ago)")
                if (activeSounds.containsKey(sound)) {
                    stop(sound)
                }
                return
            }
            lastToggleTime[sound] = now
            
            Log.d("PoojaSoundPlayer", "toggle: sound=${sound.id}, mode=$mode, level=$level, output=${output.id}")
            if (activeSounds.containsKey(sound)) {
                stop(sound)
            } else {
                play(sound, output, mode, level)
            }
        } finally {
            toggleLock.unlock()
        }
    }

    fun updateRoute(output: AudioDeviceInfo, mode: AudioRouteMode, level: Float) {
        Log.d("PoojaSoundPlayer", "updateRoute: mode=$mode, level=$level, output=${output.id}")
        volume = level.coerceIn(0f, 1f)
        if (routeMode != null && routeMode != mode) {
            stopAll()
            routeMode = mode
            return
        }
        routeMode = mode
        activeSounds.values.forEach { active ->
            active.track.setPreferredDevice(output)
            active.track.setVolume(volume)
        }
    }

    fun setVolume(level: Float) {
        volume = level.coerceIn(0f, 1f)
        activeSounds.values.forEach { it.track.setVolume(volume) }
    }

    fun stop(sound: PoojaSound) {
        activeSounds.remove(sound)?.let { active ->
            handler.removeCallbacks(active.completion)
            if (active.isLooping) {
                active.track.setLoopPoints(0, 0, 0)
            }
            runCatching { active.track.pause() }
            runCatching { active.track.stop() }
            runCatching { active.track.release() }
        }
        lastToggleTime.remove(sound)
        onChanged()
    }

    fun stopAll() {
        activeSounds.keys.toList().forEach(::stop)
        lastToggleTime.clear()
    }

    fun release() {
        stopAll()
        executor.shutdown()
    }

    private fun isExecutorActive(): Boolean = !executor.isShutdown && !executor.isTerminated

    private fun play(sound: PoojaSound, output: AudioDeviceInfo, mode: AudioRouteMode, level: Float) {
        Log.d("PoojaSoundPlayer", "toggle: sound=${sound.id}, mode=$mode, level=$level, output=${output.id}")
        stopAllIfModeChanged(mode)
        volume = level.coerceIn(0f, 1f)

        if (!isExecutorActive()) {
            Log.e("PoojaSoundPlayer", "Executor is shut down, cannot play sound")
            handler.post {
                updateState { it.copy(statusMessage = "Audio system not ready") }
            }
            return
        }

        executor.execute {
            try {
                val pcm = PcmWav.read(context.resources.openRawResource(sound.resourceId))
                Log.d("PoojaSoundPlayer", "Original PCM: sampleRate=${pcm.sampleRate}, channels=${pcm.channels}, frameCount=${pcm.frameCount}, dataSize=${pcm.data.size}")

                // If already at target rate and mono, use as-is; otherwise resample
                val resampledPcm = if (pcm.sampleRate == targetSampleRate && pcm.channels == 1) {
                    pcm
                } else {
                    resamplePcm(pcm, targetSampleRate)
                }

                if (resampledPcm == null) {
                    throw IllegalStateException("Failed to resample audio")
                }

                val usage = if (mode == AudioRouteMode.LOW_LATENCY) {
                    AudioAttributes.USAGE_VOICE_COMMUNICATION
                } else {
                    AudioAttributes.USAGE_MEDIA
                }
                val attributes = AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(targetSampleRate)
                    .setChannelMask(targetChannelMask)
                    .build()

                // Use MODE_STATIC for short sounds, MODE_STREAM for long/looping
                val isLongSound = resampledPcm.data.size > 200_000
                val useStaticMode = sound.looping || !isLongSound
                val frameSize = resampledPcm.channels * 2

                val track = if (useStaticMode) {
                    val minBufferSize = AudioTrack.getMinBufferSize(targetSampleRate, targetChannelMask, AudioFormat.ENCODING_PCM_16BIT)
                    val dataSizeFrameAligned = (resampledPcm.data.size / frameSize) * frameSize
                    val bufferSize = maxOf(minBufferSize, dataSizeFrameAligned)
                    
                    val track = AudioTrack(
                        attributes, format, bufferSize,
                        AudioTrack.MODE_STATIC,
                        AudioManager.AUDIO_SESSION_ID_GENERATE
                    )
                    if (track.state != AudioTrack.STATE_INITIALIZED) {
                        throw IllegalStateException("AudioTrack init failed: state=${track.state}")
                    }
                    val written = track.write(resampledPcm.data, 0, resampledPcm.data.size)
                    if (written != resampledPcm.data.size) {
                        throw IllegalStateException("Write failed: $written != ${resampledPcm.data.size}")
                    }
                    if (sound.looping) {
                        val loopResult = track.setLoopPoints(0, resampledPcm.frameCount, -1)
                        if (loopResult != AudioTrack.SUCCESS) {
                            throw IllegalStateException("Loop failed: $loopResult")
                        }
                    }
                    track
                } else {
                    val minBufferSize = AudioTrack.getMinBufferSize(targetSampleRate, targetChannelMask, AudioFormat.ENCODING_PCM_16BIT)
                    val bufferSize = maxOf(minBufferSize * 4, 16384).coerceAtMost(131072)
                    val bufferSizeAligned = (bufferSize / frameSize) * frameSize
                    
                    val track = AudioTrack(
                        attributes, format, bufferSizeAligned,
                        AudioTrack.MODE_STREAM,
                        AudioManager.AUDIO_SESSION_ID_GENERATE
                    )
                    if (track.state != AudioTrack.STATE_INITIALIZED) {
                        throw IllegalStateException("AudioTrack init failed: state=${track.state}")
                    }
                    val data = resampledPcm.data
                    val chunkSize = bufferSizeAligned
                    var offset = 0
                    while (offset < data.size) {
                        val writeSize = minOf(chunkSize, data.size - offset)
                        val written = track.write(data, offset, writeSize, AudioTrack.WRITE_BLOCKING)
                        if (written < 0) throw IllegalStateException("Write error: $written")
                        offset += written
                    }
                    track
                }

                track.setPreferredDevice(output)
                track.setVolume(volume)
                track.play()

                val isLooping = sound.looping
                val loopingFlag = java.util.concurrent.atomic.AtomicBoolean(isLooping)
                
                if (isLooping && !useStaticMode) {
                    startLoopingWriter(track, resampledPcm.data, loopingFlag, frameSize)
                }

                handler.post {
                    val completion = Runnable { stop(sound) }
                    activeSounds[sound] = ActiveSound(track, completion, isLooping)
                    
                    if (!isLooping) {
                        handler.postDelayed(completion, sound.durationMs + 350)
                    }
                    onChanged()
                }
            } catch (e: Exception) {
                Log.e("PoojaSoundPlayer", "Error playing sound ${sound.id}: ${e.message}", e)
                handler.post {
                    updateState { it.copy(statusMessage = "Could not play ${sound.title}: ${e.message}") }
                }
            }
        }
    }

    private fun startLoopingWriter(
        track: AudioTrack,
        data: ByteArray,
        loopingFlag: java.util.concurrent.atomic.AtomicBoolean,
        chunkSize: Int
    ) {
        executor.execute {
            var offset = 0
            while (loopingFlag.get() && track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                val writeSize = minOf(chunkSize, data.size - offset)
                val written = track.write(data, offset, writeSize, AudioTrack.WRITE_BLOCKING)
                if (written < 0) {
                    Log.e("PoojaSoundPlayer", "Loop write error: $written")
                    break
                }
                offset += written
                if (offset >= data.size) {
                    offset = 0
                }
            }
            Log.d("PoojaSoundPlayer", "Looping writer stopped")
        }
    }

    private fun stopAllIfModeChanged(mode: AudioRouteMode) {
        if (routeMode != null && routeMode != mode) stopAll()
        routeMode = mode
    }

    private fun resamplePcm(pcm: PcmAudio, targetSampleRate: Int): PcmAudio? {
        try {
            if (pcm.sampleRate == targetSampleRate && pcm.channels == 1) {
                return pcm
            }
            
            val sourceRate = pcm.sampleRate.toDouble()
            val targetRate = targetSampleRate.toDouble()
            val ratio = sourceRate / targetRate
            val targetFrames = (pcm.frameCount.toDouble() / ratio).toInt()
            val channels = 1
            val targetData = ByteArray(targetFrames * channels * 2)

            val sourceShorts = ShortArray(pcm.data.size / 2)
            java.nio.ByteBuffer.wrap(pcm.data).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(sourceShorts)
            val targetShorts = ShortArray(targetFrames * channels)

            for (ch in 0 until channels) {
                for (i in 0 until targetFrames) {
                    val srcPos = i * ratio
                    val srcIdx = srcPos.toInt()
                    val frac = srcPos - srcIdx

                    val s0 = if (srcIdx < pcm.frameCount) {
                        if (pcm.channels == 1) sourceShorts[srcIdx]
                        else {
                            var sum = 0
                            for (c in 0 until pcm.channels) sum += sourceShorts[srcIdx * pcm.channels + c]
                            sum / pcm.channels
                        }
                    } else 0

                    val s1 = if (srcIdx + 1 < pcm.frameCount) {
                        if (pcm.channels == 1) sourceShorts[srcIdx + 1]
                        else {
                            var sum = 0
                            for (c in 0 until pcm.channels) sum += sourceShorts[(srcIdx + 1) * pcm.channels + c]
                            sum / pcm.channels
                        }
                    } else s0

                    val interpolated = (s0.toDouble() + (s1.toDouble() - s0.toDouble()) * frac).toInt().toShort()
                    targetShorts[i * channels + ch] = interpolated
                }
            }

            java.nio.ByteBuffer.wrap(targetData).order(java.nio.ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(targetShorts)
            Log.d("PoojaSoundPlayer", "Resampled: ${pcm.sampleRate}Hz->${targetSampleRate}Hz, ${pcm.channels}ch->${channels}ch")
            return PcmAudio(targetData, targetSampleRate, channels)
        } catch (e: Exception) {
            Log.e("PoojaSoundPlayer", "Resample failed: ${e.message}", e)
            return null
        }
    }

    private var updateState: ((MicServiceState) -> MicServiceState) -> Unit = { _ -> }
    
    fun setStateUpdater(updater: ((MicServiceState) -> MicServiceState) -> Unit) {
        updateState = updater
    }
}