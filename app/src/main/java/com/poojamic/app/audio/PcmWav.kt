package com.poojamic.app.audio

import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

data class PcmAudio(
    val data: ByteArray,
    val sampleRate: Int,
    val channels: Int
) {
    val frameCount: Int
        get() = data.size / (channels * 2)
}

object PcmWav {
    fun read(input: InputStream): PcmAudio {
        val bytes = input.use { it.readBytes() }
        require(bytes.size >= 44) { "WAV file is too small" }
        require(bytes.textAt(0, 4) == "RIFF" && bytes.textAt(8, 4) == "WAVE") {
            "Not a RIFF/WAVE file"
        }

        var offset = 12
        var sampleRate = 0
        var channels = 0
        var bitsPerSample = 0
        var audioFormat = 0
        var pcmData: ByteArray? = null

        while (offset + 8 <= bytes.size) {
            val chunkName = bytes.textAt(offset, 4)
            val chunkSize = littleEndianInt(bytes, offset + 4)
            require(chunkSize >= 0 && offset + 8 + chunkSize <= bytes.size) { "Invalid WAV chunk" }
            val dataStart = offset + 8
            when (chunkName) {
                "fmt " -> {
                    require(chunkSize >= 16) { "Missing WAV format" }
                    audioFormat = littleEndianShort(bytes, dataStart)
                    channels = littleEndianShort(bytes, dataStart + 2)
                    sampleRate = littleEndianInt(bytes, dataStart + 4)
                    bitsPerSample = littleEndianShort(bytes, dataStart + 14)
                }
                "data" -> {
                    pcmData = bytes.copyOfRange(dataStart, dataStart + chunkSize)
                }
            }
            offset = dataStart + chunkSize + (chunkSize and 1)
        }

        require(audioFormat == 1 && bitsPerSample == 16) { "Only PCM16 WAV audio is supported" }
        require(channels == 1 || channels == 2) { "Only mono or stereo audio is supported" }
        require(sampleRate in 8_000..192_000) { "Unsupported sample rate: $sampleRate" }
        val data = requireNotNull(pcmData) { "WAV contains no audio" }
        require(data.isNotEmpty()) { "WAV contains no audio" }
        return PcmAudio(data, sampleRate, channels)
    }

    private fun ByteArray.textAt(offset: Int, length: Int): String {
        return String(this, offset, length, StandardCharsets.US_ASCII)
    }

    private fun littleEndianInt(bytes: ByteArray, offset: Int): Int {
        return ByteBuffer.wrap(bytes, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int
    }

    private fun littleEndianShort(bytes: ByteArray, offset: Int): Int {
        return ByteBuffer.wrap(bytes, offset, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xffff
    }
}