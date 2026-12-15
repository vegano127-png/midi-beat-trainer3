package com.example.audio

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.floor

data class DecodedAudioSample(
    val stereoInterleaved: FloatArray,
    val frameCount: Int
)

/**
 * Loads WAV (fast pure-Kotlin RIFF parser) and compressed audio files (MP3/OGG/M4A/FLAC via MediaCodec)
 * into stereo interleaved 32-bit float PCM buffers resampled to the mixer's native sample rate.
 */
object PcmSampleLoader {

    fun monoToStereoSample(monoPcm: FloatArray): DecodedAudioSample {
        val stereo = FloatArray(monoPcm.size * 2)
        for (i in monoPcm.indices) {
            val v = monoPcm[i]
            stereo[i * 2] = v
            stereo[i * 2 + 1] = v
        }
        return DecodedAudioSample(stereoInterleaved = stereo, frameCount = monoPcm.size)
    }

    fun decodeFile(file: File, targetSampleRate: Int): DecodedAudioSample? {
        if (!file.exists() || !file.isFile || file.length() <= 0L) return null
        val bytes = runCatching { file.readBytes() }.getOrNull()
        if (bytes != null && isRiffWave(bytes)) {
            decodeWavBytes(bytes, targetSampleRate)?.let { return it }
        }
        return runCatching { decodeWithMediaCodec(file, targetSampleRate) }.getOrNull()
    }

    fun isRiffWave(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        return bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'A'.code.toByte() &&
            bytes[10] == 'V'.code.toByte() &&
            bytes[11] == 'E'.code.toByte()
    }

    fun decodeWavBytes(bytes: ByteArray, targetSampleRate: Int): DecodedAudioSample? {
        if (!isRiffWave(bytes)) return null

        var audioFormat = 0
        var channels = 0
        var srcSampleRate = 0
        var bitsPerSample = 0
        var dataOffset = -1
        var dataSize = 0

        var offset = 12
        while (offset + 8 <= bytes.size) {
            val chunkId = String(bytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = readIntLE(bytes, offset + 4)
            val chunkDataStart = offset + 8
            if (chunkSize < 0 || chunkDataStart > bytes.size) break
            val availableSize = minOf(chunkSize, bytes.size - chunkDataStart)

            when (chunkId) {
                "fmt " -> {
                    if (availableSize >= 16) {
                        audioFormat = readShortLE(bytes, chunkDataStart) and 0xFFFF
                        channels = readShortLE(bytes, chunkDataStart + 2) and 0xFFFF
                        srcSampleRate = readIntLE(bytes, chunkDataStart + 4)
                        bitsPerSample = readShortLE(bytes, chunkDataStart + 14) and 0xFFFF
                    }
                }
                "data" -> {
                    dataOffset = chunkDataStart
                    dataSize = availableSize
                    break
                }
            }

            // Chunks are word-aligned (2-byte boundary)
            val paddedSize = chunkSize + (chunkSize and 1)
            offset = chunkDataStart + paddedSize
        }

        if (dataOffset < 0 || dataSize <= 0 || channels <= 0 || srcSampleRate <= 0) return null
        if (audioFormat != 1 && audioFormat != 3) return null // PCM or IEEE float only

        val bytesPerSample = bitsPerSample / 8
        if (bytesPerSample <= 0) return null
        val bytesPerFrame = channels * bytesPerSample
        val frameCount = dataSize / bytesPerFrame
        if (frameCount <= 0) return null

        val srcInterleaved = FloatArray(frameCount * channels)
        var pos = dataOffset
        var idx = 0
        for (f in 0 until frameCount) {
            for (c in 0 until channels) {
                val sample = when {
                    audioFormat == 3 && bitsPerSample == 32 -> {
                        Float.fromBits(readIntLE(bytes, pos)).coerceIn(-1.0f, 1.0f)
                    }
                    audioFormat == 1 && bitsPerSample == 8 -> {
                        ((bytes[pos].toInt() and 0xFF) - 128) / 128.0f
                    }
                    audioFormat == 1 && bitsPerSample == 16 -> {
                        readShortLE(bytes, pos) / 32768.0f
                    }
                    audioFormat == 1 && bitsPerSample == 24 -> {
                        val b0 = bytes[pos].toInt() and 0xFF
                        val b1 = bytes[pos + 1].toInt() and 0xFF
                        val b2 = bytes[pos + 2].toInt() // signed high byte
                        val signed24 = (b2 shl 16) or (b1 shl 8) or b0
                        signed24 / 8388608.0f
                    }
                    audioFormat == 1 && bitsPerSample == 32 -> {
                        readIntLE(bytes, pos) / 2147483648.0f
                    }
                    else -> return null
                }
                srcInterleaved[idx++] = sample
                pos += bytesPerSample
            }
        }

        val stereo = resampleToStereo(
            srcInterleaved = srcInterleaved,
            srcChannels = channels,
            srcSampleRate = srcSampleRate,
            targetSampleRate = targetSampleRate
        )
        return DecodedAudioSample(stereoInterleaved = stereo, frameCount = stereo.size / 2)
    }

    fun resampleToStereo(
        srcInterleaved: FloatArray,
        srcChannels: Int,
        srcSampleRate: Int,
        targetSampleRate: Int
    ): FloatArray {
        val srcFrames = srcInterleaved.size / srcChannels.coerceAtLeast(1)
        if (srcFrames <= 0) return FloatArray(0)

        if (srcSampleRate == targetSampleRate && srcChannels == 2) {
            return srcInterleaved
        }
        if (srcSampleRate == targetSampleRate && srcChannels == 1) {
            val out = FloatArray(srcFrames * 2)
            for (i in 0 until srcFrames) {
                val v = srcInterleaved[i]
                out[i * 2] = v
                out[i * 2 + 1] = v
            }
            return out
        }

        val ratio = srcSampleRate.toDouble() / targetSampleRate.toDouble()
        val dstFrames = ((srcFrames.toDouble() * targetSampleRate) / srcSampleRate).toInt().coerceAtLeast(1)
        val out = FloatArray(dstFrames * 2)

        for (i in 0 until dstFrames) {
            val srcPos = i * ratio
            val idx0 = floor(srcPos).toInt().coerceIn(0, srcFrames - 1)
            val idx1 = (idx0 + 1).coerceIn(0, srcFrames - 1)
            val frac = (srcPos - idx0).toFloat()

            val l0 = srcInterleaved[idx0 * srcChannels]
            val l1 = srcInterleaved[idx1 * srcChannels]
            val r0 = if (srcChannels >= 2) srcInterleaved[idx0 * srcChannels + 1] else l0
            val r1 = if (srcChannels >= 2) srcInterleaved[idx1 * srcChannels + 1] else l1

            out[i * 2] = l0 + (l1 - l0) * frac
            out[i * 2 + 1] = r0 + (r1 - r0) * frac
        }
        return out
    }

    private fun decodeWithMediaCodec(file: File, targetSampleRate: Int): DecodedAudioSample? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(file.absolutePath)
            var audioTrackIndex = -1
            var trackFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    trackFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || trackFormat == null) return null

