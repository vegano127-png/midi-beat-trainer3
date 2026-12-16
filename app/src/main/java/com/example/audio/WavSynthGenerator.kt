package com.example.audio

import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates clean, low-latency 16-bit PCM mono WAV samples for all 16 drum pads
 * and 2 metronome click voices (accent + regular) with zero external asset dependencies.
 */
object WavSynthGenerator {
    private const val DEFAULT_WAV_SAMPLE_RATE = 44100

    fun generatePadSample(padIndex: Int, outFile: File) {
        val pcm = toShortArray(generatePadPcm(padIndex, DEFAULT_WAV_SAMPLE_RATE))
        writeWav(outFile, pcm, DEFAULT_WAV_SAMPLE_RATE)
    }

    fun generateMetronomeSample(accent: Boolean, outFile: File) {
        val pcm = toShortArray(generateMetronomePcm(accent, DEFAULT_WAV_SAMPLE_RATE))
        writeWav(outFile, pcm, DEFAULT_WAV_SAMPLE_RATE)
    }

    fun generatePadPcm(padIndex: Int, sampleRate: Int = DEFAULT_WAV_SAMPLE_RATE): FloatArray {
        val sr = sampleRate.coerceIn(22050, 96000)
        return when (padIndex) {
            0 -> synthKick(sr)
            1 -> synthRimshot(sr)
            2 -> synthSnare(sr)
            3 -> synthClap(sr)
            4 -> synthHiHat(sr, durationMs = 65, decayRate = 55.0)
            5 -> synthHiHat(sr, durationMs = 340, decayRate = 9.0)
            6 -> synthTom(sr, startFreq = 128.0, endFreq = 72.0, durationMs = 240)
            7 -> synthTom(sr, startFreq = 178.0, endFreq = 104.0, durationMs = 210)
            8 -> synthTom(sr, startFreq = 240.0, endFreq = 148.0, durationMs = 180)
            9 -> synthCrash(sr)
            10 -> synthRide(sr)
            11 -> synthCowbell(sr)
            12 -> synthShaker(sr)
            13 -> synthTom(sr, startFreq = 285.0, endFreq = 195.0, durationMs = 140)
            14 -> synthTom(sr, startFreq = 430.0, endFreq = 315.0, durationMs = 120)
            else -> synthZap(sr)
        }
    }

