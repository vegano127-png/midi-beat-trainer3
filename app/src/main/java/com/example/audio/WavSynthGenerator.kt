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
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = 46.0 + 115.0 * exp(-t * 34.0)
            phase += 2.0 * PI * freq / sampleRate
            val body = sin(phase) * exp(-t * 11.5)
            val click = sin(2.0 * PI * 1800.0 * t) * exp(-t * 180.0) * 0.28
            pcm[i] = ((body + click) * 0.92).coerceIn(-1.0, 1.0).toFloat()
        }
        return pcm
    }

    private fun synthRimshot(sampleRate: Int): FloatArray {
        val count = sampleRate * 75 / 1000
        val pcm = FloatArray(count)
        val rng = Random(101)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val tone = sin(2.0 * PI * 430.0 * t) * exp(-t * 52.0) * 0.6 +
                sin(2.0 * PI * 1650.0 * t) * exp(-t * 95.0) * 0.4
            val snap = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 140.0) * 0.35
            pcm[i] = ((tone + snap) * 0.85).coerceIn(-1.0, 1.0).toFloat()
        }
        return pcm
    }

    private fun synthSnare(sampleRate: Int): FloatArray {
        val count = sampleRate * 195 / 1000
        val pcm = FloatArray(count)
        val rng = Random(202)
        var phase = 0.0
        var prevNoise = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = 135.0 + 65.0 * exp(-t * 45.0)
            phase += 2.0 * PI * freq / sampleRate
            val body = sin(phase) * exp(-t * 20.0) * 0.55
            val rawNoise = rng.nextDouble() * 2.0 - 1.0
            val hpNoise = rawNoise - prevNoise * 0.65
            prevNoise = rawNoise
            val snareWires = hpNoise * exp(-t * 18.0) * 0.55
            pcm[i] = ((body + snareWires) * 0.88).coerceIn(-1.0, 1.0).toFloat()
        }
        return pcm
    }

    private fun synthClap(sampleRate: Int): FloatArray {
        val count = sampleRate * 210 / 1000
        val pcm = FloatArray(count)
        val rng = Random(303)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val burstEnv = when {
                t < 0.011 -> exp(-t * 180.0)
                t < 0.022 -> exp(-(t - 0.011) * 180.0)
                t < 0.033 -> exp(-(t - 0.022) * 180.0)
                else -> exp(-(t - 0.033) * 19.0) * 0.85
            }
            val raw = rng.nextDouble() * 2.0 - 1.0
            val bp = (raw - prev * 0.55)
            prev = raw
            pcm[i] = (bp * burstEnv * 0.85).coerceIn(-1.0, 1.0).toFloat()
        }
        return pcm
    }

    private fun synthHiHat(sampleRate: Int, durationMs: Int, decayRate: Double): FloatArray {
        val count = sampleRate * durationMs / 1000
        val pcm = FloatArray(count)
        val rng = Random(404 + durationMs)
        var prev = 0.0
        val freqs = doubleArrayOf(312.0, 486.0, 718.0, 1024.0, 1490.0)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * decayRate)
            var metal = 0.0
            for (f in freqs) {
                metal += if (sin(2.0 * PI * f * t) >= 0) 1.0 else -1.0
            }
            metal /= freqs.size
            val raw = rng.nextDouble() * 2.0 - 1.0
            val hp = raw - prev * 0.82
            prev = raw
            pcm[i] = ((metal * 0.25 + hp * 0.65) * env * 0.75).coerceIn(-1.0, 1.0).toFloat()
        }
        return pcm
    }

    private fun synthTom(sampleRate: Int, startFreq: Double, endFreq: Double, durationMs: Int): FloatArray {
        val count = sampleRate * durationMs / 1000
        val pcm = FloatArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val freq = endFreq + (startFreq - endFreq) * exp(-t * 28.0)
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 14.0)
            val attack = sin(2.0 * PI * startFreq * 2.4 * t) * exp(-t * 110.0) * 0.22
            pcm[i] = (sin(phase) * env * 0.82 + attack).coerceIn(-1.0, 1.0).toFloat()
        }
        return pcm
    }

    private fun synthCrash(sampleRate: Int): FloatArray {
        val count = sampleRate * 520 / 1000
        val pcm = FloatArray(count)
        val rng = Random(505)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 6.5) * (1.0 - exp(-t * 500.0))
            val raw = rng.nextDouble() * 2.0 - 1.0
            val hp = raw - prev * 0.76
            prev = raw
            val shimmer = sin(2.0 * PI * 685.0 * t) * 0.15 + sin(2.0 * PI * 1140.0 * t) * 0.12
            pcm[i] = ((hp * 0.7 + shimmer) * env * 0.72).coerceIn(-1.0, 1.0).toFloat()
        }
        return pcm
    }

    private fun synthRide(sampleRate: Int): FloatArray {
        val count = sampleRate * 400 / 1000
        val pcm = FloatArray(count)
        val rng = Random(606)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val bellEnv = exp(-t * 11.0)
            val washEnv = exp(-t * 7.5)
            val bell = sin(2.0 * PI * 860.0 * t) * 0.35 +
                sin(2.0 * PI * 1340.0 * t) * 0.25 +
                sin(2.0 * PI * 2120.0 * t) * 0.15
            val raw = rng.nextDouble() * 2.0 - 1.0
            val hp = raw - prev * 0.8
            prev = raw
            pcm[i] = ((bell * bellEnv + hp * 0.3 * washEnv) * 0.78).coerceIn(-1.0, 1.0).toFloat()
        }
        return pcm
    }

    private fun synthCowbell(sampleRate: Int): FloatArray {
        val count = sampleRate * 165 / 1000
        val pcm = FloatArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-t * 24.0)
            val sq1 = if (sin(2.0 * PI * 540.0 * t) >= 0) 1.0 else -1.0
            val sq2 = if (sin(2.0 * PI * 800.0 * t) >= 0) 1.0 else -1.0
            pcm[i] = ((sq1 * 0.5 + sq2 * 0.5) * env * 0.52).coerceIn(-1.0, 1.0).toFloat()
        }
        return pcm
    }

    private fun synthShaker(sampleRate: Int): FloatArray {
        val count = sampleRate * 95 / 1000
        val pcm = FloatArray(count)
        val rng = Random(707)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = (1.0 - exp(-t * 140.0)) * exp(-t * 36.0)
            val raw = rng.nextDouble() * 2.0 - 1.0
            val hp = raw - prev * 0.85
            prev = raw
            pcm[i] = (hp * env * 0.75).coerceIn(-1.0, 1.0).toFloat()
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
