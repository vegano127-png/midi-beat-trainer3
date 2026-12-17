package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.os.Build
import android.os.Process
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToLong

data class CustomAudioLoadStatus(
    val loadedCount: Int = 0,
    val totalCount: Int = 0,
    val isLoading: Boolean = false
)

data class AudioClockStatus(
    val engineLabel: String = "AudioTrack 저지연",
    val sampleRateHz: Int = 48000,
    val burstFrames: Int = 256,
    val bufferFrames: Int = 512,
    val outputLatencyMs: Double = 0.0,
    val isTimestampSynced: Boolean = false
)

interface SoundEngine {
    val isReady: StateFlow<Boolean>
    val customAudioStatus: StateFlow<CustomAudioLoadStatus>
    val audioClockStatus: StateFlow<AudioClockStatus>
    fun currentAudioTimeNanos(systemNanoTime: Long = System.nanoTime()): Long
    fun playPad(padIndex: Int, velocity: Int = 110)
    fun playCustomSound(soundName: String, velocity: Int = 115): Boolean
    fun playMetronome(accent: Boolean)
    fun scheduleMetronomeAtAudioTimeNs(targetAudioTimeNs: Long, accent: Boolean)
    fun scheduleCustomSoundAtAudioTimeNs(soundName: String, padIndex: Int, targetAudioTimeNs: Long, velocity: Int)
    fun scheduleBgmSoundAtAudioTimeNs(soundName: String, targetAudioTimeNs: Long, velocity: Int = 100) {}
    fun clearScheduledAudio()
    suspend fun loadCustomSamples(stagedFiles: Map<String, File>)
    fun clearCustomSamples()
    fun preloadBuiltInSounds(soundNames: Set<String>) {}
    fun setMasterVolume(normalized: Float) {}
    fun setDrumPitchRatio(pitchRatio: Float) {}
    fun setFilterBrightness(normalized: Float) {}
    fun setMetronomeVolume(normalized: Float) {}
    fun setBgmVolume(normalized: Float) {}
    fun release()
}

/**
 * Low-latency streaming AudioTrack drum synthesizer and custom WAV/MediaCodec mixer.
 *
 * Uses PERFORMANCE_MODE_LOW_LATENCY (AAudio / FastMixer path on API 26+) with a lock-free
 * polyphonic float mixer thread and exposes a shared AudioTimestamp-disciplined presentation
 * clock so falling notes, metronome clicks, MIDI inputs, and judgment timing share one reference.
 */
