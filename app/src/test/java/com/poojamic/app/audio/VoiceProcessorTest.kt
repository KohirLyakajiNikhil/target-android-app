package com.poojamic.app.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class VoiceProcessorTest {
    private val processor = VoiceProcessor()

    @Test
    fun silenceStaysSilent() {
        val samples = ShortArray(512)
        val level = processor.process(samples, samples.size, 2f, true)
        assertTrue(samples.all { it == 0.toShort() })
        assertEquals(0f, level, 0.0001f)
    }

    @Test
    fun softLimiterDoesNotClipHighGainInput() {
        val samples = ShortArray(512) { if (it % 2 == 0) 24_000 else -24_000 }
        processor.process(samples, samples.size, 2f, false)
        assertTrue(samples.all { it != Short.MAX_VALUE && it != Short.MIN_VALUE })
        assertTrue(samples.maxOf { abs(it.toInt()) } > 24_000)
    }

    @Test
    fun clarityFilterRemovesSettledDcOffset() {
        val samples = ShortArray(4_096) { 8_000 }
        processor.process(samples, samples.size, 1f, true)
        val settled = samples.copyOfRange(3_072, samples.size)
        assertTrue(settled.all { abs(it.toInt()) < 10 })
    }

    @Test
    fun zeroGainProducesSilence() {
        val samples = ShortArray(128) { 12_000 }
        processor.process(samples, samples.size, 0f, false)
        assertTrue(samples.all { it == 0.toShort() })
    }
}
