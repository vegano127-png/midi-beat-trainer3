package com.example.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Synthesizes melodic & bass PCM voices (piano, cello, hip-hop sub/808 bass) on demand
 * by sound key prefix (e.g. "piano_60", "cello_48", "bass_36", "drum_kick").
 * Zero external audio assets or copyrighted recordings required.
 */
object InstrumentSynthGenerator {

    fun midiNoteToFreqHz(midiNote: Int): Double {
        return 440.0 * 2.0.pow((midiNote - 69) / 12.0)
    }

    fun generateBuiltInSoundPcm(soundName: String, sampleRate: Int): FloatArray? {
        val key = soundName.trim().lowercase()
        return when {
            key.startsWith("piano_") -> {
                val note = key.removePrefix("piano_").toIntOrNull() ?: return null
                synthPiano(midiNoteToFreqHz(note), sampleRate)
            }
            key.startsWith("cello_") -> {
                val note = key.removePrefix("cello_").toIntOrNull() ?: return null
                synthCello(midiNoteToFreqHz(note), sampleRate)
            }
            key.startsWith("bass_") -> {
                val note = key.removePrefix("bass_").toIntOrNull() ?: return null
                synthHipHopBass(midiNoteToFreqHz(note), sampleRate)
            }
            key == "drum_kick" -> WavSynthGenerator.generatePadPcm(0, sampleRate)
            key == "drum_rim" -> WavSynthGenerator.generatePadPcm(1, sampleRate)
            key == "drum_snare" -> WavSynthGenerator.generatePadPcm(2, sampleRate)
            key == "drum_clap" -> WavSynthGenerator.generatePadPcm(3, sampleRate)
            key == "drum_chh" -> WavSynthGenerator.generatePadPcm(4, sampleRate)
            key == "drum_ohh" -> WavSynthGenerator.generatePadPcm(5, sampleRate)
            key == "drum_low_tom" -> WavSynthGenerator.generatePadPcm(6, sampleRate)
            key == "drum_mid_tom" -> WavSynthGenerator.generatePadPcm(7, sampleRate)
            key == "drum_high_tom" -> WavSynthGenerator.generatePadPcm(8, sampleRate)
            key == "drum_crash" -> WavSynthGenerator.generatePadPcm(9, sampleRate)
            key == "drum_ride" -> WavSynthGenerator.generatePadPcm(10, sampleRate)
            key == "drum_cowbell" -> WavSynthGenerator.generatePadPcm(11, sampleRate)
            key == "drum_shaker" -> WavSynthGenerator.generatePadPcm(12, sampleRate)
            else -> null
        }
    }