class AudioTrackDrumEngine(
    context: Context
) : SoundEngine {

    private data class PendingTrigger(
        val sample: DecodedAudioSample,
        val gain: Float,
        val targetFrame: Long, // 0L = immediate
        val applyPitchDsp: Boolean = true
    )

    private class VoiceSlot {
        var sample: DecodedAudioSample? = null
        var framePos: Double = 0.0
        var delayFrames: Int = 0
        var gain: Float = 1f
        var applyPitchDsp: Boolean = true
        var active: Boolean = false
    }

    private data class ClockAnchor(
        val heardFrame: Double,
        val systemNano: Long,
        val hasHardwareTs: Boolean,
        val outputLatencyMs: Double
    )

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val sampleRate: Int
    private val burstFrames: Int
    private val bufferFrames: Int

    private val _isReady = MutableStateFlow(false)
    override val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    private val _customAudioStatus = MutableStateFlow(CustomAudioLoadStatus())
    override val customAudioStatus: StateFlow<CustomAudioLoadStatus> = _customAudioStatus.asStateFlow()

    private val _audioClockStatus: MutableStateFlow<AudioClockStatus>
    override val audioClockStatus: StateFlow<AudioClockStatus>

    private val padSamples = arrayOfNulls<DecodedAudioSample>(16)
    @Volatile
    private var metronomeAccentSample: DecodedAudioSample? = null
    @Volatile
    private var metronomeTickSample: DecodedAudioSample? = null

    private val customSamples = ConcurrentHashMap<String, DecodedAudioSample>()
    private val builtInSynthSamples = ConcurrentHashMap<String, DecodedAudioSample>()

    private val immediateQueue = ConcurrentLinkedQueue<PendingTrigger>()
    private val scheduledIncoming = ConcurrentLinkedQueue<PendingTrigger>()
    private val clearScheduledFlag = AtomicBoolean(false)
    private val isRunning = AtomicBoolean(true)

    @Volatile
    private var dspMasterVolume: Float = 1.0f
    @Volatile
    private var dspPitchRatio: Float = 1.0f
    @Volatile
    private var dspFilterBrightness: Float = 1.0f // 0.0 (dark LP) .. 1.0 (bright open)
    @Volatile
    private var dspMetronomeVolume: Float = 1.0f
    @Volatile
    private var dspBgmVolume: Float = 1.0f

    private val clockAnchor: AtomicReference<ClockAnchor>
    private var audioTrack: AudioTrack? = null
    private var mixerThread: Thread? = null

    init {
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val nativeRate = audioManager?.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
        val nativeBurst = audioManager?.getProperty(AudioManager.PROPERTY_OUTPUT_FRAMES_PER_BUFFER)?.toIntOrNull()

        sampleRate = (nativeRate ?: 48000).coerceIn(44100, 96000)
        burstFrames = (nativeBurst ?: 256).coerceIn(64, 512)

        val minBufBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(burstFrames * 2 * 4)

        val bytesPerFrame = 4 // stereo 16-bit
        val targetBufBytes = maxOf(minBufBytes, burstFrames * 2 * bytesPerFrame)
        bufferFrames = targetBufBytes / bytesPerFrame

        val initialLatencyMs = (bufferFrames * 1000.0) / sampleRate
        clockAnchor = AtomicReference(
            ClockAnchor(
                heardFrame = 0.0,
                systemNano = System.nanoTime(),
                hasHardwareTs = false,
                outputLatencyMs = initialLatencyMs
            )
        )

        val engineLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            "AudioTrack 저지연"
        } else {
            "AudioTrack 스트림"
        }

        _audioClockStatus = MutableStateFlow(
            AudioClockStatus(
                engineLabel = engineLabel,
                sampleRateHz = sampleRate,
                burstFrames = burstFrames,
                bufferFrames = bufferFrames,
                outputLatencyMs = initialLatencyMs,
                isTimestampSynced = false
            )
        )
        audioClockStatus = _audioClockStatus.asStateFlow()

        // Generate all 16 drum pad voices + 2 metronome clicks directly at native sample rate
        scope.launch {
            for (padIndex in 0 until 16) {
                val mono = WavSynthGenerator.generatePadPcm(padIndex, sampleRate)
                padSamples[padIndex] = PcmSampleLoader.monoToStereoSample(mono)
            }
            metronomeAccentSample = PcmSampleLoader.monoToStereoSample(
                WavSynthGenerator.generateMetronomePcm(accent = true, sampleRate = sampleRate)
            )
            metronomeTickSample = PcmSampleLoader.monoToStereoSample(
                WavSynthGenerator.generateMetronomePcm(accent = false, sampleRate = sampleRate)
            )
            _isReady.value = true
        }

        startAudioMixer(targetBufBytes)
    }

    private fun buildAudioTrack(bufferBytes: Int): AudioTrack? {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
            .build()

        return runCatching {
            val builder = AudioTrack.Builder()
                .setAudioAttributes(attributes)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(bufferBytes)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                builder.setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            }
            builder.build()
        }.getOrElse {
            // Fallback without explicit low-latency flag if HAL rejects it
            runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(attributes)
                    .setAudioFormat(format)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(bufferBytes)
                    .build()
            }.getOrNull()
        }
    }

    private fun startAudioMixer(bufferBytes: Int) {
        val track = buildAudioTrack(bufferBytes)
        if (track == null || track.state != AudioTrack.STATE_INITIALIZED) {
            runCatching { track?.release() }
            return
        }
        audioTrack = track
        runCatching { track.play() }

        mixerThread = Thread({
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO) }

            val mixFloat = FloatArray(burstFrames * 2)
            val outShort = ShortArray(burstFrames * 2)
            val voices = Array(MAX_VOICES) { VoiceSlot() }
            val localScheduled = ArrayList<PendingTrigger>(64)
            val ts = AudioTimestamp()
            var lpStateL = 0f
            var lpStateR = 0f
            var dcPrevInL = 0f
            var dcPrevOutL = 0f
            var dcPrevInR = 0f
            var dcPrevOutR = 0f
            var limiterEnv = 0f

            var totalFramesWritten = 0L
            var loopCount = 0L
            val initialAnchorNano = System.nanoTime()
            clockAnchor.set(
                ClockAnchor(
                    heardFrame = 0.0,
                    systemNano = initialAnchorNano,
                    hasHardwareTs = false,
                    outputLatencyMs = (bufferFrames * 1000.0) / sampleRate
                )
            )

            while (isRunning.get()) {
                val chunkStartFrame = totalFramesWritten
                val chunkEndFrame = chunkStartFrame + burstFrames

                if (clearScheduledFlag.compareAndSet(true, false)) {
                    localScheduled.clear()
                }

                // Drain incoming scheduled triggers
                while (true) {
                    val incoming = scheduledIncoming.poll() ?: break
                    localScheduled.add(incoming)
                }

                // Drain immediate triggers (pad taps / live MIDI)
                while (true) {
                    val imm = immediateQueue.poll() ?: break
                    allocateVoice(voices, imm.sample, imm.gain, delayFrames = 0, applyPitchDsp = imm.applyPitchDsp)
                }

                // Activate any scheduled triggers falling in [chunkStartFrame, chunkEndFrame)
                var i = localScheduled.size - 1
                while (i >= 0) {
                    val sched = localScheduled[i]
                    if (sched.targetFrame < chunkEndFrame) {
                        localScheduled.removeAt(i)
                        val offset = (sched.targetFrame - chunkStartFrame).toInt().coerceIn(0, burstFrames - 1)
                        allocateVoice(voices, sched.sample, sched.gain, delayFrames = offset, applyPitchDsp = sched.applyPitchDsp)
                    }
                    i--
                }

                // Mix active polyphonic stereo voices with fractional pitch interpolation
                mixFloat.fill(0f)
                val currentPitch = dspPitchRatio.toDouble().coerceIn(0.5, 2.0)
                for (v in voices) {
                    if (!v.active) continue
                    val sample = v.sample ?: run {
                        v.active = false
                        continue
                    }
                    val src = sample.stereoInterleaved
                    val totalSampleFrames = sample.frameCount
                    val gain = v.gain
                    val step = if (v.applyPitchDsp) currentPitch else 1.0
                    var srcPos = v.framePos
                    var dstFrame = v.delayFrames

                    while (dstFrame < burstFrames && srcPos < totalSampleFrames - 1) {
                        val idx0 = srcPos.toInt()
                        val idx1 = idx0 + 1
                        val frac = (srcPos - idx0).toFloat()
                        val srcOff0 = idx0 * 2
                        val srcOff1 = idx1 * 2
                        val l = src[srcOff0] + (src[srcOff1] - src[srcOff0]) * frac
                        val r = src[srcOff0 + 1] + (src[srcOff1 + 1] - src[srcOff0 + 1]) * frac
                        val dstIdx = dstFrame * 2
                        mixFloat[dstIdx] += l * gain
                        mixFloat[dstIdx + 1] += r * gain
                        srcPos += step
                        dstFrame++
                    }

                    v.delayFrames = 0
                    v.framePos = srcPos
                    if (srcPos >= totalSampleFrames - 1) {
                        v.active = false
                        v.sample = null
                    }
                }

                // Real-time CC low-pass filter (brightness) + DC blocker + smooth peak limiter
                val brightness = dspFilterBrightness.coerceIn(0f, 1f)
                val filterAlpha = 0.04f + (brightness * brightness) * 0.96f
                val masterGain = dspMasterVolume.coerceIn(0f, 1.15f)
                for (f in 0 until burstFrames) {
                    val idxL = f * 2
                    val idxR = idxL + 1
                    lpStateL += filterAlpha * (mixFloat[idxL] - lpStateL)
                    lpStateR += filterAlpha * (mixFloat[idxR] - lpStateR)

                    // 1st-order DC-blocking filter (R = 0.996 -> ~28 Hz cutoff @ 48 kHz)
                    val cleanL = (lpStateL - dcPrevInL) + 0.996f * dcPrevOutL
                    dcPrevInL = lpStateL
                    dcPrevOutL = cleanL
                    val cleanR = (lpStateR - dcPrevInR) + 0.996f * dcPrevOutR
                    dcPrevInR = lpStateR
                    dcPrevOutR = cleanR

                    val scaledL = cleanL * masterGain
                    val scaledR = cleanR * masterGain
                    val peak = maxOf(kotlin.math.abs(scaledL), kotlin.math.abs(scaledR))
                    limiterEnv = if (peak > limiterEnv) {
                        limiterEnv + 0.28f * (peak - limiterEnv)
                    } else {
                        limiterEnv + 0.004f * (peak - limiterEnv)
                    }
                    val ceiling = 0.86f
                    val compGain = if (limiterEnv > ceiling) ceiling / limiterEnv else 1.0f

                    val outL = softClip(scaledL * compGain)
                    val outR = softClip(scaledR * compGain)
                    outShort[idxL] = (outL * Short.MAX_VALUE).toInt().toShort()
                    outShort[idxR] = (outR * Short.MAX_VALUE).toInt().toShort()
                }

                val writtenShorts = track.write(outShort, 0, outShort.size, AudioTrack.WRITE_BLOCKING)
                if (writtenShorts < 0) {
                    // Track stopped or error; avoid tight spin
                    try {
                        Thread.sleep(5)
                    } catch (_: InterruptedException) {
                        break
                    }
                    continue
                }
                val writtenFrames = writtenShorts / 2
                totalFramesWritten += writtenFrames
                loopCount++

                // Synchronize clock anchor to AudioTrack hardware presentation timestamp
                val now = System.nanoTime()
                val prev = clockAnchor.get()
                val predictedAtNow = prev.heardFrame + ((now - prev.systemNano) * sampleRate / 1_000_000_000.0)

                val gotTs = runCatching { track.getTimestamp(ts) }.getOrDefault(false)
                val tsDeltaNs = now - ts.nanoTime
                if (gotTs && ts.framePosition > 0 && tsDeltaNs in -20_000_000L..300_000_000L) {
                    val hwFrameAtNow = ts.framePosition + (tsDeltaNs * sampleRate / 1_000_000_000.0)
                    val latencyMs = ((totalFramesWritten - hwFrameAtNow).coerceIn(0.0, sampleRate * 0.5)) * 1000.0 / sampleRate
                    val blended = if (!prev.hasHardwareTs && prev.heardFrame < sampleRate) {
                        // Fast initial lock at startup
                        maxOf(prev.heardFrame, hwFrameAtNow)
                    } else {
                        maxOf(prev.heardFrame, predictedAtNow * 0.85 + hwFrameAtNow * 0.15)
                    }
                    clockAnchor.set(
                        ClockAnchor(
                            heardFrame = blended,
                            systemNano = now,
                            hasHardwareTs = true,
                            outputLatencyMs = latencyMs
                        )
                    )
                    if (!prev.hasHardwareTs || loopCount % 20L == 0L) {
                        _audioClockStatus.value = _audioClockStatus.value.copy(
                            outputLatencyMs = latencyMs,
                            isTimestampSynced = true
                        )
                    }
                } else {
                    val pbHead = runCatching { track.playbackHeadPosition.toLong() and 0xFFFFFFFFL }.getOrDefault(0L)
                    if (pbHead > 0L && pbHead <= totalFramesWritten + burstFrames) {
                        val latencyMs = ((totalFramesWritten - pbHead).coerceIn(0L, sampleRate / 2L)) * 1000.0 / sampleRate
                        val blended = maxOf(prev.heardFrame, predictedAtNow * 0.90 + pbHead * 0.10)
                        clockAnchor.set(
                            ClockAnchor(
                                heardFrame = blended,
                                systemNano = now,
                                hasHardwareTs = prev.hasHardwareTs,
                                outputLatencyMs = latencyMs
                            )
                        )
                        if (loopCount % 25L == 0L) {
                            _audioClockStatus.value = _audioClockStatus.value.copy(
                                outputLatencyMs = latencyMs,
                                isTimestampSynced = false
                            )
                        }
                    } else {
                        clockAnchor.set(
                            prev.copy(
                                heardFrame = predictedAtNow,
                                systemNano = now
                            )
                        )
                    }
                }
            }

            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
        }, "AudioTrackDrumMixer").apply {
            isDaemon = true
            start()
        }
    }

    private fun allocateVoice(
        voices: Array<VoiceSlot>,
        sample: DecodedAudioSample,
        gain: Float,
        delayFrames: Int,
        applyPitchDsp: Boolean
    ) {
        var oldestSlot: VoiceSlot? = null
        var maxFramePos = -1.0

        for (slot in voices) {
            if (!slot.active) {
                slot.sample = sample
                slot.framePos = 0.0
                slot.delayFrames = delayFrames
                slot.gain = gain
                slot.applyPitchDsp = applyPitchDsp
                slot.active = true
                return
            }
            if (slot.framePos > maxFramePos) {
                maxFramePos = slot.framePos
                oldestSlot = slot
            }
        }

        // Steal oldest voice if all 32 voices are busy
        oldestSlot?.let { slot ->
            slot.sample = sample
            slot.framePos = 0.0
            slot.delayFrames = delayFrames
            slot.gain = gain
            slot.applyPitchDsp = applyPitchDsp
            slot.active = true
        }
    }

    private fun softClip(x: Float): Float {
        if (x in -0.90f..0.90f) return x
        return kotlin.math.tanh(x.toDouble()).toFloat().coerceIn(-0.98f, 0.98f)
    }

    override fun currentAudioTimeNanos(systemNanoTime: Long): Long {
        val anchor = clockAnchor.get()
        val elapsedNs = systemNanoTime - anchor.systemNano
        val frameAtQuery = anchor.heardFrame + (elapsedNs * sampleRate.toDouble() / 1_000_000_000.0)
        return (frameAtQuery * 1_000_000_000.0 / sampleRate.toDouble()).roundToLong()
    }

    private fun audioTimeNsToFrame(targetAudioTimeNs: Long): Long {
        return (targetAudioTimeNs * sampleRate.toDouble() / 1_000_000_000.0).roundToLong().coerceAtLeast(1L)
    }

    override suspend fun loadCustomSamples(stagedFiles: Map<String, File>) = withContext(Dispatchers.IO) {
        customSamples.clear()
        if (stagedFiles.isEmpty()) {
            _customAudioStatus.value = CustomAudioLoadStatus()
            return@withContext
        }

        val uniqueFiles = stagedFiles.values.distinctBy { it.absolutePath }
        val fileToSample = HashMap<String, DecodedAudioSample>(uniqueFiles.size)
        _customAudioStatus.value = CustomAudioLoadStatus(
            loadedCount = 0,
            totalCount = uniqueFiles.size,
            isLoading = true
        )

        var loaded = 0
        uniqueFiles.forEach { file ->
            val decoded = PcmSampleLoader.decodeFile(file, sampleRate)
            if (decoded != null) {
                fileToSample[file.absolutePath] = decoded
                loaded++
                _customAudioStatus.value = CustomAudioLoadStatus(
                    loadedCount = loaded,
                    totalCount = uniqueFiles.size,
                    isLoading = true
                )
            }
        }

        stagedFiles.forEach { (soundKey, file) ->
            val sample = fileToSample[file.absolutePath] ?: return@forEach
            val normalized = soundKey.replace('\\', '/').trim().lowercase()
            val baseName = normalized.substringAfterLast('/')
            customSamples[soundKey] = sample
            customSamples[normalized] = sample
            customSamples.putIfAbsent(baseName, sample)
        }

        _customAudioStatus.value = CustomAudioLoadStatus(
            loadedCount = loaded,
            totalCount = uniqueFiles.size,
            isLoading = false
        )
    }

    override fun clearCustomSamples() {
        customSamples.clear()
        _customAudioStatus.value = CustomAudioLoadStatus()
    }

    override fun preloadBuiltInSounds(soundNames: Set<String>) {
        if (soundNames.isEmpty()) return
        scope.launch {
            soundNames.forEach { name ->
                resolveBuiltInSynthSample(name)
            }
        }
    }

    override fun setMasterVolume(normalized: Float) {
        dspMasterVolume = (normalized.coerceIn(0f, 1f) * 0.96f)
    }

    override fun setDrumPitchRatio(pitchRatio: Float) {
        dspPitchRatio = pitchRatio.coerceIn(0.5f, 2.0f)
    }

    override fun setFilterBrightness(normalized: Float) {
        dspFilterBrightness = normalized.coerceIn(0f, 1f)
    }

    override fun setMetronomeVolume(normalized: Float) {
        dspMetronomeVolume = normalized.coerceIn(0f, 1f)
    }

    override fun setBgmVolume(normalized: Float) {
        dspBgmVolume = normalized.coerceIn(0f, 1f)
    }

    override fun playPad(padIndex: Int, velocity: Int) {
        if (padIndex !in 0..15) return
        val sample = padSamples[padIndex] ?: return
        val gain = (velocity / 127f).coerceIn(0.25f, 1.0f)
        immediateQueue.add(PendingTrigger(sample = sample, gain = gain, targetFrame = 0L, applyPitchDsp = true))
    }

    override fun playCustomSound(soundName: String, velocity: Int): Boolean {
        val sample = resolveCustomSample(soundName) ?: return false
        val gain = (velocity / 127f).coerceIn(0.25f, 1.0f)
        val isMelodic = soundName.startsWith("piano_") || soundName.startsWith("cello_") || soundName.startsWith("bass_")
        immediateQueue.add(PendingTrigger(sample = sample, gain = gain, targetFrame = 0L, applyPitchDsp = !isMelodic))
        return true
    }

    override fun playMetronome(accent: Boolean) {
        val sample = if (accent) metronomeAccentSample else metronomeTickSample
        sample ?: return
        val vol = dspMetronomeVolume.coerceIn(0f, 1f)
        if (vol <= 0.001f) return
        val gain = (if (accent) 0.72f else 0.48f) * vol
        immediateQueue.add(PendingTrigger(sample = sample, gain = gain, targetFrame = 0L, applyPitchDsp = false))
    }

    override fun scheduleMetronomeAtAudioTimeNs(targetAudioTimeNs: Long, accent: Boolean) {
        val sample = if (accent) metronomeAccentSample else metronomeTickSample
        sample ?: return
        val vol = dspMetronomeVolume.coerceIn(0f, 1f)
        if (vol <= 0.001f) return
        val gain = (if (accent) 0.72f else 0.48f) * vol
        val targetFrame = audioTimeNsToFrame(targetAudioTimeNs)
        scheduledIncoming.add(PendingTrigger(sample = sample, gain = gain, targetFrame = targetFrame, applyPitchDsp = false))
    }

    override fun scheduleCustomSoundAtAudioTimeNs(
        soundName: String,
        padIndex: Int,
        targetAudioTimeNs: Long,
        velocity: Int
    ) {
        val sample = resolveCustomSample(soundName) ?: padSamples.getOrNull(padIndex) ?: return
        val gain = (velocity / 127f).coerceIn(0.25f, 1.0f)
        val targetFrame = audioTimeNsToFrame(targetAudioTimeNs)
        val isMelodic = soundName.startsWith("piano_") || soundName.startsWith("cello_") || soundName.startsWith("bass_")
        scheduledIncoming.add(PendingTrigger(sample = sample, gain = gain, targetFrame = targetFrame, applyPitchDsp = !isMelodic))
    }

    override fun scheduleBgmSoundAtAudioTimeNs(
        soundName: String,
        targetAudioTimeNs: Long,
        velocity: Int
    ) {
        val sample = resolveCustomSample(soundName) ?: return
        val vol = dspBgmVolume.coerceIn(0f, 1f)
        if (vol <= 0.001f) return
        val gain = (velocity / 127f).coerceIn(0.25f, 1.0f) * vol
        val targetFrame = audioTimeNsToFrame(targetAudioTimeNs)
        scheduledIncoming.add(PendingTrigger(sample = sample, gain = gain, targetFrame = targetFrame, applyPitchDsp = false))
    }

    override fun clearScheduledAudio() {
        scheduledIncoming.clear()
        clearScheduledFlag.set(true)
    }

    private fun resolveCustomSample(soundName: String): DecodedAudioSample? {
        if (soundName.isBlank()) return null
        val normalized = soundName.replace('\\', '/').trim().lowercase()
        val baseName = normalized.substringAfterLast('/')
        return customSamples[soundName]
            ?: customSamples[normalized]
            ?: customSamples[baseName]
            ?: resolveBuiltInSynthSample(normalized)
    }

    private fun resolveBuiltInSynthSample(soundKey: String): DecodedAudioSample? {
        builtInSynthSamples[soundKey]?.let { return it }
        val pcm = InstrumentSynthGenerator.generateBuiltInSoundPcm(soundKey, sampleRate) ?: return null
        val stereo = PcmSampleLoader.monoToStereoSample(pcm)
        builtInSynthSamples.putIfAbsent(soundKey, stereo)
        return stereo
    }

    override fun release() {
        isRunning.set(false)
        clearScheduledAudio()
        immediateQueue.clear()
        mixerThread?.interrupt()
        scope.cancel()
    }

    companion object {
        private const val MAX_VOICES = 32
    }
}
