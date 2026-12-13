// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/**
 * Small real-time-safe (no per-sample allocations) software peaking-EQ for PCM owned by the host.
 * Input is interleaved Float PCM in [-1, 1]. It does not capture or intercept other applications.
 */
class SoftwareEqualizerProcessor(
    profile: EqualizerProfile,
    sampleRateHz: Int,
    private val channelCount: Int
) {
    private data class Biquad(
        val b0: Float, val b1: Float, val b2: Float,
        val a1: Float, val a2: Float,
        val z1: FloatArray, val z2: FloatArray
    ) {
        fun process(input: Float, channel: Int): Float {
            val output = b0 * input + z1[channel]
            z1[channel] = b1 * input - a1 * output + z2[channel]
            z2[channel] = b2 * input - a2 * output
            return output
        }
    }

    private val filters: List<Biquad>
    private val preamp = 10.0.pow(profile.preampDb / 20.0).toFloat()

    init {
        require(AudioPolicy.validate(profile) == null) { AudioPolicy.validate(profile) ?: "Invalid EQ profile." }
        require(sampleRateHz in 8_000..192_000) { "Sample rate must be between 8 kHz and 192 kHz." }
        require(channelCount in 1..8) { "Channel count must be between 1 and 8." }
        filters = profile.bandsDb.mapIndexed { index, gain ->
            val fraction = if (profile.bandsDb.size == 1) 0.5 else index.toDouble() / (profile.bandsDb.lastIndex)
            val maxFrequency = minOf(16_000.0, sampleRateHz * 0.45)\n            val frequency = 60.0 * (maxFrequency / 60.0).pow(fraction)
            peakingFilter(frequency, gain.toDouble(), sampleRateHz.toDouble(), channelCount)
        }
    }

    fun process(interleavedPcm: FloatArray, validSamples: Int = interleavedPcm.size) {
        require(validSamples in 0..interleavedPcm.size && validSamples % channelCount == 0)
        var index = 0
        while (index < validSamples) {
            val channel = index % channelCount
            var sample = (interleavedPcm[index] * preamp).coerceIn(-1f, 1f)
            for (filter in filters) sample = filter.process(sample, channel)
            interleavedPcm[index] = sample.coerceIn(-1f, 1f)
            index++
        }
    }

    private fun peakingFilter(frequency: Double, gainDb: Double, sampleRate: Double, channels: Int): Biquad {
        val a = 10.0.pow(gainDb / 40.0)
        val omega = 2.0 * PI * frequency / sampleRate
        val alpha = sin(omega) / 2.0
        val cos = kotlin.math.cos(omega)
        val a0 = 1.0 + alpha / a
        return Biquad(
            ((1.0 + alpha * a) / a0).toFloat(),
            ((-2.0 * cos) / a0).toFloat(),
            ((1.0 - alpha * a) / a0).toFloat(),
            ((-2.0 * cos) / a0).toFloat(),
            ((1.0 - alpha / a) / a0).toFloat(),
            FloatArray(channels),
            FloatArray(channels)
        )
    }
}