            extractor.selectTrack(audioTrackIndex)
            val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: return null
            var outSampleRate = trackFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var outChannels = trackFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

            codec = MediaCodec.createDecoderByType(mime)
            codec.configure(trackFormat, null, null, 0)
            codec.start()

            val bufferInfo = MediaCodec.BufferInfo()
            val pcmOut = ByteArrayOutputStream()
            var sawInputEos = false
            var sawOutputEos = false
            val timeoutUs = 5_000L

            while (!sawOutputEos) {
                if (!sawInputEos) {
                    val inIdx = codec.dequeueInputBuffer(timeoutUs)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        val sampleSize = if (inBuf != null) extractor.readSampleData(inBuf, 0) else -1
                        if (sampleSize < 0) {
                            codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            sawInputEos = true
                        } else {
                            codec.queueInputBuffer(inIdx, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, timeoutUs)
                when {
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val chunk = ByteArray(bufferInfo.size)
                            outBuf.get(chunk)
                            pcmOut.write(chunk)
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEos = true
                        }
                    }
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val newFmt = codec.outputFormat
                        if (newFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            outSampleRate = newFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                        }
                        if (newFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            outChannels = newFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                        }
                    }
                }
            }

            val rawPcm = pcmOut.toByteArray()
            if (rawPcm.size < 2 || outChannels <= 0 || outSampleRate <= 0) return null

            val shortBuf = ByteBuffer.wrap(rawPcm).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
            val floats = FloatArray(shortBuf.remaining())
            for (i in floats.indices) {
                floats[i] = shortBuf.get(i) / 32768.0f
            }

            val stereo = resampleToStereo(
                srcInterleaved = floats,
                srcChannels = outChannels,
                srcSampleRate = outSampleRate,
                targetSampleRate = targetSampleRate
            )
            return DecodedAudioSample(stereoInterleaved = stereo, frameCount = stereo.size / 2)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun readShortLE(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
            (bytes[offset + 1].toInt() shl 8)
    }

    private fun readIntLE(bytes: ByteArray, offset: Int): Int {
        return (bytes[offset].toInt() and 0xFF) or
            ((bytes[offset + 1].toInt() and 0xFF) shl 8) or
            ((bytes[offset + 2].toInt() and 0xFF) shl 16) or
            ((bytes[offset + 3].toInt() and 0xFF) shl 24)
    }
}
