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
            key == "drum_crash" -> WavSynthGenerator.generatePadPcm(9, sampleRate)
            else -> null
        }
    }

    private fun synthPiano(freqHz: Double, sampleRate: Int): FloatArray {
        val durationMs = 780
        val count = sampleRate * durationMs / 1000
        val pcm = FloatArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val attack = 1.0 - exp(-t * 280.0)
            val tailDecay = if (t > 0.62) exp(-(t - 0.62) * 28.0) else 1.0
            val fundamental = sin(2.0 * PI * freqHz * t) * exp(-t * 3.8) * 0.62
            val h2 = sin(2.0 * PI * freqHz * 2.0 * t) * exp(-t * 6.5) * 0.28
            val h3 = sin(2.0 * PI * freqHz * 3.0 * t) * exp(-t * 9.5) * 0.14
            val h4 = sin(2.0 * PI * freqHz * 4.0 * t) * exp(-t * 14.0) * 0.06
            val hammer = sin(2.0 * PI * (freqHz * 5.2) * t) * exp(-t * 85.0) * 0.08
            val sample = (fundamental + h2 + h3 + h4 + hammer) * attack * tailDecay * 0.78
            pcm[i] = sample.coerceIn(-1.0, 1.0).toFloat()
        }
        return pcm
    }

    private fun synthCello(freqHz: Double, sampleRate: Int): FloatArray {
        val durationMs = 880
        val count = sampleRate * durationMs / 1000
        val pcm = FloatArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val bowAttack = 1.0 - exp(-t * 24.0)
            val bowRelease = if (t > 0.68) exp(-(t - 0.68) * 14.0) else 1.0
            // Subtle warm string vibrato after bow settles
            val vibrato = 1.0 + 0.004 * sin(2.0 * PI * 5.2 * t) * (1.0 - exp(-t * 4.0))
            phase += 2.0 * PI * (freqHz * vibrato) / sampleRate

            // Warm bowed-string harmonic spectrum (odd + even harmonics rolled off smoothly)
            val body = sin(phase) * 0.54 +
                sin(phase * 2.0) * 0.28 +
                sin(phase * 3.0) * 0.16 +
                sin(phase * 4.0) * 0.08 +
                sin(phase * 5.0) * 0.04
            val sample = body * bowAttack * bowRelease * 0.72
            pcm[i] = sample.coerceIn(-1.0, 1.0).toFloat()
        }
        return pcm
    }

    private fun synthHipHopBass(freqHz: Double, sampleRate: Int): FloatArray {
        val durationMs = 560
        val count = sampleRate * durationMs / 1000
        val pcm = FloatArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = freqHz + (freqHz * 0.9) * exp(-t * 48.0)
            phase += 2.0 * PI * freq / sampleRate
            val attack = 1.0 - exp(-t * 240.0)
            val env = exp(-t * 4.6) * (if (t > 0.45) exp(-(t - 0.45) * 24.0) else 1.0)
            val sub = sin(phase) * 0.76
            val warmth = sin(phase * 2.0) * exp(-t * 8.0) * 0.24
            val sample = (sub + warmth) * attack * env * 0.88
            pcm[i] = sample.coerceIn(-1.0, 1.0).toFloat()
        }
        return pcm
    }
}
