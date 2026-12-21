package com.poojamic.app.audio

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class PcmWavTest {
    @Test
    fun readsMonoPcm16() {
        val source = shortArrayOf(100, -100, 12_345, -12_345)
        val audio = PcmWav.read(wav(source).inputStream())
        assertEquals(22_050, audio.sampleRate)
        assertEquals(1, audio.channels)
        assertEquals(source.size, audio.frameCount)
        val expected = ByteBuffer.allocate(source.size * 2).order(ByteOrder.LITTLE_ENDIAN).apply {
            source.forEach(::putShort)
        }.array()
        assertArrayEquals(expected, audio.data)
    }

    @Test
    fun rejectsNonPcmEncoding() {
        val bytes = wav(shortArrayOf(1, 2))
        ByteBuffer.wrap(bytes, 20, 2).order(ByteOrder.LITTLE_ENDIAN).putShort(3)
        assertThrows(IllegalArgumentException::class.java) {
            PcmWav.read(bytes.inputStream())
        }
    }

    @Test
    fun rejectsTruncatedFile() {
        assertThrows(IllegalArgumentException::class.java) {
            PcmWav.read(ByteArray(12).inputStream())
        }
    }

    private fun wav(samples: ShortArray): ByteArray {
        val dataSize = samples.size * 2
        return ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray())
            putInt(36 + dataSize)
            put("WAVE".toByteArray())
            put("fmt ".toByteArray())
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(22_050)
            putInt(22_050 * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray())
            putInt(dataSize)
            samples.forEach(::putShort)
        }.array()
    }
}
