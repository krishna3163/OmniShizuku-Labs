// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

import org.junit.Assert.*
import org.junit.Test

class DeviceExperienceDspTest {
    @Test fun softwareEqualizerProcessesInterleavedStereoPcmInPlace() {
        val processor = SoftwareEqualizerProcessor(
            EqualizerProfile(List(10) { 0 }, preampDb = 0),
            sampleRateHz = 48_000,
            channelCount = 2
        )
        val pcm = floatArrayOf(0.1f, -0.1f, 0.2f, -0.2f, 0.3f, -0.3f)
        processor.process(pcm)
        assertEquals(6, pcm.size)
        assertTrue(pcm.all { it.isFinite() && it in -1f..1f })
    }

    @Test fun softwareEqualizerAppliesPreampAndClampsOutput() {
        val processor = SoftwareEqualizerProcessor(
            EqualizerProfile(List(10) { 0 }, preampDb = 12),
            sampleRateHz = 44_100,
            channelCount = 1
        )
        val pcm = floatArrayOf(0.9f, -0.9f, 0.25f)
        processor.process(pcm)
        assertEquals(1f, pcm[0], 0.0001f)
        assertEquals(-1f, pcm[1], 0.0001f)
        assertTrue(pcm[2] > 0.25f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun softwareEqualizerRejectsInvalidSampleRate() {
        SoftwareEqualizerProcessor(EqualizerProfile(List(10) { 0 }), 1_000, 2)
    }

    @Test fun hostAppOnlyAudioPolicyIsPackageScopedAtAdapterBoundary() {
        assertNotNull(AudioPolicy.validate(AppVolume("not-a.package", 50)))
        assertNull(AudioPolicy.validate(AppVolume("com.example.player", 50)))
    }
}
