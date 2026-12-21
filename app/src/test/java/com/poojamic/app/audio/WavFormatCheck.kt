package com.poojamic.app.audio

import org.junit.Test
import java.io.File
import java.io.FileInputStream

class WavFormatCheck {

    @Test
    fun checkWavFormats() {
        val rawDir = File("../app/src/main/res/raw")
        rawDir.listFiles()?.filter { it.extension == "wav" }?.forEach { file ->
            println("=== ${file.name} ===")
            FileInputStream(file).use { input ->
                val bytes = input.readBytes()
                println("Size: ${bytes.size} bytes")
                println("RIFF: ${bytes.textAt(0, 4)}")
                println("WAVE: ${bytes.textAt(8, 4)}")
                if (bytes.size >= 44) {
                    val format = littleEndianShort(bytes, 20)
                    val channels = littleEndianShort(bytes, 22)
                    val sampleRate = littleEndianInt(bytes, 24)
                    val bitsPerSample = littleEndianShort(bytes, 34)
                    println("Format: $format (1=PCM)")
                    println("Channels: $channels")
                    println("SampleRate: $sampleRate")
                    println("BitsPerSample: $bitsPerSample")
                    val dataChunkPos = findDataChunk(bytes)
                    if (dataChunkPos >= 0) {
                        val dataSize = littleEndianInt(bytes, dataChunkPos + 4)
                        println("Data chunk at: $dataChunkPos, size: $dataSize")
                    }
                }
            }
        }
    }

    private fun ByteArray.textAt(offset: Int, length: Int): String {
        return String(this, offset, length, Charsets.US_ASCII)
    }

    private fun littleEndianInt(bytes: ByteArray, offset: Int): Int {
        return java.nio.ByteBuffer.wrap(bytes, offset, 4).order(java.nio.ByteOrder.LITTLE_ENDIAN).int
    }

    private fun littleEndianShort(bytes: ByteArray, offset: Int): Int {
        return java.nio.ByteBuffer.wrap(bytes, offset, 2).order(java.nio.ByteOrder.LITTLE_ENDIAN).short.toInt() and 0xffff
    }

    private fun findDataChunk(bytes: ByteArray): Int {
        var offset = 12
        while (offset + 8 <= bytes.size) {
            val chunkName = bytes.textAt(offset, 4)
            val chunkSize = littleEndianInt(bytes, offset + 4)
            val dataStart = offset + 8
            if (chunkName == "data") return offset
            offset = dataStart + chunkSize + (chunkSize and 1)
        }
        return -1
    }
}