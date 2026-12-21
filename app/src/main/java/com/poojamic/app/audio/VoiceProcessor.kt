package com.poojamic.app.audio

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.math.tanh

/** Real-time PCM processing only. No samples are retained or written to storage. */
class VoiceProcessor {
    private var previousInput = 0.0
    private var previousOutput = 0.0
    private var displayedLevel = 0f

    fun process(samples: ShortArray, count: Int, gain: Float, highPassEnabled: Boolean): Float {
        if (count <= 0) return 0f
        var sumSquares = 0.0
        var peak = 0.0
        val safeGain = gain.coerceIn(0f, 2f).toDouble()

        for (index in 0 until count) {
            var sample = samples[index].toDouble() / Short.MAX_VALUE
            if (highPassEnabled) {
                // A light one-pole high-pass filter reduces handling noise and low rumble.
                val filtered = sample - previousInput + HIGH_PASS_COEFFICIENT * previousOutput
                previousInput = sample
                previousOutput = filtered
                sample = filtered
            } else {
                previousInput = 0.0
                previousOutput = 0.0
            }

            val processed = softLimit(sample * safeGain)
            val output = (processed * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            samples[index] = output.toShort()
            sumSquares += processed * processed
            peak = maxOf(peak, abs(processed))
        }

        val rms = sqrt(sumSquares / count)
        val target = (rms * 2.4 + peak * 0.35).toFloat().coerceIn(0f, 1f)
        displayedLevel = if (target > displayedLevel) {
            target
        } else {
            displayedLevel * 0.78f
        }
        return displayedLevel
    }

    fun reset() {
        previousInput = 0.0
        previousOutput = 0.0
        displayedLevel = 0f
    }

    private fun softLimit(sample: Double): Double {
        val magnitude = abs(sample)
        if (magnitude <= LIMIT_THRESHOLD) return sample
        val limited = LIMIT_THRESHOLD + (1.0 - LIMIT_THRESHOLD) *
            tanh((magnitude - LIMIT_THRESHOLD) / (1.0 - LIMIT_THRESHOLD))
        return if (sample < 0) -limited else limited
    }

    private companion object {
        const val HIGH_PASS_COEFFICIENT = 0.995
        const val LIMIT_THRESHOLD = 0.82
    }
}