    fun generateMetronomePcm(accent: Boolean, sampleRate: Int = DEFAULT_WAV_SAMPLE_RATE): FloatArray {
        val sr = sampleRate.coerceIn(22050, 96000)
        val durationMs = if (accent) 55 else 45
        val count = sr * durationMs / 1000
        val baseFreq = if (accent) 1320.0 else 880.0
        val gain = if (accent) 0.85 else 0.62
        val pcm = FloatArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sr
            val env = exp(-t * 68.0) * (1.0 - exp(-t * 1400.0))
            val sample = (sin(2.0 * PI * baseFreq * t) * 0.75 +
                sin(2.0 * PI * (baseFreq * 1.5) * t) * 0.25) * env * gain
            pcm[i] = sample.coerceIn(-1.0, 1.0).toFloat()
        }
        return pcm
    }

    private fun synthKick(sampleRate: Int): FloatArray {
        val count = sampleRate * 260 / 1000
        val pcm = FloatArray(count)
        var phase = 0.0
        val tailStart = (count * 0.82).toInt()
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = 48.0 + 110.0 * exp(-t * 38.0)
            phase += 2.0 * PI * freq / sampleRate
            val fade = if (i > tailStart) ((count - i).toDouble() / (count - tailStart).coerceAtLeast(1)) else 1.0
            val body = sin(phase) * exp(-t * 12.5)
            val click = sin(2.0 * PI * 1500.0 * t) * exp(-t * 210.0) * 0.20
            pcm[i] = ((body + click) * 0.72 * fade).coerceIn(-0.95, 0.95).toFloat()
        }
        return pcm
    }

    private fun synthRimshot(sampleRate: Int): FloatArray {
        val count = sampleRate * 75 / 1000
        val pcm = FloatArray(count)
        val rng = Random(101)
        var lp = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val tone = sin(2.0 * PI * 430.0 * t) * exp(-t * 54.0) * 0.62 +
                sin(2.0 * PI * 1620.0 * t) * exp(-t * 105.0) * 0.34
            val raw = rng.nextDouble() * 2.0 - 1.0
            lp += 0.35 * (raw - lp)
            val snap = lp * exp(-t * 165.0) * 0.22
            pcm[i] = ((tone + snap) * 0.62).coerceIn(-0.95, 0.95).toFloat()
        }
        return pcm
    }

    private fun synthSnare(sampleRate: Int): FloatArray {
        val count = sampleRate * 180 / 1000
        val pcm = FloatArray(count)
        val rng = Random(202)
        var phase = 0.0
        var prevNoise = 0.0
        var lpNoise = 0.0
        val tailStart = (count * 0.80).toInt()
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = 142.0 + 62.0 * exp(-t * 48.0)
            phase += 2.0 * PI * freq / sampleRate
            val body = sin(phase) * exp(-t * 22.0) * 0.56
            val rawNoise = rng.nextDouble() * 2.0 - 1.0
            val hpNoise = rawNoise - prevNoise * 0.68
            prevNoise = rawNoise
            // Smooth 1-pole LP to tame harsh broadband fizz above ~6kHz
            lpNoise += 0.42 * (hpNoise - lpNoise)
            val fade = if (i > tailStart) ((count - i).toDouble() / (count - tailStart).coerceAtLeast(1)) else 1.0
            val snareWires = lpNoise * exp(-t * 24.0) * 0.32
            pcm[i] = ((body + snareWires) * 0.68 * fade).coerceIn(-0.95, 0.95).toFloat()
        }
        return pcm
    }

    private fun synthClap(sampleRate: Int): FloatArray {
        val count = sampleRate * 195 / 1000
        val pcm = FloatArray(count)
        val rng = Random(303)
        var prev = 0.0
        var lp = 0.0
        val tailStart = (count * 0.78).toInt()
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val burstEnv = when {
                t < 0.011 -> exp(-t * 180.0)
                t < 0.022 -> exp(-(t - 0.011) * 180.0)
                t < 0.033 -> exp(-(t - 0.022) * 180.0)
                else -> exp(-(t - 0.033) * 22.0) * 0.78
            }
            val raw = rng.nextDouble() * 2.0 - 1.0
            val bp = raw - prev * 0.62
            prev = raw
            lp += 0.36 * (bp - lp)
            val fade = if (i > tailStart) ((count - i).toDouble() / (count - tailStart).coerceAtLeast(1)) else 1.0
            pcm[i] = (lp * burstEnv * 0.56 * fade).coerceIn(-0.95, 0.95).toFloat()
        }
        return pcm
    }

    private fun synthHiHat(sampleRate: Int, durationMs: Int, decayRate: Double): FloatArray {
        val count = sampleRate * durationMs / 1000
        val pcm = FloatArray(count)
        val rng = Random(404 + durationMs)
        var prev = 0.0
        var lp = 0.0
        // Band-limited inharmonic metallic partials (no raw aliasing square waves!)
        val freqs = doubleArrayOf(3250.0, 4680.0, 6120.0, 7890.0)
        val tailStart = (count * 0.72).toInt()
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = (1.0 - exp(-t * 600.0)) * exp(-t * decayRate)
            val fade = if (i > tailStart) ((count - i).toDouble() / (count - tailStart).coerceAtLeast(1)) else 1.0
            var metal = 0.0
            for (f in freqs) {
                if (f < sampleRate * 0.42) {
                    metal += sin(2.0 * PI * f * t)
                }
            }
            metal /= freqs.size
            val raw = rng.nextDouble() * 2.0 - 1.0
            val hp = raw - prev * 0.86
            prev = raw
            lp += 0.38 * (hp - lp)
            pcm[i] = ((metal * 0.24 + lp * 0.28) * env * 0.52 * fade).coerceIn(-0.95, 0.95).toFloat()
        }
        return pcm
    }

    private fun synthTom(sampleRate: Int, startFreq: Double, endFreq: Double, durationMs: Int): FloatArray {
        val count = sampleRate * durationMs / 1000
        val pcm = FloatArray(count)
        var phase = 0.0
        val tailStart = (count * 0.78).toInt()
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = endFreq + (startFreq - endFreq) * exp(-t * 28.0)
            phase += 2.0 * PI * freq / sampleRate
            val fade = if (i > tailStart) ((count - i).toDouble() / (count - tailStart).coerceAtLeast(1)) else 1.0
            val env = exp(-t * 14.0) * fade
            val attack = sin(2.0 * PI * startFreq * 2.2 * t) * exp(-t * 115.0) * 0.18
            pcm[i] = ((sin(phase) * 0.74 + attack) * env).coerceIn(-0.95, 0.95).toFloat()
        }
        return pcm
    }

    private fun synthCrash(sampleRate: Int): FloatArray {
        val count = sampleRate * 520 / 1000
        val pcm = FloatArray(count)
        val rng = Random(505)
        var prev = 0.0
        var lp = 0.0
        val tailStart = (count * 0.72).toInt()
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val fade = if (i > tailStart) ((count - i).toDouble() / (count - tailStart).coerceAtLeast(1)) else 1.0
            val env = exp(-t * 6.5) * (1.0 - exp(-t * 500.0)) * fade
            val raw = rng.nextDouble() * 2.0 - 1.0
            val hp = raw - prev * 0.78
            prev = raw
            lp += 0.36 * (hp - lp)
            val shimmer = sin(2.0 * PI * 685.0 * t) * 0.14 +
                sin(2.0 * PI * 1140.0 * t) * 0.11 +
                sin(2.0 * PI * 1860.0 * t) * 0.07
            pcm[i] = ((lp * 0.56 + shimmer) * env * 0.62).coerceIn(-0.95, 0.95).toFloat()
        }
        return pcm
    }

    private fun synthRide(sampleRate: Int): FloatArray {
        val count = sampleRate * 400 / 1000
        val pcm = FloatArray(count)
        val rng = Random(606)
        var prev = 0.0
        var lp = 0.0
        val tailStart = (count * 0.75).toInt()
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val fade = if (i > tailStart) ((count - i).toDouble() / (count - tailStart).coerceAtLeast(1)) else 1.0
            val bellEnv = exp(-t * 11.0) * fade
            val washEnv = exp(-t * 7.5) * fade
            val bell = sin(2.0 * PI * 860.0 * t) * 0.34 +
                sin(2.0 * PI * 1340.0 * t) * 0.24 +
                sin(2.0 * PI * 2120.0 * t) * 0.14
            val raw = rng.nextDouble() * 2.0 - 1.0
            val hp = raw - prev * 0.80
            prev = raw
            lp += 0.34 * (hp - lp)
            pcm[i] = ((bell * bellEnv + lp * 0.24 * washEnv) * 0.68).coerceIn(-0.95, 0.95).toFloat()
        }
        return pcm
    }

    private fun synthCowbell(sampleRate: Int): FloatArray {
        val count = sampleRate * 165 / 1000
        val pcm = FloatArray(count)
        val tailStart = (count * 0.74).toInt()
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val fade = if (i > tailStart) ((count - i).toDouble() / (count - tailStart).coerceAtLeast(1)) else 1.0
            val env = (1.0 - exp(-t * 900.0)) * exp(-t * 24.0) * fade
            val t1 = sin(2.0 * PI * 540.0 * t) * 0.72 + sin(2.0 * PI * 1620.0 * t) * 0.22
            val t2 = sin(2.0 * PI * 800.0 * t) * 0.72 + sin(2.0 * PI * 2400.0 * t) * 0.20
            pcm[i] = ((t1 * 0.5 + t2 * 0.5) * env * 0.46).coerceIn(-0.95, 0.95).toFloat()
        }
        return pcm
    }

    private fun synthShaker(sampleRate: Int): FloatArray {
        val count = sampleRate * 95 / 1000
        val pcm = FloatArray(count)
        val rng = Random(707)
        var prev = 0.0
        var lp = 0.0
        val tailStart = (count * 0.72).toInt()
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val fade = if (i > tailStart) ((count - i).toDouble() / (count - tailStart).coerceAtLeast(1)) else 1.0
            val env = (1.0 - exp(-t * 140.0)) * exp(-t * 36.0) * fade
            val raw = rng.nextDouble() * 2.0 - 1.0
            val hp = raw - prev * 0.85
            prev = raw
            lp += 0.40 * (hp - lp)
            pcm[i] = (lp * env * 0.62).coerceIn(-0.95, 0.95).toFloat()
        }
        return pcm
    }

    private fun synthZap(sampleRate: Int): FloatArray {
        val count = sampleRate * 200 / 1000
        val pcm = FloatArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = 58.0 + 780.0 * exp(-t * 26.0)
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 14.0)
            pcm[i] = (sin(phase) * env * 0.75).coerceIn(-1.0, 1.0).toFloat()
        }
        return pcm
    }

    private fun toShortArray(samples: FloatArray): ShortArray {
        val out = ShortArray(samples.size)
        for (i in samples.indices) {
            out[i] = (samples[i].coerceIn(-1.0f, 1.0f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun writeWav(outFile: File, pcm: ShortArray, sampleRate: Int) {
        outFile.parentFile?.mkdirs()
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(36 + dataSize)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16) // PCM chunk size
        header.putShort(1) // PCM format
        header.putShort(1) // Mono
        header.putInt(sampleRate)
        header.putInt(sampleRate * 2) // Byte rate
        header.putShort(2) // Block align
        header.putShort(16) // Bits per sample
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(dataSize)

        val pcmBuffer = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in pcm) {
            pcmBuffer.putShort(s)
        }

        FileOutputStream(outFile).use { fos ->
            fos.write(header.array())
            fos.write(pcmBuffer.array())
        }
    }
}
