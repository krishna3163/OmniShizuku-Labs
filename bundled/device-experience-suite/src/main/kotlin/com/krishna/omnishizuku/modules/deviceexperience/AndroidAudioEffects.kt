// SPDX-FileCopyrightText: 2026 Krishna Kumar
// SPDX-License-Identifier: GPL-3.0-only
package com.krishna.omnishizuku.modules.deviceexperience

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioRecord
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.Equalizer
import android.media.audiofx.NoiseSuppressor
import android.os.Build

/**
 * Owns effects attached to an audio session created by this host process.
 *
 * Android does not expose a supported API for attaching arbitrary effects to another app's
 * audio session. Callers must pass an AudioRecord/MediaPlayer session they own and release the
 * returned handle when that session ends.
 */
sealed interface AudioEffectSetupResult {
    data class Ready(val handle: AutoCloseable) : AudioEffectSetupResult
    data class Unsupported(val reason: String) : AudioEffectSetupResult
    data object PermissionRequired : AudioEffectSetupResult
    data class Failed(val reason: String) : AudioEffectSetupResult
}

class PlaybackEqualizerHandle private constructor(
    private val equalizer: Equalizer
) : AutoCloseable {
    override fun close() {
        runCatching { equalizer.enabled = false }
        equalizer.release()
    }

    companion object {
        fun attach(audioSessionId: Int, profile: EqualizerProfile): AudioEffectSetupResult {
            if (audioSessionId <= 0) return AudioEffectSetupResult.Failed("A valid host-owned audio session is required.")
            AudioPolicy.validate(profile)?.let { return AudioEffectSetupResult.Failed(it) }
            if (profile.preampDb != 0) {
                return AudioEffectSetupResult.Unsupported("This Android Equalizer adapter does not expose preamp control.")
            }
            var effect: Equalizer? = null
            return try {
                effect = Equalizer(0, audioSessionId)
                val range = effect.bandLevelRange
                val minimum = range[0].toInt()
                val maximum = range[1].toInt()
                val count = effect.numberOfBands.toInt()
                if (count <= 0) {
                    effect.release()
                    AudioEffectSetupResult.Unsupported("The device exposes no equalizer bands.")
                } else {
                    for (band in 0 until count) {
                        val sourceIndex = if (count == 1) 0 else
                            (band.toFloat() * (profile.bandsDb.lastIndex) / (count - 1)).toInt()
                        val centibels = (profile.bandsDb[sourceIndex] * 100).coerceIn(minimum, maximum)
                        effect.setBandLevel(band.toShort(), centibels.toShort())
                    }
                    effect.enabled = true
                    AudioEffectSetupResult.Ready(PlaybackEqualizerHandle(effect))
                }
            } catch (error: Throwable) {
                effect?.release()
                AudioEffectSetupResult.Failed(error.message ?: "Unable to attach the device equalizer.")
            }
        }
    }
}

/**
 * Microphone effects can only be attached to an AudioRecord session owned by this app.
 * The permission check is performed here; a boolean supplied in a profile is never trusted.
 */
class MicrophoneEffectsHandle private constructor(
    private val effects: List<android.media.audiofx.AudioEffect>
) : AutoCloseable {
    override fun close() {
        effects.asReversed().forEach { effect ->
            runCatching { effect.enabled = false }
            runCatching { effect.release() }
        }
    }

    companion object {
        fun attach(
            context: Context,
            audioRecord: AudioRecord,
            profile: MicrophoneEffectsProfile
        ): AudioEffectSetupResult {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED
            ) return AudioEffectSetupResult.PermissionRequired

            MicrophonePolicy.validate(profile.copy(userGrantedMicrophonePermission = true))
                ?.let { return AudioEffectSetupResult.Failed(it) }
            if (audioRecord.audioSessionId <= 0) {
                return AudioEffectSetupResult.Failed("A valid host-owned AudioRecord session is required.")
            }

            val created = mutableListOf<android.media.audiofx.AudioEffect>()
            return try {
                if (profile.noiseSuppression) {
                    if (!NoiseSuppressor.isAvailable()) {
                        return AudioEffectSetupResult.Unsupported("Noise suppression is unavailable on this device.")
                    }
                    created += NoiseSuppressor.create(audioRecord.audioSessionId)
                        ?: return AudioEffectSetupResult.Unsupported("Noise suppression could not be attached.")
                }
                if (profile.echoCancellation) {
                    if (!AcousticEchoCanceler.isAvailable()) {
                        created.forEach { it.release() }
                        return AudioEffectSetupResult.Unsupported("Acoustic echo cancellation is unavailable on this device.")
                    }
                    val echo = AcousticEchoCanceler.create(audioRecord.audioSessionId)
                    if (echo == null) {
                        created.forEach { it.release() }
                        return AudioEffectSetupResult.Unsupported("Acoustic echo cancellation could not be attached.")
                    }
                    created += echo
                }
                if (profile.automaticGainControl) {
                    if (!AutomaticGainControl.isAvailable()) {
                        created.forEach { it.release() }
                        return AudioEffectSetupResult.Unsupported("Automatic gain control is unavailable on this device.")
                    }
                    val gain = AutomaticGainControl.create(audioRecord.audioSessionId)
                    if (gain == null) {
                        created.forEach { it.release() }
                        return AudioEffectSetupResult.Unsupported("Automatic gain control could not be attached.")
                    }
                    created += gain
                }
                created.forEach { it.enabled = true }
                AudioEffectSetupResult.Ready(MicrophoneEffectsHandle(created))
            } catch (error: Throwable) {
                created.forEach { runCatching { it.release() } }
                AudioEffectSetupResult.Failed(error.message ?: "Unable to attach microphone effects.")
            }
        }
    }
}