    private fun synthPiano(freqHz: Double, sampleRate: Int): FloatArray {
        val durationMs = 760
        val count = sampleRate * durationMs / 1000
        val pcm = FloatArray(count)
        val nyquistLimit = sampleRate * 0.42
        val attackSamples = (sampleRate * 0.005).toInt().coerceAtLeast(1)
        val releaseSamples = (sampleRate * 0.075).toInt().coerceAtLeast(1)
        val releaseStart = (count - releaseSamples).coerceAtLeast(attackSamples)

        // Slight brightness rolloff on higher keys just like real acoustic piano strings
        val brightScale = (660.0 / freqHz).coerceIn(0.45, 1.15)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = raisedCosineWindow(i, count, attackSamples, releaseStart, releaseSamples)
            var sum = sin(2.0 * PI * freqHz * t) * exp(-t * 3.6) * 0.64
            if (freqHz * 2.0 < nyquistLimit) {
                sum += sin(2.0 * PI * freqHz * 2.0 * t) * exp(-t * 6.0) * (0.24 * brightScale)
            }
            if (freqHz * 3.0 < nyquistLimit) {
                sum += sin(2.0 * PI * freqHz * 3.0 * t) * exp(-t * 9.5) * (0.10 * brightScale)
            }
            if (freqHz * 4.0 < nyquistLimit) {
                sum += sin(2.0 * PI * freqHz * 4.0 * t) * exp(-t * 15.0) * (0.04 * brightScale)
            }
            // Gentle felt-hammer warmth on onset (strictly harmonic 2nd/3rd partial, no inharmonic ring)
            val felt = if (freqHz * 2.0 < nyquistLimit) {
                sin(2.0 * PI * freqHz * 2.0 * t) * exp(-t * 55.0) * 0.08
            } else 0.0

            val sample = (sum + felt) * env * 0.44
            pcm[i] = sample.coerceIn(-0.95, 0.95).toFloat()
        }
        return pcm
    }

    private fun synthCello(freqHz: Double, sampleRate: Int): FloatArray {
        val durationMs = 820
        val count = sampleRate * durationMs / 1000
        val pcm = FloatArray(count)
        val nyquistLimit = sampleRate * 0.40
        val attackSamples = (sampleRate * 0.024).toInt().coerceAtLeast(1)
        val releaseSamples = (sampleRate * 0.090).toInt().coerceAtLeast(1)
        val releaseStart = (count - releaseSamples).coerceAtLeast(attackSamples)

        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = raisedCosineWindow(i, count, attackSamples, releaseStart, releaseSamples) *
                exp(-t * 1.45)
            // Warm bowed string vibrato engaging smoothly after bow catches string
            val vibrato = 1.0 + 0.0032 * sin(2.0 * PI * 4.8 * t) * (1.0 - exp(-t * 4.5))
            phase += 2.0 * PI * (freqHz * vibrato) / sampleRate

            // Warm formant-rolled sawtooth/bowed spectrum (distinct string resonance vs piano)
            var body = sin(phase) * 0.48
            if (freqHz * 2.0 < nyquistLimit) body += sin(phase * 2.0) * 0.30
            if (freqHz * 3.0 < nyquistLimit) body += sin(phase * 3.0) * 0.16
            if (freqHz * 4.0 < nyquistLimit) body += sin(phase * 4.0) * 0.07
            if (freqHz * 5.0 < nyquistLimit) body += sin(phase * 5.0) * 0.03

            val sample = body * env * 0.38
            pcm[i] = sample.coerceIn(-0.95, 0.95).toFloat()
        }
        return pcm
    }

    private fun synthHipHopBass(freqHz: Double, sampleRate: Int): FloatArray {
        val durationMs = 440
        val count = sampleRate * durationMs / 1000
        val pcm = FloatArray(count)
        val attackSamples = (sampleRate * 0.004).toInt().coerceAtLeast(1)
        val releaseSamples = (sampleRate * 0.065).toInt().coerceAtLeast(1)
        val releaseStart = (count - releaseSamples).coerceAtLeast(attackSamples)

        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = freqHz + (freqHz * 0.65) * exp(-t * 58.0)
            phase += 2.0 * PI * freq / sampleRate
            val env = raisedCosineWindow(i, count, attackSamples, releaseStart, releaseSamples) *
                exp(-t * 4.2)
            val sub = sin(phase) * 0.78
            val punch = sin(phase * 2.0) * exp(-t * 9.5) * 0.22
            val sample = (sub + punch) * env * 0.50
            pcm[i] = sample.coerceIn(-0.95, 0.95).toFloat()
        }
        return pcm
    }

    private fun raisedCosineWindow(
        index: Int,
        totalCount: Int,
        attackSamples: Int,
        releaseStart: Int,
        releaseSamples: Int
    ): Double {
        val attackGain = if (index < attackSamples) {
            0.5 - 0.5 * kotlin.math.cos(PI * index / attackSamples)
        } else 1.0
        val releaseGain = if (index >= releaseStart) {
            val relPos = (index - releaseStart).toDouble() / releaseSamples.coerceAtLeast(1)
            (0.5 + 0.5 * kotlin.math.cos(PI * relPos.coerceIn(0.0, 1.0)))
        } else 1.0
        val endZero = if (index >= totalCount - 1) 0.0 else 1.0
        return attackGain * releaseGain * endZero
    }
}
